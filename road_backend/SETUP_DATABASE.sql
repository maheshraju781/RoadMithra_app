-- ==================================================
-- COMPLETE DATABASE SETUP - RUN THIS FIRST!
-- ==================================================
-- Open phpMyAdmin, click SQL tab, paste this entire file and click GO
-- ==================================================

DROP DATABASE IF EXISTS roadmithra;
CREATE DATABASE roadmithra;
USE roadmithra;

-- Create admin table
CREATE TABLE admin (
    id INT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(100) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    email VARCHAR(150),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert default admin (username: admin, password: admin123)
INSERT INTO admin (username, password, email) VALUES ('admin', 'admin123', 'admin@roadmithra.com');

-- Create customers table
CREATE TABLE customers (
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

-- Create shop_owners table
CREATE TABLE shop_owners (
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
    is_approved TINYINT(1) DEFAULT 1,
    shop_image VARCHAR(500),
    fcm_token VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
);

-- Insert test shop owner (phone: 9876543210, password: test123)
INSERT INTO shop_owners (shop_name, owner_name, phone, password, shop_type, address, is_approved) 
VALUES ('Test Garage', 'John Doe', '9876543210', 'test123', 'mechanic', '123 Main Street', 1);

-- Create workers table
CREATE TABLE workers (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shop_id INT NULL,
    name VARCHAR(150) NOT NULL,
    email VARCHAR(150),
    worker_id VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    phone VARCHAR(15) NOT NULL,
    type VARCHAR(50) NOT NULL,
    is_available TINYINT(1) DEFAULT 1,
    is_approved TINYINT(1) DEFAULT 1,
    latitude DOUBLE DEFAULT 0,
    longitude DOUBLE DEFAULT 0,
    fcm_token VARCHAR(500),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE SET NULL
);

-- Insert test worker (worker_id: WKR1001, password: worker123)
INSERT INTO workers (shop_id, name, worker_id, password, phone, type, is_approved) 
VALUES (1, 'Test Mechanic', 'WKR1001', 'worker123', '9876543211', 'mechanic', 1);

-- Create services table
CREATE TABLE services (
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

-- Create spare_parts table
CREATE TABLE spare_parts (
    id INT AUTO_INCREMENT PRIMARY KEY,
    shop_id INT NOT NULL,
    name VARCHAR(200) NOT NULL,
    description TEXT,
    price DOUBLE NOT NULL DEFAULT 0,
    quantity INT DEFAULT 0,
    image_url VARCHAR(500),
    category VARCHAR(100),
    brand VARCHAR(100),
    size VARCHAR(50),
    vehicle_type ENUM('2_wheeler', '4_wheeler', 'both') DEFAULT 'both',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE
);

-- Create service_bookings table
CREATE TABLE service_bookings (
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

-- Create mechanic_bookings table (for assistance requests)
CREATE TABLE mechanic_bookings (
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
    photos TEXT,
    videos TEXT,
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

-- Create orders table
CREATE TABLE orders (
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

-- Create order_items table
CREATE TABLE order_items (
    id INT AUTO_INCREMENT PRIMARY KEY,
    order_id INT NOT NULL,
    part_id INT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    price DOUBLE NOT NULL DEFAULT 0,
    FOREIGN KEY (order_id) REFERENCES orders(id) ON DELETE CASCADE,
    FOREIGN KEY (part_id) REFERENCES spare_parts(id) ON DELETE CASCADE
);

-- Create cart table
CREATE TABLE cart (
    id INT AUTO_INCREMENT PRIMARY KEY,
    customer_id INT NOT NULL,
    part_id INT NOT NULL,
    shop_id INT NOT NULL,
    quantity INT NOT NULL DEFAULT 1,
    FOREIGN KEY (customer_id) REFERENCES customers(id) ON DELETE CASCADE,
    FOREIGN KEY (part_id) REFERENCES spare_parts(id) ON DELETE CASCADE,
    FOREIGN KEY (shop_id) REFERENCES shop_owners(id) ON DELETE CASCADE
);

-- Create towing_requests table
CREATE TABLE towing_requests (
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

-- Create notifications table
CREATE TABLE notifications (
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

-- DONE!
SELECT 'DATABASE SETUP COMPLETE!' as STATUS;
SELECT 'Default Admin - Username: admin, Password: admin123' as LOGIN_INFO;
SELECT 'Test Shop Owner - Phone: 9876543210, Password: test123' as LOGIN_INFO;
SELECT 'Test Worker - Worker ID: WKR1001, Password: worker123' as LOGIN_INFO;
