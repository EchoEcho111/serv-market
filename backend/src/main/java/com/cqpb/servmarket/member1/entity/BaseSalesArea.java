package com.cqpb.servmarket.member1.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "base_sales_area")
public class BaseSalesArea extends BaseAuditableEntity {

    @Column(name = "area_code", nullable = false, unique = true, length = 32)
    private String areaCode;

    @Column(name = "area_name", nullable = false, unique = true, length = 64)
    private String areaName;

    @Column(name = "parent_dept", nullable = false, length = 32)
    private String parentDept = "销售处"; // 销售处 / 成套处 / 外贸处

    @Column(name = "leader_name", length = 64)
    private String leaderName;

    @Column(length = 255)
    private String remark;
}
