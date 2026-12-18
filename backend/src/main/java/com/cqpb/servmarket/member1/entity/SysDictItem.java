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
@Table(name = "sys_dict")
public class SysDictItem extends BaseAuditableEntity {

    @Column(name = "dict_type", nullable = false, length = 64)
    private String dictType;

    @Column(name = "dict_label", nullable = false, length = 80)
    private String dictLabel;

    @Column(name = "dict_value", nullable = false, length = 80)
    private String dictValue;

    @Column(name = "sort_order", nullable = false)
    private Integer sortOrder = 1;

    @Column(length = 255)
    private String remark;
}
