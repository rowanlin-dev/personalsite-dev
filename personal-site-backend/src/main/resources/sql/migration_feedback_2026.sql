-- ========================================================
-- 迁移脚本：新增 feedback 表（开源项目反馈）
-- 执行日期：2026-12-23
-- 适用：已存在的 personal_site 库（schema.sql 已同步此表，全新库无需执行）
-- 幂等：IF NOT EXISTS，可重复执行
-- ========================================================

USE personal_site;

CREATE TABLE IF NOT EXISTS feedback
(
    id          INT PRIMARY KEY AUTO_INCREMENT,
    page        VARCHAR(40)  NOT NULL DEFAULT 'default' COMMENT '来源项目 slug，对应反馈页 ?p=',
    type        VARCHAR(20)  NOT NULL DEFAULT 'other'   COMMENT 'issue|feature|question|other',
    title       VARCHAR(100) NOT NULL,
    content     TEXT         NOT NULL,
    contact     VARCHAR(120)          DEFAULT NULL      COMMENT '选填：邮箱/企微/其他',
    ip          VARCHAR(64)           DEFAULT NULL      COMMENT '提交 IP，仅用于排查滥用，不对外展示',
    user_agent  VARCHAR(255)          DEFAULT NULL,
    status      TINYINT(1)   NOT NULL DEFAULT 0         COMMENT '0=待处理 1=已处理',
    create_time DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    INDEX idx_page_time (page, create_time),
    INDEX idx_status (status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
