package com.cqpb.servmarket.member4.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Index;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "iot_telemetry", indexes = {
        @Index(name = "idx_iot_tel_point_time", columnList = "point_code,collect_time")
})
public class IotTelemetry extends BaseAuditableEntity {

    @Column(name = "point_code", nullable = false, length = 64)
    private String pointCode;

    @Column(name = "collect_time", nullable = false)
    private LocalDateTime collectTime = LocalDateTime.now();

    @Column(name = "raw_value", nullable = false, precision = 14, scale = 3)
    private BigDecimal rawValue;

    @Column(name = "calc_value", nullable = false, precision = 14, scale = 3)
    private BigDecimal calcValue;

    @Column(name = "source_type", nullable = false, length = 16)
    private String sourceType = "AUTO"; // AUTO / MANUAL
}
