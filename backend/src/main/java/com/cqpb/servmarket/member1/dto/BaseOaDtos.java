package com.cqpb.servmarket.member1.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

public class BaseOaDtos {

    public record CustomerSaveRequest(
            String customerCode,
            @NotBlank(message = "单位名称不能为空") String customerName,
            String areaName,
            String industry,
            String buyerType,
            String orderRep,
            String address,
            String region,
            String phone,
            String creditLevel,
            String invoicePhone,
            String invoiceAddr,
            String bankName,
            String bankAccount,
            String taxNo,
            String fax,
            String zipCode,
            String remark
    ) {}

    public record CustomerDebtUpdateRequest(
            @NotNull(message = "欠款金额不能为空") BigDecimal debtAmount
    ) {}

    public record ContactSaveRequest(
            String contactCode,
            @NotBlank(message = "姓名不能为空") String name,
            String gender,
            LocalDate birthday,
            String title,
            String phone,
            String directLeader,
            String dutyRole,
            Boolean primaryContact,
            String remark
    ) {}

    public record SalesAreaSaveRequest(
            String areaCode,
            @NotBlank(message = "片区名称不能为空") String areaName,
            @NotBlank(message = "上级部门不能为空") String parentDept,
            String leaderName,
            String remark
    ) {}

    public record MarketerSaveRequest(
            String empCode,
            String username,
            @NotBlank(message = "姓名不能为空") String name,
            String gender,
            LocalDate birthday,
            String phone,
            @NotBlank(message = "所属片区不能为空") String areaName,
            String position
    ) {}

    public record BatchTransferRequest(
            @NotEmpty(message = "请至少选择一名营销人员") List<Long> marketerIds,
            @NotBlank(message = "请选择目标片区") String targetAreaName,
            String reason
    ) {}

    public record ProductSaveRequest(
            String productCode,
            @NotBlank(message = "产品分类不能为空") String productType,
            @NotBlank(message = "产品名称不能为空") String productName,
            @NotBlank(message = "产品型号不能为空") String model,
            String specParams,
            String dimensions,
            @NotNull(message = "参考价格不能为空") BigDecimal refPrice,
            String weight,
            String deliveryCycle,
            String attachmentsJson,
            String remark
    ) {}

    public record SysUserCreateRequest(
            @NotBlank(message = "登录账号不能为空") String username,
            @NotBlank(message = "真实姓名不能为空") String realName,
            @NotBlank(message = "角色编码不能为空") String roleCode,
            String deptName,
            String areaName,
            String phone,
            String password
    ) {}

    public record SysUserUpdateRequest(
            @NotBlank(message = "真实姓名不能为空") String realName,
            @NotBlank(message = "角色编码不能为空") String roleCode,
            String deptName,
            String areaName,
            String phone,
            Boolean enabled
    ) {}

    public record DictSaveRequest(
            @NotBlank(message = "字典类型不能为空") String dictType,
            @NotBlank(message = "字典名称不能为空") String dictLabel,
            @NotBlank(message = "字典编码不能为空") String dictValue,
            Integer sortOrder,
            String remark
    ) {}

    public record CompanyInfoSaveRequest(
            @NotBlank(message = "标题不能为空") String title,
            @NotBlank(message = "信息类型不能为空") String infoType,
            @NotBlank(message = "正文内容不能为空") String content,
            String status,
            String attachmentsJson
    ) {}

    public record ItinerarySaveRequest(
            @NotBlank(message = "营销活动名称不能为空") String activityName,
            @NotBlank(message = "地点不能为空") String location,
            @NotNull(message = "计划时间不能为空") LocalDate planTime,
            String actualDesc,
            String areaName
    ) {}

    public record WeeklyReportSaveRequest(
            @NotNull(message = "周报日期不能为空") LocalDate reportDate,
            @NotBlank(message = "周报名称不能为空") String reportTitle,
            @NotBlank(message = "本周工作总结不能为空") String thisWeekSummary,
            @NotBlank(message = "下周工作计划不能为空") String nextWeekPlan,
            String remark,
            String areaName
    ) {}

    public record WeeklyReportReviewRequest(
            @NotBlank(message = "审阅意见不能为空") String leaderComment
    ) {}
}
