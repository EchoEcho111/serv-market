package com.cqpb.servmarket.member2.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.entity.InvStock;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.InvStockRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class InventoryReduceService {

    private static final Set<String> LEADER_ROLES = Set.of("ADMIN", "DEPT_MGR", "EXEC_LEAD", "CFO");

    private final InvStockRepository stockRepository;
    private final StagnantItemStubRepository stagnantRepository;

    public InventoryReduceService(InvStockRepository stockRepository,
                                  StagnantItemStubRepository stagnantRepository) {
        this.stockRepository = stockRepository;
        this.stagnantRepository = stagnantRepository;
    }

    // ==================== 4.2.3 销售库存查询 ====================

    @Transactional(readOnly = true)
    public List<InvStock> searchStock(String keyword, String category) {
        Specification<InvStock> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("itemCode")), lk),
                        cb.like(cb.lower(root.get("drawingNo")), lk),
                        cb.like(cb.lower(root.get("itemName")), lk),
                        cb.like(cb.lower(root.get("model")), lk)
                ));
            }
            if (StringUtils.hasText(category) && !"ALL".equalsIgnoreCase(category)) {
                ps.add(cb.equal(root.get("itemCategory"), category));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return stockRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "itemCode"));
    }

    // ==================== 4.2.5 销售降库管理（7项技术参数精准匹配 + 乐观锁锁定） ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchStagnant(
            String keyword,
            BigDecimal minCaliber, BigDecimal maxCaliber,
            BigDecimal minPower, BigDecimal maxPower,
            BigDecimal minFlow, BigDecimal maxFlow,
            BigDecimal minHead, BigDecimal maxHead,
            String filterMaterial,
            BigDecimal minInletPressure,
            BigDecimal minOutletPressure,
            boolean includeLockedMine,
            String currentUsername,
            String roleCode) {

        Specification<StagnantItemStub> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("drawingNo")), lk),
                        cb.like(cb.lower(root.get("name")), lk),
                        cb.like(cb.lower(root.get("model")), lk),
                        cb.like(cb.lower(root.get("material")), lk)
                ));
            }
            if (minCaliber != null) ps.add(cb.greaterThanOrEqualTo(root.get("caliber"), minCaliber));
            if (maxCaliber != null) ps.add(cb.lessThanOrEqualTo(root.get("caliber"), maxCaliber));
            if (minPower != null) ps.add(cb.greaterThanOrEqualTo(root.get("motorPower"), minPower));
            if (maxPower != null) ps.add(cb.lessThanOrEqualTo(root.get("motorPower"), maxPower));
            if (minFlow != null) ps.add(cb.greaterThanOrEqualTo(root.get("flowRate"), minFlow));
            if (maxFlow != null) ps.add(cb.lessThanOrEqualTo(root.get("flowRate"), maxFlow));
            if (minHead != null) ps.add(cb.greaterThanOrEqualTo(root.get("headLift"), minHead));
            if (maxHead != null) ps.add(cb.lessThanOrEqualTo(root.get("headLift"), maxHead));
            if (StringUtils.hasText(filterMaterial) && !"ALL".equalsIgnoreCase(filterMaterial)) {
                ps.add(cb.like(cb.lower(root.get("filterMaterial")), "%" + filterMaterial.trim().toLowerCase() + "%"));
            }
            if (minInletPressure != null) ps.add(cb.greaterThanOrEqualTo(root.get("inletPressure"), minInletPressure));
            if (minOutletPressure != null) ps.add(cb.greaterThanOrEqualTo(root.get("outletPressure"), minOutletPressure));
            return cb.and(ps.toArray(new Predicate[0]));
        };

        List<StagnantItemStub> matched = stagnantRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "stockAgeDays"));

        // 4.2.5 核心可见性规则：已降库锁定产品对其他销售人员不可见；管理员或锁定人本人可切“含已锁定”查看
        List<StagnantItemStub> visible = matched.stream().filter(item -> {
            if ("AVAILABLE".equals(item.getStatus())) return true;
            if (!includeLockedMine) return false;
            return LEADER_ROLES.contains(roleCode) || currentUsername.equals(item.getLockedBy());
        }).toList();

        List<StagnantItemStub> all = stagnantRepository.findAll();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("availableCount", all.stream().filter(i -> "AVAILABLE".equals(i.getStatus())).count());
        stats.put("lockedCount", all.stream().filter(i -> "LOCKED".equals(i.getStatus())).count());
        stats.put("usedCount", all.stream().filter(i -> "USED".equals(i.getStatus())).count());
        stats.put("totalStagnantValue", all.stream()
                .filter(i -> !"USED".equals(i.getStatus()))
                .map(StagnantItemStub::getStagnantPrice)
                .reduce(BigDecimal.ZERO, BigDecimal::add));
        stats.put("canEditPrice", LEADER_ROLES.contains(roleCode));

        return Map.of("records", visible, "stats", stats);
    }

    @Transactional
    public StagnantItemStub updateStagnantPrice(Long id, BigDecimal newPrice, String roleCode) {
        if (!LEADER_ROLES.contains(roleCode)) {
            throw new BusinessException(403, "仅部门负责人、公司领导或财务总监有权调整呆滞设备指导价");
        }
        StagnantItemStub item = stagnantRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "呆滞产品不存在"));
        if ("USED".equals(item.getStatus())) {
            throw new BusinessException("该呆滞产品已关联合同消耗，不可调价");
        }
        item.setStagnantPrice(newPrice.setScale(2, RoundingMode.HALF_UP));
        return stagnantRepository.save(item);
    }

    /**
     * 4.2.5 执行“降库”锁定：受JPA @Version 乐观锁保护，防多人并发重复勾选
     */
    @Transactional
    public StagnantItemStub reduceAndLock(Long id, String username, String realName) {
        StagnantItemStub item = stagnantRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "呆滞产品不存在"));
        if (!"AVAILABLE".equals(item.getStatus())) {
            throw new BusinessException("该呆滞产品已被" + (item.getLockedBy() != null ? item.getLockedBy() : "他人") + "锁定或已关联合同，无法重复降库");
        }
        item.setStatus("LOCKED");
        item.setLockedBy(username);
        item.setLockedTime(LocalDateTime.now());
        return stagnantRepository.save(item);
    }

    @Transactional
    public StagnantItemStub releaseLock(Long id, String username, String roleCode) {
        StagnantItemStub item = stagnantRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "呆滞产品不存在"));
        if (!"LOCKED".equals(item.getStatus())) {
            throw new BusinessException("仅已锁定未签约的呆滞产品可释放");
        }
        if (!LEADER_ROLES.contains(roleCode) && !username.equals(item.getLockedBy())) {
            throw new BusinessException(403, "仅锁定人本人或领导可释放该降库锁定");
        }
        item.setStatus("AVAILABLE");
        item.setLockedBy(null);
        item.setLockedTime(null);
        return stagnantRepository.save(item);
    }
}
