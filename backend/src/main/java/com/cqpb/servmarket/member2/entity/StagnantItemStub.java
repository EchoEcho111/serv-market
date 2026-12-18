package com.cqpb.servmarket.member2.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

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

    @Column(nullable = false)
    private Integer qty = 1;

    @Column(name = "stock_age_days")
    private Integer stockAgeDays = 180;

    // 4.2.5 七项核心技术参数
    @Column(name = "caliber_mm", precision = 10, scale = 2)
    private BigDecimal caliber;

    @Column(name = "motor_power_kw", precision = 10, scale = 2)
    private BigDecimal motorPower;

    @Column(name = "flow_rate_m3h", precision = 10, scale = 2)
    private BigDecimal flowRate;

    @Column(name = "head_lift_m", precision = 10, scale = 2)
    private BigDecimal headLift;

    @Column(name = "filter_material", length = 64)
    private String filterMaterial;

    @Column(name = "inlet_pressure_mpa", precision = 10, scale = 2)
    private BigDecimal inletPressure;

    @Column(name = "outlet_pressure_mpa", precision = 10, scale = 2)
    private BigDecimal outletPressure;

    @Column(name = "original_price", precision = 14, scale = 2)
    private BigDecimal originalPrice = BigDecimal.ZERO;

    @Column(name = "stagnant_price", nullable = false, precision = 14, scale = 2)
    private BigDecimal stagnantPrice = BigDecimal.ZERO;

    @Column(nullable = false, length = 24)
    private String status = "AVAILABLE"; // AVAILABLE / LOCKED / USED

    @Column(name = "locked_by", length = 64)
    private String lockedBy;

    @Column(name = "locked_time")
    private LocalDateTime lockedTime;

    @Column(name = "contract_no", length = 40)
    private String contractNo;

    @Version
    private Long version = 0L;
}
