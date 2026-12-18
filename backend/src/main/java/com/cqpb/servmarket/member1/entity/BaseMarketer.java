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
@Table(name = "base_marketer")
public class BaseMarketer extends BaseAuditableEntity {

    @Column(name = "emp_code", nullable = false, unique = true, length = 32)
    private String empCode;

    @Column(length = 64)
    private String username;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(length = 8)
    private String gender = "男";

    private LocalDate birthday;

    @Column(length = 40)
    private String phone;

    @Column(name = "area_id")
    private Long areaId;

    @Column(name = "area_name", nullable = false, length = 64)
    private String areaName;

    @Column(length = 64)
    private String position = "销售代表";
}
