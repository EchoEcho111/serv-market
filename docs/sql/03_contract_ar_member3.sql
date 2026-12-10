-- =====================================================================
-- 成员3：合同履约、应收账款与决策分析（MySQL 8.x 完整建表脚本）
-- 覆盖章节：4.3 合同管理 / 4.5 应收账管理 / 架构图顶层决策分析(BI)
-- 表前缀：con_ / ar_
-- =====================================================================

CREATE TABLE IF NOT EXISTS con_contract (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_no VARCHAR(40) NOT NULL UNIQUE COMMENT '合同号',
    project_name VARCHAR(160) NOT NULL COMMENT '项目名称',
    opp_id BIGINT COMMENT '关联销售机会ID',
    opp_no VARCHAR(40) COMMENT '关联销售机会编号',
    customer_id BIGINT COMMENT '订货单位ID',
    customer_name VARCHAR(128) NOT NULL COMMENT '订货单位名称',
    order_rep VARCHAR(64) COMMENT '订货代表',
    order_phone VARCHAR(32) COMMENT '订货电话',
    order_addr VARCHAR(255) COMMENT '订货地址',
    order_zip VARCHAR(16) COMMENT '订货邮编',
    area_name VARCHAR(64) NOT NULL COMMENT '订货片区',
    handler_dept VARCHAR(64) NOT NULL COMMENT '经办部门（销售处/成套处/外贸处）',
    handler_name VARCHAR(64) NOT NULL COMMENT '经办人',
    handle_date DATE COMMENT '经办日期',
    total_amount DECIMAL(14,2) NOT NULL COMMENT '合同总价（元）',
    paid_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '已回款金额（元）',
    sign_date DATE COMMENT '签订日期',
    schedule_date DATE COMMENT '排产日期',
    delivery_date DATE COMMENT '交货日期',
    dest_station VARCHAR(128) COMMENT '货物到站',
    freight_pay VARCHAR(64) COMMENT '运费支付方式',
    pay_method VARCHAR(512) COMMENT '付款方式说明',
    attachment_name VARCHAR(255) COMMENT '合同附件名称',
    remark VARCHAR(512) COMMENT '备注',
    approval_status VARCHAR(32) NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/PENDING/APPROVED/REJECTED',
    current_level INT NOT NULL DEFAULT 0 COMMENT '当前审批层级(0未提交,1片区,2部门,3公司领导,4财务总监,5已完成)',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_con_customer (customer_id),
    INDEX idx_con_area (area_name),
    INDEX idx_con_status (approval_status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售合同主表';

CREATE TABLE IF NOT EXISTS con_contract_item (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL COMMENT '所属合同ID',
    item_type VARCHAR(32) NOT NULL COMMENT '类型（标准/降库）',
    product_model VARCHAR(64) NOT NULL COMMENT '产品型号',
    product_category VARCHAR(64) NOT NULL COMMENT '产品类型（单体设备/成套设备/备品备件）',
    sub_category VARCHAR(64) COMMENT '细分类型',
    product_name VARCHAR(128) NOT NULL COMMENT '产品名称',
    quantity INT NOT NULL DEFAULT 1 COMMENT '数量',
    unit_price DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '单价（元）',
    is_stagnant TINYINT(1) NOT NULL DEFAULT 0 COMMENT '是否已降库呆滞品',
    remark VARCHAR(255) COMMENT '备注',
    INDEX idx_item_contract (contract_id),
    CONSTRAINT fk_item_contract FOREIGN KEY (contract_id) REFERENCES con_contract(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同产品细目表';

CREATE TABLE IF NOT EXISTS con_perf_ratio (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL COMMENT '所属合同ID',
    leader_name VARCHAR(64) NOT NULL COMMENT '负责人',
    area_name VARCHAR(64) NOT NULL COMMENT '所属片区',
    ratio_percent DECIMAL(5,2) NOT NULL COMMENT '占比划分(%)',
    INDEX idx_ratio_contract (contract_id),
    CONSTRAINT fk_ratio_contract FOREIGN KEY (contract_id) REFERENCES con_contract(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同片区负责人业绩占比划分表';

CREATE TABLE IF NOT EXISTS con_approval_node (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL COMMENT '所属合同ID',
    level_order INT NOT NULL COMMENT '审批层级：1片区负责人 2部门负责人 3公司领导 4财务总监',
    level_name VARCHAR(32) NOT NULL COMMENT '审批层级名称',
    approver_username VARCHAR(64) NOT NULL COMMENT '审核人账号',
    approver_name VARCHAR(64) NOT NULL COMMENT '审核人姓名',
    status VARCHAR(24) NOT NULL DEFAULT 'WAITING' COMMENT 'WAITING/APPROVED/REJECTED',
    opinion VARCHAR(512) COMMENT '审批意见',
    approve_time DATETIME COMMENT '审批时间',
    INDEX idx_node_contract_level (contract_id, level_order),
    CONSTRAINT fk_node_contract FOREIGN KEY (contract_id) REFERENCES con_contract(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同四级动态审批节点表';

CREATE TABLE IF NOT EXISTS con_exec_progress (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    contract_id BIGINT NOT NULL UNIQUE COMMENT '所属合同ID',
    design_status VARCHAR(32) NOT NULL DEFAULT '未开始' COMMENT '设计进度',
    production_status VARCHAR(32) NOT NULL DEFAULT '未开始' COMMENT '生产进度',
    purchase_status VARCHAR(32) NOT NULL DEFAULT '未开始' COMMENT '采购进度',
    manufacture_status VARCHAR(32) NOT NULL DEFAULT '未开始' COMMENT '制造进度',
    assembly_status VARCHAR(32) NOT NULL DEFAULT '未开始' COMMENT '装配进度',
    overall_percent INT NOT NULL DEFAULT 0 COMMENT '综合履约进度(0-100)',
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    CONSTRAINT fk_exec_contract FOREIGN KEY (contract_id) REFERENCES con_contract(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='合同执行动态表';

CREATE TABLE IF NOT EXISTS ar_plan (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    ar_no VARCHAR(40) NOT NULL UNIQUE COMMENT '应收账编号',
    contract_id BIGINT NOT NULL COMMENT '所属合同ID',
    stage_no INT NOT NULL COMMENT '付款阶段序号',
    stage_name VARCHAR(64) NOT NULL COMMENT '付款阶段名称（预付款/进度款/发货款/质保金）',
    due_amount DECIMAL(14,2) NOT NULL COMMENT '应付金额（元）',
    paid_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '已付金额（元）',
    due_date DATE NOT NULL COMMENT '计划应付时间',
    actual_pay_date DATE COMMENT '实际结清日期',
    owner_name VARCHAR(64) COMMENT '催款责任人',
    ar_status VARCHAR(24) NOT NULL DEFAULT 'UNPAID' COMMENT 'UNPAID/PARTIAL/PAID/OVERDUE',
    remark VARCHAR(255) COMMENT '备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_ar_contract_due (contract_id, due_date),
    INDEX idx_ar_status (ar_status),
    CONSTRAINT fk_ar_contract FOREIGN KEY (contract_id) REFERENCES con_contract(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应收账计划表（同步合同付款阶段）';

CREATE TABLE IF NOT EXISTS ar_receipt (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    receipt_no VARCHAR(40) NOT NULL UNIQUE COMMENT '收款单号',
    contract_id BIGINT NOT NULL COMMENT '所属合同ID',
    receive_date DATE NOT NULL COMMENT '到款时间',
    receive_amount DECIMAL(14,2) NOT NULL COMMENT '到款金额（元）',
    operator_name VARCHAR(64) NOT NULL COMMENT '录入内勤',
    alloc_summary VARCHAR(512) COMMENT '按应付款时间顺序自动消账明细摘要',
    remark VARCHAR(512) COMMENT '备注',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_receipt_contract (contract_id),
    CONSTRAINT fk_receipt_contract FOREIGN KEY (contract_id) REFERENCES con_contract(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='应收账到款核销流水表';
