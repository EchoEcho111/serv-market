package com.cqpb.servmarket.member2.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "sales_quote_competitor")
public class SalesQuoteCompetitor {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "quote_id", nullable = false)
    private SalesQuote quote;

    @Column(name = "competitor_name", nullable = false, length = 128)
    private String competitorName;

    @Column(name = "competitor_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal competitorPrice = BigDecimal.ZERO;

    @Column(length = 255)
    private String remark;
}
