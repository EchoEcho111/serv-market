package com.cqpb.servmarket.member3.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "con_perf_ratio")
public class ContractPerfRatio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Column(name = "leader_name", nullable = false, length = 64)
    private String leaderName;

    @Column(name = "area_name", nullable = false, length = 64)
    private String areaName;

    @Column(name = "ratio_percent", nullable = false, precision = 5, scale = 2)
    private BigDecimal ratioPercent = BigDecimal.valueOf(100);
}
