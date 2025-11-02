-- =====================================================
-- STORE SYSTEM DATABASE INITIALIZATION SCRIPT
-- COMP5348 Group Project
-- =====================================================
-- This script sets up the complete database schema
-- Run this ONCE when setting up the database
-- =====================================================

-- ==================== DROP EXISTING OBJECTS ====================

-- Drop tables in correct order (respecting foreign keys)
DROP TABLE IF EXISTS bank_transactions CASCADE;
DROP TABLE IF EXISTS transaction_logs CASCADE;
DROP TABLE IF EXISTS delivery_event CASCADE;
DROP TABLE IF EXISTS delivery CASCADE;
DROP TABLE IF EXISTS payment CASCADE;
DROP TABLE IF EXISTS order_item CASCADE;
DROP TABLE IF EXISTS orders CASCADE;
DROP TABLE IF EXISTS stock CASCADE;
DROP TABLE IF EXISTS warehouse CASCADE;
DROP TABLE IF EXISTS product CASCADE;
DROP TABLE IF EXISTS users CASCADE;
DROP TABLE IF EXISTS order_status_type CASCADE;
DROP TABLE IF EXISTS payment_status_type CASCADE;
DROP TABLE IF EXISTS delivery_status_type CASCADE;

-- Drop functions and triggers
DROP FUNCTION IF EXISTS update_modified_column() CASCADE;

-- ==================== LOOKUP TABLES ====================

CREATE TABLE order_status_type (
    code VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL
);

INSERT INTO order_status_type (code, name) VALUES
    ('PENDING', 'Pending Payment'),
    ('PAID', 'Payment Successful'),
    ('PAYMENT_FAILED', 'Payment Failed'),
    ('PICKUP_REQUESTED', 'Delivery Pickup Requested'),
    ('SHIPPED', 'Shipped from Warehouse'),
    ('IN_TRANSIT', 'In Transit to Customer'),
    ('DELIVERED', 'Delivered'),
    ('CANCELLED', 'Cancelled'),
    ('REFUNDED', 'Refunded'),
    ('REFUND_PENDING', 'Refund in Progress'),
    ('LOST', 'Package lost during delivery');

CREATE TABLE payment_status_type (
    code VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL
);

INSERT INTO payment_status_type (code, name) VALUES
    ('PENDING', 'Payment Pending'),
    ('SUCCESS', 'Payment Successful'),
    ('FAILED', 'Payment Failed'),
    ('REFUNDED', 'Payment Refunded');

CREATE TABLE delivery_status_type (
    code VARCHAR(20) PRIMARY KEY,
    name VARCHAR(100) UNIQUE NOT NULL
);

INSERT INTO delivery_status_type (code, name) VALUES
    ('RECEIVED', 'Delivery Request Received'),
    ('PICKED_UP', 'Picked Up from Warehouse'),
    ('IN_TRANSIT', 'In Transit'),
    ('DELIVERED', 'Delivered to Customer'),
    ('LOST', 'Package Lost');

-- ==================== CORE TABLES ====================

CREATE TABLE users (
    id BIGSERIAL PRIMARY KEY,
    username VARCHAR(50) UNIQUE NOT NULL,
    password_hash VARCHAR(255) NOT NULL,
    email VARCHAR(100) NOT NULL,
    full_name VARCHAR(100) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE product (
    id BIGSERIAL PRIMARY KEY,
    sku VARCHAR(50) UNIQUE NOT NULL,
    name VARCHAR(100) NOT NULL,
    description TEXT,
    price DECIMAL(10,2) NOT NULL CHECK (price >= 0),
    category VARCHAR(50),
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE warehouse (
    id BIGSERIAL PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    address VARCHAR(255) NOT NULL,
    city VARCHAR(100) NOT NULL,
    postal_code VARCHAR(20) NOT NULL,
    created_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE stock (
    warehouse_id BIGINT NOT NULL REFERENCES warehouse(id),
    product_id BIGINT NOT NULL REFERENCES product(id),
    quantity INT NOT NULL DEFAULT 0 CHECK (quantity >= 0),
    version INT NOT NULL DEFAULT 0,
    last_updated TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    PRIMARY KEY (warehouse_id, product_id)
);

CREATE TABLE orders (
    id BIGSERIAL PRIMARY KEY,
    user_id BIGINT NOT NULL REFERENCES users(id),
    status_code VARCHAR(20) NOT NULL REFERENCES order_status_type(code),
    order_number VARCHAR(50) UNIQUE NOT NULL,
    idempotency_key VARCHAR(100) UNIQUE NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL CHECK (total_amount >= 0),
    order_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP
);

CREATE TABLE order_item (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id),
    product_id BIGINT NOT NULL REFERENCES product(id),
    warehouse_id BIGINT NOT NULL REFERENCES warehouse(id),
    quantity INT NOT NULL CHECK (quantity > 0),
    unit_price DECIMAL(10,2) NOT NULL CHECK (unit_price >= 0),
    subtotal DECIMAL(10,2) NOT NULL CHECK (subtotal >= 0),
    finalized BOOLEAN NOT NULL DEFAULT FALSE
);

CREATE TABLE payment (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT UNIQUE NOT NULL REFERENCES orders(id),
    status_code VARCHAR(20) NOT NULL REFERENCES payment_status_type(code),
    payment_id VARCHAR(100) UNIQUE NOT NULL,
    idempotency_key VARCHAR(100) UNIQUE,
    amount DECIMAL(10,2) NOT NULL CHECK (amount >= 0),
    payment_date TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    transaction_reference VARCHAR(255)
);

CREATE TABLE delivery (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT UNIQUE NOT NULL REFERENCES orders(id),
    status_code VARCHAR(20) NOT NULL REFERENCES delivery_status_type(code),
    delivery_id VARCHAR(100) UNIQUE NOT NULL,
    requested_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    picked_up_at TIMESTAMP,
    in_transit_at TIMESTAMP,
    delivered_at TIMESTAMP,
    tracking_notes TEXT
);

CREATE TABLE delivery_event (
    id BIGSERIAL PRIMARY KEY,
    order_id BIGINT NOT NULL REFERENCES orders(id),
    event_id VARCHAR(100) UNIQUE NOT NULL,
    status VARCHAR(20) NOT NULL,
    occurred_at TIMESTAMP NOT NULL DEFAULT CURRENT_TIMESTAMP,
    meta TEXT
);

-- Bank transactions table (for Bank Service)
CREATE TABLE bank_transactions (
    id               BIGSERIAL PRIMARY KEY,
    order_id         BIGINT NOT NULL,
    customer_account VARCHAR(50) NOT NULL,
    store_account    VARCHAR(50) NOT NULL,
    amount           NUMERIC(12,2) NOT NULL,
    type             VARCHAR(20) NOT NULL,     -- TRANSFER | REFUND
    status           VARCHAR(20) NOT NULL,     -- SUCCESS | FAILED | REFUNDED
    idempotency_key  VARCHAR(120) UNIQUE,
    external_ref     VARCHAR(120),
    created_at       TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Transaction logs table
CREATE TABLE transaction_logs (
    id SERIAL PRIMARY KEY,
    service_name VARCHAR(50),
    transaction_type VARCHAR(50),
    order_number VARCHAR(100),
    status_code VARCHAR(50),
    message TEXT,
    timestamp TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ==================== INDEXES ====================

CREATE INDEX idx_orders_user_id ON orders(user_id);
CREATE INDEX idx_orders_status_code ON orders(status_code);
CREATE INDEX idx_order_item_order_id ON order_item(order_id);
CREATE INDEX idx_delivery_event_order_id ON delivery_event(order_id);
CREATE INDEX idx_delivery_event_occurred_at ON delivery_event(occurred_at);
CREATE INDEX idx_bank_txn_order ON bank_transactions(order_id);
CREATE INDEX idx_bank_txn_idempotency ON bank_transactions(idempotency_key);

-- ==================== TRIGGERS AND FUNCTIONS ====================

-- Function to update last_updated timestamp
CREATE OR REPLACE FUNCTION update_modified_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.last_updated = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ language 'plpgsql';

-- Trigger on stock table
CREATE TRIGGER update_stock_modtime
    BEFORE UPDATE ON stock
    FOR EACH ROW
    EXECUTE FUNCTION update_modified_column();

-- Function to update orders.updated_at timestamp
CREATE OR REPLACE FUNCTION update_orders_modified_column()
RETURNS TRIGGER AS $$
BEGIN
    NEW.updated_at = CURRENT_TIMESTAMP;
    RETURN NEW;
END;
$$ LANGUAGE plpgsql;

-- Trigger on orders table
CREATE TRIGGER update_orders_modtime
    BEFORE UPDATE ON orders
    FOR EACH ROW
    EXECUTE FUNCTION update_orders_modified_column();

-- ==================== SAMPLE DATA ====================

-- Insert test user
-- Username: customer
-- Password: COMP5348 (BCrypt hashed)
INSERT INTO users (username, password_hash, email, full_name) VALUES
    ('customer', '$2a$12$DJZL9PcZaLpADtajqoMV9.Vs9VkFMScVDTg/5t5/0uLZa179AOMHS', 'customer@example.com', 'Test Customer');

-- Insert sample products
INSERT INTO product (sku, name, description, price, category) VALUES
    ('PHONE-001', 'iPhone 15 Pro', 'Latest iPhone with A17 Pro chip', 1499.00, 'Electronics'),
    ('LAPTOP-001', 'MacBook Pro 16"', 'Apple MacBook Pro with M3 chip', 3499.00, 'Electronics'),
    ('TABLET-001', 'iPad Air', 'iPad Air with M2 chip', 799.00, 'Electronics'),
    ('WATCH-001', 'Apple Watch Series 9', 'Smartwatch with health tracking', 599.00, 'Electronics'),
    ('HEADPHONE-001', 'AirPods Pro', 'Noise cancelling earbuds', 349.00, 'Audio');

-- Insert warehouses
INSERT INTO warehouse (name, address, city, postal_code) VALUES
    ('Sydney Central Warehouse', '123 George St', 'Sydney', '2000'),
    ('Melbourne Distribution Center', '456 Collins St', 'Melbourne', '3000'),
    ('Brisbane Logistics Hub', '789 Queen St', 'Brisbane', '4000');

-- Insert stock (distribute products across warehouses)
INSERT INTO stock (warehouse_id, product_id, quantity, version) VALUES
    -- Sydney warehouse
    (1, 1, 100, 0), -- 100 iPhones
    (1, 2, 50, 0),  -- 50 MacBooks
    (1, 3, 75, 0),  -- 75 iPads
    -- Melbourne warehouse
    (2, 1, 50, 0),  -- 50 iPhones
    (2, 4, 200, 0), -- 200 Apple Watches
    (2, 5, 150, 0), -- 150 AirPods
    -- Brisbane warehouse
    (3, 2, 25, 0),  -- 25 MacBooks
    (3, 3, 50, 0),  -- 50 iPads
    (3, 5, 100, 0); -- 100 AirPods

-- =====================================================
-- INITIALIZATION COMPLETE
-- Database schema created successfully
-- Default user: customer / COMP5348
-- =====================================================