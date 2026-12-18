package com.cqpb.servmarket.member2.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class SalesDtos {

    public record PriceBookSaveRequest(
            @NotBlank(message = "所属部门不能为空") String deptCode,
            @NotBlank(message = "产品分类不能为空") String productType,
            @NotBlank(message = "产品编码不能为空") String productCode,
            @NotBlank(message = "产品名称不能为空") String productName,
            @NotBlank(message = "产品型号不能为空") String productModel,
            String unit,
            @NotNull @Positive Integer baseQuantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            String specDesc,
            Boolean effective,
            String remark
    ) {}

    public record VisitSaveRequest(
            Long customerId,
            @NotBlank(message = "客户单位名称不能为空") String customerName,
            String areaName,
            String industry,
            String address,
            String region,
            String status,
            @NotNull(message = "来访日期不能为空") LocalDate visitDate,
            String liaisonName,
            String liaisonDept,
            @NotBlank(message = "来访事宜不能为空") String visitMatter,
            String remark
    ) {}

    public record OpportunitySaveRequest(
            String oppNo,
            @NotBlank(message = "机会名称不能为空") String oppName,
            @NotBlank(message = "项目名称不能为空") String projectName,
            Long customerId,
            @NotBlank(message = "客户名称不能为空") String customerName,
            Boolean tempCustomer,
            String stage,
            String industry,
            @NotBlank(message = "所属片区不能为空") String areaName,
            @NotNull @DecimalMin("0.00") BigDecimal budgetAmount,
            LocalDate oppDate,
            String leadSource,
            String keyContactsJson,
            String remark
    ) {}

    public record ShareAreasRequest(
            @NotEmpty(message = "请至少选择一个传递片区") List<String> areaNames
    ) {}

    public record AssignUsersRequest(
            @NotEmpty(message = "请至少选择一名跟踪员工") List<String> usernames
    ) {}

    public record CloseOppRequest(
            @NotBlank(message = "请填写关闭机会原因") String reason
    ) {}

    public record TrackCreateRequest(
            @NotBlank(message = "跟进事宜不能为空") String matter,
            String visitor,
            @NotNull(message = "拜访时间不能为空") LocalDate visitTime,
            @NotBlank(message = "情况说明不能为空") String detailDesc,
            String attachmentName,
            String attachmentStoredName
    ) {}

    public record StagnantPriceRequest(
            @NotNull @Positive(message = "呆滞指导价必须大于0") BigDecimal stagnantPrice
    ) {}

    public record QuoteItemInput(
            String productCode,
            @NotBlank(message = "产品名称不能为空") String productName,
            String productModel,
            Integer partStock,
            Integer inventoryQty,
            @NotNull @Positive(message = "数量必须大于0") Integer quantity,
            @NotNull @DecimalMin("0.00") BigDecimal unitPrice,
            Boolean stagnant
    ) {}

    public record QuoteCompetitorInput(
            @NotBlank(message = "竞争对手名称不能为空") String competitorName,
            @NotNull @DecimalMin("0.00") BigDecimal competitorPrice,
            String remark
    ) {}

    public record QuoteSaveRequest(
            Long oppId,
            String oppNo,
            Long customerId,
            @NotBlank(message = "客户名称不能为空") String customerName,
            @NotBlank(message = "项目名称不能为空") String projectName,
            @NotBlank(message = "报价名称不能为空") String quoteName,
            String quoteType,
            @NotBlank(message = "报价部门不能为空") String deptCode,
            @NotNull @DecimalMin("0.00") BigDecimal taxRate,
            LocalDate quoteDate,
            String remark,
            @NotEmpty(message = "请至少勾选一项报价产品") @Valid List<QuoteItemInput> items,
            @Valid List<QuoteCompetitorInput> competitors
    ) {}

    public record BidSaveRequest(
            String bidNo,
            @NotBlank(message = "投标名称不能为空") String bidName,
            String bidType,
            Long oppId,
            String oppNo,
            Long customerId,
            @NotBlank(message = "投标客户不能为空") String customerName,
            @NotBlank(message = "项目名称不能为空") String projectName,
            LocalDate bidTime,
            @NotNull @Positive(message = "投标报价必须大于0") BigDecimal bidPrice,
            String techPlanFileName,
            String techPlanStoredName,
            String quoteFileName,
            String quoteStoredName
    ) {}

    public record BidApproveRequest(
            @NotBlank String action, // APPROVE / REJECT
            String opinion
    ) {}

    public record BidSummaryRequest(
            @NotBlank(message = "请选择投标结果") String bidResult, // WON / LOST / FAILED / INVALID
            @NotBlank(message = "请填写本次投标总结") String summaryText,
            String summaryFileName,
            String summaryStoredName
    ) {}
}
