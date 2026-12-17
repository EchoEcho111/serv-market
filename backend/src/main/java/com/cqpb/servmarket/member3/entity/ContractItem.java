package com.cqpb.servmarket.member3.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "con_contract_item")
public class ContractItem {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Column(name = "item_type", nullable = false, length = 32)
    private String itemType = "标准产品";

    @Column(name = "product_model", nullable = false, length = 64)
    private String productModel;

    @Column(name = "product_category", nullable = false, length = 64)
    private String productCategory;

    @Column(name = "sub_category", length = 64)
    private String subCategory;

    @Column(name = "product_name", nullable = false, length = 128)
    private String productName;

    @Column(nullable = false)
    private Integer quantity = 1;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "is_stagnant", nullable = false)
    private Boolean stagnant = false;

    @Column(name = "stagnant_item_id")
    private Long stagnantItemId;

    @Column(length = 255)
    private String remark;
}
