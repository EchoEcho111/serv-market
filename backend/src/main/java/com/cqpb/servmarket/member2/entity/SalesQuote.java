package com.cqpb.servmarket.member2.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "sales_quote")
public class SalesQuote extends BaseAuditableEntity {

    @Column(name = "quote_no", nullable = false, unique = true, length = 40)
    private String quoteNo;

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

    @Column(name = "quote_name", nullable = false, length = 160)
    private String quoteName;

    @Column(name = "quote_type", nullable = false, length = 32)
    private String quoteType = "初次报价";

    @Column(name = "dept_code", nullable = false, length = 32)
    private String deptCode = "销售处";

    @Column(name = "tax_rate", nullable = false, precision = 5, scale = 2)
    private BigDecimal taxRate = new BigDecimal("13.00");

    @Column(name = "subtotal_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal subtotalAmount = BigDecimal.ZERO;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "quote_date", nullable = false)
    private LocalDate quoteDate = LocalDate.now();

    @Column(name = "creator_name", length = 64)
    private String creatorName;

    @Column(length = 512)
    private String remark;

    @OneToMany(mappedBy = "quote", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SalesQuoteItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "quote", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<SalesQuoteCompetitor> competitors = new ArrayList<>();
}
