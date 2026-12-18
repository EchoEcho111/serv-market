package com.cqpb.servmarket.member4.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "iot_meter_point")
public class IotMeterPoint extends BaseAuditableEntity {

    @Column(name = "space_node_id")
    private Long spaceNodeId;

    @Column(name = "equipment_no", nullable = false, length = 64)
    private String equipmentNo;

    @Column(name = "meter_code", nullable = false, unique = true, length = 64)
    private String meterCode;

    @Column(name = "meter_name", nullable = false, length = 128)
    private String meterName;

    @Column(name = "meter_type", nullable = false, length = 32)
    private String meterType; // 流量 / 压力 / 温度 / 振动 / 电流 / 功率 / 衍生指标

    @Column(name = "point_code", nullable = false, unique = true, length = 64)
    private String pointCode;

    @Column(name = "point_type", nullable = false, length = 16)
    private String pointType = "REAL"; // REAL(实点) / VIRTUAL(虚拟表计公式计算)

    @Column(length = 24)
    private String unit;

    @Column(nullable = false, precision = 10, scale = 4)
    private BigDecimal ratio = BigDecimal.ONE;

    @Column(name = "collect_mode", nullable = false, length = 16)
    private String collectMode = "AUTO"; // AUTO / MANUAL

    @Column(name = "alarm_min", precision = 12, scale = 3)
    private BigDecimal alarmMin;

    @Column(name = "alarm_max", precision = 12, scale = 3)
    private BigDecimal alarmMax;

    @Column(name = "formula_expr", length = 255)
    private String formulaExpr;

    @Column(name = "latest_value", precision = 14, scale = 3)
    private BigDecimal latestValue = BigDecimal.ZERO;

    @Column(name = "latest_time")
    private LocalDateTime latestTime;

    @Column(name = "alarm_active", nullable = false)
    private Boolean alarmActive = false;

    @Column(name = "static_attrs_json", length = 512)
    private String staticAttrsJson;
}
