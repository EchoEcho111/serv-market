package com.cqpb.servmarket.member2.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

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

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "budget_amount", precision = 14, scale = 2)
    private BigDecimal budgetAmount = BigDecimal.ZERO;

    @Column(nullable = false, length = 32)
    private String status = "TRACKING";
}
