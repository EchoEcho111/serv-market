package com.cqpb.servmarket.member3.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "con_exec_progress")
public class ContractExecProgress {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false, unique = true)
    private Contract contract;

    @Column(name = "design_status", nullable = false, length = 32)
    private String designStatus = "未开始";

    @Column(name = "purchase_status", nullable = false, length = 32)
    private String purchaseStatus = "未开始";

    @Column(name = "production_status", nullable = false, length = 32)
    private String productionStatus = "未开始";

    @Column(name = "manufacture_status", nullable = false, length = 32)
    private String manufactureStatus = "未开始";

    @Column(name = "assembly_status", nullable = false, length = 32)
    private String assemblyStatus = "未开始";

    @Column(name = "ship_status", nullable = false, length = 32)
    private String shipStatus = "未发货";

    @Column(name = "overall_percent", nullable = false)
    private Integer overallPercent = 0;

    @Column(name = "milestone_note", length = 512)
    private String milestoneNote;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt = LocalDateTime.now();
}
