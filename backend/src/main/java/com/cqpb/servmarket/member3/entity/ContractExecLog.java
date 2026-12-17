package com.cqpb.servmarket.member3.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "con_exec_log")
public class ContractExecLog extends BaseAuditableEntity {

    @Column(name = "contract_id", nullable = false)
    private Long contractId;

    @Column(name = "contract_no", nullable = false, length = 40)
    private String contractNo;

    @Column(name = "operator_name", nullable = false, length = 64)
    private String operatorName;

    @Column(name = "stage_snapshot", nullable = false, length = 255)
    private String stageSnapshot;

    @Column(name = "overall_percent", nullable = false)
    private Integer overallPercent;

    @Column(name = "milestone_note", length = 512)
    private String milestoneNote;
}
