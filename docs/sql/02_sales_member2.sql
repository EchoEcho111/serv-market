-- =====================================================================
-- 成员2：售前营销与价格报价管理（MySQL 8.x 建表脚本骨架）
-- 覆盖章节：4.2 销售管理 / 4.4 价格本管理
-- 表前缀：sales_ / inv_
-- =====================================================================

CREATE TABLE IF NOT EXISTS sales_opportunity_stub (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    opp_no VARCHAR(32) NOT NULL UNIQUE COMMENT '销售机会编号',
    opp_name VARCHAR(128) NOT NULL COMMENT '机会名称',
    project_name VARCHAR(128) NOT NULL COMMENT '项目名称',
    customer_id BIGINT COMMENT '正式客户ID（关联base_customer）',
    customer_name VARCHAR(128) COMMENT '客户名称/临时客户名',
    area_name VARCHAR(64) COMMENT '所属片区',
    budget_amount DECIMAL(14,2) DEFAULT 0.00 COMMENT '预算金额（元）',
    status VARCHAR(32) NOT NULL DEFAULT 'TRACKING' COMMENT 'DRAFT/SUBMITTED/TRACKING/WON/CLOSED',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='销售机会表（成员2维护，当前为联调契约结构）';

-- 成员2后续可扩展：sales_price_book、sales_visit、sales_opp_area_rel、
-- sales_opp_assignee、sales_opp_track、inv_stock、inv_stagnant、
-- sales_quote、sales_quote_item、sales_quote_competitor、sales_bid
