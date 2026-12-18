package com.cqpb.servmarket.member2.entity;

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
@Table(name = "sales_opportunity_stub")
public class SalesOpportunityStub extends BaseAuditableEntity {

    @Column(name = "opp_no", nullable = false, unique = true, length = 32)
    private String oppNo;

    @Column(name = "opp_name", nullable = false, length = 128)
    private String oppName;

    @Column(name = "project_name", nullable = false, length = 128)
    private String projectName;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", length = 128)
    private String customerName;

    @Column(name = "is_temp_customer", nullable = false)
    private Boolean tempCustomer = false;

    @Column(length = 40)
    private String stage = "初步接触";

    @Column(length = 64)
    private String industry = "工业制造";

    @Column(name = "area_name", length = 64)
    private String areaName = "西南片区";

    @Column(name = "budget_amount", precision = 14, scale = 2)
    private BigDecimal budgetAmount = BigDecimal.ZERO;

    @Column(name = "opp_date")
    private LocalDate oppDate = LocalDate.now();

    @Column(name = "lead_source", length = 64)
    private String leadSource = "主动拜访";

    @Column(name = "owner_name", length = 64)
    private String ownerName = "刘晓梅";

    @Column(name = "key_contacts_json", length = 2000)
    private String keyContactsJson = "[]";

    @Column(nullable = false, length = 32)
    private String status = "DRAFT"; // DRAFT / SUBMITTED / TRACKING / WON / CLOSED

    @Column(name = "close_reason", length = 512)
    private String closeReason;

    @Column(length = 512)
    private String remark;
}
