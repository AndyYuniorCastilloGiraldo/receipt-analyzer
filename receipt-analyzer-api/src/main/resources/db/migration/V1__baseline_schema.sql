CREATE TABLE users (
    id BIGINT NOT NULL AUTO_INCREMENT,
    full_name VARCHAR(120) NOT NULL,
    email VARCHAR(254) NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    role VARCHAR(20) NOT NULL DEFAULT 'CLIENTE',
    created_at TIMESTAMP(6) NOT NULL,
    PRIMARY KEY (id),
    CONSTRAINT uk_users_email UNIQUE (email)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE receipts (
    id BIGINT NOT NULL AUTO_INCREMENT,
    store_name VARCHAR(150) NOT NULL,
    purchase_date DATE NULL,
    total DECIMAL(12, 2) NOT NULL,
    currency VARCHAR(3) NOT NULL,
    merchant_tax_id VARCHAR(32) NULL,
    merchant_address VARCHAR(300) NULL,
    purchase_time TIME(6) NULL,
    receipt_number VARCHAR(100) NULL,
    receipt_type VARCHAR(80) NULL,
    subtotal DECIMAL(12, 2) NULL,
    tax_amount DECIMAL(12, 2) NULL,
    discounts DECIMAL(12, 2) NULL,
    tip DECIMAL(12, 2) NULL,
    payment_method VARCHAR(100) NULL,
    observations VARCHAR(500) NULL,
    additional_data TEXT NULL,
    created_at TIMESTAMP(6) NOT NULL,
    user_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_receipts_user_purchase_date (user_id, purchase_date),
    CONSTRAINT fk_receipts_user FOREIGN KEY (user_id) REFERENCES users (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;

CREATE TABLE products (
    id BIGINT NOT NULL AUTO_INCREMENT,
    name VARCHAR(180) NOT NULL,
    quantity DECIMAL(10, 3) NOT NULL,
    unit_price DECIMAL(12, 2) NOT NULL,
    subtotal DECIMAL(12, 2) NOT NULL,
    unit VARCHAR(40) NULL,
    discount DECIMAL(12, 2) NULL,
    tax_amount DECIMAL(12, 2) NULL,
    category VARCHAR(100) NULL,
    additional_data TEXT NULL,
    receipt_id BIGINT NOT NULL,
    PRIMARY KEY (id),
    INDEX idx_products_receipt (receipt_id),
    CONSTRAINT fk_products_receipt FOREIGN KEY (receipt_id) REFERENCES receipts (id)
) ENGINE=InnoDB DEFAULT CHARACTER SET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci;
