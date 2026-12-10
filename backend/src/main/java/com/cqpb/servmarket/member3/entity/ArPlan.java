package com.cqpb.servmarket.member3.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "ar_plan")
public class ArPlan extends BaseAuditableEntity {

    @Column(name = "ar_no", nullable = false, unique = true, length = 40)
    private String arNo;

    @Column(name = "contract_id", nullable = false)
    private Long contractId;

    @Column(name = "contract_no", nullable = false, length = 40)
    private String contractNo;

    @Column(name = "contract_name", nullable = false, length = 160)
    private String contractName;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "handler_dept", length = 64)
    private String handlerDept;

    @Column(name = "stage_no", nullable = false)
    private Integer stageNo;

    @Column(name = "stage_name", nullable = false, length = 64)
    private String stageName;

    @Column(name = "due_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal dueAmount;

    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "due_date", nullable = false)
    private LocalDate dueDate;

    @Column(name = "actual_pay_date")
    private LocalDate actualPayDate;

    @Column(name = "owner_name", length = 64)
    private String ownerName;

    @Column(name = "ar_status", nullable = false, length = 24)
    private String arStatus = "UNPAID";

    @Column(length = 255)
    private String remark;
}
