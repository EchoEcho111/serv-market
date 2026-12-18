package com.cqpb.servmarket.member2.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member2.dto.SalesDtos;
import com.cqpb.servmarket.member2.entity.SalesBid;
import com.cqpb.servmarket.member2.repository.SalesBidRepository;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class BidService {

    private static final Set<String> APPROVER_ROLES = Set.of("ADMIN", "AREA_MGR", "DEPT_MGR", "EXEC_LEAD", "CFO");

    private final SalesBidRepository bidRepository;
    private final SalesOpportunityStubRepository oppRepository;

    public BidService(SalesBidRepository bidRepository, SalesOpportunityStubRepository oppRepository) {
        this.bidRepository = bidRepository;
        this.oppRepository = oppRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> searchBids(String keyword, String approvalStatus, String bidResult, String roleCode) {
        Specification<SalesBid> spec = (root, q, cb) -> {
            List<Predicate> ps = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String lk = "%" + keyword.trim().toLowerCase() + "%";
                ps.add(cb.or(
                        cb.like(cb.lower(root.get("bidNo")), lk),
                        cb.like(cb.lower(root.get("bidName")), lk),
                        cb.like(cb.lower(root.get("customerName")), lk),
                        cb.like(cb.lower(root.get("projectName")), lk)
                ));
            }
            if (StringUtils.hasText(approvalStatus) && !"ALL".equalsIgnoreCase(approvalStatus)) {
                ps.add(cb.equal(root.get("approvalStatus"), approvalStatus));
            }
            if (StringUtils.hasText(bidResult) && !"ALL".equalsIgnoreCase(bidResult)) {
                ps.add(cb.equal(root.get("bidResult"), bidResult));
            }
            return cb.and(ps.toArray(new Predicate[0]));
        };

        List<SalesBid> list = bidRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"));
        List<SalesBid> all = bidRepository.findAll();

        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", all.size());
        stats.put("draftCount", all.stream().filter(b -> "DRAFT".equals(b.getApprovalStatus())).count());
        stats.put("pendingCount", all.stream().filter(b -> "PENDING".equals(b.getApprovalStatus())).count());
        stats.put("approvedCount", all.stream().filter(b -> "APPROVED".equals(b.getApprovalStatus())).count());
        stats.put("wonCount", all.stream().filter(b -> "WON".equals(b.getBidResult())).count());
        stats.put("canApprove", APPROVER_ROLES.contains(roleCode));

        return Map.of("records", list, "stats", stats);
    }

    @Transactional
    public SalesBid saveBid(Long id, SalesDtos.BidSaveRequest req, String operatorName) {
        SalesBid b;
        if (id != null) {
            b = bidRepository.findById(id).orElseThrow(() -> new BusinessException(404, "投标申请不存在"));
            if (!"DRAFT".equals(b.getApprovalStatus()) && !"REJECTED".equals(b.getApprovalStatus())) {
                throw new BusinessException("仅草稿或已退回状态的投标申请可修改");
            }
        } else {
            b = new SalesBid();
            String no;
            if (StringUtils.hasText(req.bidNo())) {
                no = req.bidNo().trim();
                if (bidRepository.existsByBidNo(no)) {
                    throw new BusinessException("投标编号已存在：" + no);
                }
            } else {
                long seq = bidRepository.count() + 1;
                do {
                    no = "TB-2026-" + String.format("%03d", seq++);
                } while (bidRepository.existsByBidNo(no));
            }
            b.setBidNo(no);
            b.setApprovalStatus("DRAFT");
            b.setBidResult("NONE");
            b.setCreatorName(operatorName);
        }
        b.setBidName(req.bidName().trim());
        b.setBidType(StringUtils.hasText(req.bidType()) ? req.bidType() : "机会投标");
        b.setOppId(req.oppId());
        b.setOppNo(req.oppNo());
        b.setCustomerId(req.customerId());
        b.setCustomerName(req.customerName().trim());
        b.setProjectName(req.projectName().trim());
        b.setBidTime(req.bidTime() != null ? req.bidTime() : LocalDate.now());
        b.setBidPrice(req.bidPrice().setScale(2, RoundingMode.HALF_UP));
        b.setTechPlanFileName(req.techPlanFileName());
        b.setTechPlanStoredName(req.techPlanStoredName());
        b.setQuoteFileName(req.quoteFileName());
        b.setQuoteStoredName(req.quoteStoredName());
        return bidRepository.save(b);
    }

    @Transactional
    public SalesBid submitBid(Long id) {
        SalesBid b = bidRepository.findById(id).orElseThrow(() -> new BusinessException(404, "投标申请不存在"));
        if (!"DRAFT".equals(b.getApprovalStatus()) && !"REJECTED".equals(b.getApprovalStatus())) {
            throw new BusinessException("当前状态不可提交审批");
        }
        b.setApprovalStatus("PENDING");
        return bidRepository.save(b);
    }

    @Transactional
    public SalesBid approveBid(Long id, SalesDtos.BidApproveRequest req, String approverName, String roleCode) {
        if (!APPROVER_ROLES.contains(roleCode)) {
            throw new BusinessException(403, "当前角色无权审批投标文件，需由片区/部门/公司领导审批");
        }
        SalesBid b = bidRepository.findById(id).orElseThrow(() -> new BusinessException(404, "投标申请不存在"));
        if (!"PENDING".equals(b.getApprovalStatus())) {
            throw new BusinessException("仅待审批状态的投标申请可审批或退回");
        }
        String act = req.action().trim().toUpperCase();
        b.setApproverName(approverName);
        b.setApproveTime(LocalDateTime.now());
        if ("APPROVE".equals(act)) {
            b.setApprovalStatus("APPROVED");
            b.setApproveOpinion(StringUtils.hasText(req.opinion()) ? req.opinion().trim() : "标书技术方案与报价合规，准予正式投标");
        } else if ("REJECT".equals(act)) {
            b.setApprovalStatus("REJECTED");
            b.setApproveOpinion(StringUtils.hasText(req.opinion()) ? req.opinion().trim() : "价格方案需复核，退回修改");
        } else {
            throw new BusinessException("非法审批动作");
        }
        return bidRepository.save(b);
    }

    /**
     * 4.2.6 投标总结与销售机会状态自动联动：
     * - 废标(INVALID) / 未中标(LOST) → 销售机会自动修改为“已关闭(CLOSED)”
     * - 已中标(WON) → 销售机会更新为“已中标(WON)”，待成员3录入合同后由成员3自动置为“已关闭”
     * - 流标(FAILED) → 销售机会保留(TRACKING)
     */
    @Transactional
    public Map<String, Object> submitSummary(Long id, SalesDtos.BidSummaryRequest req) {
        SalesBid b = bidRepository.findById(id).orElseThrow(() -> new BusinessException(404, "投标申请不存在"));
        if (!"APPROVED".equals(b.getApprovalStatus())) {
            throw new BusinessException("仅经领导审批通过的正式标书才能填报投标总结");
        }
        String res = req.bidResult().trim().toUpperCase();
        if (!Set.of("WON", "LOST", "FAILED", "INVALID").contains(res)) {
            throw new BusinessException("投标结果必须是WON(已中)/LOST(未中)/FAILED(流标)/INVALID(废标)");
        }
        b.setBidResult(res);
        b.setSummaryText(req.summaryText().trim());
        b.setSummaryFileName(req.summaryFileName());
        b.setSummaryStoredName(req.summaryStoredName());
        bidRepository.save(b);

        String oppLinkNote = "未关联销售机会";
        if (b.getOppId() != null) {
            var optOpp = oppRepository.findById(b.getOppId());
            if (optOpp.isPresent()) {
                var opp = optOpp.get();
                switch (res) {
                    case "LOST", "INVALID" -> {
                        opp.setStatus("CLOSED");
                        opp.setCloseReason("投标总结为" + ("LOST".equals(res) ? "未中标" : "废标") + "，系统自动关闭机会");
                        oppRepository.save(opp);
                        oppLinkNote = "关联机会[" + opp.getOppNo() + "]已自动修改为：已关闭(CLOSED)";
                    }
                    case "WON" -> {
                        opp.setStatus("WON");
                        opp.setStage("待签合同");
                        oppRepository.save(opp);
                        oppLinkNote = "关联机会[" + opp.getOppNo() + "]已置为：已中标(WON)，待成员3签单后自动关闭";
                    }
                    case "FAILED" -> {
                        if (!"CLOSED".equals(opp.getStatus())) {
                            opp.setStatus("TRACKING");
                            oppRepository.save(opp);
                        }
                        oppLinkNote = "本次流标，关联机会[" + opp.getOppNo() + "]保持跟进保留(TRACKING)";
                    }
                }
            }
        }
        return Map.of("bid", b, "opportunityLinkNote", oppLinkNote);
    }

    @Transactional
    public void deleteBid(Long id) {
        SalesBid b = bidRepository.findById(id).orElseThrow(() -> new BusinessException(404, "投标申请不存在"));
        if (!"DRAFT".equals(b.getApprovalStatus()) && !"REJECTED".equals(b.getApprovalStatus())) {
            throw new BusinessException("仅草稿或已退回的投标记录可删除");
        }
        bidRepository.delete(b);
    }
}
