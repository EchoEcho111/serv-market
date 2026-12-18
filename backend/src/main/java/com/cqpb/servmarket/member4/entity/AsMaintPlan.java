package com.cqpb.servmarket.member4.entity;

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
@Table(name = "as_maint_plan")
public class AsMaintPlan extends BaseAuditableEntity {

    @Column(name = "plan_scope", nullable = false, length = 24)
    private String planScope = "EQUIPMENT"; // CATEGORY(设备大类-每类仅限1套) / EQUIPMENT(单台具体设备)

    @Column(name = "product_category", nullable = false, length = 64)
    private String productCategory; // 高压锅炉给水泵 / 冶金除鳞离心泵 / 核电辅助给水成套 / 海上注水往复泵

    @Column(name = "equipment_id")
    private Long equipmentId;

    @Column(name = "equipment_no", length = 64)
    private String equipmentNo;

    @Column(name = "equipment_name", length = 128)
    private String equipmentName;

    @Column(name = "maint_cycle_days", nullable = false)
    private Integer maintCycleDays = 90;

    @Column(name = "maint_items", nullable = false, length = 1000)
    private String maintItems;

    @Column(length = 512)
    private String precautions;

    @Column(name = "parts_list", length = 512)
    private String partsList;

    @Column(name = "next_due_date", nullable = false)
    private LocalDate nextDueDate = LocalDate.now().plusDays(30);

    @Column(name = "due_alert_status", nullable = false, length = 24)
    private String dueAlertStatus = "NORMAL"; // NORMAL / DUE_SOON / OVERDUE

    @Column(name = "is_active", nullable = false)
    private Boolean active = true;
}
