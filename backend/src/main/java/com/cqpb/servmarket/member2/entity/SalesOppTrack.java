package com.cqpb.servmarket.member2.entity;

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
@Table(name = "sales_opp_track")
public class SalesOppTrack extends BaseAuditableEntity {

    @Column(name = "opp_id", nullable = false)
    private Long oppId;

    @Column(nullable = false, length = 255)
    private String matter;

    @Column(length = 64)
    private String visitor;

    @Column(name = "visit_time", nullable = false)
    private LocalDate visitTime = LocalDate.now();

    @Column(name = "detail_desc", length = 1000)
    private String detailDesc;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "attachment_stored_name", length = 255)
    private String attachmentStoredName;

    @Column(name = "recorder_name", length = 64)
    private String recorderName;
}
