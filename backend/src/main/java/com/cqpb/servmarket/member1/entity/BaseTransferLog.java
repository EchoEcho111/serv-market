package com.cqpb.servmarket.member1.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "base_transfer_log")
public class BaseTransferLog extends BaseAuditableEntity {

    @Column(name = "marketer_id", nullable = false)
    private Long marketerId;

    @Column(name = "emp_code", length = 32)
    private String empCode;

    @Column(name = "marketer_name", nullable = false, length = 64)
    private String marketerName;

    @Column(name = "from_area_name", nullable = false, length = 64)
    private String fromAreaName;

    @Column(name = "to_area_name", nullable = false, length = 64)
    private String toAreaName;

    @Column(name = "transfer_time", nullable = false)
    private LocalDateTime transferTime = LocalDateTime.now();

    @Column(name = "operator_name", nullable = false, length = 64)
    private String operatorName;

    @Column(length = 255)
    private String reason;
}
