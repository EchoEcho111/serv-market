package com.cqpb.servmarket.member3.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;

@Getter
@Setter
@Entity
@Table(name = "ar_receipt")
public class ArReceipt extends BaseAuditableEntity {

    @Column(name = "receipt_no", nullable = false, unique = true, length = 40)
    private String receiptNo;

    @Column(name = "contract_id", nullable = false)
    private Long contractId;

    @Column(name = "contract_no", nullable = false, length = 40)
    private String contractNo;

    @Column(name = "contract_name", length = 160)
    private String contractName;

    @Column(name = "customer_name", length = 128)
    private String customerName;

    @Column(name = "receive_date", nullable = false)
    private LocalDate receiveDate;

    @Column(name = "receive_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal receiveAmount;

    @Column(name = "payment_method", length = 32)
    private String paymentMethod = "银行电汇";

    @Column(name = "operator_name", nullable = false, length = 64)
    private String operatorName;

    @Column(name = "alloc_summary", length = 512)
    private String allocSummary;

    @Column(name = "alloc_detail_json", length = 2000)
    private String allocDetailJson;

    @Column(length = 512)
    private String remark;
}
