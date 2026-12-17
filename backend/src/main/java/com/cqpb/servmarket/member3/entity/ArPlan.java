package com.cqpb.servmarket.member3.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Transient;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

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

    @Column(name = "customer_id")
    private Long customerId;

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
    private String arStatus = "UNPAID"; // UNPAID / PARTIAL / PAID / OVERDUE

    @Column(name = "last_modified_by", length = 64)
    private String lastModifiedBy;

    @Column(name = "last_modified_reason", length = 255)
    private String lastModifiedReason;

    @Column(length = 255)
    private String remark;

    @Transient
    public BigDecimal getUnpaidAmount() {
        if (dueAmount == null) return BigDecimal.ZERO;
        BigDecimal paid = paidAmount == null ? BigDecimal.ZERO : paidAmount;
        BigDecimal diff = dueAmount.subtract(paid);
        return diff.compareTo(BigDecimal.ZERO) < 0 ? BigDecimal.ZERO : diff;
    }

    @Transient
    public long getOverdueDays() {
        if ("PAID".equals(arStatus) || dueDate == null) return 0;
        LocalDate today = LocalDate.now();
        if (dueDate.isBefore(today) && getUnpaidAmount().compareTo(BigDecimal.ZERO) > 0) {
            return ChronoUnit.DAYS.between(dueDate, today);
        }
        return 0;
    }
}
