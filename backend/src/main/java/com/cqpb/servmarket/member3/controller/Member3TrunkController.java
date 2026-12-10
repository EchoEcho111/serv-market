package com.cqpb.servmarket.member3.controller;

import com.cqpb.servmarket.common.api.ApiResponse;
import com.cqpb.servmarket.common.exception.BusinessException;
import com.cqpb.servmarket.member3.entity.ArPlan;
import com.cqpb.servmarket.member3.entity.Contract;
import com.cqpb.servmarket.member3.repository.ArPlanRepository;
import com.cqpb.servmarket.member3.repository.ArReceiptRepository;
import com.cqpb.servmarket.member3.repository.ContractRepository;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "03-成员3：合同履约、应收账款与决策分析（主干）")
@RestController
@RequestMapping("/api/member3")
public class Member3TrunkController {

    private final ContractRepository contractRepository;
    private final ArPlanRepository arPlanRepository;
    private final ArReceiptRepository arReceiptRepository;

    public Member3TrunkController(ContractRepository contractRepository,
                                  ArPlanRepository arPlanRepository,
                                  ArReceiptRepository arReceiptRepository) {
        this.contractRepository = contractRepository;
        this.arPlanRepository = arPlanRepository;
        this.arReceiptRepository = arReceiptRepository;
    }

    @Operation(summary = "查询合同列表（4.3.1主干接口，支持按customerId联调）")
    @GetMapping("/contracts")
    @Transactional(readOnly = true)
    public ApiResponse<List<Map<String, Object>>> listContracts(@RequestParam(required = false) Long customerId) {
        List<Contract> list = customerId != null
                ? contractRepository.findByCustomerId(customerId)
                : contractRepository.findAllByOrderByIdDesc();
        List<Map<String, Object>> result = list.stream().map(this::toContractSummary).toList();
        return ApiResponse.ok(result);
    }

    @Operation(summary = "查询单笔合同详情（含细目/占比/审批节点/执行动态）")
    @GetMapping("/contracts/{id}")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> getContractDetail(@PathVariable Long id) {
        Contract c = contractRepository.findById(id)
                .orElseThrow(() -> new BusinessException(404, "合同不存在"));
        Map<String, Object> detail = new LinkedHashMap<>(toContractSummary(c));
        detail.put("items", c.getItems());
        detail.put("perfRatios", c.getPerfRatios());
        detail.put("approvalNodes", c.getApprovalNodes());
        detail.put("arPlans", arPlanRepository.findByContractIdOrderByDueDateAscStageNoAsc(c.getId()));
        detail.put("receipts", arReceiptRepository.findByContractIdOrderByReceiveDateDescIdDesc(c.getId()));
        return ApiResponse.ok(detail);
    }

    @Operation(summary = "查询应收账计划列表（4.5主干接口）")
    @GetMapping("/ar/plans")
    public ApiResponse<List<ArPlan>> listArPlans() {
        return ApiResponse.ok(arPlanRepository.findAllByOrderByDueDateAscIdAsc());
    }

    @Operation(summary = "决策分析(BI)核心经营概览统计")
    @GetMapping("/bi/overview")
    @Transactional(readOnly = true)
    public ApiResponse<Map<String, Object>> biOverview() {
        List<Contract> contracts = contractRepository.findAll();
        List<ArPlan> plans = arPlanRepository.findAll();

        BigDecimal totalContractAmt = contracts.stream()
                .map(Contract::getTotalAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalPaidAmt = contracts.stream()
                .map(Contract::getPaidAmount).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal totalUnpaidAmt = totalContractAmt.subtract(totalPaidAmt);
        BigDecimal overdueAmt = plans.stream()
                .filter(p -> "OVERDUE".equals(p.getArStatus()))
                .map(p -> p.getDueAmount().subtract(p.getPaidAmount()))
                .reduce(BigDecimal.ZERO, BigDecimal::add);

        BigDecimal collectionRate = totalContractAmt.compareTo(BigDecimal.ZERO) > 0
                ? totalPaidAmt.multiply(BigDecimal.valueOf(100)).divide(totalContractAmt, 1, RoundingMode.HALF_UP)
                : BigDecimal.ZERO;

        Map<String, BigDecimal> byArea = contracts.stream().collect(Collectors.groupingBy(
                Contract::getAreaName,
                LinkedHashMap::new,
                Collectors.reducing(BigDecimal.ZERO, Contract::getTotalAmount, BigDecimal::add)
        ));

        Map<String, BigDecimal> byDept = contracts.stream().collect(Collectors.groupingBy(
                Contract::getHandlerDept,
                LinkedHashMap::new,
                Collectors.reducing(BigDecimal.ZERO, Contract::getTotalAmount, BigDecimal::add)
        ));

        Map<String, Object> data = new LinkedHashMap<>();
        data.put("contractCount", contracts.size());
        data.put("totalContractAmount", totalContractAmt);
        data.put("totalPaidAmount", totalPaidAmt);
        data.put("totalUnpaidAmount", totalUnpaidAmt);
        data.put("overdueAmount", overdueAmt);
        data.put("overduePlanCount", arPlanRepository.countByArStatus("OVERDUE"));
        data.put("collectionRate", collectionRate);
        data.put("amountByArea", byArea);
        data.put("amountByDept", byDept);
        return ApiResponse.ok(data);
    }

    private Map<String, Object> toContractSummary(Contract c) {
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
        m.put("execProgress", c.getExecProgress());
        return m;
    }
}
