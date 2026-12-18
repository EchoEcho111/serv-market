package com.cqpb.servmarket.member1.service;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.dto.BaseOaDtos;
import com.cqpb.servmarket.member1.entity.*;
import com.cqpb.servmarket.member1.repository.*;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class TeamProductService {

    private static final Set<String> ADMIN_OR_LEADER = Set.of("ADMIN", "DEPT_MGR", "EXEC_LEAD", "CFO");

    private final BaseSalesAreaRepository areaRepository;
    private final BaseMarketerRepository marketerRepository;
    private final BaseTransferLogRepository transferLogRepository;
    private final BaseProductRepository productRepository;
    private final SysUserRepository userRepository;
    private final SysDictItemRepository dictRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final PasswordEncoder passwordEncoder;

    public TeamProductService(BaseSalesAreaRepository areaRepository,
                              BaseMarketerRepository marketerRepository,
                              BaseTransferLogRepository transferLogRepository,
                              BaseProductRepository productRepository,
                              SysUserRepository userRepository,
                              SysDictItemRepository dictRepository,
                              SalesOpportunityStubRepository oppRepository,
                              PasswordEncoder passwordEncoder) {
        this.areaRepository = areaRepository;
        this.marketerRepository = marketerRepository;
        this.transferLogRepository = transferLogRepository;
        this.productRepository = productRepository;
        this.userRepository = userRepository;
        this.dictRepository = dictRepository;
        this.oppRepository = oppRepository;
        this.passwordEncoder = passwordEncoder;
    }

    // ==================== 4.1.2.1 销售片区管理 ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listAreas(String parentDept) {
        List<BaseSalesArea> list = areaRepository.findAllByOrderByParentDeptAscIdAsc();
        if (StringUtils.hasText(parentDept) && !"ALL".equalsIgnoreCase(parentDept)) {
            list = list.stream().filter(a -> parentDept.equals(a.getParentDept())).toList();
        }
        return list.stream().map(a -> {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("id", a.getId());
            m.put("areaCode", a.getAreaCode());
            m.put("areaName", a.getAreaName());
            m.put("parentDept", a.getParentDept());
            m.put("leaderName", a.getLeaderName());
            m.put("remark", a.getRemark());
            m.put("createdAt", a.getCreatedAt());
            m.put("marketerCount", marketerRepository.countByAreaName(a.getAreaName()));
            return m;
        }).toList();
    }

    @Transactional
    public BaseSalesArea saveArea(Long id, BaseOaDtos.SalesAreaSaveRequest req) {
        String name = req.areaName().trim();
        Optional<BaseSalesArea> dup = areaRepository.findByAreaName(name);
        if (dup.isPresent() && (id == null || !dup.get().getId().equals(id))) {
            throw new BusinessException("销售片区名称已存在：" + name);
        }
        BaseSalesArea a;
        if (id != null) {
            a = areaRepository.findById(id).orElseThrow(() -> new BusinessException(404, "销售片区不存在"));
        } else {
            a = new BaseSalesArea();
            String code;
            if (StringUtils.hasText(req.areaCode())) {
                code = req.areaCode().trim();
                if (areaRepository.existsByAreaCode(code)) {
                    throw new BusinessException("片区编号已存在：" + code);
                }
            } else {
                long seq = areaRepository.count() + 1;
                do {
                    code = "PQ-" + String.format("%03d", seq++);
                } while (areaRepository.existsByAreaCode(code));
            }
            a.setAreaCode(code);
        }
        a.setAreaName(name);
        a.setParentDept(req.parentDept().trim());
        a.setLeaderName(req.leaderName());
        a.setRemark(req.remark());
        return areaRepository.save(a);
    }

    @Transactional
    public void deleteArea(Long id) {
        BaseSalesArea a = areaRepository.findById(id).orElseThrow(() -> new BusinessException(404, "销售片区不存在"));
        if (marketerRepository.countByAreaName(a.getAreaName()) > 0) {
            throw new BusinessException("该片区下仍存在在编营销人员，请先调动人员后再删除");
        }
        boolean usedByOpp = oppRepository.findAll().stream().anyMatch(o -> a.getAreaName().equals(o.getAreaName()));
        if (usedByOpp) {
            throw new BusinessException("该片区已被销售机会引用，禁止物理删除");
        }
        areaRepository.delete(a);
    }

    // ==================== 4.1.2.2 营销人员管理 ====================

    @Transactional(readOnly = true)
    public List<BaseMarketer> searchMarketers(String keyword, String areaName) {
        Specification<BaseMarketer> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("empCode")), lk),
                        cb.like(cb.lower(root.get("name")), lk),
                        cb.like(cb.lower(root.get("position")), lk),
                        cb.like(cb.lower(root.get("phone")), lk)
                ));
            }
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                ps.add(cb.equal(root.get("areaName"), areaName));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return marketerRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "empCode"));
    }

    @Transactional
    public BaseMarketer saveMarketer(Long id, BaseOaDtos.MarketerSaveRequest req) {
        BaseMarketer m;
        if (id != null) {
            m = marketerRepository.findById(id).orElseThrow(() -> new BusinessException(404, "营销人员不存在"));
        } else {
            m = new BaseMarketer();
            String code;
            if (StringUtils.hasText(req.empCode())) {
                code = req.empCode().trim();
                if (marketerRepository.existsByEmpCode(code)) {
                    throw new BusinessException("员工工号已存在：" + code);
                }
            } else {
                long seq = marketerRepository.count() + 1;
                do {
                    code = "YX-" + String.format("%03d", seq++);
                } while (marketerRepository.existsByEmpCode(code));
            }
            m.setEmpCode(code);
        }
        String areaName = req.areaName().trim();
        Optional<BaseSalesArea> area = areaRepository.findByAreaName(areaName);
        m.setUsername(StringUtils.hasText(req.username()) ? req.username().trim() : null);
        m.setName(req.name().trim());
        m.setGender(StringUtils.hasText(req.gender()) ? req.gender() : "男");
        m.setBirthday(req.birthday());
        m.setPhone(req.phone());
        m.setAreaId(area.map(BaseSalesArea::getId).orElse(null));
        m.setAreaName(areaName);
        m.setPosition(StringUtils.hasText(req.position()) ? req.position().trim() : "销售代表");
        return marketerRepository.save(m);
    }

    @Transactional
    public void deleteMarketer(Long id) {
        if (!marketerRepository.existsById(id)) throw new BusinessException(404, "营销人员不存在");
        marketerRepository.deleteById(id);
    }

    // ==================== 4.1.2.3 批量片区人员调动（原子事务） ====================

    @Transactional
    public List<BaseTransferLog> batchTransfer(BaseOaDtos.BatchTransferRequest req, String operatorName) {
        BaseSalesArea targetArea = areaRepository.findByAreaName(req.targetAreaName().trim())
                .orElseThrow(() -> new BusinessException(404, "目标片区不存在：" + req.targetAreaName()));

        List<BaseTransferLog> logs = new ArrayList<>();
        LocalDateTime now = LocalDateTime.now();

        for (Long mid : req.marketerIds()) {
            BaseMarketer mk = marketerRepository.findById(mid)
                    .orElseThrow(() -> new BusinessException(404, "待调动人员不存在，ID=" + mid));
            String oldArea = mk.getAreaName();
            if (targetArea.getAreaName().equals(oldArea)) {
                continue;
            }
            mk.setAreaId(targetArea.getId());
            mk.setAreaName(targetArea.getAreaName());
            marketerRepository.save(mk);

            // 若已绑定系统账号，则同步更新其片区权限归属
            if (StringUtils.hasText(mk.getUsername())) {
                userRepository.findByUsername(mk.getUsername()).ifPresent(u -> {
                    u.setAreaName(targetArea.getAreaName());
                    userRepository.save(u);
                });
            }

            BaseTransferLog log = new BaseTransferLog();
            log.setMarketerId(mk.getId());
            log.setEmpCode(mk.getEmpCode());
            log.setMarketerName(mk.getName());
            log.setFromAreaName(oldArea);
            log.setToAreaName(targetArea.getAreaName());
            log.setTransferTime(now);
            log.setOperatorName(operatorName);
            log.setReason(StringUtils.hasText(req.reason()) ? req.reason().trim() : "片区营销力量统筹调配");
            logs.add(transferLogRepository.save(log));
        }

        if (logs.isEmpty()) {
            throw new BusinessException("所选营销人员已全部位于目标片区【" + targetArea.getAreaName() + "】，无需重复调动");
        }
        return logs;
    }

    @Transactional(readOnly = true)
    public List<BaseTransferLog> listTransferLogs() {
        return transferLogRepository.findAllByOrderByTransferTimeDescIdDesc();
    }

    // ==================== 4.1.3 产品信息管理（单体/备件/成套） ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchProducts(String productType, String keyword) {
        Specification<BaseProduct> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(productType) && !"ALL".equalsIgnoreCase(productType)) {
                ps.add(cb.equal(root.get("productType"), productType));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("productCode")), lk),
                        cb.like(cb.lower(root.get("productName")), lk),
                        cb.like(cb.lower(root.get("model")), lk),
                        cb.like(cb.lower(root.get("specParams")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        List<BaseProduct> rows = productRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "productCode"));
        List<BaseProduct> all = productRepository.findAll();

        Map<String, Object> counts = new LinkedHashMap<>();
        counts.put("total", all.size());
        counts.put("singleCount", all.stream().filter(p -> "单体设备".equals(p.getProductType())).count());
        counts.put("partCount", all.stream().filter(p -> "备品备件".equals(p.getProductType())).count());
        counts.put("completeCount", all.stream().filter(p -> "设备成套".equals(p.getProductType())).count());
        return Map.of("records", rows, "counts", counts);
    }

    @Transactional
    public BaseProduct saveProduct(Long id, BaseOaDtos.ProductSaveRequest req) {
        BaseProduct p;
        if (id != null) {
            p = productRepository.findById(id).orElseThrow(() -> new BusinessException(404, "产品档案不存在"));
        } else {
            p = new BaseProduct();
            String code;
            if (StringUtils.hasText(req.productCode())) {
                code = req.productCode().trim();
                if (productRepository.existsByProductCode(code)) {
                    throw new BusinessException("产品编号已存在：" + code);
                }
            } else {
                String prefix = switch (req.productType()) {
                    case "备品备件" -> "PJ-";
                    case "设备成套" -> "CT-";
                    default -> "DT-";
                };
                long seq = productRepository.count() + 1;
                do {
                    code = prefix + String.format("%03d", seq++);
                } while (productRepository.existsByProductCode(code));
            }
            p.setProductCode(code);
        }
        p.setProductType(req.productType().trim());
        p.setProductName(req.productName().trim());
        p.setModel(req.model().trim());
        p.setSpecParams(req.specParams());
        p.setDimensions(req.dimensions());
        p.setRefPrice(req.refPrice().setScale(2, RoundingMode.HALF_UP));
        p.setWeight(req.weight());
        p.setDeliveryCycle(req.deliveryCycle());
        if (req.attachmentsJson() != null) {
            p.setAttachmentsJson(req.attachmentsJson());
        }
        p.setRemark(req.remark());
        return productRepository.save(p);
    }

    @Transactional
    public void deleteProduct(Long id) {
        if (!productRepository.existsById(id)) throw new BusinessException(404, "产品档案不存在");
        productRepository.deleteById(id);
    }

    // ==================== 系统账号RBAC 与 数据字典 ====================

    @Transactional(readOnly = true)
    public List<Map<String, Object>> listUsers() {
        return userRepository.findAll(Sort.by(Sort.Direction.ASC, "id")).stream().map(this::toSafeUserMap).toList();
    }

    @Transactional
    public Map<String, Object> createUser(BaseOaDtos.SysUserCreateRequest req, String operatorRole) {
        if (!ADMIN_OR_LEADER.contains(operatorRole)) {
            throw new BusinessException(403, "仅系统管理员或部门/公司领导有权新增系统账号");
        }
        String uname = req.username().trim();
        if (userRepository.findByUsername(uname).isPresent()) {
            throw new BusinessException("登录账号已存在：" + uname);
        }
        SysUser u = new SysUser();
        u.setUsername(uname);
        u.setPassword(passwordEncoder.encode(StringUtils.hasText(req.password()) ? req.password().trim() : "123456"));
        u.setRealName(req.realName().trim());
        u.setRoleCode(req.roleCode().trim().toUpperCase());
        u.setDeptName(StringUtils.hasText(req.deptName()) ? req.deptName().trim() : "销售处");
        u.setAreaName(StringUtils.hasText(req.areaName()) ? req.areaName().trim() : "全厂");
        u.setPhone(req.phone());
        u.setEnabled(true);
        return toSafeUserMap(userRepository.save(u));
    }

    @Transactional
    public Map<String, Object> updateUser(Long id, BaseOaDtos.SysUserUpdateRequest req, String operatorRole) {
        if (!ADMIN_OR_LEADER.contains(operatorRole)) {
            throw new BusinessException(403, "仅系统管理员或部门/公司领导有权变更账号与RBAC角色");
        }
        SysUser u = userRepository.findById(id).orElseThrow(() -> new BusinessException(404, "用户不存在"));
        u.setRealName(req.realName().trim());
        u.setRoleCode(req.roleCode().trim().toUpperCase());
        if (StringUtils.hasText(req.deptName())) u.setDeptName(req.deptName().trim());
        if (StringUtils.hasText(req.areaName())) u.setAreaName(req.areaName().trim());
        u.setPhone(req.phone());
        if (req.enabled() != null) u.setEnabled(req.enabled());
        return toSafeUserMap(userRepository.save(u));
    }

    @Transactional(readOnly = true)
    public List<SysDictItem> listDicts(String dictType) {
        if (StringUtils.hasText(dictType) && !"ALL".equalsIgnoreCase(dictType)) {
            return dictRepository.findByDictTypeOrderBySortOrderAscIdAsc(dictType);
        }
        return dictRepository.findAllByOrderByDictTypeAscSortOrderAscIdAsc();
    }

    @Transactional
    public SysDictItem saveDict(Long id, BaseOaDtos.DictSaveRequest req, String operatorRole) {
        if (!ADMIN_OR_LEADER.contains(operatorRole)) {
            throw new BusinessException(403, "仅管理员或领导可维护系统数据字典");
        }
        SysDictItem d = id != null
                ? dictRepository.findById(id).orElseThrow(() -> new BusinessException(404, "字典项不存在"))
                : new SysDictItem();
        d.setDictType(req.dictType().trim());
        d.setDictLabel(req.dictLabel().trim());
        d.setDictValue(req.dictValue().trim());
        d.setSortOrder(req.sortOrder() != null ? req.sortOrder() : 1);
        d.setRemark(req.remark());
        return dictRepository.save(d);
    }

    @Transactional
    public void deleteDict(Long id, String operatorRole) {
        if (!ADMIN_OR_LEADER.contains(operatorRole)) {
            throw new BusinessException(403, "仅管理员或领导可删除系统数据字典");
        }
        if (!dictRepository.existsById(id)) throw new BusinessException(404, "字典项不存在");
        dictRepository.deleteById(id);
    }

    private Map<String, Object> toSafeUserMap(SysUser u) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", u.getId());
        m.put("username", u.getUsername());
        m.put("realName", u.getRealName());
        m.put("roleCode", u.getRoleCode());
        m.put("deptName", u.getDeptName());
        m.put("areaName", u.getAreaName());
        m.put("phone", u.getPhone());
        m.put("enabled", u.getEnabled());
        m.put("createdAt", u.getCreatedAt());
        return m;
    }
}
