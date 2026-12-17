package com.cqpb.servmarket.member3.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "ar_remind_log")
public class ArRemindLog extends BaseAuditableEntity {

    @Column(name = "ar_plan_id", nullable = false)
    private Long arPlanId;

    @Column(name = "ar_no", nullable = false, length = 40)
    private String arNo;

    @Column(name = "contract_id", nullable = false)
    private Long contractId;

    @Column(name = "contract_no", nullable = false, length = 40)
    private String contractNo;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "stage_name", nullable = false, length = 64)
    private String stageName;

    @Column(name = "unpaid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal unpaidAmount;

    @Column(name = "overdue_days", nullable = false)
    private Long overdueDays = 0L;

    @Column(name = "receiver_name", length = 64)
    private String receiverName;

    @Column(name = "remind_type", nullable = false, length = 24)
    private String remindType; // OVERDUE / DUE_SOON

    @Column(name = "remind_msg", nullable = false, length = 512)
    private String remindMsg;

    @Column(nullable = false)
    private Boolean acknowledged = false;

    @Column(name = "ack_by", length = 64)
    private String ackBy;

    @Column(name = "ack_note", length = 255)
    private String ackNote;

    @Column(name = "ack_time")
    private LocalDateTime ackTime;
}
