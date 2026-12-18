package com.cqpb.servmarket.member4.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "as_service_order")
public class AsServiceOrder extends BaseAuditableEntity {

    @Column(name = "order_no", nullable = false, unique = true, length = 40)
    private String orderNo;

    @Column(name = "service_type", nullable = false, length = 24)
    private String serviceType = "FAULT"; // FAULT(故障处理) / INSTALL(安装调试) / PAID(有偿售后) / WARRANTY(无偿三包)

    @Column(name = "contract_id")
    private Long contractId;

    @Column(name = "contract_no", length = 40)
    private String contractNo;

    @Column(name = "contract_name", length = 160)
    private String contractName;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(length = 64)
    private String region;

    @Column(name = "service_time", nullable = false)
    private LocalDate serviceTime = LocalDate.now();

    @Column(name = "request_desc", nullable = false, length = 1000)
    private String requestDesc;

    @Column(name = "plan_file_name", length = 255)
    private String planFileName;

    @Column(name = "plan_stored_name", length = 255)
    private String planStoredName;

    @Column(name = "parts_file_name", length = 255)
    private String partsFileName;

    @Column(name = "parts_stored_name", length = 255)
    private String partsStoredName;

    // 无偿三包费用审批字段
    @Column(name = "audit_status", nullable = false, length = 24)
    private String auditStatus = "NOT_REQUIRED"; // NOT_REQUIRED / PENDING / APPROVED / REJECTED

    @Column(name = "auditor_name", length = 64)
    private String auditorName;

    @Column(name = "audit_opinion", length = 512)
    private String auditOpinion;

    @Column(name = "audit_time")
    private LocalDateTime auditTime;

    // 7态工单状态机: DRAFT / AUDITING / ASSIGNED / PROCESSING / DONE_WAIT_CONFIRM / EVALUATING / CLOSED
    @Column(nullable = false, length = 32)
    private String status = "ASSIGNED";

    @Column(name = "assignee_username", length = 64)
    private String assigneeUsername;

    @Column(name = "assignee_name", length = 64)
    private String assigneeName;

    @Column(name = "equipment_no", length = 64)
    private String equipmentNo;

    @Column(name = "completed_time")
    private LocalDateTime completedTime;

    // 片区领导分配销售员回访与评价闭单
    @Column(name = "evaluator_username", length = 64)
    private String evaluatorUsername;

    @Column(name = "evaluator_name", length = 64)
    private String evaluatorName;

    @Column(name = "eval_score")
    private Integer evalScore; // 1~5

    @Column(name = "eval_level", length = 24)
    private String evalLevel; // 非常满意 / 满意 / 一般 / 不满意

    @Column(name = "eval_remark", length = 512)
    private String evalRemark;

    @Column(name = "eval_time")
    private LocalDateTime evalTime;

    @Column(name = "creator_name", length = 64)
    private String creatorName;

    @Column(length = 512)
    private String remark;
}
