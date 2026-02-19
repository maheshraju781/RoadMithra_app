-- Migration: Add Enhanced Booking Tables
-- Run this to add new tables for mechanic bookings and spare parts enhancements

USE roadmithra;

-- ===========================
-- MECHANIC BOOKINGS TABLE (Enhanced)
-- ===========================
CREATE TABLE IF NOT EXISTS mechanic_bookings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    shop_id INT NOT NULL,
    worker_id INT DEFAULT NULL,
    vehicle_type ENUM('2_wheeler', '4_wheeler') NOT NULL,
    problem_type VARCHAR(100),
    problem_description TEXT,
    problem_unknown TINYINT(1) DEFAULT 0,
    customer_lat DECIMAL(10,8) DEFAULT 0,
    customer_lng DECIMAL(11,8) DEFAULT 0,
    customer_address TEXT,
    customer_name VARCHAR(150),
    customer_phone VARCHAR(15),
    photos TEXT, -- JSON array of image URLs/base64
    videos TEXT, -- JSON array of video URLs
    status ENUM('pending', 'accepted', 'assigned', 'in_progress', 'completed', 'cancelled') DEFAULT 'pending',
    payment_method ENUM('cod', 'online') DEFAULT 'cod',
    payment_status ENUM('pending', 'paid') DEFAULT 'pending',
    amount DECIMAL(10,2) DEFAULT 0,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE,
    FOREIGN KEY (worker_id) REFERENCES workers(id) ON DELETE SET NULL
);

-- ===========================
-- ENHANCED SPARE PARTS TABLE
-- ===========================
-- Add new columns to existing spare_parts table
ALTER TABLE spare_parts 
ADD COLUMN IF NOT EXISTS vehicle_type ENUM('2_wheeler', '4_wheeler', 'both') DEFAULT 'both' AFTER category,
ADD COLUMN IF NOT EXISTS brand VARCHAR(100) AFTER vehicle_type,
ADD COLUMN IF NOT EXISTS size VARCHAR(50) AFTER brand;

-- ===========================
-- SPARE PARTS ORDERS TABLE (Enhanced)
-- ===========================
CREATE TABLE IF NOT EXISTS spare_parts_orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    total_amount DECIMAL(10,2) NOT NULL,
    payment_method ENUM('online', 'cod') NOT NULL,
    payment_status ENUM('pending', 'completed', 'failed') DEFAULT 'pending',
    delivery_address TEXT,
    customer_name VARCHAR(150),
    customer_phone VARCHAR(15),
    customer_lat DECIMAL(10,8) DEFAULT 0,
    customer_lng DECIMAL(11,8) DEFAULT 0,
    status ENUM('pending', 'confirmed', 'processing', 'shipped', 'delivered', 'cancelled') DEFAULT 'pending',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE
);

-- ===========================
-- SPARE PARTS ORDER ITEMS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS spare_parts_order_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    shop_id INT NOT NULL,
    part_id INT NOT NULL,
    part_name VARCHAR(200),
    quantity INT NOT NULL DEFAULT 1,
    price DECIMAL(10,2) NOT NULL,
    brand VARCHAR(100),
    size VARCHAR(50),
    FOREIGN KEY (order_id) REFERENCES spare_parts_orders(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE,
    FOREIGN KEY (part_id) REFERENCES spare_parts(id) ON DELETE CASCADE
);

-- ===========================
-- INDEXES FOR PERFORMANCE
-- ===========================
CREATE INDEX idx_mechanic_bookings_customer ON mechanic_bookings(customer_id);
CREATE INDEX idx_mechanic_bookings_shop ON mechanic_bookings(shop_id);
CREATE INDEX idx_mechanic_bookings_status ON mechanic_bookings(status);

CREATE INDEX idx_spare_parts_shop ON spare_parts(shop_id);
CREATE INDEX idx_spare_parts_vehicle ON spare_parts(vehicle_type);
CREATE INDEX idx_spare_parts_category ON spare_parts(category);

CREATE INDEX idx_spare_orders_customer ON spare_parts_orders(customer_id);
CREATE INDEX idx_spare_orders_status ON spare_parts_orders(status);

CREATE INDEX idx_spare_order_items_order ON spare_parts_order_items(order_id);
CREATE INDEX idx_spare_order_items_shop ON spare_parts_order_items(shop_id);
