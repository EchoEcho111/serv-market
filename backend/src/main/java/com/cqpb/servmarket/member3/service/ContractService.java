package com.cqpb.servmarket.member3.service;

import com.cqpb.servmarket.auth.entity.SysUser;
import com.cqpb.servmarket.auth.repository.SysUserRepository;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member2.entity.StagnantItemStub;
import com.cqpb.servmarket.member2.repository.SalesOpportunityStubRepository;
import com.cqpb.servmarket.member2.repository.StagnantItemStubRepository;
import com.cqpb.servmarket.member3.dto.ContractDtos;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.entity.ContractApprovalNode;
import com.cqpb.servmarket.member3.entity.ContractExecLog;
import com.cqpb.servmarket.member3.entity.ContractExecProgress;
import com.cqpb.servmarket.member3.entity.ContractItem;
import com.cqpb.servmarket.member3.entity.ContractPerfRatio;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ArReceiptRepository;
import com.cqpb.servmarket.member3.repository.ContractApprovalNodeRepository;
import com.cqpb.servmarket.member3.repository.ContractExecLogRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ContractService {

    public static final Map<Integer, String> LEVEL_NAMES = Map.of(
            1, "片区负责人",
            2, "部门负责人",
            3, "公司领导",
            4, "财务总监"
    );

    private final ContractRepository contractRepository;
    private final ContractApprovalNodeRepository approvalNodeRepository;
    private final ContractExecLogRepository execLogRepository;
    private final ArPlanRepository arPlanRepository;
    private final ArReceiptRepository arReceiptRepository;
    private final SysUserRepository userRepository;
    private final BaseCustomerRepository customerRepository;
    private final SalesOpportunityStubRepository oppRepository;
    private final StagnantItemStubRepository stagnantRepository;

    public ContractService(ContractRepository contractRepository,
                           ContractApprovalNodeRepository approvalNodeRepository,
                           ContractExecLogRepository execLogRepository,
                           ArPlanRepository arPlanRepository,
                           ArReceiptRepository arReceiptRepository,
                           SysUserRepository userRepository,
                           BaseCustomerRepository customerRepository,
                           SalesOpportunityStubRepository oppRepository,
                           StagnantItemStubRepository stagnantRepository) {
        this.contractRepository = contractRepository;
        this.approvalNodeRepository = approvalNodeRepository;
        this.execLogRepository = execLogRepository;
        this.arPlanRepository = arPlanRepository;
        this.arReceiptRepository = arReceiptRepository;
        this.userRepository = userRepository;
        this.customerRepository = customerRepository;
        this.oppRepository = oppRepository;
        this.stagnantRepository = stagnantRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> searchContracts(String keyword, String approvalStatus,
                                               String areaName, String handlerDept,
                                               Long customerId, boolean onlyMyPending,
                                               String currentUsername, String currentRole) {
        Specification<Contract> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                preds.add(cb.or(
                        cb.like(cb.lower(root.get("contractNo")), like),
                        cb.like(cb.lower(root.get("projectName")), like),
                        cb.like(cb.lower(root.get("customerName")), like),
                        cb.like(cb.lower(root.get("handlerName")), like)
                ));
            }
            if (StringUtils.hasText(approvalStatus) && !"ALL".equalsIgnoreCase(approvalStatus)) {
                preds.add(cb.equal(root.get("approvalStatus"), approvalStatus));
            }
            if (StringUtils.hasText(areaName) && !"ALL".equalsIgnoreCase(areaName)) {
                preds.add(cb.equal(root.get("areaName"), areaName));
            }
            if (StringUtils.hasText(handlerDept) && !"ALL".equalsIgnoreCase(handlerDept)) {
                preds.add(cb.equal(root.get("handlerDept"), handlerDept));
            }
            if (customerId != null) {
                preds.add(cb.equal(root.get("customerId"), customerId));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };

        List<Contract> all = contractRepository.findAll(spec, Sort.by(Sort.Direction.DESC, "id"));
        List<Map<String, Object>> records = new ArrayList<>();
        long myPendingCount = 0;

        for (Contract c : all) {
            boolean canApprove = canUserApproveContract(c, currentUsername, currentRole);
            if (canApprove) myPendingCount++;
            if (onlyMyPending && !canApprove) continue;
            Map<String, Object> row = toSummary(c);
            row.put("canApprove", canApprove);
            row.put("stagnantItemCount", c.getItems().stream().filter(i -> Boolean.TRUE.equals(i.getStagnant())).count());
            row.put("itemCount", c.getItems().size());
            row.put("currentApprovers", getCurrentLevelPendingApprovers(c));
            records.add(row);
        }

        List<Contract> fullSet = contractRepository.findAll();
        Map<String, Object> stats = new LinkedHashMap<>();
        stats.put("total", fullSet.size());
        stats.put("draftCount", fullSet.stream().filter(c -> "DRAFT".equals(c.getApprovalStatus())).count());
        stats.put("pendingCount", fullSet.stream().filter(c -> "PENDING".equals(c.getApprovalStatus())).count());
        stats.put("approvedCount", fullSet.stream().filter(c -> "APPROVED".equals(c.getApprovalStatus())).count());
        stats.put("rejectedCount", fullSet.stream().filter(c -> "REJECTED".equals(c.getApprovalStatus())).count());
        stats.put("myPendingCount", myPendingCount);

        return Map.of("records", records, "stats", stats);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> getContractDetail(Long id, String currentUsername, String currentRole) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        Map<String, Object> m = toSummary(c);
        m.put("oppId", c.getOppId());
        m.put("orderRep", c.getOrderRep());
        m.put("orderPhone", c.getOrderPhone());
        m.put("orderAddr", c.getOrderAddr());
        m.put("orderZip", c.getOrderZip());
        m.put("handleDate", c.getHandleDate());
        m.put("scheduleDate", c.getScheduleDate());
        m.put("destStation", c.getDestStation());
        m.put("freightPay", c.getFreightPay());
        m.put("payMethod", c.getPayMethod());
        m.put("attachmentName", c.getAttachmentName());
        m.put("attachmentStoredName", c.getAttachmentStoredName());
        m.put("remark", c.getRemark());
        m.put("approvalRound", c.getApprovalRound());
        m.put("items", c.getItems().stream().map(this::toItemMap).toList());
        m.put("perfRatios", c.getPerfRatios().stream().map(this::toRatioMap).toList());
        m.put("approvalNodes", c.getApprovalNodes().stream().map(this::toApprovalNodeMap).toList());
        m.put("execLogs", execLogRepository.findByContractIdOrderByCreatedAtDescIdDesc(c.getId()));
        m.put("arPlans", arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(c.getId()));
        m.put("receipts", arReceiptRepository.findByContractIdOrderByReceiveDateDescIdDesc(c.getId()));
        m.put("canApprove", canUserApproveContract(c, currentUsername, currentRole));
        m.put("currentApprovers", getCurrentLevelPendingApprovers(c));
        return m;
    }

    @Transactional
    public Map<String, Object> createContract(ContractDtos.ContractSaveRequest req, String currentUsername, String currentRole) {
        if (contractRepository.findByContractNo(req.contractNo().trim()).isPresent()) {
            throw new BusinessException("合同编号已存在：" + req.contractNo());
        }
        validateBusinessRules(req);

        Contract c = new Contract();
        applyContractFields(c, req);
        c.setApprovalStatus("DRAFT");
        c.setCurrentLevel(0);
        c.setApprovalRound(0);
        c.setPaidAmount(BigDecimal.ZERO);

        ContractExecProgress ep = new ContractExecProgress();
        ep.setContract(c);
        ep.setOverallPercent(0);
        ep.setMilestoneNote("合同草稿已创建，待审批生效后进入设计排产");
        c.setExecProgress(ep);

        c = contractRepository.save(c);
        markStagnantItemsUsed(c);
        syncArPlansForContract(c, req.paymentStages());
        recalculateCustomerDebt(c.getCustomerId());

        return getContractDetail(c.getId(), currentUsername, currentRole);
    }

    @Transactional
    public Map<String, Object> updateContract(Long id, ContractDtos.ContractSaveRequest req, String currentUsername, String currentRole) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        if (!"DRAFT".equals(c.getApprovalStatus()) && !"REJECTED".equals(c.getApprovalStatus())) {
            throw new BusinessException("仅草稿或已驳回状态的合同允许修改");
        }
        contractRepository.findByContractNo(req.contractNo().trim())
                .filter(other -> !other.getId().equals(id))
                .ifPresent(other -> {
                    throw new BusinessException("合同编号已被其他合同占用：" + req.contractNo());
                });
        validateBusinessRules(req);

        Long oldCustomerId = c.getCustomerId();
        releaseStagnantItems(c);
        applyContractFields(c, req);
        c = contractRepository.save(c);
        markStagnantItemsUsed(c);
        syncArPlansForContract(c, req.paymentStages());

        recalculateCustomerDebt(c.getCustomerId());
        if (oldCustomerId != null && !oldCustomerId.equals(c.getCustomerId())) {
            recalculateCustomerDebt(oldCustomerId);
        }
        return getContractDetail(c.getId(), currentUsername, currentRole);
    }

    @Transactional
    public void deleteContract(Long id) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        if (!"DRAFT".equals(c.getApprovalStatus()) && !"REJECTED".equals(c.getApprovalStatus())) {
            throw new BusinessException("仅草稿或已驳回状态的合同允许删除");
        }
        if (!arReceiptRepository.findByContractIdOrderByReceiveDateDescIdDesc(id).isEmpty()) {
            throw new BusinessException("该合同已有到款核销记录，禁止删除");
        }
        Long customerId = c.getCustomerId();
        releaseStagnantItems(c);
        List<ArPlan> plans = arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(id);
        arPlanRepository.deleteAll(plans);
        contractRepository.delete(c);
        recalculateCustomerDebt(customerId);
    }

    @Transactional
    public Map<String, Object> submitForApproval(Long id, ContractDtos.SubmitApprovalRequest req,
                                                 String currentUsername, String currentRole) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        if (!"DRAFT".equals(c.getApprovalStatus()) && !"REJECTED".equals(c.getApprovalStatus())) {
            throw new BusinessException("当前状态不可提交审批");
        }

        // 校验4级节点齐全且审核人有效
        Map<Integer, Set<String>> levelApprovers = new HashMap<>();
        for (int lv = 1; lv <= 4; lv++) {
            levelApprovers.put(lv, new HashSet<>());
        }
        int nextRound = (c.getApprovalRound() == null ? 0 : c.getApprovalRound()) + 1;

        List<ContractApprovalNode> newNodes = new ArrayList<>();
        for (ContractDtos.ApprovalNodeConfig cfg : req.nodes()) {
            Integer lv = cfg.levelOrder();
            if (lv == null || lv < 1 || lv > 4) {
                throw new BusinessException("审批层级必须在1至4之间");
            }
            SysUser approver = userRepository.findByUsername(cfg.approverUsername())
                    .orElseThrow(() -> new BusinessException("审核人账号不存在：" + cfg.approverUsername()));
            if (!levelApprovers.get(lv).add(approver.getUsername())) {
                continue; // 自动去重同级重复审核人
            }
            ContractApprovalNode node = new ContractApprovalNode();
            node.setContract(c);
            node.setRoundNo(nextRound);
            node.setLevelOrder(lv);
            node.setLevelName(LEVEL_NAMES.get(lv));
            node.setApproverUsername(approver.getUsername());
            node.setApproverName(approver.getRealName());
            node.setStatus("WAITING");
            newNodes.add(node);
        }

        for (int lv = 1; lv <= 4; lv++) {
            if (levelApprovers.get(lv).isEmpty()) {
                throw new BusinessException("第" + lv + "级（" + LEVEL_NAMES.get(lv) + "）至少需要配置一名审核人");
            }
        }

        c.setApprovalRound(nextRound);
        c.setApprovalStatus("PENDING");
        c.setCurrentLevel(1);
        c.getApprovalNodes().addAll(newNodes);
        contractRepository.save(c);
        return getContractDetail(c.getId(), currentUsername, currentRole);
    }

    @Transactional
    public Map<String, Object> processApproval(Long id, ContractDtos.ApprovalActionRequest req,
                                               String currentUsername, String currentRole) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        if (!"PENDING".equals(c.getApprovalStatus())) {
            throw new BusinessException("该合同当前不在审批流转中");
        }
        int curLevel = c.getCurrentLevel();
        int round = c.getApprovalRound();

        List<ContractApprovalNode> roundNodes = approvalNodeRepository
                .findByContractIdAndRoundNoOrderByLevelOrderAscIdAsc(c.getId(), round);
        List<ContractApprovalNode> currentLevelNodes = roundNodes.stream()
                .filter(n -> n.getLevelOrder().equals(curLevel))
                .toList();

        // 优先匹配当前登录用户本人节点；若为ADMIN演示账号，则代当前层级首个待审节点执行审批
        ContractApprovalNode targetNode = currentLevelNodes.stream()
                .filter(n -> "WAITING".equals(n.getStatus()) && n.getApproverUsername().equals(currentUsername))
                .findFirst()
                .orElseGet(() -> {
                    if ("ADMIN".equals(currentRole)) {
                        return currentLevelNodes.stream()
                                .filter(n -> "WAITING".equals(n.getStatus()))
                                .findFirst()
                                .orElse(null);
                    }
                    return null;
                });

        if (targetNode == null) {
            throw new BusinessException(403, "您不是当前第" + curLevel + "级（" + LEVEL_NAMES.get(curLevel) + "）待审核人");
        }

        String action = req.action().trim().toUpperCase();
        String defaultOpinion = "APPROVE".equals(action) ? "审核通过" : "条款需修订，驳回重提";
        String opinion = StringUtils.hasText(req.opinion()) ? req.opinion().trim() : defaultOpinion;
        if ("ADMIN".equals(currentRole) && !targetNode.getApproverUsername().equals(currentUsername)) {
            opinion = "[管理员代审] " + opinion;
        }

        if ("REJECT".equals(action)) {
            targetNode.setStatus("REJECTED");
            targetNode.setOpinion(opinion);
            targetNode.setApproveTime(LocalDateTime.now());
            c.setApprovalStatus("REJECTED");
            c.setCurrentLevel(0);
            contractRepository.save(c);
            return getContractDetail(c.getId(), currentUsername, currentRole);
        }

        if (!"APPROVE".equals(action)) {
            throw new BusinessException("非法审批动作，仅支持APPROVE或REJECT");
        }

        targetNode.setStatus("APPROVED");
        targetNode.setOpinion(opinion);
        targetNode.setApproveTime(LocalDateTime.now());

        boolean allCurrentLevelDone = currentLevelNodes.stream().allMatch(n -> "APPROVED".equals(n.getStatus()));
        if (allCurrentLevelDone) {
            if (curLevel < 4) {
                c.setCurrentLevel(curLevel + 1);
            } else {
                // 四级全部审结生效！
                c.setApprovalStatus("APPROVED");
                c.setCurrentLevel(5);
                // 跨成员联调：自动关闭成员2对应的销售机会
                if (c.getOppId() != null) {
                    oppRepository.findById(c.getOppId()).ifPresent(opp -> {
                        opp.setStatus("CLOSED");
                        oppRepository.save(opp);
                    });
                }
                // 自动启动设计排产阶段
                if (c.getExecProgress() != null && "未开始".equals(c.getExecProgress().getDesignStatus())) {
                    c.getExecProgress().setDesignStatus("进行中");
                    c.getExecProgress().setOverallPercent(calculateOverallPercent(c.getExecProgress()));
                    c.getExecProgress().setMilestoneNote("四级审批终审通过，正式下达设计排产任务");
                    c.getExecProgress().setUpdatedAt(LocalDateTime.now());
                }
            }
        }
        contractRepository.save(c);
        return getContractDetail(c.getId(), currentUsername, currentRole);
    }

    @Transactional
    public Map<String, Object> updateExecProgress(Long id, ContractDtos.ExecProgressUpdateRequest req, String operatorName) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        ContractExecProgress ep = c.getExecProgress();
        if (ep == null) {
            ep = new ContractExecProgress();
            ep.setContract(c);
            c.setExecProgress(ep);
        }
        ep.setDesignStatus(req.designStatus());
        ep.setPurchaseStatus(req.purchaseStatus());
        ep.setProductionStatus(req.productionStatus());
        ep.setManufactureStatus(req.manufactureStatus());
        ep.setAssemblyStatus(req.assemblyStatus());
        ep.setShipStatus(req.shipStatus());
        ep.setMilestoneNote(req.milestoneNote());
        int pct = calculateOverallPercent(ep);
        ep.setOverallPercent(pct);
        ep.setUpdatedAt(LocalDateTime.now());
        contractRepository.save(c);

        ContractExecLog log = new ContractExecLog();
        log.setContractId(c.getId());
        log.setContractNo(c.getContractNo());
        log.setOperatorName(operatorName);
        log.setOverallPercent(pct);
        log.setStageSnapshot(String.format("设计:%s | 采购:%s | 生产:%s | 制造:%s | 装配:%s | 发货:%s",
                ep.getDesignStatus(), ep.getPurchaseStatus(), ep.getProductionStatus(),
                ep.getManufactureStatus(), ep.getAssemblyStatus(), ep.getShipStatus()));
        log.setMilestoneNote(StringUtils.hasText(req.milestoneNote()) ? req.milestoneNote().trim() : "更新生产执行进度");
        execLogRepository.save(log);

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("execProgress", toExecProgressMap(ep));
        res.put("execLogs", execLogRepository.findByContractIdOrderByCreatedAtDescIdDesc(c.getId()));
        return res;
    }

    @Transactional
    public void recalculateCustomerDebt(Long customerId) {
        if (customerId == null) return;
        customerRepository.findById(customerId).ifPresent(cust -> {
            List<Contract> list = contractRepository.findByCustomerId(customerId);
            BigDecimal debt = list.stream()
                    .map(con -> con.getTotalAmount().subtract(con.getPaidAmount()))
                    .filter(v -> v.compareTo(BigDecimal.ZERO) > 0)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            cust.setDebtAmount(debt);
            customerRepository.save(cust);
        });
    }

    public int calculateOverallPercent(ContractExecProgress ep) {
        int sum = stageScore(ep.getDesignStatus())
                + stageScore(ep.getPurchaseStatus())
                + stageScore(ep.getProductionStatus())
                + stageScore(ep.getManufactureStatus())
                + stageScore(ep.getAssemblyStatus());
        return sum / 5;
    }

    private int stageScore(String status) {
        if (status == null) return 0;
        if ("已完成".equals(status)) return 100;
        if (status.contains("中")) return 50;
        return 0;
    }

    private void validateBusinessRules(ContractDtos.ContractSaveRequest req) {
        BigDecimal ratioSum = req.perfRatios().stream()
                .map(ContractDtos.PerfRatioInput::ratioPercent)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        if (ratioSum.compareTo(new BigDecimal("100.00")) != 0) {
            throw new BusinessException("多负责人片区业绩占比合计必须等于100%，当前为：" + ratioSum + "%");
        }

        BigDecimal stageSum = req.paymentStages().stream()
                .map(ContractDtos.PaymentStageInput::dueAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add)
                .setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = req.totalAmount().setScale(2, RoundingMode.HALF_UP);
        if (stageSum.compareTo(total) != 0) {
            throw new BusinessException("付款阶段应付金额合计（" + stageSum + "元）必须等于合同总价（" + total + "元）");
        }
    }

    private void applyContractFields(Contract c, ContractDtos.ContractSaveRequest req) {
        c.setContractNo(req.contractNo().trim());
        c.setProjectName(req.projectName().trim());
        c.setOppId(req.oppId());
        c.setOppNo(req.oppNo());
        c.setCustomerId(req.customerId());
        c.setCustomerName(req.customerName().trim());
        c.setOrderRep(req.orderRep());
        c.setOrderPhone(req.orderPhone());
        c.setOrderAddr(req.orderAddr());
        c.setOrderZip(req.orderZip());
        c.setAreaName(req.areaName().trim());
        c.setHandlerDept(req.handlerDept().trim());
        c.setHandlerName(req.handlerName().trim());
        c.setHandleDate(req.handleDate() != null ? req.handleDate() : LocalDate.now());
        c.setTotalAmount(req.totalAmount().setScale(2, RoundingMode.HALF_UP));
        c.setSignDate(req.signDate() != null ? req.signDate() : LocalDate.now());
        c.setScheduleDate(req.scheduleDate());
        c.setDeliveryDate(req.deliveryDate());
        c.setDestStation(req.destStation());
        c.setFreightPay(req.freightPay());
        c.setPayMethod(req.payMethod());
        c.setAttachmentName(req.attachmentName());
        c.setAttachmentStoredName(req.attachmentStoredName());
        c.setRemark(req.remark());

        c.getItems().clear();
        for (ContractDtos.ContractItemInput in : req.items()) {
            ContractItem item = new ContractItem();
            item.setContract(c);
            item.setItemType(StringUtils.hasText(in.itemType()) ? in.itemType() : (Boolean.TRUE.equals(in.stagnant()) ? "降库产品" : "标准产品"));
            item.setProductModel(in.productModel().trim());
            item.setProductCategory(in.productCategory().trim());
            item.setSubCategory(in.subCategory());
            item.setProductName(in.productName().trim());
            item.setQuantity(in.quantity());
            item.setUnitPrice(in.unitPrice().setScale(2, RoundingMode.HALF_UP));
            item.setStagnant(Boolean.TRUE.equals(in.stagnant()));
            item.setStagnantItemId(in.stagnantItemId());
            item.setRemark(in.remark());
            c.getItems().add(item);
        }

        c.getPerfRatios().clear();
        for (ContractDtos.PerfRatioInput r : req.perfRatios()) {
            ContractPerfRatio pr = new ContractPerfRatio();
            pr.setContract(c);
            pr.setLeaderName(r.leaderName().trim());
            pr.setAreaName(r.areaName().trim());
            pr.setRatioPercent(r.ratioPercent().setScale(2, RoundingMode.HALF_UP));
            c.getPerfRatios().add(pr);
        }
    }

    private void markStagnantItemsUsed(Contract c) {
        for (ContractItem item : c.getItems()) {
            if (Boolean.TRUE.equals(item.getStagnant()) && item.getStagnantItemId() != null) {
                stagnantRepository.findById(item.getStagnantItemId()).ifPresent(st -> {
                    st.setStatus("USED");
                    st.setContractNo(c.getContractNo());
                    stagnantRepository.save(st);
                });
            }
        }
    }

    private void releaseStagnantItems(Contract c) {
        for (ContractItem item : c.getItems()) {
            if (Boolean.TRUE.equals(item.getStagnant()) && item.getStagnantItemId() != null) {
                stagnantRepository.findById(item.getStagnantItemId()).ifPresent(st -> {
                    if ("USED".equals(st.getStatus()) && c.getContractNo().equals(st.getContractNo())) {
                        st.setStatus("LOCKED");
                        st.setContractNo(null);
                        stagnantRepository.save(st);
                    }
                });
            }
        }
    }

    private void syncArPlansForContract(Contract c, List<ContractDtos.PaymentStageInput> stages) {
        List<ArPlan> existing = arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(c.getId());
        if (!existing.isEmpty()) {
            arPlanRepository.deleteAll(existing);
            arPlanRepository.flush();
        }
        LocalDate today = LocalDate.now();
        List<ContractDtos.PaymentStageInput> sorted = stages.stream()
                .sorted(Comparator.comparing(ContractDtos.PaymentStageInput::stageNo))
                .toList();
        for (ContractDtos.PaymentStageInput s : sorted) {
            ArPlan p = new ArPlan();
            p.setArNo("AR-" + c.getContractNo() + "-" + s.stageNo());
            p.setContractId(c.getId());
            p.setContractNo(c.getContractNo());
            p.setContractName(c.getProjectName());
            p.setCustomerId(c.getCustomerId());
            p.setCustomerName(c.getCustomerName());
            p.setAreaName(c.getAreaName());
            p.setHandlerDept(c.getHandlerDept());
            p.setStageNo(s.stageNo());
            p.setStageName(s.stageName().trim());
            p.setDueAmount(s.dueAmount().setScale(2, RoundingMode.HALF_UP));
            p.setPaidAmount(BigDecimal.ZERO);
            p.setDueDate(s.dueDate());
            p.setOwnerName(StringUtils.hasText(s.ownerName()) ? s.ownerName().trim() : c.getHandlerName());
            p.setArStatus(s.dueDate().isBefore(today) ? "OVERDUE" : "UNPAID");
            p.setRemark(s.remark());
            arPlanRepository.save(p);
        }
    }

    private boolean canUserApproveContract(Contract c, String username, String role) {
        if (!"PENDING".equals(c.getApprovalStatus()) || c.getCurrentLevel() == null || c.getCurrentLevel() < 1) {
            return false;
        }
        List<ContractApprovalNode> activeNodes = c.getApprovalNodes().stream()
                .filter(n -> n.getRoundNo().equals(c.getApprovalRound())
                        && n.getLevelOrder().equals(c.getCurrentLevel())
                        && "WAITING".equals(n.getStatus()))
                .toList();
        if (activeNodes.isEmpty()) return false;
        if ("ADMIN".equals(role)) return true;
        return activeNodes.stream().anyMatch(n -> n.getApproverUsername().equals(username));
    }

    private List<String> getCurrentLevelPendingApprovers(Contract c) {
        if (!"PENDING".equals(c.getApprovalStatus())) return List.of();
        return c.getApprovalNodes().stream()
                .filter(n -> n.getRoundNo().equals(c.getApprovalRound())
                        && n.getLevelOrder().equals(c.getCurrentLevel())
                        && "WAITING".equals(n.getStatus()))
                .map(ContractApprovalNode::getApproverName)
                .collect(Collectors.toList());
    }

    private Map<String, Object> toSummary(Contract c) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", c.getId());
        m.put("contractNo", c.getContractNo());
        m.put("projectName", c.getProjectName());
        m.put("oppNo", c.getOppNo());
        m.put("customerId", c.getCustomerId());
        m.put("customerName", c.getCustomerName());
        m.put("areaName", c.getAreaName());
        m.put("handlerDept", c.getHandlerDept());
        m.put("handlerName", c.getHandlerName());
        m.put("totalAmount", c.getTotalAmount());
        m.put("paidAmount", c.getPaidAmount());
        m.put("unpaidAmount", c.getTotalAmount().subtract(c.getPaidAmount()));
        m.put("signDate", c.getSignDate());
        m.put("deliveryDate", c.getDeliveryDate());
        m.put("approvalStatus", c.getApprovalStatus());
        m.put("currentLevel", c.getCurrentLevel());
        m.put("currentLevelName", LEVEL_NAMES.getOrDefault(c.getCurrentLevel(),
                c.getCurrentLevel() != null && c.getCurrentLevel() >= 5 ? "终审通过" : "未提交"));
        m.put("execProgress", toExecProgressMap(c.getExecProgress()));
        return m;
    }

    private Map<String, Object> toItemMap(ContractItem i) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", i.getId());
        m.put("itemType", i.getItemType());
        m.put("productModel", i.getProductModel());
        m.put("productCategory", i.getProductCategory());
        m.put("subCategory", i.getSubCategory());
        m.put("productName", i.getProductName());
        m.put("quantity", i.getQuantity());
        m.put("unitPrice", i.getUnitPrice());
        m.put("stagnant", i.getStagnant());
        m.put("stagnantItemId", i.getStagnantItemId());
        m.put("remark", i.getRemark());
        return m;
    }

    private Map<String, Object> toRatioMap(ContractPerfRatio r) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", r.getId());
        m.put("leaderName", r.getLeaderName());
        m.put("areaName", r.getAreaName());
        m.put("ratioPercent", r.getRatioPercent());
        return m;
    }

    private Map<String, Object> toApprovalNodeMap(ContractApprovalNode n) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", n.getId());
        m.put("roundNo", n.getRoundNo());
        m.put("levelOrder", n.getLevelOrder());
        m.put("levelName", n.getLevelName());
        m.put("approverUsername", n.getApproverUsername());
        m.put("approverName", n.getApproverName());
        m.put("status", n.getStatus());
        m.put("opinion", n.getOpinion());
        m.put("approveTime", n.getApproveTime());
        return m;
    }

    private Map<String, Object> toExecProgressMap(ContractExecProgress ep) {
        if (ep == null) return null;
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", ep.getId());
        m.put("designStatus", ep.getDesignStatus());
        m.put("purchaseStatus", ep.getPurchaseStatus());
        m.put("productionStatus", ep.getProductionStatus());
        m.put("manufactureStatus", ep.getManufactureStatus());
        m.put("assemblyStatus", ep.getAssemblyStatus());
        m.put("shipStatus", ep.getShipStatus());
        m.put("overallPercent", ep.getOverallPercent());
        m.put("milestoneNote", ep.getMilestoneNote());
        m.put("updatedAt", ep.getUpdatedAt());
        return m;
    }
}
