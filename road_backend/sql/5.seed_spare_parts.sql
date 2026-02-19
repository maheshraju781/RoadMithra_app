-- Seed Data for Real-time Spare Parts
-- Adds 2-wheeler and 4-wheeler parts to the spare parts shop

USE roadmithra;

-- Get the Spare Parts Shop ID. 
-- IMPORTANT: This assumes the user is logged in as the shop owner with this phone number.
-- If you created a different shop owner, change this phone number to match yours!
SET @shop_id = (SELECT id FROM shop_owners WHERE phone = '9876543211' LIMIT 1);

-- If @shop_id is NULL (e.g., if you registered a new shop), you can manually set it like:
-- SET @shop_id = 1;

-- ==========================================
-- 2-Wheeler Parts
-- ==========================================
INSERT INTO spare_parts (shop_id, name, description, price, quantity, category, vehicle_type, brand, size, image_url) VALUES
(@shop_id, 'Tubeless Tyre (Rear)', 'High-grip rear tyre for sports bikes', 2500.00, 20, 'Tyres', '2_wheeler', 'MRF', '140/70-17', 'https://m.media-amazon.com/images/I/61+M+X0+gJL._SX679_.jpg'),
(@shop_id, 'Disc Brake Pad (Front)', 'Ceramic brake pads for effective braking', 450.00, 50, 'Brakes', '2_wheeler', 'Bybre', 'Standard', 'https://m.media-amazon.com/images/I/71w+y+GgcCL._SX679_.jpg'),
(@shop_id, 'Engine Oil 10W-40', 'Fully synthetic engine oil for 4-stroke engines', 850.00, 100, 'Engine', '2_wheeler', 'Motul', '1 Litre', 'https://m.media-amazon.com/images/I/61p-D+6+UHL._SX679_.jpg'),
(@shop_id, 'LED Headlight Bulb', 'Bright white LED headlight for better visibility', 600.00, 30, 'Lights', '2_wheeler', 'Osram', 'H4', 'https://m.media-amazon.com/images/I/61+M+X0+gJL._SX679_.jpg'),
(@shop_id, 'Chain Sprocket Kit', 'Durable chain and sprocket set for longevity', 1200.00, 15, 'Transmission', '2_wheeler', 'Rolon', 'Standard', 'https://m.media-amazon.com/images/I/71w+y+GgcCL._SX679_.jpg');

-- ==========================================
-- 4-Wheeler Parts
-- ==========================================
INSERT INTO spare_parts (shop_id, name, description, price, quantity, category, vehicle_type, brand, size, image_url) VALUES
(@shop_id, 'Car Battery (12V)', 'Maintenance-free battery with 48-month warranty', 5500.00, 10, 'Electrical', '4_wheeler', 'Amaron', '35Ah', 'https://m.media-amazon.com/images/I/71w+y+GgcCL._SX679_.jpg'),
(@shop_id, 'All-Season Tyre', 'Durable tyre suitable for all weather conditions', 4200.00, 25, 'Tyres', '4_wheeler', 'Bridgestone', '165/80 R14', 'https://m.media-amazon.com/images/I/61+M+X0+gJL._SX679_.jpg'),
(@shop_id, 'Wiper Blades (Pair)', 'Silicon wiper blades for streak-free cleaning', 750.00, 40, 'Exterior', '4_wheeler', 'Bosch', '21/19 inch', 'https://m.media-amazon.com/images/I/71w+y+GgcCL._SX679_.jpg'),
(@shop_id, 'Synthetic Engine Oil 5W-30', 'Advanced synthetic oil for petrol/diesel cars', 3200.00, 30, 'Engine', '4_wheeler', 'Shell Helix', '3.5 Litres', 'https://m.media-amazon.com/images/I/61p-D+6+UHL._SX679_.jpg'),
(@shop_id, 'Brake Disc (Front)', 'Ventilated front brake disc/rotor', 1800.00, 12, 'Brakes', '4_wheeler', 'Brembo', 'Standard', 'https://m.media-amazon.com/images/I/71w+y+GgcCL._SX679_.jpg');
