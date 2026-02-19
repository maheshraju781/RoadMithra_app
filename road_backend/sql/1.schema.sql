-- RoadApp Database Schema
-- Run this in phpMyAdmin or MySQL CLI

CREATE DATABASE IF NOT EXISTS roadmithra;
USE roadmithra;

-- ===========================
-- ADMIN TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS admin (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(150),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert default admin
INSERT INTO admin (username, password, email) VALUES ('admin', 'admin123', 'admin@RoadMithra.com');

-- ===========================
-- CUSTOMERS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS customers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(150) NOT NULL,
    phone VARCHAR(15) NOT NULL UNIQUE,
    email VARCHAR(150),
    password VARCHAR(255),
    profile_image VARCHAR(500),
    latitude DOUBLE DEFAULT 0,
    longitude DOUBLE DEFAULT 0,
    fcm_token VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ===========================
-- SHOP OWNERS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS shop_owners (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shop_name VARCHAR(200) NOT NULL,
    owner_name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    phone VARCHAR(15) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    shop_type ENUM('mechanic', 'spare_parts', 'puncture', 'towing', 'fuel_station', 'battery_shop') NOT NULL,
    latitude DOUBLE DEFAULT 0,
    longitude DOUBLE DEFAULT 0,
    address VARCHAR(500),
    is_open TINYINT(1) DEFAULT 0,
    is_approved TINYINT(1) DEFAULT 0,
    shop_image VARCHAR(500),
    fcm_token VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- ===========================
-- WORKERS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS workers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shop_id INT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    worker_id VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_available TINYINT(1) DEFAULT 1,
    is_approved TINYINT(1) DEFAULT 0,
    latitude DOUBLE DEFAULT 0,
    longitude DOUBLE DEFAULT 0,
    fcm_token VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE SET NULL
);

-- ===========================
-- SERVICES TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS services (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shop_id INT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    price DOUBLE NOT NULL DEFAULT 0,
    category VARCHAR(100),
    is_available TINYINT(1) DEFAULT 1,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE
);

-- ===========================
-- SPARE PARTS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS spare_parts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shop_id INT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    price DOUBLE NOT NULL DEFAULT 0,
    quantity INT DEFAULT 0,
    image_url VARCHAR(500),
    category VARCHAR(100),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE
);

-- ===========================
-- SERVICE BOOKINGS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS service_bookings (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    shop_id INT NOT NULL,
    worker_id INT DEFAULT NULL,
    service_id INT DEFAULT NULL,
    vehicle_type ENUM('2-wheeler', '4-wheeler') NOT NULL,
    issue_title VARCHAR(200),
    issue_description TEXT,
    issue_image VARCHAR(500),
    status ENUM('pending', 'accepted', 'assigned', 'in_progress', 'completed', 'cancelled') DEFAULT 'pending',
    customer_lat DOUBLE DEFAULT 0,
    customer_lng DOUBLE DEFAULT 0,
    customer_address VARCHAR(500),
    customer_name VARCHAR(150),
    customer_phone VARCHAR(15),
    payment_method ENUM('cod', 'online') DEFAULT 'cod',
    payment_status ENUM('pending', 'paid') DEFAULT 'pending',
    amount DOUBLE DEFAULT 0,
    booked_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE,
    FOREIGN KEY (worker_id) REFERENCES workers(id) ON DELETE SET NULL,
    FOREIGN KEY (service_id) REFERENCES services(id) ON DELETE SET NULL
);

-- ===========================
-- ORDERS TABLE (Spare Parts)
-- ===========================
CREATE TABLE IF NOT EXISTS orders (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    shop_id INT NOT NULL,
    worker_id INT DEFAULT NULL,
    status ENUM('pending', 'confirmed', 'assigned', 'out_for_delivery', 'delivered', 'cancelled') DEFAULT 'pending',
    total_amount DOUBLE NOT NULL DEFAULT 0,
    customer_lat DOUBLE DEFAULT 0,
    customer_lng DOUBLE DEFAULT 0,
    customer_address VARCHAR(500),
    customer_name VARCHAR(150),
    customer_phone VARCHAR(15),
    payment_method ENUM('cod', 'online') DEFAULT 'cod',
    payment_status ENUM('pending', 'paid') DEFAULT 'pending',
    ordered_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    delivered_at TIMESTAMP NULL,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE,
    FOREIGN KEY (worker_id) REFERENCES workers(id) ON DELETE SET NULL
);

-- ===========================
-- ORDER ITEMS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS order_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    part_id INT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    price DOUBLE NOT NULL DEFAULT 0,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (part_id) REFERENCES spare_parts(id) ON DELETE CASCADE
);

-- ===========================
-- CART TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS cart (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    part_id INT NOT NULL,
    shop_id INT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (part_id) REFERENCES spare_parts(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE
);

-- ===========================
-- TOWING REQUESTS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS towing_requests (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    shop_id INT NOT NULL,
    vehicle_type ENUM('2-wheeler', '4-wheeler') NOT NULL,
    vehicle_image VARCHAR(500),
    customer_lat DOUBLE DEFAULT 0,
    customer_lng DOUBLE DEFAULT 0,
    customer_address VARCHAR(500),
    customer_phone VARCHAR(15),
    status ENUM('pending', 'accepted', 'in_progress', 'completed', 'cancelled') DEFAULT 'pending',
    cost DOUBLE DEFAULT 0,
    payment_method ENUM('cod', 'online') DEFAULT 'cod',
    payment_status ENUM('pending', 'paid') DEFAULT 'pending',
    requested_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    completed_at TIMESTAMP NULL,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE
);

-- ===========================
-- NOTIFICATIONS TABLE
-- ===========================
CREATE TABLE IF NOT EXISTS notifications (
    id INT AUTO_INCREMENT PRIMARY KEY,
    user_id INT NOT NULL,
    user_type ENUM('customer', 'owner', 'worker') NOT NULL,
    title VARCHAR(200),
    message TEXT,
    is_read TINYINT(1) DEFAULT 0,
    data_type VARCHAR(50),
    data_id INT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);
