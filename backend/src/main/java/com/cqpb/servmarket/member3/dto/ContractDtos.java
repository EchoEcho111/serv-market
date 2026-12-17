package com.cqpb.servmarket.member3.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class ContractDtos {

    public record ContractItemInput(
            String itemType,
            @NotBlank(message = "产品型号不能为空") String productModel,
            @NotBlank(message = "产品类型不能为空") String productCategory,
            String subCategory,
            @NotBlank(message = "产品名称不能为空") String productName,
            @NotNull @Positive(message = "数量必须大于0") Integer quantity,
            @NotNull @DecimalMin(value = "0.00", message = "单价不能为负") BigDecimal unitPrice,
            Boolean stagnant,
            Long stagnantItemId,
            String remark
    ) {}

    public record PerfRatioInput(
            @NotBlank(message = "负责人不能为空") String leaderName,
            @NotBlank(message = "所属片区不能为空") String areaName,
            @NotNull @Positive(message = "占比必须大于0") BigDecimal ratioPercent
    ) {}

    public record PaymentStageInput(
            @NotNull @Positive Integer stageNo,
            @NotBlank(message = "付款阶段名称不能为空") String stageName,
            @NotNull @Positive(message = "应付金额必须大于0") BigDecimal dueAmount,
            @NotNull(message = "应付时间不能为空") LocalDate dueDate,
            String ownerName,
            String remark
    ) {}

    public record ContractSaveRequest(
            @NotBlank(message = "合同号不能为空") String contractNo,
            @NotBlank(message = "项目名称不能为空") String projectName,
            Long oppId,
            String oppNo,
            Long customerId,
            @NotBlank(message = "订货单位不能为空") String customerName,
            String orderRep,
            String orderPhone,
            String orderAddr,
            String orderZip,
            @NotBlank(message = "订货片区不能为空") String areaName,
            @NotBlank(message = "经办部门不能为空") String handlerDept,
            @NotBlank(message = "经办人不能为空") String handlerName,
            LocalDate handleDate,
            @NotNull @Positive(message = "合同总价必须大于0") BigDecimal totalAmount,
            LocalDate signDate,
            LocalDate scheduleDate,
            LocalDate deliveryDate,
            String destStation,
            String freightPay,
            String payMethod,
            String attachmentName,
            String attachmentStoredName,
            String remark,
            @NotEmpty(message = "至少需录入一条合同产品细目") @Valid List<ContractItemInput> items,
            @NotEmpty(message = "至少需配置一条负责人业绩占比") @Valid List<PerfRatioInput> perfRatios,
            @NotEmpty(message = "至少需配置一条付款阶段（应收账计划）") @Valid List<PaymentStageInput> paymentStages
    ) {}

    public record ApprovalNodeConfig(
            @NotNull Integer levelOrder,
            @NotBlank String approverUsername
    ) {}

    public record SubmitApprovalRequest(
            @NotEmpty(message = "请配置四级审批节点审核人") @Valid List<ApprovalNodeConfig> nodes
    ) {}

    public record ApprovalActionRequest(
            @NotBlank(message = "审批动作不能为空") String action, // APPROVE / REJECT
            String opinion
    ) {}

    public record ExecProgressUpdateRequest(
            @NotBlank String designStatus,
            @NotBlank String purchaseStatus,
            @NotBlank String productionStatus,
            @NotBlank String manufactureStatus,
            @NotBlank String assemblyStatus,
            @NotBlank String shipStatus,
            String milestoneNote
    ) {}
}
