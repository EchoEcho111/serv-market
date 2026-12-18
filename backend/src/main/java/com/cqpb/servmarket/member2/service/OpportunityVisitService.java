package com.cqpb.servmarket.member2.service;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.dto.SalesDtos;
import com.cqpb.servmarket.member2.entity.*;
import com.cqpb.servmarket.member2.repository.*;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Service
public class OpportunityVisitService {

    private final SalesVisitRepository visitRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final SalesOppAreaRelRepository areaRelRepository;
    private final SalesOppAssigneeRepository assigneeRepository;
    private final SalesOppTrackRepository trackRepository;
    private final SysUserRepository userRepository;

    public OpportunityVisitService(SalesVisitRepository visitRepository,
                                   SalesOpportunityStubRepository oppRepository,
                                   SalesOppAreaRelRepository areaRelRepository,
                                   SalesOppAssigneeRepository assigneeRepository,
                                   SalesOppTrackRepository trackRepository,
                                   SysUserRepository userRepository) {
        this.visitRepository = visitRepository;
        this.oppRepository = oppRepository;
        this.areaRelRepository = areaRelRepository;
        this.assigneeRepository = assigneeRepository;
        this.trackRepository = trackRepository;
        this.userRepository = userRepository;
    }

    // ==================== 4.2.1 客户来访管理 ====================

    @Transactional(readOnly = true)
    public List<SalesVisit> searchVisits(String keyword, String areaName, Long customerId) {
        if (customerId != null) {
            return visitRepository.findByCustomerIdOrderByVisitDateDescIdDesc(customerId);
        }
        Specification<SalesVisit> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("visitNo")), lk),
                        cb.like(cb.lower(root.get("customerName")), lk),
                        cb.like(cb.lower(root.get("visitMatter")), lk),
                        cb.like(cb.lower(root.get("liaisonName")), lk)
                ));
            }
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                ps.add(cb.equal(root.get("areaName"), areaName));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return visitRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "visitDate", "id"));
    }

    @Transactional
    public SalesVisit createVisit(SalesDtos.VisitSaveRequest req, SysUser operator) {
        SalesVisit v = new SalesVisit();
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        long seq = visitRepository.count() + 1;
        String visitNo;
        do {
            visitNo = "LF-" + ts + "-" + seq++;
        } while (visitRepository.existsByVisitNo(visitNo));
        v.setVisitNo(visitNo);
        applyVisit(v, req, operator);
        return visitRepository.save(v);
    }

    @Transactional
    public SalesVisit updateVisit(Long id, SalesDtos.VisitSaveRequest req, SysUser operator) {
        SalesVisit v = visitRepository.findById(id).orElseThrow(() -> new BusinessException(404, "来访记录不存在"));
        applyVisit(v, req, operator);
        return visitRepository.save(v);
    }

    @Transactional
    public void deleteVisit(Long id) {
        if (!visitRepository.existsById(id)) throw new BusinessException(404, "来访记录不存在");
        visitRepository.deleteById(id);
    }

    private void applyVisit(SalesVisit v, SalesDtos.VisitSaveRequest req, SysUser operator) {
        v.setCustomerId(req.customerId());
        v.setCustomerName(req.customerName().trim());
        v.setAreaName(StringUtils.hasText(req.areaName()) ? req.areaName().trim() : operator.getAreaName());
        v.setIndustry(req.industry());
        v.setAddress(req.address());
        v.setRegion(req.region());
        v.setStatus(StringUtils.hasText(req.status()) ? req.status() : "已接待");
        v.setVisitDate(req.visitDate());
        v.setLiaisonName(StringUtils.hasText(req.liaisonName()) ? req.liaisonName() : operator.getRealName());
        v.setLiaisonDept(StringUtils.hasText(req.liaisonDept()) ? req.liaisonDept() : operator.getDeptName());
        v.setVisitMatter(req.visitMatter().trim());
        v.setRemark(req.remark());
    }

    // ==================== 4.2.2 销售机会管理 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchOpportunities(String keyword, String status, String areaName, Long customerId) {
        Specification<SalesOpportunityStub> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("oppNo")), lk),
                        cb.like(cb.lower(root.get("oppName")), lk),
                        cb.like(cb.lower(root.get("projectName")), lk),
                        cb.like(cb.lower(root.get("customerName")), lk)
                ));
            }
            if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
                ps.add(cb.equal(root.get("status"), status));
            }
            if (customerId != null) {
                ps.add(cb.equal(root.get("customerId"), customerId));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };

        List<SalesOpportunityStub> all = oppRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"));
        List<Map<String, Object>> records = new ArrayList<>();
        for (SalesOpportunityStub o : all) {
            List<SalesOppAreaRel> areas = areaRelRepository.findByOppIdOrderByOriginAreaDescIdAsc(o.getId());
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                boolean matchMain = areaName.equals(o.getAreaName());
                boolean matchShared = areas.stream().anyMatch(a -> areaName.equals(a.getAreaName()));
                if (!matchMain && !matchShared) continue;
            }
            records.add(toOppSummary(o, areas));
        }

        List<SalesOpportunityStub> full = oppRepository.findAll();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", full.size());
        stats.put("draftCount", full.stream().filter(o -> "DRAFT".equals(o.getStatus())).count());
        stats.put("submittedCount", full.stream().filter(o -> "SUBMITTED".equals(o.getStatus())).count());
        stats.put("trackingCount", full.stream().filter(o -> "TRACKING".equals(o.getStatus())).count());
        stats.put("wonCount", full.stream().filter(o -> "WON".equals(o.getStatus())).count());
        stats.put("closedCount", full.stream().filter(o -> "CLOSED".equals(o.getStatus())).count());

        return Map.of("records", records, "stats", stats);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getOpportunityDetail(Long id) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        List<SalesOppAreaRel> areas = areaRelRepository.findByOppIdOrderByOriginAreaDescIdAsc(id);
        Map<String, Object> m = toOppSummary(o, areas);
        m.put("keyContactsJson", o.getKeyContactsJson());
        m.put("closeReason", o.getCloseReason());
        m.put("remark", o.getRemark());
        m.put("tracks", trackRepository.findByOppIdOrderByVisitTimeDescIdDesc(id));
        return m;
    }

    @Transactional
    public Map<String, Object> createOpportunity(SalesDtos.OpportunitySaveRequest req, SysUser operator) {
        SalesOpportunityStub o = new SalesOpportunityStub();
        String no;
        if (StringUtils.hasText(req.oppNo())) {
            no = req.oppNo().trim();
            if (oppRepository.findByOppNo(no).isPresent()) {
                throw new BusinessException("销售机会编号已存在：" + no);
            }
        } else {
            long seq = oppRepository.count() + 101;
            do {
                no = "OPP-2026-" + String.format("%03d", seq++);
            } while (oppRepository.findByOppNo(no).isPresent());
        }
        o.setOppNo(no);
        applyOpp(o, req, operator);
        o.setStatus("DRAFT");
        o = oppRepository.save(o);

        SalesOppAreaRel origin = new SalesOppAreaRel();
        origin.setOppId(o.getId());
        origin.setAreaName(o.getAreaName());
        origin.setOriginArea(true);
        origin.setSharedBy(operator.getRealName());
        areaRelRepository.save(origin);

        return getOpportunityDetail(o.getId());
    }

    @Transactional
    public Map<String, Object> updateOpportunity(Long id, SalesDtos.OpportunitySaveRequest req, SysUser operator) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        // 4.2.2.1 硬性规定：已提交的机会不可修改和删除
        if (!"DRAFT".equals(o.getStatus())) {
            throw new BusinessException("已提交的销售机会已锁定，不可修改（请通过跟踪记录补充进展）");
        }
        applyOpp(o, req, operator);
        oppRepository.save(o);
        return getOpportunityDetail(id);
    }

    @Transactional
    public void deleteOpportunity(Long id) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        if (!"DRAFT".equals(o.getStatus())) {
            throw new BusinessException("已提交的销售机会不可删除，若无价值请由片区领导执行“关闭机会”");
        }
        areaRelRepository.deleteByOppId(id);
        assigneeRepository.deleteByOppId(id);
        trackRepository.deleteByOppId(id);
        oppRepository.delete(o);
    }

    @Transactional
    public Map<String, Object> submitOpportunity(Long id) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        if (!"DRAFT".equals(o.getStatus())) {
            throw new BusinessException("仅草稿态机会可执行提交");
        }
        o.setStatus("SUBMITTED");
        oppRepository.save(o);
        return getOpportunityDetail(id);
    }

    @Transactional
    public Map<String, Object> shareAreas(Long id, SalesDtos.ShareAreasRequest req, SysUser operator) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        if ("CLOSED".equals(o.getStatus())) {
            throw new BusinessException("已关闭机会不可传递片区");
        }
        for (String area : req.areaNames()) {
            if (!StringUtils.hasText(area)) continue;
            String trimmed = area.trim();
            if (!areaRelRepository.existsByOppIdAndAreaName(id, trimmed)) {
                SalesOppAreaRel rel = new SalesOppAreaRel();
                rel.setOppId(id);
                rel.setAreaName(trimmed);
                rel.setOriginArea(trimmed.equals(o.getAreaName()));
                rel.setSharedBy(operator.getRealName());
                areaRelRepository.save(rel);
            }
        }
        if ("SUBMITTED".equals(o.getStatus())) {
            o.setStatus("TRACKING");
            oppRepository.save(o);
        }
        return getOpportunityDetail(id);
    }

    @Transactional
    public Map<String, Object> assignUsers(Long id, SalesDtos.AssignUsersRequest req, SysUser operator) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        if ("CLOSED".equals(o.getStatus())) {
            throw new BusinessException("已关闭机会不可分配员工");
        }
        for (String username : req.usernames()) {
            SysUser emp = userRepository.findByUsername(username)
                    .orElseThrow(() -> new BusinessException("营销人员账号不存在：" + username));
            if (!assigneeRepository.existsByOppIdAndUsername(id, emp.getUsername())) {
                SalesOppAssignee a = new SalesOppAssignee();
                a.setOppId(id);
                a.setUsername(emp.getUsername());
                a.setRealName(emp.getRealName());
                a.setAreaName(emp.getAreaName());
                a.setAssignedBy(operator.getRealName());
                assigneeRepository.save(a);
            }
        }
        if ("SUBMITTED".equals(o.getStatus()) || "DRAFT".equals(o.getStatus())) {
            o.setStatus("TRACKING");
            oppRepository.save(o);
        }
        return getOpportunityDetail(id);
    }

    @Transactional
    public Map<String, Object> closeOpportunity(Long id, String reason) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        o.setStatus("CLOSED");
        o.setCloseReason(StringUtils.hasText(reason) ? reason.trim() : "片区领导评估关闭");
        oppRepository.save(o);
        return getOpportunityDetail(id);
    }

    @Transactional
    public Map<String, Object> addTrack(Long id, SalesDtos.TrackCreateRequest req, SysUser operator) {
        SalesOpportunityStub o = oppRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "销售机会不存在"));
        if ("CLOSED".equals(o.getStatus())) {
            throw new BusinessException("已关闭的销售机会不能继续追加跟踪记录");
        }
        SalesOppTrack t = new SalesOppTrack();
        t.setOppId(id);
        t.setMatter(req.matter().trim());
        t.setVisitor(StringUtils.hasText(req.visitor()) ? req.visitor().trim() : operator.getRealName());
        t.setVisitTime(req.visitTime());
        t.setDetailDesc(req.detailDesc().trim());
        t.setAttachmentName(req.attachmentName());
        t.setAttachmentStoredName(req.attachmentStoredName());
        t.setRecorderName(operator.getRealName());
        trackRepository.save(t);
        if ("SUBMITTED".equals(o.getStatus())) {
            o.setStatus("TRACKING");
            oppRepository.save(o);
        }
        return getOpportunityDetail(id);
    }

    private void applyOpp(SalesOpportunityStub o, SalesDtos.OpportunitySaveRequest req, SysUser operator) {
        o.setOppName(req.oppName().trim());
        o.setProjectName(req.projectName().trim());
        o.setCustomerId(Boolean.TRUE.equals(req.tempCustomer()) ? null : req.customerId());
        o.setCustomerName(req.customerName().trim());
        o.setTempCustomer(Boolean.TRUE.equals(req.tempCustomer()) || req.customerId() == null);
        o.setStage(StringUtils.hasText(req.stage()) ? req.stage() : "初步接触");
        o.setIndustry(StringUtils.hasText(req.industry()) ? req.industry() : "工业制造");
        o.setAreaName(req.areaName().trim());
        o.setBudgetAmount(req.budgetAmount().setScale(2, RoundingMode.HALF_UP));
        o.setOppDate(req.oppDate() != null ? req.oppDate() : LocalDate.now());
        o.setLeadSource(StringUtils.hasText(req.leadSource()) ? req.leadSource() : "客户来访");
        o.setOwnerName(operator.getRealName());
        if (req.keyContactsJson() != null) o.setKeyContactsJson(req.keyContactsJson());
        o.setRemark(req.remark());
    }

    private Map<String, Object> toOppSummary(SalesOpportunityStub o, List<SalesOppAreaRel> areas) {
        List<SalesOppAssignee> assignees = assigneeRepository.findByOppIdOrderByIdAsc(o.getId());
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", o.getId());
        m.put("oppNo", o.getOppNo());
        m.put("oppName", o.getOppName());
        m.put("projectName", o.getProjectName());
        m.put("customerId", o.getCustomerId());
        m.put("customerName", o.getCustomerName());
        m.put("tempCustomer", o.getTempCustomer());
        m.put("stage", o.getStage());
        m.put("industry", o.getIndustry());
        m.put("areaName", o.getAreaName());
        m.put("budgetAmount", o.getBudgetAmount());
        m.put("oppDate", o.getOppDate());
        m.put("leadSource", o.getLeadSource());
        m.put("ownerName", o.getOwnerName());
        m.put("status", o.getStatus());
        m.put("sharedAreas", areas);
        m.put("assignees", assignees);
        m.put("trackCount", trackRepository.countByOppId(o.getId()));
        return m;
    }
}
