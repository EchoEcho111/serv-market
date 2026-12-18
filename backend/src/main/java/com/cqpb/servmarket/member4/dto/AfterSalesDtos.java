package com.cqpb.servmarket.member4.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;

public class AfterSalesDtos {

    public record OrderCreateRequest(
            @NotBlank(message = "售后类型不能为空") String serviceType,
            Long contractId,
            String contractNo,
            String customerName,
            String region,
            LocalDate serviceTime,
            @NotBlank(message = "客户售后请求描述不能为空") String requestDesc,
            String assigneeUsername,
            String planFileName,
            String planStoredName,
            String partsFileName,
            String partsStoredName,
            String remark
    ) {}

    public record WarrantyAuditRequest(
            @NotBlank(message = "审批动作不能为空") String action, // APPROVE / REJECT
            String opinion
    ) {}

    public record AssignHandlerRequest(
            @NotBlank(message = "受理人员账号不能为空") String assigneeUsername
    ) {}

    public record TrackCreateRequest(
            String equipmentNo,
            @NotBlank(message = "故障原因不能为空") String faultReason,
            @NotBlank(message = "处理方案不能为空") String solution,
            String replacedParts,
            Boolean externalPart,
            String externalVendor,
            String externalModel,
            String attachmentName,
            String attachmentStoredName
    ) {}

    public record CompleteOrderRequest(
            @NotBlank(message = "完工必须选择关联设备编号") String equipmentNo,
            String finalNote
    ) {}

    public record AssignEvaluatorRequest(
            @NotBlank(message = "请选择回访销售人员") String evaluatorUsername
    ) {}

    public record EvaluateOrderRequest(
            @NotNull @Min(1) @Max(5) Integer evalScore,
            @NotBlank(message = "评价等级不能为空") String evalLevel,
            String evalRemark
    ) {}

    public record ReturnPumpSaveRequest(
            @NotBlank String contractNo,
            @NotBlank String contractName,
            @NotBlank String customerName,
            @NotBlank String pumpName,
            @NotBlank String pumpModel,
            LocalDate returnTime,
            String repairType,
            String planInfo,
            LocalDate assemblyTime,
            LocalDate expectedShipTime,
            String progressStage,
            Integer progressPercent,
            String partsFileName,
            String teardownFileName,
            String remark
    ) {}

    public record EquipmentSaveRequest(
            String equipmentNo,
            @NotBlank String equipmentName,
            @NotBlank String model,
            @NotBlank String productType,
            String contractNo,
            @NotBlank String customerName,
            LocalDate manufactureDate,
            LocalDate factoryDate,
            LocalDate warrantyExpireDate,
            String runParamsJson,
            String partsConfigJson,
            String remark
    ) {}

    public record MaintPlanSaveRequest(
            @NotBlank String planScope, // CATEGORY / EQUIPMENT
            @NotBlank String productCategory,
            Long equipmentId,
            String equipmentNo,
            String equipmentName,
            @NotNull @Min(7) Integer maintCycleDays,
            @NotBlank String maintItems,
            String precautions,
            String partsList,
            @NotNull LocalDate nextDueDate
    ) {}

    public record ExperienceSaveRequest(
            @NotBlank String deviceType,
            LocalDate caseDate,
            @NotBlank String caseType,
            @NotBlank String faultSymptom,
            @NotBlank String solutionDetail,
            String attachmentName,
            String attachmentStoredName,
            String remark
    ) {}

    public record SpaceNodeCreateRequest(
            Long parentId,
            @NotBlank String nodeType,
            @NotBlank String nodeName,
            String nodeCode,
            String equipmentNo
    ) {}

    public record MeterPointSaveRequest(
            Long spaceNodeId,
            @NotBlank String equipmentNo,
            String meterCode,
            @NotBlank String meterName,
            @NotBlank String meterType,
            String pointCode,
            @NotBlank String pointType, // REAL / VIRTUAL
            String unit,
            BigDecimal ratio,
            String collectMode,
            BigDecimal alarmMin,
            BigDecimal alarmMax,
            String formulaExpr,
            String staticAttrsJson
    ) {}

    public record FormulaUpdateRequest(
            @NotBlank(message = "虚拟表计公式不能为空") String formulaExpr,
            BigDecimal alarmMin,
            BigDecimal alarmMax
    ) {}

    public record ManualTelemetryRequest(
            @NotBlank String pointCode,
            @NotNull BigDecimal rawValue
    ) {}
}
