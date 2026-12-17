package com.cqpb.servmarket.member3.service;

import com.cqpb.servmarket.member1.entity.BaseCustomer;
import com.cqpb.servmarket.member1.repository.BaseCustomerRepository;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.ArReceipt;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.entity.ContractExecProgress;
import com.cqpb.servmarket.member3.entity.ContractItem;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ArReceiptRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class BiAnalyticsService {

    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;
    private final ArReceiptRepository arReceiptRepository;
    private final BaseCustomerRepository customerRepository;

    public BiAnalyticsService(ContractRepository contractRepository,
                              ArPlanRepository arPlanRepository,
                              ArReceiptRepository arReceiptRepository,
                              BaseCustomerRepository customerRepository) {
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
        this.arReceiptRepository = arReceiptRepository;
        this.customerRepository = customerRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> buildFullAnalytics(String areaFilter, String deptFilter) {
        List<Contract> allContracts = contractRepository.findAll();
        List<Contract> contracts = allContracts.stream()
                .filter(c -> !StringUtils.hasText(areaFilter) || "ALL".equalsIgnoreCase(areaFilter) || areaFilter.equals(c.getAreaName()))
                .filter(c -> !StringUtils.hasText(deptFilter) || "ALL".equalsIgnoreCase(deptFilter) || deptFilter.equals(c.getHandlerDept()))
                .toList();

        Set<Long> contractIds = contracts.stream().map(Contract::getId).collect(Collectors.toSet());
        List<ArPlan> plans = arPlanRepository.findAll().stream()
                .filter(p -> contractIds.contains(p.getContractId()))
                .toList();
        List<ArReceipt> receipts = arReceiptRepository.findAll().stream()
                .filter(r -> contractIds.contains(r.getContractId()))
                .toList();

        BigDecimal totalContractAmt = sumContract(contracts, Contract::getTotalAmount);
        BigDecimal totalPaidAmt = sumContract(contracts, Contract::getPaidAmount);
        BigDecimal totalUnpaidAmt = totalContractAmt.subtract(totalPaidAmt).max(BigDecimal.ZERO);
        BigDecimal overdueAmt = plans.stream()
                .filter(p -> "OVERDUE".equals(p.getArStatus()))
                .map(ArPlan::getUnpaidAmount)
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal collectionRate = ratioPercent(totalPaidAmt, totalContractAmt);
        long approvedCount = contracts.stream().filter(c -> "APPROVED".equals(c.getApprovalStatus())).count();
        BigDecimal approvalRate = contracts.isEmpty() ? BigDecimal.ZERO
                : BigDecimal.valueOf(approvedCount * 100.0 / contracts.size()).setScale(1, RoundingMode.HALF_UP);

        BigDecimal stagnantValue = BigDecimal.ZERO;
        for (Contract c : contracts) {
            for (ContractItem item : c.getItems()) {
                if (Boolean.TRUE.equals(item.getStagnant())) {
                    stagnantValue = stagnantValue.add(item.getUnitPrice().multiply(BigDecimal.valueOf(item.getQuantity())));
                }
            }
        }

        double avgExec = contracts.stream()
                .mapToInt(c -> c.getExecProgress() != null ? c.getExecProgress().getOverallPercent() : 0)
                .average().orElse(0.0);

        Map<String, Object> kpis = new LinkedHashMap<>();
        kpis.put("contractCount", contracts.size());
        kpis.put("totalContractAmount", totalContractAmt);
        kpis.put("totalPaidAmount", totalPaidAmt);
        kpis.put("totalUnpaidAmount", totalUnpaidAmt);
        kpis.put("overdueAmount", overdueAmt);
        kpis.put("overduePlanCount", plans.stream().filter(p -> "OVERDUE".equals(p.getArStatus())).count());
        kpis.put("collectionRate", collectionRate);
        kpis.put("approvalRate", approvalRate);
        kpis.put("stagnantContribution", stagnantValue);
        kpis.put("avgExecPercent", Math.round(avgExec));

        Map<String, Object> result = new LinkedHashMap<>();
        result.put("kpis", kpis);
        result.put("monthlyTrend", buildMonthlyTrend(contracts, receipts));
        result.put("areaMetrics", buildAreaMetrics(contracts));
        result.put("deptShares", buildDeptShares(contracts));
        result.put("agingBuckets", buildAgingBuckets(plans));
        result.put("execPipeline", buildExecPipeline(contracts));
        result.put("approvalDist", buildApprovalDist(contracts));
        result.put("customerRanking", buildCustomerRanking(contracts));
        result.put("areaOptions", allContracts.stream().map(Contract::getAreaName).distinct().sorted().toList());
        result.put("deptOptions", allContracts.stream().map(Contract::getHandlerDept).distinct().sorted().toList());
        return result;
    }

    private List<Map<String, Object>> buildMonthlyTrend(List<Contract> contracts, List<ArReceipt> receipts) {
        YearMonth current = YearMonth.now();
        DateTimeFormatter fmt = DateTimeFormatter.ofPattern("yyyy-MM");
        List<Map<String, Object>> rows = new ArrayList<>();
        for (int i = 5; i >= 0; i--) {
            YearMonth ym = current.minusMonths(i);
            String label = ym.format(fmt);
            BigDecimal signed = contracts.stream()
                    .filter(c -> c.getSignDate() != null && YearMonth.from(c.getSignDate()).equals(ym))
                    .map(Contract::getTotalAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            BigDecimal collected = receipts.stream()
                    .filter(r -> r.getReceiveDate() != null && YearMonth.from(r.getReceiveDate()).equals(ym))
                    .map(ArReceipt::getReceiveAmount)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);
            rows.add(Map.of("month", label, "signedAmount", signed, "collectedAmount", collected));
        }
        return rows;
    }

    private List<Map<String, Object>> buildAreaMetrics(List<Contract> contracts) {
        Map<String, List<Contract>> grouped = contracts.stream()
                .collect(Collectors.groupingBy(Contract::getAreaName, LinkedHashMap::new, Collectors.toList()));
        List<Map<String, Object>> list = new ArrayList<>();
        for (var e : grouped.entrySet()) {
            BigDecimal total = sumContract(e.getValue(), Contract::getTotalAmount);
            BigDecimal paid = sumContract(e.getValue(), Contract::getPaidAmount);
            list.add(Map.of(
                    "areaName", e.getKey(),
                    "contractCount", e.getValue().size(),
                    "totalAmount", total,
                    "paidAmount", paid,
                    "collectionRate", ratioPercent(paid, total)
            ));
        }
        list.sort((a, b) -> ((BigDecimal) b.get("totalAmount")).compareTo((BigDecimal) a.get("totalAmount")));
        return list;
    }

    private List<Map<String, Object>> buildDeptShares(List<Contract> contracts) {
        Map<String, BigDecimal> grouped = contracts.stream().collect(Collectors.groupingBy(
                Contract::getHandlerDept,
                LinkedHashMap::new,
                Collectors.reducing(BigDecimal.ZERO, Contract::getTotalAmount, BigDecimal::add)
        ));
        return grouped.entrySet().stream()
                .map(e -> Map.<String, Object>of("name", e.getKey(), "value", e.getValue()))
                .toList();
    }

    private List<Map<String, Object>> buildAgingBuckets(List<ArPlan> plans) {
        BigDecimal settled = BigDecimal.ZERO;
        BigDecimal notDue = BigDecimal.ZERO;
        BigDecimal d1to15 = BigDecimal.ZERO;
        BigDecimal d16to30 = BigDecimal.ZERO;
        BigDecimal d30Plus = BigDecimal.ZERO;

        for (ArPlan p : plans) {
            settled = settled.add(p.getPaidAmount());
            BigDecimal unpaid = p.getUnpaidAmount();
            if (unpaid.compareTo(BigDecimal.ZERO) <= 0) continue;
            long overdue = p.getOverdueDays();
            if (overdue <= 0) {
                notDue = notDue.add(unpaid);
            } else if (overdue <= 15) {
                d1to15 = d1to15.add(unpaid);
            } else if (overdue <= 30) {
                d16to30 = d16to30.add(unpaid);
            } else {
                d30Plus = d30Plus.add(unpaid);
            }
        }
        return List.of(
                Map.of("bucket", "已结清回款", "amount", settled, "risk", "LOW"),
                Map.of("bucket", "未到期应收", "amount", notDue, "risk", "NORMAL"),
                Map.of("bucket", "逾期1-15天", "amount", d1to15, "risk", "WARN"),
                Map.of("bucket", "逾期16-30天", "amount", d16to30, "risk", "HIGH"),
                Map.of("bucket", "逾期30天以上", "amount", d30Plus, "risk", "CRITICAL")
        );
    }

    private List<Map<String, Object>> buildExecPipeline(List<Contract> contracts) {
        String[] labels = {"设计", "采购", "生产", "制造", "装配"};
        List<Map<String, Object>> list = new ArrayList<>();
        int total = Math.max(contracts.size(), 1);
        for (int idx = 0; idx < labels.length; idx++) {
            final int i = idx;
            long done = 0;
            long active = 0;
            for (Contract c : contracts) {
                ContractExecProgress ep = c.getExecProgress();
                if (ep == null) continue;
                String st = switch (i) {
                    case 0 -> ep.getDesignStatus();
                    case 1 -> ep.getPurchaseStatus();
                    case 2 -> ep.getProductionStatus();
                    case 3 -> ep.getManufactureStatus();
                    default -> ep.getAssemblyStatus();
                };
                if ("已完成".equals(st)) done++;
                else if (st != null && st.contains("中")) active++;
            }
            list.add(Map.of(
                    "stage", labels[i],
                    "doneCount", done,
                    "activeCount", active,
                    "completionRate", Math.round((done * 100.0 + active * 50.0) / total)
            ));
        }
        return list;
    }

    private List<Map<String, Object>> buildApprovalDist(List<Contract> contracts) {
        Map<String, String> labels = new LinkedHashMap<>();
        labels.put("DRAFT", "草稿待提交");
        labels.put("PENDING", "四级审批中");
        labels.put("APPROVED", "已审结生效");
        labels.put("REJECTED", "驳回待修订");
        List<Map<String, Object>> out = new ArrayList<>();
        for (var e : labels.entrySet()) {
            long cnt = contracts.stream().filter(c -> e.getKey().equals(c.getApprovalStatus())).count();
            out.add(Map.of("code", e.getKey(), "label", e.getValue(), "count", cnt));
        }
        return out;
    }

    private List<Map<String, Object>> buildCustomerRanking(List<Contract> contracts) {
        Map<Long, BaseCustomer> custMap = customerRepository.findAll().stream()
                .collect(Collectors.toMap(BaseCustomer::getId, c -> c, (a, b) -> a));

        Map<String, List<Contract>> byCustomer = contracts.stream()
                .collect(Collectors.groupingBy(Contract::getCustomerName, LinkedHashMap::new, Collectors.toList()));

        List<Map<String, Object>> list = new ArrayList<>();
        for (var e : byCustomer.entrySet()) {
            Contract sample = e.getValue().get(0);
            BigDecimal total = sumContract(e.getValue(), Contract::getTotalAmount);
            BigDecimal paid = sumContract(e.getValue(), Contract::getPaidAmount);
            BigDecimal unpaid = total.subtract(paid).max(BigDecimal.ZERO);
            BaseCustomer bc = sample.getCustomerId() != null ? custMap.get(sample.getCustomerId()) : null;

            Map<String, Object> row = new LinkedHashMap<>();
            row.put("customerName", e.getKey());
            row.put("areaName", sample.getAreaName());
            row.put("creditLevel", bc != null ? bc.getCreditLevel() : "A");
            row.put("industry", bc != null ? bc.getIndustry() : "工业制造");
            row.put("contractCount", e.getValue().size());
            row.put("totalAmount", total);
            row.put("paidAmount", paid);
            row.put("unpaidAmount", unpaid);
            row.put("collectionRate", ratioPercent(paid, total));
            list.add(row);
        }
        list.sort(Comparator.comparing((Map<String, Object> m) -> (BigDecimal) m.get("totalAmount")).reversed());
        return list;
    }

    private BigDecimal sumContract(List<Contract> list, java.util.function.Function<Contract, BigDecimal> fn) {
        return list.stream().map(fn).filter(v -> v != null).reduce(BigDecimal.ZERO, BigDecimal::add);
    }

    private BigDecimal ratioPercent(BigDecimal part, BigDecimal whole) {
        if (whole == null || whole.compareTo(BigDecimal.ZERO) <= 0) return BigDecimal.ZERO;
        return part.multiply(BigDecimal.valueOf(100)).divide(whole, 1, RoundingMode.HALF_UP);
    }
}
