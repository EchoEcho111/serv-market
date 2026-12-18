package com.cqpb.servmarket.member1.entity;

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
@Table(name = "oa_itinerary")
public class OaItinerary extends BaseAuditableEntity {

    @Column(nullable = false, length = 64)
    private String username;

    @Column(name = "real_name", nullable = false, length = 64)
    private String realName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "activity_name", nullable = false, length = 160)
    private String activityName;

    @Column(nullable = false, length = 128)
    private String location;

    @Column(name = "plan_time", nullable = false)
    private LocalDate planTime = LocalDate.now();

    @Column(name = "actual_desc", length = 512)
    private String actualDesc;

    @Column(nullable = false, length = 24)
    private String status = "DRAFT"; // DRAFT / SUBMITTED
}
