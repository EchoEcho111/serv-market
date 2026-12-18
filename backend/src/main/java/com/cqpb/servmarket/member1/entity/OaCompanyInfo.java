package com.cqpb.servmarket.member1.entity;

import com.cqpb.servmarket.common.entity.BaseAuditableEntity;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.Getter;
import lombok.Setter;

import java.time.LocalDateTime;

@Getter
@Setter
@Entity
@Table(name = "oa_company_info")
public class OaCompanyInfo extends BaseAuditableEntity {

    @Column(nullable = false, length = 160)
    private String title;

    @Column(name = "info_type", nullable = false, length = 32)
    private String infoType = "公司政策"; // 新产品资料 / 培训资料 / 公司政策

    @Column(nullable = false, length = 4000)
    private String content;

    @Column(name = "publisher_name", nullable = false, length = 64)
    private String publisherName;

    @Column(name = "publish_time")
    private LocalDateTime publishTime;

    @Column(nullable = false, length = 24)
    private String status = "PUBLISHED"; // DRAFT / PUBLISHED

    @Column(name = "attachments_json", length = 2000)
    private String attachmentsJson = "[]";

    @Column(name = "view_count", nullable = false)
    private Integer viewCount = 0;
}
