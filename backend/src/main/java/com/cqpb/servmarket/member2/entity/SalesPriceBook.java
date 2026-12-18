package com.cqpb.servmarket.member2.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "sales_price_book", uniqueConstraints = {
        @UniqueConstraint(name = "uk_price_dept_code", columnNames = {"dept_code", "product_code"})
})
public class SalesPriceBook extends BaseAuditableEntity {

    @Column(name = "dept_code", nullable = false, length = 32)
    private String deptCode; // 销售处 / 成套处 / 外贸处

    @Column(name = "product_type", nullable = false, length = 32)
    private String productType; // 单泵 / 成套设备 / 备品备件

    @Column(name = "product_code", nullable = false, length = 64)
    private String productCode;

    @Column(name = "product_name", nullable = false, length = 128)
    private String productName;

    @Column(name = "product_model", nullable = false, length = 64)
    private String productModel;

    @Column(length = 16)
    private String unit = "台";

    @Column(name = "base_quantity", nullable = false)
    private Integer baseQuantity = 1;

    @Column(name = "unit_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal unitPrice = BigDecimal.ZERO;

    @Column(name = "spec_desc", length = 255)
    private String specDesc;

    @Column(nullable = false)
    private Boolean effective = true;

    @Column(length = 255)
    private String remark;
}
