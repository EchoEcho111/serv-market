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
@Table(name = "sales_visit")
public class SalesVisit extends BaseAuditableEntity {

    @Column(name = "visit_no", nullable = false, unique = true, length = 40)
    private String visitNo;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(length = 64)
    private String industry;

    @Column(length = 255)
    private String address;

    @Column(length = 64)
    private String region;

    @Column(nullable = false, length = 32)
    private String status = "已接待";

    @Column(name = "visit_date", nullable = false)
    private LocalDate visitDate = LocalDate.now();

    @Column(name = "liaison_name", length = 64)
    private String liaisonName;

    @Column(name = "liaison_dept", length = 64)
    private String liaisonDept;

    @Column(name = "visit_matter", length = 512)
    private String visitMatter;

    @Column(length = 512)
    private String remark;
}
