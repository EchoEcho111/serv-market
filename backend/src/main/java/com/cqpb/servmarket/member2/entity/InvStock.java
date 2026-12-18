package com.cqpb.servmarket.member2.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "inv_stock")
public class InvStock extends BaseAuditableEntity {

    @Column(name = "item_code", nullable = false, unique = true, length = 64)
    private String itemCode;

    @Column(name = "drawing_no", length = 64)
    private String drawingNo;

    @Column(name = "item_name", nullable = false, length = 128)
    private String itemName;

    @Column(nullable = false, length = 64)
    private String model;

    @Column(name = "item_category", nullable = false, length = 32)
    private String itemCategory; // 成品 / 零件

    @Column(length = 64)
    private String warehouse = "重泵一车间成品库";

    @Column(name = "stock_qty", nullable = false)
    private Integer stockQty = 0;

    @Column(name = "reserved_qty", nullable = false)
    private Integer reservedQty = 0;

    @Column(length = 16)
    private String unit = "台";

    @Column(name = "expected_delivery_date")
    private LocalDate expectedDeliveryDate;

    @Column(length = 255)
    private String remark;
}
