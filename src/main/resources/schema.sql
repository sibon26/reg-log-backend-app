-- ─────────────────────────────────────────────────────────────────────────
-- auth_db – Database Schema
-- Run this file in MySQL to set up the database for the auth application.
-- ─────────────────────────────────────────────────────────────────────────

CREATE DATABASE IF NOT EXISTS auth_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE auth_db;

-- ── Users Table ─────────────────────────────────────────────────────────
CREATE TABLE IF NOT EXISTS users (
    id             BIGINT       NOT NULL AUTO_INCREMENT,
    full_name      VARCHAR(100) NOT NULL,
    email          VARCHAR(255) NOT NULL UNIQUE,
    mobile_number  VARCHAR(10)  NOT NULL UNIQUE,
    password       VARCHAR(255) NOT NULL,   -- BCrypt hash only
    role           VARCHAR(20)  NOT NULL DEFAULT 'ROLE_USER',
    created_at     DATETIME     DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME     DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_users_email         (email),
    INDEX idx_users_mobile_number (mobile_number)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── Auth Sessions Table (server-side JWT sessions) ──────────────────────
CREATE TABLE IF NOT EXISTS auth_sessions (
    id          BIGINT       NOT NULL AUTO_INCREMENT,
    user_id     BIGINT       NOT NULL,
    token_id    VARCHAR(64)  NOT NULL UNIQUE,   -- JWT jti
    created_at  DATETIME     DEFAULT CURRENT_TIMESTAMP,
    expires_at  DATETIME     NOT NULL,
    revoked     TINYINT(1)   DEFAULT 0,
    PRIMARY KEY (id),
    UNIQUE  INDEX idx_session_jti     (token_id),
    INDEX         idx_session_user_id (user_id),
    CONSTRAINT fk_sessions_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── OTP Records Table (hashed OTPs for password reset) ──────────────────
CREATE TABLE IF NOT EXISTS otp_records (
    id                BIGINT       NOT NULL AUTO_INCREMENT,
    email             VARCHAR(255) NOT NULL,
    otp_hash          VARCHAR(64)  NOT NULL,   -- SHA-256 of OTP; never plaintext
    used              TINYINT(1)   DEFAULT 0,
    attempts          INT          DEFAULT 0,
    expires_at        DATETIME     NOT NULL,
    reset_token_hash  VARCHAR(64),              -- SHA-256 of single-use reset token
    reset_expires_at  DATETIME,
    created_at        DATETIME     DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_otp_email   (email),
    INDEX idx_otp_expires (expires_at)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── Toys Table (Toy E-Commerce Store) ─────────────────────────────────
CREATE TABLE IF NOT EXISTS toys (
    id               BIGINT         NOT NULL AUTO_INCREMENT,
    name             VARCHAR(150)   NOT NULL,
    brand            VARCHAR(100)   NOT NULL,
    category         VARCHAR(40)    NOT NULL, -- ACTION_FIGURES, EDUCATIONAL, BOARD_GAMES, PLUSH, RC_VEHICLES, BUILDING_BLOCKS
    age_group        VARCHAR(30)    NOT NULL, -- 0-2 yrs, 3-5 yrs, 6-8 yrs, 9-12 yrs, 12+ yrs
    material         VARCHAR(60)    NOT NULL,
    safety_certified TINYINT(1)     NOT NULL DEFAULT 1,
    price            DECIMAL(10, 2) NOT NULL,
    mrp              DECIMAL(10, 2),
    stock_quantity   INT            NOT NULL DEFAULT 50,
    image_url        VARCHAR(500),
    description      VARCHAR(1000),
    rating           DECIMAL(3, 1)  DEFAULT 4.8,
    review_count     INT            DEFAULT 120,
    created_at       DATETIME       DEFAULT CURRENT_TIMESTAMP,
    updated_at       DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    INDEX idx_toys_category  (category),
    INDEX idx_toys_age_group (age_group),
    INDEX idx_toys_price     (price)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

-- ── Payments Table (Simulated / Demo Payment Gateway) ───────────────────
CREATE TABLE IF NOT EXISTS payments (
    id             BIGINT         NOT NULL AUTO_INCREMENT,
    transaction_id VARCHAR(64)    NOT NULL UNIQUE,
    order_id       VARCHAR(64)    NOT NULL,
    user_id        BIGINT         NOT NULL,
    amount         DECIMAL(12, 2) NOT NULL,
    currency       VARCHAR(10)    NOT NULL DEFAULT 'INR',
    status         VARCHAR(20)    NOT NULL,  -- PENDING, SUCCESS, FAILED
    payment_method VARCHAR(30)    NOT NULL,  -- CARD, UPI, NET_BANKING
    failure_reason VARCHAR(255),
    metadata       VARCHAR(500),
    created_at     DATETIME       DEFAULT CURRENT_TIMESTAMP,
    updated_at     DATETIME       DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    PRIMARY KEY (id),
    UNIQUE INDEX idx_payments_txn_id   (transaction_id),
    INDEX        idx_payments_user_id  (user_id),
    INDEX        idx_payments_order_id (order_id),
    CONSTRAINT fk_payments_user FOREIGN KEY (user_id) REFERENCES users(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;
