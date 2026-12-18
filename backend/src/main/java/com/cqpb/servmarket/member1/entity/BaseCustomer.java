package com.cqpb.servmarket.member1.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;

@Getter
@Setter
@Entity
@Table(name = "base_customer")
public class BaseCustomer extends BaseAuditableEntity {

    @Column(name = "customer_code", nullable = false, unique = true, length = 32)
    private String customerCode;

    @Column(name = "customer_name", nullable = false, unique = true, length = 128)
    private String customerName;

    @Column(name = "area_name", length = 64)
    private String areaName;

    @Column(length = 64)
    private String industry;

    @Column(name = "buyer_type", length = 32)
    private String buyerType;

    @Column(name = "order_rep", length = 64)
    private String orderRep;

    @Column(length = 255)
    private String address;

    @Column(length = 32)
    private String phone;

    @Column(name = "credit_level", length = 16)
    private String creditLevel = "A";

    @Column(name = "debt_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal debtAmount = BigDecimal.ZERO;

    @Column(length = 64)
    private String region;

    @Column(name = "invoice_phone", length = 40)
    private String invoicePhone;

    @Column(name = "invoice_addr", length = 255)
    private String invoiceAddr;

    @Column(name = "bank_name", length = 128)
    private String bankName;

    @Column(name = "bank_account", length = 64)
    private String bankAccount;

    @Column(name = "tax_no", length = 64)
    private String taxNo;

    @Column(length = 40)
    private String fax;

    @Column(name = "zip_code", length = 16)
    private String zipCode;

    @Column(length = 512)
    private String remark;
}
