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
@Table(name = "iot_alarm_log")
public class IotAlarmLog extends BaseAuditableEntity {

    @Column(name = "point_code", nullable = false, length = 64)
    private String pointCode;

    @Column(name = "meter_name", nullable = false, length = 128)
    private String meterName;

    @Column(name = "equipment_no", nullable = false, length = 64)
    private String equipmentNo;

    @Column(name = "alarm_value", nullable = false, precision = 14, scale = 3)
    private BigDecimal alarmValue;

    @Column(name = "threshold_desc", nullable = false, length = 128)
    private String thresholdDesc;

    @Column(nullable = false, length = 16)
    private String severity = "CRITICAL"; // WARN / CRITICAL

    @Column(name = "alarm_time", nullable = false)
    private LocalDateTime alarmTime = LocalDateTime.now();

    @Column(name = "ack_status", nullable = false, length = 16)
    private String ackStatus = "UNACKED"; // UNACKED / ACKED

    @Column(name = "ack_by", length = 64)
    private String ackBy;

    @Column(name = "ack_time")
    private LocalDateTime ackTime;
}
