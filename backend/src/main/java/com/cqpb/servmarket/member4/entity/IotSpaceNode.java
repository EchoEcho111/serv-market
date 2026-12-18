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
@Table(name = "iot_space_node")
public class IotSpaceNode extends BaseAuditableEntity {

    @Column(name = "parent_id")
    private Long parentId;

    @Column(name = "node_type", nullable = false, length = 24)
    private String nodeType; // COMPANY / AREA / DEVICE / METER

    @Column(name = "node_name", nullable = false, length = 128)
    private String nodeName;

    @Column(name = "node_code", nullable = false, unique = true, length = 64)
    private String nodeCode;

    @Column(name = "equipment_no", length = 64)
    private String equipmentNo;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 1;
}
