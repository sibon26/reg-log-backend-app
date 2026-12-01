-- PlayWonder Toy E-Commerce Baseline Schema (MySQL 8.x)
-- Apply when migrating production deployments away from Hibernate ddl-auto=update.

CREATE TABLE IF NOT EXISTS users (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    full_name VARCHAR(255) NOT NULL,
    email VARCHAR(255) NOT NULL UNIQUE,
    mobile_number VARCHAR(10) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    role VARCHAR(50) NOT NULL DEFAULT 'ROLE_USER',
    is_enabled TINYINT(1) DEFAULT 1,
    default_address VARCHAR(300),
    default_city VARCHAR(80),
    default_pincode VARCHAR(20),
    created_at DATETIME(6),
    updated_at DATETIME(6)
);

CREATE TABLE IF NOT EXISTS categories (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(120) NOT NULL UNIQUE,
    slug VARCHAR(120) UNIQUE,
    description VARCHAR(500),
    icon VARCHAR(50),
    active TINYINT(1) DEFAULT 1
);

CREATE TABLE IF NOT EXISTS toys (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(160) NOT NULL,
    brand VARCHAR(100) NOT NULL,
    category VARCHAR(50) NOT NULL,
    age_group VARCHAR(40) NOT NULL,
    material VARCHAR(120) NOT NULL,
    safety_certified TINYINT(1) NOT NULL DEFAULT 1,
    price DECIMAL(10, 2) NOT NULL,
    mrp DECIMAL(10, 2),
    discount_price DECIMAL(10, 2),
    safety_certification VARCHAR(80) DEFAULT 'BIS IS-9873 / ASTM F963',
    is_featured TINYINT(1) DEFAULT 0,
    stock_quantity INT NOT NULL DEFAULT 50,
    image_url VARCHAR(500),
    description TEXT,
    rating DOUBLE DEFAULT 4.8,
    review_count INT DEFAULT 0,
    created_at DATETIME(6),
    updated_at DATETIME(6)
);

CREATE TABLE IF NOT EXISTS orders (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    order_number VARCHAR(64) NOT NULL UNIQUE,
    user_id BIGINT NOT NULL,
    customer_name VARCHAR(120) NOT NULL,
    customer_email VARCHAR(255) NOT NULL,
    shipping_address VARCHAR(300),
    shipping_city VARCHAR(80),
    shipping_pincode VARCHAR(20),
    shipping_phone VARCHAR(20),
    subtotal DECIMAL(12, 2) NOT NULL,
    discount_amount DECIMAL(12, 2) DEFAULT 0.00,
    coupon_code VARCHAR(50),
    total_amount DECIMAL(12, 2) NOT NULL,
    status VARCHAR(30) NOT NULL DEFAULT 'PENDING',
    payment_status VARCHAR(30) DEFAULT 'PENDING',
    payment_method VARCHAR(30) DEFAULT 'CARD',
    gift_wrap TINYINT(1) DEFAULT 0,
    gift_message VARCHAR(250),
    created_at DATETIME(6),
    updated_at DATETIME(6)
);

CREATE TABLE IF NOT EXISTS wishlist_items (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    toy_id BIGINT NOT NULL,
    created_at DATETIME(6),
    CONSTRAINT uk_wishlist_user_toy UNIQUE (user_id, toy_id),
    CONSTRAINT fk_wishlist_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_wishlist_toy FOREIGN KEY (toy_id) REFERENCES toys (id) ON DELETE CASCADE
);

CREATE TABLE IF NOT EXISTS stock_alerts (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    user_id BIGINT NOT NULL,
    toy_id BIGINT NOT NULL,
    created_at DATETIME(6),
    CONSTRAINT uk_stock_alert_user_toy UNIQUE (user_id, toy_id),
    CONSTRAINT fk_stock_alert_user FOREIGN KEY (user_id) REFERENCES users (id) ON DELETE CASCADE,
    CONSTRAINT fk_stock_alert_toy FOREIGN KEY (toy_id) REFERENCES toys (id) ON DELETE CASCADE
);
