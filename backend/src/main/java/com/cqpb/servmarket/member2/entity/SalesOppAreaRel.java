package com.cqpb.servmarket.member2.entity;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "sales_opp_area_rel", uniqueConstraints = {
        @UniqueConstraint(name = "uk_opp_area", columnNames = {"opp_id", "area_name"})
})
public class SalesOppAreaRel {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "opp_id", nullable = false)
    private Long oppId;

    @Column(name = "area_name", nullable = false, length = 64)
    private String areaName;

    @Column(name = "is_origin", nullable = false)
    private Boolean originArea = false;

    @Column(name = "shared_by", length = 64)
    private String sharedBy;

    @Column(name = "shared_time")
    private LocalDateTime sharedTime = LocalDateTime.now();
}
