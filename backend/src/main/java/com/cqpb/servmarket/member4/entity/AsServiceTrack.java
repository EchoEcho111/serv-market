package com.cqpb.servmarket.member4.entity;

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
@Table(name = "as_service_track")
public class AsServiceTrack extends BaseAuditableEntity {

    @Column(name = "order_id", nullable = false)
    private Long orderId;

    @Column(name = "equipment_no", length = 64)
    private String equipmentNo;

    @Column(name = "handler_name", nullable = false, length = 64)
    private String handlerName;

    @Column(name = "track_time", nullable = false)
    private LocalDateTime trackTime = LocalDateTime.now();

    @Column(name = "fault_reason", nullable = false, length = 512)
    private String faultReason;

    @Column(nullable = false, length = 1000)
    private String solution;

    @Column(name = "replaced_parts", length = 512)
    private String replacedParts;

    // 外供零件质量追溯
    @Column(name = "is_external_part", nullable = false)
    private Boolean externalPart = false;

    @Column(name = "external_vendor", length = 128)
    private String externalVendor;

    @Column(name = "external_model", length = 128)
    private String externalModel;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "attachment_stored_name", length = 255)
    private String attachmentStoredName;
}
