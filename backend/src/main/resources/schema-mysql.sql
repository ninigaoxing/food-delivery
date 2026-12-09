-- 校园外卖 · MySQL 建表脚本（可选 profile：mysql）
-- 与 schema.sql（H2）字段一致：金额 BIGINT 分，时间 VARCHAR(19)，软删除 deleted。
-- 说明：MySQL 的 CREATE TABLE IF NOT EXISTS 不会补列，因此本脚本只面向新库；
--       已有 H2 文件库请继续使用默认 profile。
-- 字符集统一 utf8mb4，避免中文与 emoji 乱码。

CREATE TABLE IF NOT EXISTS category (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    name        VARCHAR(50)  NOT NULL,
    icon        VARCHAR(255) NOT NULL DEFAULT '',
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS shop (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    name                 VARCHAR(100)  NOT NULL,
    logo_url             VARCHAR(255)  NOT NULL DEFAULT '',
    category_id          BIGINT        NOT NULL,
    rating               DOUBLE        NOT NULL DEFAULT 0,
    monthly_sales        INT           NOT NULL DEFAULT 0,
    min_order_amount_fen BIGINT        NOT NULL DEFAULT 0,
    delivery_fee_fen     BIGINT        NOT NULL DEFAULT 0,
    delivery_minutes     INT           NOT NULL DEFAULT 30,
    distance_meter       INT           NOT NULL DEFAULT 0,
    announcement         VARCHAR(500)  NOT NULL DEFAULT '',
    tags                 VARCHAR(255)  NOT NULL DEFAULT '',
    services             VARCHAR(255)  NOT NULL DEFAULT '',
    promotions           VARCHAR(255)  NOT NULL DEFAULT '',
    status               VARCHAR(20)   NOT NULL DEFAULT 'OPEN',
    create_time          DATETIME,
    update_time          DATETIME,
    deleted              INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS dish (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    shop_id            BIGINT       NOT NULL,
    group_name         VARCHAR(50)  NOT NULL DEFAULT '',
    name               VARCHAR(100) NOT NULL,
    description        VARCHAR(255) NOT NULL DEFAULT '',
    image_url          VARCHAR(255) NOT NULL DEFAULT '',
    price_fen          BIGINT       NOT NULL DEFAULT 0,
    original_price_fen BIGINT       NOT NULL DEFAULT 0,
    monthly_sales      INT          NOT NULL DEFAULT 0,
    praise_rate        INT          NOT NULL DEFAULT 100,
    sold_out           TINYINT(1)   NOT NULL DEFAULT 0,
    stock              INT          NOT NULL DEFAULT 0,
    create_time        DATETIME,
    update_time        DATETIME,
    deleted            INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS promotion (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    title       VARCHAR(100) NOT NULL,
    subtitle    VARCHAR(255) NOT NULL DEFAULT '',
    tag_text    VARCHAR(50)  NOT NULL DEFAULT '',
    button_text VARCHAR(50)  NOT NULL DEFAULT '',
    claimed     TINYINT(1)   NOT NULL DEFAULT 0,
    end_time    VARCHAR(19)  NOT NULL DEFAULT '',
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS flash_sale (
    id                 BIGINT AUTO_INCREMENT PRIMARY KEY,
    shop_id            BIGINT       NOT NULL,
    shop_name          VARCHAR(100) NOT NULL DEFAULT '',
    dish_name          VARCHAR(100) NOT NULL DEFAULT '',
    image_url          VARCHAR(255) NOT NULL DEFAULT '',
    price_fen          BIGINT       NOT NULL DEFAULT 0,
    original_price_fen BIGINT       NOT NULL DEFAULT 0,
    end_time           VARCHAR(19)  NOT NULL DEFAULT '',
    create_time        DATETIME,
    update_time        DATETIME,
    deleted            INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS coupon (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id       BIGINT       NOT NULL,
    name          VARCHAR(100) NOT NULL,
    threshold_fen BIGINT       NOT NULL DEFAULT 0,
    discount_fen  BIGINT       NOT NULL DEFAULT 0,
    expire_time   VARCHAR(19)  NOT NULL DEFAULT '',
    create_time   DATETIME,
    update_time   DATETIME,
    deleted       INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS users (
    id            BIGINT AUTO_INCREMENT PRIMARY KEY,
    username      VARCHAR(50)  NOT NULL DEFAULT '',
    password_hash VARCHAR(100) NOT NULL DEFAULT '',
    nickname      VARCHAR(50)  NOT NULL,
    avatar_url    VARCHAR(255) NOT NULL DEFAULT '',
    phone         VARCHAR(20)  NOT NULL DEFAULT '',
    create_time   DATETIME,
    update_time   DATETIME,
    deleted       INT NOT NULL DEFAULT 0,
    KEY idx_users_username (username)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS address (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT       NOT NULL,
    receiver    VARCHAR(50)  NOT NULL,
    phone       VARCHAR(20)  NOT NULL,
    campus      VARCHAR(100) NOT NULL DEFAULT '',
    building    VARCHAR(100) NOT NULL DEFAULT '',
    detail      VARCHAR(255) NOT NULL DEFAULT '',
    tag         VARCHAR(20)  NOT NULL DEFAULT '其他',
    is_default  TINYINT(1)   NOT NULL DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS cart (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id     BIGINT NOT NULL,
    shop_id     BIGINT NOT NULL DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS cart_item (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    cart_id     BIGINT NOT NULL,
    dish_id     BIGINT NOT NULL,
    quantity    INT    NOT NULL DEFAULT 1,
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS orders (
    id                   BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_no             VARCHAR(32)  NOT NULL,
    user_id              BIGINT       NOT NULL,
    shop_id              BIGINT       NOT NULL,
    shop_name            VARCHAR(100) NOT NULL DEFAULT '',
    logo_url             VARCHAR(255) NOT NULL DEFAULT '',
    status               VARCHAR(20)  NOT NULL DEFAULT 'PENDING_PAY',
    goods_amount_fen     BIGINT       NOT NULL DEFAULT 0,
    delivery_fee_fen     BIGINT       NOT NULL DEFAULT 0,
    discount_fen         BIGINT       NOT NULL DEFAULT 0,
    pay_amount_fen       BIGINT       NOT NULL DEFAULT 0,
    pay_method           VARCHAR(20)  NOT NULL DEFAULT '微信支付',
    order_time           VARCHAR(19)  NOT NULL DEFAULT '',
    expect_delivery_time VARCHAR(19)  NOT NULL DEFAULT '',
    remark               VARCHAR(100) NOT NULL DEFAULT '',
    receiver             VARCHAR(50)  NOT NULL DEFAULT '',
    phone                VARCHAR(20)  NOT NULL DEFAULT '',
    campus               VARCHAR(100) NOT NULL DEFAULT '',
    building             VARCHAR(100) NOT NULL DEFAULT '',
    detail               VARCHAR(255) NOT NULL DEFAULT '',
    address_tag          VARCHAR(20)  NOT NULL DEFAULT '',
    rider_name           VARCHAR(50),
    rider_phone          VARCHAR(20),
    rider_avatar         VARCHAR(255),
    create_time          DATETIME,
    update_time          DATETIME,
    deleted              INT NOT NULL DEFAULT 0,
    UNIQUE KEY uk_orders_order_no (order_no)
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS order_item (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT       NOT NULL,
    dish_id     BIGINT       NOT NULL,
    dish_name   VARCHAR(100) NOT NULL DEFAULT '',
    image_url   VARCHAR(255) NOT NULL DEFAULT '',
    price_fen   BIGINT       NOT NULL DEFAULT 0,
    quantity    INT          NOT NULL DEFAULT 1,
    spec_text   VARCHAR(255) NOT NULL DEFAULT '',
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;

CREATE TABLE IF NOT EXISTS order_timeline (
    id          BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_id    BIGINT      NOT NULL,
    node_status VARCHAR(30) NOT NULL,
    title       VARCHAR(50) NOT NULL DEFAULT '',
    node_time   VARCHAR(19),
    sort_no     INT         NOT NULL DEFAULT 0,
    create_time DATETIME,
    update_time DATETIME,
    deleted     INT NOT NULL DEFAULT 0
) ENGINE = InnoDB DEFAULT CHARSET = utf8mb4 COLLATE = utf8mb4_general_ci;
