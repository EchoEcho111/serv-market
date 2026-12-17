package com.cqpb.servmarket.member3.service;

import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member3.dto.ArDtos;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.ArReceipt;
import com.cqpb.servmarket.member3.entity.ArRemindLog;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ArReceiptRepository;
import com.cqpb.servmarket.member3.repository.ArRemindLogRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ArService {

    private static final Set<String> DUE_DATE_EDIT_ROLES = Set.of("ADMIN", "CFO", "DEPT_MGR", "SALES_CLERK");

    private final ArPlanRepository arPlanRepository;
    private final ArReceiptRepository arReceiptRepository;
    private final ArRemindLogRepository arRemindLogRepository;
    private final ContractRepository contractRepository;
    private final ContractService contractService;
    private final ObjectMapper objectMapper;

    public ArService(ArPlanRepository arPlanRepository,
                     ArReceiptRepository arReceiptRepository,
                     ArRemindLogRepository arRemindLogRepository,
                     ContractRepository contractRepository,
                     ContractService contractService,
                     ObjectMapper objectMapper) {
        this.arPlanRepository = arPlanRepository;
        this.arReceiptRepository = arReceiptRepository;
        this.arRemindLogRepository = arRemindLogRepository;
        this.contractRepository = contractRepository;
        this.contractService = contractService;
        this.objectMapper = objectMapper;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> queryDashboard(String dimension, String dimensionValue,
                                              String status, String keyword) {
        List<ArPlan> plans = findFilteredPlans(dimension, dimensionValue, status, keyword);
        List<Map<String, Object>> planRows = plans.stream().map(this::toPlanRow).toList();

        BigDecimal plannedTotal = plans.stream().map(ArPlan::getDueAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal paidTotal = plans.stream().map(ArPlan::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal remainingTotal = plannedTotal.subtract(paidTotal);
        BigDecimal overdueDeviation = plans.stream()
                .filter(p -> "OVERDUE".equals(p.getArStatus()))
                .map(ArPlan::getUnpaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dueToDatePlanned = plans.stream()
                .filter(p -> !p.getDueDate().isAfter(LocalDate.now()))
                .map(ArPlan::getDueAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal dueToDatePaid = plans.stream()
                .filter(p -> !p.getDueDate().isAfter(LocalDate.now()))
                .map(ArPlan::getPaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal collectionRate = plannedTotal.compareTo(BigDecimal.ZERO) > 0
                ? paidTotal.multiply(BigDecimal.valueOf(100)).divide(plannedTotal, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        // 按合同维度汇总对比（合同总金额、目前应收金额、已收金额、实际偏差金额）
        Map<Long, List<ArPlan>> groupedByContract = plans.stream()
                .collect(Collectors.groupingBy(ArPlan::getContractId, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> contractComparisons = new ArrayList<>();
        for (Map.Entry<Long, List<ArPlan>> entry : groupedByContract.entrySet()) {
            List<ArPlan> cPlans = entry.getValue();
            ArPlan sample = cPlans.get(0);
            BigDecimal cTotal = cPlans.stream().map(ArPlan::getDueAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cPaid = cPlans.stream().map(ArPlan::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cDueNow = cPlans.stream()
                    .filter(p -> !p.getDueDate().isAfter(LocalDate.now()))
                    .map(ArPlan::getDueAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal cDeviation = cDueNow.subtract(cPaid).max(BigDecimal.ZERO);
            long overdueCount = cPlans.stream().filter(p -> "OVERDUE".equals(p.getArStatus())).count();

            Map<String, Object> cm = new LinkedHashMap<>();
            cm.put("contractId", entry.getKey());
            cm.put("contractNo", sample.getContractNo());
            cm.put("contractName", sample.getContractName());
            cm.put("customerName", sample.getCustomerName());
            cm.put("areaName", sample.getAreaName());
            cm.put("handlerDept", sample.getHandlerDept());
            cm.put("contractTotalAmount", cTotal);
            cm.put("currentReceivableAmount", cDueNow);
            cm.put("actualPaidAmount", cPaid);
            cm.put("unpaidBalance", cTotal.subtract(cPaid));
            cm.put("actualDeviationAmount", cDeviation);
            cm.put("collectionRate", cTotal.compareTo(BigDecimal.ZERO) > 0
                    ? cPaid.multiply(BigDecimal.valueOf(100)).divide(cTotal, 1, RoundingMode.HALF_UP)
                    : BigDecimal.ZERO);
            cm.put("overdueCount", overdueCount);
            cm.put("stageCount", cPlans.size());
            cm.put("settledStageCount", cPlans.stream().filter(p -> "PAID".equals(p.getArStatus())).count());
            contractComparisons.add(cm);
        }

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("planCount", plans.size());
        summary.put("contractTotalAmount", plannedTotal);
        summary.put("dueToDatePlanned", dueToDatePlanned);
        summary.put("dueToDatePaid", dueToDatePaid);
        summary.put("actualPaidAmount", paidTotal);
        summary.put("remainingReceivable", remainingTotal);
        summary.put("overdueDeviation", overdueDeviation);
        summary.put("overdueCount", plans.stream().filter(p -> "OVERDUE".equals(p.getArStatus())).count());
        summary.put("collectionRate", collectionRate);
        summary.put("unreadRemindCount", arRemindLogRepository.countByAcknowledgedFalse());

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("summary", summary);
        result.put("plans", planRows);
        result.put("contractComparisons", contractComparisons);
        return result;
    }

    @Transactional
    public Map<String, Object> updateDueDate(Long planId, ArDtos.DueDateUpdateRequest req,
                                             String operatorName, String roleCode) {
        if (!DUE_DATE_EDIT_ROLES.contains(roleCode)) {
            throw new BusinessException(403, "当前角色无权修改应收账应付时间，需由授权人员（内勤/部门负责人/财务总监/管理员）操作");
        }
        ArPlan plan = arPlanRepository.findById(planId)
                .orElseThrow(() -> new BusinessException(404, "应收账计划不存在"));
        if ("PAID".equals(plan.getArStatus())) {
            throw new BusinessException("该阶段应收账已全部结清，无需调整应付时间");
        }
        plan.setDueDate(req.dueDate());
        if (StringUtils.hasText(req.ownerName())) {
            plan.setOwnerName(req.ownerName().trim());
        }
        plan.setLastModifiedBy(operatorName);
        plan.setLastModifiedReason(req.reason().trim());

        LocalDate today = LocalDate.now();
        if (req.dueDate().isBefore(today)) {
            plan.setArStatus("OVERDUE");
        } else {
            plan.setArStatus(plan.getPaidAmount().compareTo(BigDecimal.ZERO) > 0 ? "PARTIAL" : "UNPAID");
        }
        arPlanRepository.save(plan);
        return toPlanRow(plan);
    }

    @Transactional(readOnly = true)
    public Map<String, Object> previewFifoAllocation(Long contractId, BigDecimal amount) {
        Contract c = contractRepository.findById(contractId)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        BigDecimal unpaidTotal = c.getTotalAmount().subtract(c.getPaidAmount());
        if (amount == null || amount.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("核销模拟金额必须大于0");
        }
        boolean overpaid = amount.compareTo(unpaidTotal) > 0;
        BigDecimal remaining = overpaid ? unpaidTotal : amount.setScale(2, RoundingMode.HALF_UP);

        List<ArPlan> plans = arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(contractId);
        List<Map<String, Object>> steps = new ArrayList<>();
        for (ArPlan p : plans) {
            BigDecimal stageUnpaid = p.getUnpaidAmount();
            if (stageUnpaid.compareTo(BigDecimal.ZERO) <= 0 || remaining.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal alloc = remaining.min(stageUnpaid);
            BigDecimal afterPaid = p.getPaidAmount().add(alloc);
            String afterStatus = afterPaid.compareTo(p.getDueAmount()) >= 0
                    ? "PAID"
                    : (p.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "PARTIAL");
            Map<String, Object> step = new LinkedHashMap<>();
            step.put("arNo", p.getArNo());
            step.put("stageNo", p.getStageNo());
            step.put("stageName", p.getStageName());
            step.put("dueDate", p.getDueDate());
            step.put("beforeUnpaid", stageUnpaid);
            step.put("allocatedAmount", alloc);
            step.put("afterUnpaid", stageUnpaid.subtract(alloc));
            step.put("afterStatus", afterStatus);
            steps.add(step);
            remaining = remaining.subtract(alloc);
        }

        Map<String, Object> res = new LinkedHashMap<>();
        res.put("contractId", c.getId());
        res.put("contractNo", c.getContractNo());
        res.put("contractName", c.getProjectName());
        res.put("customerName", c.getCustomerName());
        res.put("contractTotalAmount", c.getTotalAmount());
        res.put("beforeUnpaidTotal", unpaidTotal);
        res.put("inputAmount", amount);
        res.put("overpaid", overpaid);
        res.put("afterUnpaidTotal", unpaidTotal.subtract(overpaid ? unpaidTotal : amount).max(BigDecimal.ZERO));
        res.put("steps", steps);
        return res;
    }

    /**
     * 4.5.2 核心算法：应收账录入与按应付款时间先后顺序（FIFO）自动消账核销
     */
    @Transactional
    public Map<String, Object> recordReceipt(ArDtos.ReceiptCreateRequest req, String operatorName) {
        Contract c = contractRepository.findById(req.contractId())
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));

        BigDecimal receiveAmt = req.receiveAmount().setScale(2, RoundingMode.HALF_UP);
        BigDecimal contractUnpaid = c.getTotalAmount().subtract(c.getPaidAmount());
        if (contractUnpaid.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessException("该合同应收账款已全部结清，无需再次录入到款");
        }
        if (receiveAmt.compareTo(contractUnpaid) > 0) {
            throw new BusinessException("到款金额（" + receiveAmt + "元）超过合同剩余未收金额（" + contractUnpaid + "元），请核对后再录入");
        }

        // 按计划应付时间升序、阶段号升序拉取未结清应收阶段
        List<ArPlan> plans = arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(c.getId());
        BigDecimal remaining = receiveAmt;
        List<Map<String, Object>> allocDetails = new ArrayList<>();
        List<String> summaryTokens = new ArrayList<>();

        for (ArPlan p : plans) {
            BigDecimal stageUnpaid = p.getUnpaidAmount();
            if (stageUnpaid.compareTo(BigDecimal.ZERO) <= 0 || remaining.compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            BigDecimal alloc = remaining.min(stageUnpaid);
            BigDecimal newPaid = p.getPaidAmount().add(alloc);
            p.setPaidAmount(newPaid);

            if (newPaid.compareTo(p.getDueAmount()) >= 0) {
                p.setArStatus("PAID");
                p.setActualPayDate(req.receiveDate());
                // 结清后自动确认该阶段未读逾期提醒
                for (ArRemindLog rem : arRemindLogRepository.findByArPlanIdAndAcknowledgedFalse(p.getId())) {
                    rem.setAcknowledged(true);
                    rem.setAckBy(operatorName);
                    rem.setAckNote("已通过到款自动核销结清");
                    rem.setAckTime(LocalDateTime.now());
                    arRemindLogRepository.save(rem);
                }
            } else {
                p.setArStatus(p.getDueDate().isBefore(LocalDate.now()) ? "OVERDUE" : "PARTIAL");
            }
            arPlanRepository.save(p);

            Map<String, Object> d = new LinkedHashMap<>();
            d.put("arNo", p.getArNo());
            d.put("stageNo", p.getStageNo());
            d.put("stageName", p.getStageName());
            d.put("dueDate", p.getDueDate().toString());
            d.put("allocatedAmount", alloc);
            d.put("statusAfter", p.getArStatus());
            allocDetails.add(d);

            summaryTokens.add(String.format("第%d期[%s]核销¥%s(%s)",
                    p.getStageNo(), p.getStageName(), alloc.toPlainString(),
                    "PAID".equals(p.getArStatus()) ? "已结清" : "部分核销"));
            remaining = remaining.subtract(alloc);
        }

        // 同步更新合同已付总额与成员1客户档案欠款金额
        c.setPaidAmount(c.getPaidAmount().add(receiveAmt));
        contractRepository.save(c);
        contractService.recalculateCustomerDebt(c.getCustomerId());

        ArReceipt receipt = new ArReceipt();
        String ts = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMddHHmmss"));
        receipt.setReceiptNo("RC-" + ts + "-" + (arReceiptRepository.count() + 1));
        receipt.setContractId(c.getId());
        receipt.setContractNo(c.getContractNo());
        receipt.setContractName(c.getProjectName());
        receipt.setCustomerName(c.getCustomerName());
        receipt.setReceiveDate(req.receiveDate());
        receipt.setReceiveAmount(receiveAmt);
        receipt.setPaymentMethod(StringUtils.hasText(req.paymentMethod()) ? req.paymentMethod().trim() : "银行电汇");
        receipt.setOperatorName(operatorName);
        receipt.setAllocSummary(String.join("；", summaryTokens));
        try {
            receipt.setAllocDetailJson(objectMapper.writeValueAsString(allocDetails));
        } catch (JsonProcessingException ignored) {
            receipt.setAllocDetailJson("[]");
        }
        receipt.setRemark(req.remark());
        receipt = arReceiptRepository.save(receipt);

        Map<String, Object> out = new LinkedHashMap<>();
        out.put("receipt", receipt);
        out.put("allocDetails", allocDetails);
        out.put("contractPaidAmount", c.getPaidAmount());
        out.put("contractUnpaidAmount", c.getTotalAmount().subtract(c.getPaidAmount()));
        return out;
    }

    @Transactional(readOnly = true)
    public List<ArReceipt> listReceipts(Long contractId) {
        return contractId != null
                ? arReceiptRepository.findByContractIdOrderByReceiveDateDescIdDesc(contractId)
                : arReceiptRepository.findAllByOrderByReceiveDateDescIdDesc();
    }

    /**
     * 4.5.3 定时扫描到期及逾期应收账并自动生成催款提醒（每日08:00自动执行 + 支持手工立即触发）
     */
    @Scheduled(cron = "0 0 8 * * ?")
    @Transactional
    public Map<String, Object> scanOverdueAndDueSoon() {
        LocalDate today = LocalDate.now();
        LocalDate dueSoonHorizon = today.plusDays(7);
        List<ArPlan> plans = arPlanRepository.findAll();

        int markedOverdue = 0;
        int generatedReminds = 0;

        for (ArPlan p : plans) {
            if ("PAID".equals(p.getArStatus()) || p.getUnpaidAmount().compareTo(BigDecimal.ZERO) <= 0) {
                continue;
            }
            if (p.getDueDate().isBefore(today)) {
                if (!"OVERDUE".equals(p.getArStatus())) {
                    p.setArStatus("OVERDUE");
                    arPlanRepository.save(p);
                    markedOverdue++;
                }
                long days = ChronoUnit.DAYS.between(p.getDueDate(), today);
                if (!arRemindLogRepository.existsByArPlanIdAndRemindTypeAndAcknowledgedFalse(p.getId(), "OVERDUE")) {
                    ArRemindLog log = new ArRemindLog();
                    log.setArPlanId(p.getId());
                    log.setArNo(p.getArNo());
                    log.setContractId(p.getContractId());
                    log.setContractNo(p.getContractNo());
                    log.setCustomerName(p.getCustomerName());
                    log.setStageName(p.getStageName());
                    log.setUnpaidAmount(p.getUnpaidAmount());
                    log.setOverdueDays(days);
                    log.setReceiverName(p.getOwnerName());
                    log.setRemindType("OVERDUE");
                    log.setRemindMsg(String.format("合同[%s]%s已逾期%d天，尚欠¥%s，请内勤立即催收！",
                            p.getContractNo(), p.getStageName(), days, p.getUnpaidAmount().toPlainString()));
                    arRemindLogRepository.save(log);
                    generatedReminds++;
                }
            } else if (!p.getDueDate().isAfter(dueSoonHorizon)) {
                long remainDays = ChronoUnit.DAYS.between(today, p.getDueDate());
                if (!arRemindLogRepository.existsByArPlanIdAndRemindTypeAndAcknowledgedFalse(p.getId(), "DUE_SOON")) {
                    ArRemindLog log = new ArRemindLog();
                    log.setArPlanId(p.getId());
                    log.setArNo(p.getArNo());
                    log.setContractId(p.getContractId());
                    log.setContractNo(p.getContractNo());
                    log.setCustomerName(p.getCustomerName());
                    log.setStageName(p.getStageName());
                    log.setUnpaidAmount(p.getUnpaidAmount());
                    log.setOverdueDays(0L);
                    log.setReceiverName(p.getOwnerName());
                    log.setRemindType("DUE_SOON");
                    log.setRemindMsg(String.format("合同[%s]%s将于%d天后（%s）到期，应收¥%s，请提前跟进回款。",
                            p.getContractNo(), p.getStageName(), remainDays, p.getDueDate(), p.getUnpaidAmount().toPlainString()));
                    arRemindLogRepository.save(log);
                    generatedReminds++;
                }
            }
        }
        return Map.of(
                "scanTime", LocalDateTime.now().toString(),
                "markedOverdueCount", markedOverdue,
                "generatedRemindCount", generatedReminds,
                "unreadRemindCount", arRemindLogRepository.countByAcknowledgedFalse()
        );
    }

    @Transactional(readOnly = true)
    public List<ArRemindLog> listReminds() {
        return arRemindLogRepository.findAllByOrderByAcknowledgedAscCreatedAtDesc();
    }

    @Transactional
    public ArRemindLog acknowledgeRemind(Long id, ArDtos.RemindAckRequest req, String operatorName) {
        ArRemindLog log = arRemindLogRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "催款提醒记录不存在"));
        log.setAcknowledged(true);
        log.setAckBy(operatorName);
        log.setAckNote(req != null && StringUtils.hasText(req.ackNote()) ? req.ackNote().trim() : "已电话/函件通知客户财务催款");
        log.setAckTime(LocalDateTime.now());
        return arRemindLogRepository.save(log);
    }

    @Transactional(readOnly = true)
    public byte[] exportArCsv(String dimension, String dimensionValue, String status, String keyword) {
        List<ArPlan> plans = findFilteredPlans(dimension, dimensionValue, status, keyword);
        StringBuilder sb = new StringBuilder();
        sb.append('\uFEFF'); // UTF-8 BOM for Excel Chinese compatibility
        sb.append("应收账编号,合同号,合同名称,客户单位,所属片区,经办部门,付款阶段,应付金额(元),已付金额(元),未收偏差(元),计划应付时间,实际结清时间,逾期天数,责任人,应收状态\n");
        for (ArPlan p : plans) {
            sb.append(csv(p.getArNo())).append(',')
                    .append(csv(p.getContractNo())).append(',')
                    .append(csv(p.getContractName())).append(',')
                    .append(csv(p.getCustomerName())).append(',')
                    .append(csv(p.getAreaName())).append(',')
                    .append(csv(p.getHandlerDept())).append(',')
                    .append(csv(p.getStageName())).append(',')
                    .append(p.getDueAmount()).append(',')
                    .append(p.getPaidAmount()).append(',')
                    .append(p.getUnpaidAmount()).append(',')
                    .append(p.getDueDate()).append(',')
                    .append(p.getActualPayDate() != null ? p.getActualPayDate() : "").append(',')
                    .append(p.getOverdueDays()).append(',')
                    .append(csv(p.getOwnerName())).append(',')
                    .append(csv(translateStatus(p.getArStatus()))).append('\n');
        }
        return sb.toString().getBytes(StandardCharsets.UTF_8);
    }

    private List<ArPlan> findFilteredPlans(String dimension, String dimensionValue, String status, String keyword) {
        Specification<ArPlan> spec = (root, query, cb) -> {
            List<Predicate> preds = new ArrayList<>();
            if (StringUtils.hasText(dimension) && StringUtils.hasText(dimensionValue)
                    && !"ALL".equalsIgnoreCase(dimension) && !"ALL".equalsIgnoreCase(dimensionValue)) {
                switch (dimension.toUpperCase()) {
                    case "DEPT" -> preds.add(cb.equal(root.get("handlerDept"), dimensionValue));
                    case "AREA" -> preds.add(cb.equal(root.get("areaName"), dimensionValue));
                    case "CONTRACT" -> preds.add(cb.equal(root.get("contractNo"), dimensionValue));
                    default -> {
                    }
                }
            }
            if (StringUtils.hasText(status) && !"ALL".equalsIgnoreCase(status)) {
                preds.add(cb.equal(root.get("arStatus"), status));
            }
            if (StringUtils.hasText(keyword)) {
                String like = "%" + keyword.trim().toLowerCase() + "%";
                preds.add(cb.or(
                        cb.like(cb.lower(root.get("arNo")), like),
                        cb.like(cb.lower(root.get("contractNo")), like),
                        cb.like(cb.lower(root.get("contractName")), like),
                        cb.like(cb.lower(root.get("customerName")), like),
                        cb.like(cb.lower(root.get("ownerName")), like)
                ));
            }
            return cb.and(preds.toArray(new Predicate[0]));
        };
        return arPlanRepository.findAll(spec, Sort.by(Sort.Direction.ASC, "dueDate", "stageNo"));
    }

    private Map<String, Object> toPlanRow(ArPlan p) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("id", p.getId());
        m.put("arNo", p.getArNo());
        m.put("contractId", p.getContractId());
        m.put("contractNo", p.getContractNo());
        m.put("contractName", p.getContractName());
        m.put("customerName", p.getCustomerName());
        m.put("areaName", p.getAreaName());
        m.put("handlerDept", p.getHandlerDept());
        m.put("stageNo", p.getStageNo());
        m.put("stageName", p.getStageName());
        m.put("dueAmount", p.getDueAmount());
        m.put("paidAmount", p.getPaidAmount());
        m.put("unpaidAmount", p.getUnpaidAmount());
        m.put("dueDate", p.getDueDate());
        m.put("actualPayDate", p.getActualPayDate());
        m.put("overdueDays", p.getOverdueDays());
        m.put("ownerName", p.getOwnerName());
        m.put("arStatus", p.getArStatus());
        m.put("lastModifiedBy", p.getLastModifiedBy());
        m.put("lastModifiedReason", p.getLastModifiedReason());
        m.put("remark", p.getRemark());
        return m;
    }

    private String translateStatus(String s) {
        return switch (s) {
            case "PAID" -> "已结清";
            case "PARTIAL" -> "部分到款";
            case "OVERDUE" -> "已逾期";
            default -> "待回款";
        };
    }

    private String csv(String v) {
        if (v == null) return "";
        String escaped = v.replace("\"", "\"\"");
        return "\"" + escaped + "\"";
    }
}
