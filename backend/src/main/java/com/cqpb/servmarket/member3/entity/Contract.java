package com.cqpb.servmarket.member3.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.OrderBy;
import jakarta.persistence.Table;
import jakarta.persistence.Version;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Getter
@Setter
@Entity
@Table(name = "con_contract")
public class Contract extends BaseAuditableEntity {

    @Column(name = "contract_no", nullable = false, unique = true, length = 40)
    private String contractNo;

    @Column(name = "project_name", nullable = false, length = 160)
    private String projectName;

    @Column(name = "opp_id")
    private Long oppId;

    @Column(name = "opp_no", length = 40)
    private String oppNo;

    @Column(name = "customer_id")
    private Long customerId;

    @Column(name = "customer_name", nullable = false, length = 128)
    private String customerName;

    @Column(name = "order_rep", length = 64)
    private String orderRep;

    @Column(name = "order_phone", length = 32)
    private String orderPhone;

    @Column(name = "order_addr", length = 255)
    private String orderAddr;

    @Column(name = "order_zip", length = 16)
    private String orderZip;

    @Column(name = "area_name", nullable = false, length = 64)
    private String areaName;

    @Column(name = "handler_dept", nullable = false, length = 64)
    private String handlerDept;

    @Column(name = "handler_name", nullable = false, length = 64)
    private String handlerName;

    @Column(name = "handle_date")
    private LocalDate handleDate;

    @Column(name = "total_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal totalAmount = BigDecimal.ZERO;

    @Column(name = "paid_amount", nullable = false, precision = 14, scale = 2)
    private BigDecimal paidAmount = BigDecimal.ZERO;

    @Column(name = "sign_date")
    private LocalDate signDate;

    @Column(name = "schedule_date")
    private LocalDate scheduleDate;

    @Column(name = "delivery_date")
    private LocalDate deliveryDate;

    @Column(name = "dest_station", length = 128)
    private String destStation;

    @Column(name = "freight_pay", length = 64)
    private String freightPay;

    @Column(name = "pay_method", length = 512)
    private String payMethod;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "attachment_stored_name", length = 255)
    private String attachmentStoredName;

    @Column(length = 512)
    private String remark;

    @Column(name = "approval_status", nullable = false, length = 32)
    private String approvalStatus = "DRAFT"; // DRAFT / PENDING / APPROVED / REJECTED

    @Column(name = "current_level", nullable = false)
    private Integer currentLevel = 0; // 0未提交, 1片区, 2部门, 3公司领导, 4财务总监, 5已审结

    @Column(name = "approval_round", nullable = false)
    private Integer approvalRound = 0;

    @Version
    private Long version = 0L;

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ContractItem> items = new ArrayList<>();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private List<ContractPerfRatio> perfRatios = new ArrayList<>();

    @OneToMany(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @OrderBy("roundNo ASC, levelOrder ASC, id ASC")
    private List<ContractApprovalNode> approvalNodes = new ArrayList<>();

    @OneToOne(mappedBy = "contract", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private ContractExecProgress execProgress;
}
