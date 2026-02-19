-- Seed data for RoadMithra database
USE roadmithra;

-- 1. Insert Mechanic Shop Owner (Approved)
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved)
VALUES ('Professional Mechanic Hub', 'John Doe', 'john@mechanic.com', '9876543210', 'password123', 'mechanic', 12.9716, 77.5946, '123 Engine Lane, Tech City', 1, 1)
ON DUPLICATE KEY UPDATE is_approved = 1, password = 'password123';

-- 2. Insert Spare Parts Shop Owner (Approved)
INSERT INTO shop_owners (shop_name, owner_name, email, phone, password, shop_type, latitude, longitude, address, is_open, is_approved)
VALUES ('Mithra Spare Parts', 'Jane Smith', 'jane@spares.com', '9876543211', 'password123', 'spare_parts', 12.9720, 77.5950, '456 Gear Street, Auto Hub', 1, 1)
ON DUPLICATE KEY UPDATE is_approved = 1, password = 'password123';

-- 3. Insert Workers for Mechanic Shop
SET @mechanic_shop_id = (SELECT id FROM shop_owners WHERE phone = '9876543210' LIMIT 1);

INSERT INTO workers (shop_id, name, worker_id, password, phone, type, is_available)
VALUES (@mechanic_shop_id, 'Mike Mechanic', 'W001', 'password123', '9988776655', 'mechanic', 1)
ON DUPLICATE KEY UPDATE password = 'password123';

-- 4. Ensure Test Customer exists
INSERT INTO customers (name, phone, email, password, latitude, longitude)
VALUES ('Test Customer', '8008154793', 'customer@test.com', 'customer123', 12.9710, 77.5940)
ON DUPLICATE KEY UPDATE name = 'Test Customer';

-- 5. Insert Sample Services for Mechanic Shop
INSERT INTO services (shop_id, name, description, price, category, is_available)
SELECT @mechanic_shop_id, 'Oil Change', 'Full synthetic oil change and filter replacement', 1500.00, 'Maintenance', 1
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM services WHERE shop_id = @mechanic_shop_id AND name = 'Oil Change');

-- 6. Insert Sample Spare Parts
SET @spare_shop_id = (SELECT id FROM shop_owners WHERE phone = '9876543211' LIMIT 1);
INSERT INTO spare_parts (shop_id, name, description, price, quantity, category)
SELECT @spare_shop_id, 'Brake Pads', 'High-performance ceramic brake pads', 1200.00, 50, 'Brakes'
FROM DUAL WHERE NOT EXISTS (SELECT 1 FROM spare_parts WHERE shop_id = @spare_shop_id AND name = 'Brake Pads');
