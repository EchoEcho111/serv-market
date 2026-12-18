package com.cqpb.servmarket.member1.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDate;
import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "oa_weekly_report")
public class OaWeeklyReport extends BaseAuditableEntity {

    @Column(nullable = false, length = 64)
    private String username;

    @Column(name = "real_name", nullable = false, length = 64)
    private String realName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(name = "report_date", nullable = false)
    private LocalDate reportDate = LocalDate.now();

    @Column(name = "report_title", nullable = false, length = 160)
    private String reportTitle;

    @Column(name = "this_week_summary", nullable = false, length = 2000)
    private String thisWeekSummary;

    @Column(name = "next_week_plan", nullable = false, length = 2000)
    private String nextWeekPlan;

    @Column(length = 512)
    private String remark;

    @Column(nullable = false, length = 24)
    private String status = "DRAFT"; // DRAFT / SUBMITTED

    @Column(name = "leader_comment", length = 512)
    private String leaderComment;

    @Column(name = "reviewed_by", length = 64)
    private String reviewedBy;

    @Column(name = "reviewed_at")
    private LocalDateTime reviewedAt;
}
