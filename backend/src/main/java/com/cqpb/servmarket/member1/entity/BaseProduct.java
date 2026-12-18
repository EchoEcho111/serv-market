package com.cqpb.servmarket.member1.entity;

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
@Table(name = "base_product")
public class BaseProduct extends BaseAuditableEntity {

    @Column(name = "product_code", nullable = false, unique = true, length = 40)
    private String productCode;

    @Column(name = "product_type", nullable = false, length = 32)
    private String productType = "单体设备"; // 单体设备 / 备品备件 / 设备成套

    @Column(name = "product_name", nullable = false, length = 128)
    private String productName;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "spec_params", length = 512)
    private String specParams;

    @Column(length = 128)
    private String dimensions;

    @Column(name = "ref_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal refPrice = BigDecimal.ZERO;

    @Column(length = 64)
    private String weight;

    @Column(name = "delivery_cycle", length = 64)
    private String deliveryCycle;

    @Column(name = "attachments_json", length = 2000)
    private String attachmentsJson = "[]";

    @Column(length = 512)
    private String remark;
}
