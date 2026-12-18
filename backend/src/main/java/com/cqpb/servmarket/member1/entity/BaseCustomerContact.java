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
@Table(name = "base_customer_contact")
public class BaseCustomerContact extends BaseAuditableEntity {

    @Column(name = "customer_id", nullable = false)
    private Long customerId;

    @Column(name = "contact_code", nullable = false, length = 32)
    private String contactCode;

    @Column(nullable = false, length = 64)
    private String name;

    @Column(length = 8)
    private String gender = "男";

    private LocalDate birthday;

    @Column(length = 64)
    private String title;

    @Column(length = 40)
    private String phone;

    @Column(name = "direct_leader", length = 64)
    private String directLeader;

    @Column(name = "duty_role", nullable = false, length = 32)
    private String dutyRole = "部门主管"; // 决策者 / 部门主管 / 普通员工

    @Column(name = "is_primary", nullable = false)
    private Boolean primaryContact = false;

    @Column(length = 255)
    private String remark;
}
