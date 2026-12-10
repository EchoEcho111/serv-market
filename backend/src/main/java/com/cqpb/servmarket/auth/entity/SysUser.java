package com.cqpb.servmarket.auth.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
@Entity
@Table(name = "sys_user")
public class SysUser extends BaseAuditableEntity {

    @Column(nullable = false, unique = true, length = 64)
    private String username;

    @JsonIgnore
    @Column(nullable = false, length = 255)
    private String password;

    @Column(name = "real_name", nullable = false, length = 64)
    private String realName;

    @Column(name = "role_code", nullable = false, length = 32)
    private String roleCode;

    @Column(name = "dept_name", length = 64)
    private String deptName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(length = 32)
    private String phone;

    @Column(nullable = false)
    private Boolean enabled = true;
}
