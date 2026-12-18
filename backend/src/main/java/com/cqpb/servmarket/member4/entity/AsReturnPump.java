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
@Table(name = "as_return_pump")
public class AsReturnPump extends BaseAuditableEntity {

    @Column(name = "contract_no", nullable = false, length = 40)
    private String contractNo;

    @Column(name = "contract_name", nullable = false, length = 160)
    private String contractName;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "pump_name", nullable = false, length = 128)
    private String pumpName;

    @Column(name = "pump_model", nullable = false, length = 80)
    private String pumpModel;

    @Column(name = "return_time", nullable = false)
    private LocalDate returnTime = LocalDate.now();

    @Column(name = "repair_type", nullable = false, length = 24)
    private String repairType = "三包"; // 三包 / 有偿

    @Column(name = "plan_info", length = 512)
    private String planInfo;

    @Column(name = "assembly_time")
    private LocalDate assemblyTime;

    @Column(name = "expected_ship_time")
    private LocalDate expectedShipTime;

    @Column(name = "progress_stage", nullable = false, length = 40)
    private String progressStage = "拆解检测"; // 返厂入库 / 拆解检测 / 配件领料 / 扣套总装 / 水压试验 / 待发货

    @Column(name = "progress_percent", nullable = false)
    private Integer progressPercent = 25;

    @Column(name = "parts_file_name", length = 255)
    private String partsFileName;

    @Column(name = "teardown_file_name", length = 255)
    private String teardownFileName;

    @Column(length = 512)
    private String remark;
}
