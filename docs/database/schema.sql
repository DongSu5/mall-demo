-- ============================================================
-- 多商家电商平台 数据库初始化脚本
-- 用法：mysql -u root -p < docs/database/schema.sql
-- ============================================================

CREATE DATABASE IF NOT EXISTS mall DEFAULT CHARACTER SET utf8mb4 COLLATE utf8mb4_general_ci;

-- 开发专用账号（root 仅用于初始化，应用使用 mall_user 连接）
CREATE USER IF NOT EXISTS 'mall_user'@'localhost' IDENTIFIED BY 'mall_pass_2024';
CREATE USER IF NOT EXISTS 'mall_user'@'%' IDENTIFIED BY 'mall_pass_2024';
GRANT ALL PRIVILEGES ON mall.* TO 'mall_user'@'localhost';
GRANT ALL PRIVILEGES ON mall.* TO 'mall_user'@'%';
FLUSH PRIVILEGES;

USE mall;

-- ------------------------------------------------------------
-- 用户（买家 / 商家 / 平台管理员共用）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS `user` (
    id          BIGINT       NOT NULL AUTO_INCREMENT COMMENT '主键',
    username    VARCHAR(50)  NOT NULL COMMENT '登录名',
    password    VARCHAR(100) NOT NULL COMMENT 'BCrypt 密码',
    nickname    VARCHAR(50)  DEFAULT NULL COMMENT '昵称',
    phone       VARCHAR(20)  DEFAULT NULL COMMENT '手机号',
    avatar      VARCHAR(255) DEFAULT NULL COMMENT '头像',
    role        VARCHAR(20)  NOT NULL DEFAULT 'BUYER' COMMENT 'BUYER/MERCHANT/ADMIN',
    status      TINYINT      NOT NULL DEFAULT 1 COMMENT '1正常 0禁用',
    deleted     TINYINT      NOT NULL DEFAULT 0 COMMENT '逻辑删除',
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '用户';

-- ------------------------------------------------------------
-- 店铺（一个商家用户一家店）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS store (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL COMMENT '商家用户 id',
    name        VARCHAR(100) NOT NULL COMMENT '店铺名称',
    logo        VARCHAR(255) DEFAULT NULL,
    description VARCHAR(500) DEFAULT NULL,
    status      VARCHAR(20)  NOT NULL DEFAULT 'PENDING' COMMENT 'PENDING/ACTIVE/REJECTED/BANNED',
    reject_reason VARCHAR(255) DEFAULT NULL COMMENT '审核驳回原因',
    deleted     TINYINT      NOT NULL DEFAULT 0,
    created_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_id (user_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '店铺';

-- ------------------------------------------------------------
-- 商品分类（支持两级：parent_id = 0 为一级）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS category (
    id          BIGINT      NOT NULL AUTO_INCREMENT,
    parent_id   BIGINT      NOT NULL DEFAULT 0 COMMENT '父分类，0 表示一级分类',
    name        VARCHAR(50) NOT NULL,
    icon        VARCHAR(255) DEFAULT NULL,
    sort        INT         NOT NULL DEFAULT 0,
    status      TINYINT     NOT NULL DEFAULT 1 COMMENT '1启用 0停用',
    deleted     TINYINT     NOT NULL DEFAULT 0,
    created_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at  DATETIME    NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_parent_id (parent_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品分类';

-- ------------------------------------------------------------
-- 商品
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product (
    id           BIGINT       NOT NULL AUTO_INCREMENT,
    store_id     BIGINT       NOT NULL,
    category_id  BIGINT       NOT NULL,
    name         VARCHAR(200) NOT NULL,
    subtitle     VARCHAR(300) DEFAULT NULL,
    main_image   VARCHAR(255) DEFAULT NULL,
    detail       TEXT         DEFAULT NULL COMMENT '图文详情',
    status       VARCHAR(20)  NOT NULL DEFAULT 'DRAFT' COMMENT 'DRAFT/ON_SALE/OFF_SALE',
    audit_status VARCHAR(20)  NOT NULL DEFAULT 'APPROVED' COMMENT 'PENDING/APPROVED/REJECTED',
    sales        INT          NOT NULL DEFAULT 0 COMMENT '累计销量',
    deleted      TINYINT      NOT NULL DEFAULT 0,
    created_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at   DATETIME     NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_store_id (store_id),
    KEY idx_category_id (category_id),
    KEY idx_status (status),
    KEY idx_name (name)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品';

-- ------------------------------------------------------------
-- 商品 SKU（规格组合，各自独立价格与库存）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS product_sku (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    product_id BIGINT        NOT NULL,
    specs      VARCHAR(500)  NOT NULL DEFAULT '{}' COMMENT '规格 JSON，如 {"颜色":"红","尺码":"L"}',
    price      DECIMAL(10,2) NOT NULL,
    stock      INT           NOT NULL DEFAULT 0,
    image      VARCHAR(255)  DEFAULT NULL,
    deleted    TINYINT       NOT NULL DEFAULT 0,
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_product_id (product_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '商品SKU';

-- ------------------------------------------------------------
-- 购物车
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS cart_item (
    id         BIGINT   NOT NULL AUTO_INCREMENT,
    user_id    BIGINT   NOT NULL,
    product_id BIGINT   NOT NULL,
    sku_id     BIGINT   NOT NULL,
    store_id   BIGINT   NOT NULL,
    quantity   INT      NOT NULL DEFAULT 1,
    checked    TINYINT  NOT NULL DEFAULT 1 COMMENT '1选中 0未选中',
    deleted    TINYINT  NOT NULL DEFAULT 0,
    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_user_sku (user_id, sku_id),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '购物车';

-- ------------------------------------------------------------
-- 订单（按商家拆单：一次结算生成多笔订单，每笔属于一个店铺）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS orders (
    id               BIGINT        NOT NULL AUTO_INCREMENT,
    order_no         VARCHAR(40)   NOT NULL COMMENT '订单号',
    user_id          BIGINT        NOT NULL COMMENT '买家',
    store_id         BIGINT        NOT NULL COMMENT '所属店铺',
    total_amount     DECIMAL(10,2) NOT NULL,
    status           VARCHAR(30)   NOT NULL DEFAULT 'PENDING_PAYMENT'
                     COMMENT 'PENDING_PAYMENT/PENDING_SHIPMENT/PENDING_RECEIPT/COMPLETED/CANCELLED',
    receiver_name    VARCHAR(50)   NOT NULL,
    receiver_phone   VARCHAR(20)   NOT NULL,
    receiver_address VARCHAR(255)  NOT NULL,
    remark           VARCHAR(255)  DEFAULT NULL,
    pay_time         DATETIME      DEFAULT NULL,
    ship_time        DATETIME      DEFAULT NULL,
    receive_time     DATETIME      DEFAULT NULL,
    cancel_time      DATETIME      DEFAULT NULL,
    deleted          TINYINT       NOT NULL DEFAULT 0,
    created_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_no (order_no),
    KEY idx_user_id (user_id),
    KEY idx_store_id (store_id),
    KEY idx_status (status)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单';

-- ------------------------------------------------------------
-- 订单明细（保存商品快照，商品后续改价/删除不影响历史订单）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS order_item (
    id            BIGINT        NOT NULL AUTO_INCREMENT,
    order_id      BIGINT        NOT NULL,
    product_id    BIGINT        NOT NULL,
    sku_id        BIGINT        NOT NULL,
    store_id      BIGINT        NOT NULL,
    product_name  VARCHAR(200)  NOT NULL,
    product_image VARCHAR(255)  DEFAULT NULL,
    specs         VARCHAR(500)  DEFAULT NULL,
    price         DECIMAL(10,2) NOT NULL,
    quantity      INT           NOT NULL,
    subtotal      DECIMAL(10,2) NOT NULL,
    created_at    DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    KEY idx_order_id (order_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '订单明细';

-- ------------------------------------------------------------
-- 支付流水（模拟支付）
-- ------------------------------------------------------------
CREATE TABLE IF NOT EXISTS payment (
    id         BIGINT        NOT NULL AUTO_INCREMENT,
    order_id   BIGINT        NOT NULL,
    order_no   VARCHAR(40)   NOT NULL,
    user_id    BIGINT        NOT NULL,
    amount     DECIMAL(10,2) NOT NULL,
    channel    VARCHAR(20)   NOT NULL DEFAULT 'MOCK',
    status     VARCHAR(20)   NOT NULL COMMENT 'SUCCESS/FAILED',
    pay_time   DATETIME      DEFAULT NULL,
    -- 仅对成功流水做唯一约束：同一订单最多一条 SUCCESS（防重复支付），失败流水可多条
    success_flag VARCHAR(20) GENERATED ALWAYS AS
        (CASE WHEN status = 'SUCCESS' THEN 'SUCCESS' ELSE NULL END) STORED,
    created_at DATETIME      NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE KEY uk_order_success (order_no, success_flag),
    KEY idx_order_id (order_id),
    KEY idx_user_id (user_id)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COMMENT = '支付流水';

-- ------------------------------------------------------------
-- 初始分类数据
-- ------------------------------------------------------------
INSERT INTO category (id, parent_id, name, sort, status)
SELECT * FROM (
    SELECT 1 AS id, 0 AS parent_id, '手机数码' AS name, 1 AS sort, 1 AS status UNION ALL
    SELECT 2, 0, '服饰鞋包', 2, 1 UNION ALL
    SELECT 3, 0, '家居日用', 3, 1 UNION ALL
    SELECT 4, 0, '食品生鲜', 4, 1 UNION ALL
    SELECT 5, 0, '图书文娱', 5, 1 UNION ALL
    SELECT 6, 0, '美妆个护', 6, 1
) t
WHERE NOT EXISTS (SELECT 1 FROM category);
