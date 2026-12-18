package com.cqpb.servmarket.member1.service;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.dto.BaseOaDtos;
import com.cqpb.servmarket.member1.entity.OaCompanyInfo;
import com.cqpb.servmarket.member1.entity.OaItinerary;
import com.cqpb.servmarket.member1.entity.OaWeeklyReport;
import com.cqpb.servmarket.member1.repository.OaCompanyInfoRepository;
import com.cqpb.servmarket.member1.repository.OaItineraryRepository;
import com.cqpb.servmarket.member1.repository.OaWeeklyReportRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class OaCollabService {

    private static final Set<String> PUBLISH_ROLES = Set.of("ADMIN", "SALES_CLERK", "DEPT_MGR", "EXEC_LEAD", "CFO");
    private static final Set<String> LEADER_ROLES = Set.of("ADMIN", "AREA_MGR", "DEPT_MGR", "EXEC_LEAD", "CFO");

    private final OaCompanyInfoRepository infoRepository;
    private final OaItineraryRepository itineraryRepository;
    private final OaWeeklyReportRepository reportRepository;

    public OaCollabService(OaCompanyInfoRepository infoRepository,
                           OaItineraryRepository itineraryRepository,
                           OaWeeklyReportRepository reportRepository) {
        this.infoRepository = infoRepository;
        this.itineraryRepository = itineraryRepository;
        this.reportRepository = reportRepository;
    }

    // ==================== 4.7 公司信息发布与查询 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchCompanyInfo(String infoType, String keyword, String status, String roleCode) {
        boolean canPublish = PUBLISH_ROLES.contains(roleCode);
        Specification<OaCompanyInfo> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(infoType) && !"ALL".equalsIgnoreCase(infoType)) {
                ps.add(cb.equal(root.get("infoType"), infoType));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("title")), lk),
                        cb.like(cb.lower(root.get("content")), lk),
                        cb.like(cb.lower(root.get("publisherName")), lk)
                ));
            }
            if (!canPublish) {
                ps.add(cb.equal(root.get("status"), "PUBLISHED"));
            } else if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
                ps.add(cb.equal(root.get("status"), status));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        List<OaCompanyInfo> rows = infoRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "publishTime", "id"));
        return Map.of("records", rows, "canPublish", canPublish);
    }

    @Transactional
    public OaCompanyInfo viewCompanyInfo(Long id) {
        OaCompanyInfo info = infoRepository.findById(id).orElseThrow(() -> new BusinessException(404, "公司信息不存在"));
        info.setViewCount((info.getViewCount() == null ? 0 : info.getViewCount()) + 1);
        return infoRepository.save(info);
    }

    @Transactional
    public OaCompanyInfo saveCompanyInfo(Long id, BaseOaDtos.CompanyInfoSaveRequest req, SysUser operator) {
        if (!PUBLISH_ROLES.contains(operator.getRoleCode())) {
            throw new BusinessException(403, "仅市场部内勤、部门负责人或公司领导有权发布/修改公司信息");
        }
        OaCompanyInfo info = id != null
                ? infoRepository.findById(id).orElseThrow(() -> new BusinessException(404, "公司信息不存在"))
                : new OaCompanyInfo();
        info.setTitle(req.title().trim());
        info.setInfoType(req.infoType().trim());
        info.setContent(req.content().trim());
        info.setPublisherName(operator.getRealName());
        String nextStatus = StringUtils.hasText(req.status()) ? req.status().trim().toUpperCase() : "PUBLISHED";
        info.setStatus(nextStatus);
        if ("PUBLISHED".equals(nextStatus) && info.getPublishTime() == null) {
            info.setPublishTime(LocalDateTime.now());
        }
        if (req.attachmentsJson() != null) {
            info.setAttachmentsJson(req.attachmentsJson());
        }
        return infoRepository.save(info);
    }

    @Transactional
    public void deleteCompanyInfo(Long id, String roleCode) {
        if (!PUBLISH_ROLES.contains(roleCode)) {
            throw new BusinessException(403, "无权删除公司发布信息");
        }
        if (!infoRepository.existsById(id)) throw new BusinessException(404, "公司信息不存在");
        infoRepository.deleteById(id);
    }

    // ==================== 4.8.1 营销去向管理与看板 ====================

    @Transactional(readOnly = true)
    public List<OaItinerary> searchItineraries(String keyword, String areaName, boolean mineOnly, SysUser currentUser) {
        Specification<OaItinerary> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (mineOnly) {
                ps.add(cb.equal(root.get("username"), currentUser.getUsername()));
            }
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                ps.add(cb.equal(root.get("areaName"), areaName));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("realName")), lk),
                        cb.like(cb.lower(root.get("activityName")), lk),
                        cb.like(cb.lower(root.get("location")), lk),
                        cb.like(cb.lower(root.get("actualDesc")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        return itineraryRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "planTime", "id"));
    }

    @Transactional
    public OaItinerary saveItinerary(Long id, BaseOaDtos.ItinerarySaveRequest req, SysUser user) {
        OaItinerary it;
        if (id != null) {
            it = itineraryRepository.findById(id).orElseThrow(() -> new BusinessException(404, "去向记录不存在"));
            if (!it.getUsername().equals(user.getUsername()) && !"ADMIN".equals(user.getRoleCode())) {
                throw new BusinessException(403, "仅本人或管理员可修改该去向记录");
            }
        } else {
            it = new OaItinerary();
            it.setUsername(user.getUsername());
            it.setRealName(user.getRealName());
            it.setStatus("DRAFT");
        }
        it.setAreaName(StringUtils.hasText(req.areaName()) ? req.areaName().trim() : user.getAreaName());
        it.setActivityName(req.activityName().trim());
        it.setLocation(req.location().trim());
        it.setPlanTime(req.planTime());
        it.setActualDesc(req.actualDesc());
        return itineraryRepository.save(it);
    }

    @Transactional
    public OaItinerary submitItinerary(Long id, SysUser user) {
        OaItinerary it = itineraryRepository.findById(id).orElseThrow(() -> new BusinessException(404, "去向记录不存在"));
        if (!it.getUsername().equals(user.getUsername()) && !"ADMIN".equals(user.getRoleCode())) {
            throw new BusinessException(403, "仅本人可提交去向");
        }
        it.setStatus("SUBMITTED");
        return itineraryRepository.save(it);
    }

    @Transactional
    public void deleteItinerary(Long id, SysUser user) {
        OaItinerary it = itineraryRepository.findById(id).orElseThrow(() -> new BusinessException(404, "去向记录不存在"));
        if (!it.getUsername().equals(user.getUsername()) && !"ADMIN".equals(user.getRoleCode())) {
            throw new BusinessException(403, "仅本人或管理员可删除去向");
        }
        itineraryRepository.delete(it);
    }

    @Transactional(readOnly = true)
    public byte[] exportItinerariesCsv(String keyword, String areaName, boolean mineOnly, SysUser currentUser) {
        List<OaItinerary> list = searchItineraries(keyword, areaName, mineOnly, currentUser);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("重庆水泵厂有限责任公司营销人员去向台账\n");
        sb.append("填报人,所属片区,计划日期,营销活动名称,地点,实际去向说明,状态\n");
        for (OaItinerary it : list) {
            sb.append(csv(it.getRealName())).append(',')
                    .append(csv(it.getAreaName())).append(',')
                    .append(it.getPlanTime()).append(',')
                    .append(csv(it.getActivityName())).append(',')
                    .append(csv(it.getLocation())).append(',')
                    .append(csv(it.getActualDesc())).append(',')
                    .append("SUBMITTED".equals(it.getStatus()) ? "已提交" : "草稿").append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    // ==================== 4.8.2 周报管理与领导审阅 ====================

    @Transactional(readOnly = true)
    public Map<String, Object> searchWeeklyReports(String keyword, String areaName, boolean mineOnly, SysUser currentUser) {
        boolean isLeader = LEADER_ROLES.contains(currentUser.getRoleCode());
        Specification<OaWeeklyReport> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            // 核心权限规则（M1-UT-04）：普通员工仅可查看本人周报；领导可查看全部或所辖片区已提交周报
            if (!isLeader || mineOnly) {
                ps.add(cb.equal(root.get("username"), currentUser.getUsername()));
            } else if ("AREA_MGR".equals(currentUser.getRoleCode()) && StringUtils.hasText(currentUser.getAreaName()) && !"全厂".equals(currentUser.getAreaName())) {
                ps.add(cb.or(
                        cb.equal(root.get("username"), currentUser.getUsername()),
                        cb.and(cb.equal(root.get("areaName"), currentUser.getAreaName()), cb.equal(root.get("status"), "SUBMITTED"))
                ));
            }
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                ps.add(cb.equal(root.get("areaName"), areaName));
            }
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("realName")), lk),
                        cb.like(cb.lower(root.get("reportTitle")), lk),
                        cb.like(cb.lower(root.get("thisWeekSummary")), lk)
                ));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };
        List<OaWeeklyReport> list = reportRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "reportDate", "id"));
        return Map.of("records", list, "canReview", isLeader);
    }

    @Transactional
    public OaWeeklyReport saveWeeklyReport(Long id, BaseOaDtos.WeeklyReportSaveRequest req, SysUser user) {
        OaWeeklyReport r;
        if (id != null) {
            r = reportRepository.findById(id).orElseThrow(() -> new BusinessException(404, "周报不存在"));
            if (!r.getUsername().equals(user.getUsername())) {
                throw new BusinessException(403, "普通员工仅可编辑本人周报");
            }
            if ("SUBMITTED".equals(r.getStatus())) {
                throw new BusinessException("已提交周报不可修改");
            }
        } else {
            r = new OaWeeklyReport();
            r.setUsername(user.getUsername());
            r.setRealName(user.getRealName());
            r.setStatus("DRAFT");
        }
        r.setAreaName(StringUtils.hasText(req.areaName()) ? req.areaName().trim() : user.getAreaName());
        r.setReportDate(req.reportDate() != null ? req.reportDate() : LocalDate.now());
        r.setReportTitle(req.reportTitle().trim());
        r.setThisWeekSummary(req.thisWeekSummary().trim());
        r.setNextWeekPlan(req.nextWeekPlan().trim());
        r.setRemark(req.remark());
        return reportRepository.save(r);
    }

    @Transactional
    public OaWeeklyReport submitWeeklyReport(Long id, SysUser user) {
        OaWeeklyReport r = reportRepository.findById(id).orElseThrow(() -> new BusinessException(404, "周报不存在"));
        if (!r.getUsername().equals(user.getUsername())) {
            throw new BusinessException(403, "仅本人可提交周报");
        }
        r.setStatus("SUBMITTED");
        return reportRepository.save(r);
    }

    @Transactional
    public OaWeeklyReport reviewWeeklyReport(Long id, BaseOaDtos.WeeklyReportReviewRequest req, SysUser leader) {
        if (!LEADER_ROLES.contains(leader.getRoleCode())) {
            throw new BusinessException(403, "仅片区/部门/公司领导有权审阅批注员工周报");
        }
        OaWeeklyReport r = reportRepository.findById(id).orElseThrow(() -> new BusinessException(404, "周报不存在"));
        r.setLeaderComment(req.leaderComment().trim());
        r.setReviewedBy(leader.getRealName());
        r.setReviewedAt(LocalDateTime.now());
        return reportRepository.save(r);
    }

    @Transactional(readOnly = true)
    public byte[] exportWeeklyReportsCsv(String keyword, String areaName, boolean mineOnly, SysUser currentUser) {
        @SuppressWarnings("unchecked")
        List<OaWeeklyReport> list = (List<OaWeeklyReport>) searchWeeklyReports(keyword, areaName, mineOnly, currentUser).get("records");
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF');
        sb.append("重庆水泵厂有限责任公司员工工作周报汇总表\n");
        sb.append("提交人,所属片区,周报日期,周报名称,本周工作总结,下周工作计划,状态,领导批注\n");
        for (OaWeeklyReport r : list) {
            sb.append(csv(r.getRealName())).append(',')
                    .append(csv(r.getAreaName())).append(',')
                    .append(r.getReportDate()).append(',')
                    .append(csv(r.getReportTitle())).append(',')
                    .append(csv(r.getThisWeekSummary())).append(',')
                    .append(csv(r.getNextWeekPlan())).append(',')
                    .append("SUBMITTED".equals(r.getStatus()) ? "已提交" : "草稿").append(',')
                    .append(csv(r.getLeaderComment())).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private String csv(String v) {
        if (v == null) return "";
        String cleaned = v.replace("\r", " ").replace("\n", " ").replace("\"", "\"\"");
        return cleaned.contains(",") ? "\"" + cleaned + "\"" : cleaned;
    }
}
