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

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "con_approval_node")
public class ContractApprovalNode {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @JsonIgnore
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "contract_id", nullable = false)
    private Contract contract;

    @Column(name = "round_no", nullable = false)
    private Integer roundNo = 1;

    @Column(name = "level_order", nullable = false)
    private Integer levelOrder;

    @Column(name = "level_name", nullable = false, length = 32)
    private String levelName;

    @Column(name = "approver_username", nullable = false, length = 64)
    private String approverUsername;

    @Column(name = "approver_name", nullable = false, length = 64)
    private String approverName;

    @Column(nullable = false, length = 24)
    private String status = "WAITING"; // WAITING / APPROVED / REJECTED

    @Column(length = 512)
    private String opinion;

    @Column(name = "approve_time")
    private LocalDateTime approveTime;
}
