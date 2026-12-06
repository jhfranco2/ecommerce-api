-- Migración inicial del esquema de comercio electrónico.
-- Requiere MySQL 8.0.16 o posterior y un esquema vacío.

CREATE TABLE users (
    user_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(254) NOT NULL UNIQUE,
    password_hash VARCHAR(255) NOT NULL,
    role_name ENUM('CUSTOMER', 'ADMIN') NOT NULL DEFAULT 'CUSTOMER',
    active BOOLEAN NOT NULL DEFAULT TRUE CHECK (active IN (0, 1)),
    created_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6)
) ENGINE=InnoDB;

CREATE TABLE products (
    product_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    sku VARCHAR(64) NOT NULL UNIQUE,
    name VARCHAR(150) NOT NULL,
    description TEXT,
    current_price DECIMAL(14,2) NOT NULL CHECK (current_price >= 0),
    active BOOLEAN NOT NULL DEFAULT TRUE CHECK (active IN (0, 1)),
    INDEX ix_products_name (name),
    INDEX ix_products_price (current_price)
) ENGINE=InnoDB;

CREATE TABLE inventory (
    product_id BIGINT PRIMARY KEY,
    available_stock INT NOT NULL DEFAULT 0 CHECK (available_stock >= 0),
    FOREIGN KEY (product_id) REFERENCES products (product_id)
) ENGINE=InnoDB;

-- Cada producto nuevo comienza con cero unidades disponibles.
CREATE TRIGGER trg_products_create_inventory
AFTER INSERT ON products FOR EACH ROW
INSERT INTO inventory (product_id) VALUES (NEW.product_id);

CREATE TABLE promotion_windows (
    promotion_window_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    name VARCHAR(120) NOT NULL,
    starts_at DATETIME(6) NOT NULL,
    ends_at DATETIME(6) NOT NULL,
    standard_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 10,
    random_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 50,
    frequent_customer_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 5,
    CHECK (ends_at > starts_at),
    CHECK (standard_discount_pct >= 0 AND random_discount_pct >= 0 AND frequent_customer_discount_pct >= 0),
    CHECK (standard_discount_pct + frequent_customer_discount_pct <= 100),
    CHECK (random_discount_pct + frequent_customer_discount_pct <= 100),
    INDEX ix_promotion_windows_dates (starts_at, ends_at)
) ENGINE=InnoDB;

CREATE TABLE orders (
    order_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT NOT NULL,
    promotion_window_id BIGINT,
    placed_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    order_type ENUM('STANDARD', 'RANDOM') NOT NULL DEFAULT 'STANDARD',
    subtotal DECIMAL(14,2) NOT NULL CHECK (subtotal >= 0),
    applied_base_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 0,
    applied_frequent_discount_pct DECIMAL(5,2) NOT NULL DEFAULT 0,
    discount_amount DECIMAL(14,2) GENERATED ALWAYS AS
        (ROUND(subtotal * (applied_base_discount_pct + applied_frequent_discount_pct) / 100, 2)) STORED,
    total DECIMAL(14,2) GENERATED ALWAYS AS (subtotal - discount_amount) STORED,
    CHECK (applied_base_discount_pct >= 0 AND applied_frequent_discount_pct >= 0
           AND applied_base_discount_pct + applied_frequent_discount_pct <= 100),
    CHECK (promotion_window_id IS NOT NULL OR (applied_base_discount_pct = 0 AND applied_frequent_discount_pct = 0)),
    FOREIGN KEY (user_id) REFERENCES users (user_id),
    FOREIGN KEY (promotion_window_id) REFERENCES promotion_windows (promotion_window_id),
    INDEX ix_orders_user_date (user_id, placed_at)
) ENGINE=InnoDB;

CREATE TABLE order_items (
    order_item_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    order_id BIGINT NOT NULL,
    product_id BIGINT NOT NULL,
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_sale_price DECIMAL(14,2) NOT NULL CHECK (unit_sale_price >= 0),
    UNIQUE (order_id, product_id),
    UNIQUE (order_item_id, product_id),
    FOREIGN KEY (order_id) REFERENCES orders (order_id),
    FOREIGN KEY (product_id) REFERENCES products (product_id)
) ENGINE=InnoDB;

CREATE TABLE inventory_movements (
    movement_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    product_id BIGINT NOT NULL,
    order_item_id BIGINT,
    user_id BIGINT,
    movement_type ENUM('RECEIPT', 'SALE', 'ADJUSTMENT') NOT NULL,
    quantity_change INT NOT NULL,
    occurred_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    reason VARCHAR(255),
    CHECK ((movement_type = 'SALE' AND quantity_change < 0 AND order_item_id IS NOT NULL)
        OR (movement_type = 'RECEIPT' AND quantity_change > 0 AND order_item_id IS NULL)
        OR (movement_type = 'ADJUSTMENT' AND quantity_change <> 0 AND order_item_id IS NULL)),
    FOREIGN KEY (product_id) REFERENCES inventory (product_id),
    FOREIGN KEY (order_item_id, product_id) REFERENCES order_items (order_item_id, product_id),
    FOREIGN KEY (user_id) REFERENCES users (user_id),
    INDEX ix_inventory_movements_product_date (product_id, occurred_at)
) ENGINE=InnoDB;

CREATE TABLE audit_events (
    event_id BIGINT PRIMARY KEY AUTO_INCREMENT,
    user_id BIGINT,
    action_name VARCHAR(50) NOT NULL,
    entity_name VARCHAR(64) NOT NULL,
    entity_id BIGINT NOT NULL,
    occurred_at DATETIME(6) NOT NULL DEFAULT CURRENT_TIMESTAMP(6),
    old_data JSON,
    new_data JSON,
    FOREIGN KEY (user_id) REFERENCES users (user_id),
    INDEX ix_audit_events_entity (entity_name, entity_id, occurred_at)
) ENGINE=InnoDB;
