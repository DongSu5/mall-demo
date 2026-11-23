-- ============================================================
-- P0 并发正确性迁移脚本（仅需对已存在的数据库执行一次）
-- 用途：给 payment 表增加「成功支付流水唯一」约束，防止并发重复支付。
-- 用法：mysql -u root -p mall < docs/database/migration_p0_concurrency.sql
-- 说明：新库无需执行，schema.sql 的 CREATE TABLE 已包含该约束。
-- ============================================================

USE mall;

-- 生成列 success_flag：SUCCESS 时取值 'SUCCESS'，否则 NULL。
-- InnoDB 唯一索引允许多个 NULL，因此失败流水不受限，同一订单最多一条成功流水。
ALTER TABLE payment
    ADD COLUMN success_flag VARCHAR(20) GENERATED ALWAYS AS
        (CASE WHEN status = 'SUCCESS' THEN 'SUCCESS' ELSE NULL END) STORED,
    ADD UNIQUE KEY uk_order_success (order_no, success_flag);
