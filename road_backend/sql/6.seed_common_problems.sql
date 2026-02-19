-- Add shops in Avadi, Poonamallee, Sholinganallur, Tambaram, Pallavaram, etc.
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES 
('Avadi Motors', 'Ravi', 'avadi@example.com', '9876500050', 'password123', 'mechanic', 13.111, 80.1, 'Avadi, Chennai', 1, 1),
('Poonamallee Bike Repairs', 'Kumar', 'poonamallee@example.com', '9876500051', 'password123', 'mechanic', 13.047, 80.045, 'Poonamallee, Chennai', 1, 1),
('Sholinganallur Service', 'Raj', 'sholing@example.com', '9876500052', 'password123', 'mechanic', 12.898, 80.22, 'Sholinganallur, Chennai', 1, 1),
('Pallavaram Towing', 'Bala', 'pallavaram@example.com', '9876500053', 'password123', 'towing', 12.968, 80.146, 'Pallavaram, Chennai', 1, 1),
('Velachery Zone', 'Muruga', 'velachery@example.com', '9876500054', 'password123', 'puncture', 12.976, 80.221, 'Velachery, Chennai', 1, 1),
('Ambattur Bikes', 'Selva', 'ambattur@example.com', '9876500055', 'password123', 'mechanic', 13.114, 80.147, 'Ambattur, Chennai', 1, 1),
('Chromepet Fuel', 'Dinesh', 'chromepet@example.com', '9876500056', 'password123', 'fuel_station', 12.945, 80.137, 'Chromepet, Chennai', 1, 1);

USE roadmithra;

-- ==========================================
-- Petrol Bunks (Fuel Stations)
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('Indian Oil Pump', 'Ramesh Kumar', 'iol@example.com', '9876500001', 'password123', 'fuel_station', 13.0827, 80.2707, 'Near Central Station, Chennai', 1, 1),
('Shell Station', 'Suresh Reddy', 'shell@example.com', '9876500002', 'password123', 'fuel_station', 13.0604, 80.2496, 'Anna Nagar, Chennai', 1, 1);

-- ==========================================
-- Puncture Shops
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('Speedy Puncture Shop', 'Velu', 'velu@example.com', '9876500003', 'password123', 'puncture', 13.0850, 80.2100, 'Koyambedu, Chennai', 1, 1),
('City Tyre Works', 'Ganesh', 'ganesh@example.com', '9876500004', 'password123', 'puncture', 12.9716, 77.5946, 'MG Road, Bangalore', 1, 1);

-- ==========================================
-- Battery Stores
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('Power Battery House', 'Murugan', 'power@example.com', '9876500005', 'password123', 'battery_shop', 13.03, 80.20, 'Ashok Nagar, Chennai', 1, 1),
('Exide Battery Point', 'Lakshmi', 'exide@example.com', '9876500006', 'password123', 'battery_shop', 13.04, 80.17, 'Porur, Chennai', 1, 1);

-- ==========================================
-- Towing Services
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('24/7 Towing Service', 'Robert', 'towing@example.com', '9876500007', 'password123', 'towing', 13.00, 80.25, 'Adyar, Chennai', 1, 1),
('Highway Rescue Towing', 'Kamal', 'highway@example.com', '9876500008', 'password123', 'towing', 12.90, 80.15, 'Tambaram, Chennai', 1, 1),
('City Limits Towing', 'David', 'citytow@example.com', '9876500018', 'password123', 'towing', 13.06, 80.25, 'Egmore, Chennai', 1, 1);

-- ==========================================
-- More Petrol Bunks
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('Bharat Petroleum', 'Vikram', 'bp@example.com', '9876500009', 'password123', 'fuel_station', 13.00, 80.20, 'Guindy, Chennai', 1, 1),
('HP Petrol Pump', 'Anitha', 'hp@example.com', '9876500010', 'password123', 'fuel_station', 13.05, 80.23, 'T Nagar, Chennai', 1, 1);

-- ==========================================
-- More Puncture Shops
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('Quick Fix Tyres', 'Babu', 'quick@example.com', '9876500011', 'password123', 'puncture', 13.02, 80.22, 'Saidapet, Chennai', 1, 1),
('Mobile Puncture Service', 'Mani', 'mobile@example.com', '9876500012', 'password123', 'puncture', 13.07, 80.19, 'Vadapalani, Chennai', 1, 1);

-- ==========================================
-- More Battery Stores
-- ==========================================
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved) VALUES
('Amaron Battery Zone', 'Karthik', 'amaron@example.com', '9876500013', 'password123', 'battery_shop', 12.98, 80.24, 'Thiruvanmiyur, Chennai', 1, 1),
('Battery World', 'Priya', 'bw@example.com', '9876500014', 'password123', 'battery_shop', 13.09, 80.28, 'George Town, Chennai', 1, 1);
