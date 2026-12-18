package com.cqpb.servmarket.member2.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "sales_bid")
public class SalesBid extends BaseAuditableEntity {

    @Column(name = "bid_no", nullable = false, unique = true, length = 40)
    private String bidNo;

    @Column(name = "bid_name", nullable = false, length = 160)
    private String bidName;

    @Column(name = "bid_type", nullable = false, length = 32)
    private String bidType = "机会投标";

    @Column(name = "opp_id")
    private Long oppId;

    @Column(name = "opp_no", length = 40)
    private String oppNo;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "project_name", nullable = false, length = 160)
    private String projectName;

    @Column(name = "bid_time")
    private LocalDate bidTime = LocalDate.now();

    @Column(name = "bid_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal bidPrice = BigDecimal.ZERO;

    @Column(name = "tech_plan_file_name", length = 255)
    private String techPlanFileName;

    @Column(name = "tech_plan_stored_name", length = 255)
    private String techPlanStoredName;

    @Column(name = "quote_file_name", length = 255)
    private String quoteFileName;

    @Column(name = "quote_stored_name", length = 255)
    private String quoteStoredName;

    @Column(name = "approval_status", nullable = false, length = 24)
    private String approvalStatus = "DRAFT"; // DRAFT / PENDING / APPROVED / REJECTED

    @Column(name = "approver_name", length = 64)
    private String approverName;

    @Column(name = "approve_opinion", length = 512)
    private String approveOpinion;

    @Column(name = "approve_time")
    private LocalDateTime approveTime;

    @Column(name = "bid_result", nullable = false, length = 24)
    private String bidResult = "NONE"; // NONE / WON / LOST / FAILED / INVALID

    @Column(name = "summary_text", length = 1000)
    private String summaryText;

    @Column(name = "summary_file_name", length = 255)
    private String summaryFileName;

    @Column(name = "summary_stored_name", length = 255)
    private String summaryStoredName;

    @Column(name = "creator_name", length = 64)
    private String creatorName;
}
