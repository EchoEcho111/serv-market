package com.cqpb.servmarket.member4.entity;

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
@Table(name = "as_experience")
public class AsExperience extends BaseAuditableEntity {

    @Column(name = "device_type", nullable = false, length = 64)
    private String deviceType; // 高压锅炉给水泵 / 核电辅助给水成套 / 冶金除鳞离心泵 / 海上注水往复泵

    @Column(name = "case_date", nullable = false)
    private LocalDate caseDate = LocalDate.now();

    @Column(name = "case_type", nullable = false, length = 32)
    private String caseType = "机械故障"; // 机械故障 / 密封泄漏 / 振动超标 / 汽蚀诊断 / 电气控制

    @Column(name = "fault_symptom", nullable = false, length = 512)
    private String faultSymptom;

    @Column(name = "solution_detail", nullable = false, length = 2000)
    private String solutionDetail;

    @Column(name = "attachment_name", length = 255)
    private String attachmentName;

    @Column(name = "attachment_stored_name", length = 255)
    private String attachmentStoredName;

    @Column(name = "author_name", length = 64)
    private String authorName;

    @Column(length = 512)
    private String remark;
}
