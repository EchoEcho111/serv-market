package com.cqpb.servmarket.member4.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "iot_analysis_model")
public class IotAnalysisModel extends BaseAuditableEntity {

    @Column(name = "model_name", nullable = false, length = 128)
    private String modelName;

    @Column(name = "classify_type", nullable = false, length = 24)
    private String classifyType = "BY_DEVICE"; // BY_DEVICE / BY_CUSTOMER

    @Column(name = "group_name", nullable = false, length = 64)
    private String groupName;

    @Column(name = "bound_point_codes", nullable = false, length = 512)
    private String boundPointCodes;

    @Column(length = 255)
    private String description;
}
