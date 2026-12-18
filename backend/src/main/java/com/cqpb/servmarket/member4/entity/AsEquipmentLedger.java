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
@Table(name = "as_equipment_ledger")
public class AsEquipmentLedger extends BaseAuditableEntity {

    @Column(name = "equipment_no", nullable = false, unique = true, length = 64)
    private String equipmentNo;

    @Column(name = "equipment_name", nullable = false, length = 128)
    private String equipmentName;

    @Column(nullable = false, length = 80)
    private String model;

    @Column(name = "product_type", nullable = false, length = 32)
    private String productType = "单体设备"; // 单体设备 / 设备成套

    @Column(name = "contract_id")
    private Long contractId;

    @Column(name = "contract_no", length = 40)
    private String contractNo;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "manufacture_date")
    private LocalDate manufactureDate;

    @Column(name = "factory_date")
    private LocalDate factoryDate;

    @Column(name = "warranty_expire_date")
    private LocalDate warrantyExpireDate;

    @Column(name = "run_params_json", length = 1000)
    private String runParamsJson;

    @Column(name = "parts_config_json", length = 1500)
    private String partsConfigJson;

    @Column(length = 512)
    private String remark;
}
