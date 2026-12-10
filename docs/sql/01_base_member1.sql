-- =====================================================================
-- 成员1：基础信息与企业协同管理（MySQL 8.x 建表脚本骨架）
-- 覆盖章节：4.1 基本信息管理 / 4.7 公司信息发布 / 4.8 日常管理 / 系统RBAC
-- 表前缀：sys_ / base_ / oa_
-- =====================================================================

CREATE TABLE IF NOT EXISTS sys_user (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    username VARCHAR(64) NOT NULL UNIQUE COMMENT '登录账号',
    password VARCHAR(255) NOT NULL COMMENT 'BCrypt密文密码',
    real_name VARCHAR(64) NOT NULL COMMENT '姓名',
    role_code VARCHAR(32) NOT NULL COMMENT '角色编码：ADMIN/AREA_MGR/DEPT_MGR/EXEC_LEAD/CFO/SALES_CLERK/SALES/AFTERSALES',
    dept_name VARCHAR(64) COMMENT '所属部门（销售处/成套处/外贸处/售后部/财务部）',
    area_name VARCHAR(64) COMMENT '所属片区',
    phone VARCHAR(32) COMMENT '联系电话',
    enabled TINYINT(1) NOT NULL DEFAULT 1,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='系统用户与角色表';

CREATE TABLE IF NOT EXISTS base_customer (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    customer_code VARCHAR(32) NOT NULL UNIQUE COMMENT '客户编号',
    customer_name VARCHAR(128) NOT NULL UNIQUE COMMENT '单位名称（唯一性校验）',
    area_name VARCHAR(64) COMMENT '所属片区',
    industry VARCHAR(64) COMMENT '所属行业',
    buyer_type VARCHAR(32) COMMENT '买方属性',
    order_rep VARCHAR(64) COMMENT '订货代表',
    address VARCHAR(255) COMMENT '公司地址',
    phone VARCHAR(32) COMMENT '联系电话',
    credit_level VARCHAR(16) DEFAULT 'A' COMMENT '信用等级',
    debt_amount DECIMAL(14,2) NOT NULL DEFAULT 0.00 COMMENT '当前欠款金额（元）',
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户档案主表（成员1维护）';

-- 成员1后续可扩展：base_customer_contact、base_sales_area、base_marketer、
-- base_transfer_log、base_product、oa_company_info、oa_itinerary、oa_weekly_report
