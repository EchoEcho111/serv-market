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
@Table(name = "inv_stagnant_stub")
public class StagnantItemStub extends BaseAuditableEntity {

    @Column(name = "drawing_no", nullable = false, unique = true, length = 64)
    private String drawingNo;

    @Column(nullable = false, length = 128)
    private String name;

    @Column(nullable = false, length = 64)
    private String model;

    @Column(name = "product_category", nullable = false, length = 64)
    private String productCategory;

    @Column(length = 64)
    private String material;

    @Column(name = "stock_age_days")
    private Integer stockAgeDays = 180;

    @Column(name = "stagnant_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal stagnantPrice = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String status = "LOCKED"; // AVAILABLE / LOCKED / USED

    @Column(name = "contract_no", length = 40)
    private String contractNo;
}
