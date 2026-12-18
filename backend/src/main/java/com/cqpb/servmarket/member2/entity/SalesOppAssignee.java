package com.cqpb.servmarket.member2.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "sales_opp_assignee", uniqueConstraints = {
        @UniqueConstraint(name = "uk_opp_assignee", columnNames = {"opp_id", "username"})
})
public class SalesOppAssignee {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "opp_id", nullable = false)
    private Long oppId;

    @Column(nullable = false, length = 64)
    private String username;

    @Column(name = "real_name", nullable = false, length = 64)
    private String realName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "assigned_by", length = 64)
    private String assignedBy;

    @Column(name = "assigned_time")
    private LocalDateTime assignedTime = LocalDateTime.now();
}
