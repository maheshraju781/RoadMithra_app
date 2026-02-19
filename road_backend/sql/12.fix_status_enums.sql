-- Migration to add more statuses to booking tables
USE roadmithra;

-- Update service_bookings
ALTER TABLE service_bookings MODIFY COLUMN status VARCHAR(50) DEFAULT 'pending';

-- Update mechanic_bookings
ALTER TABLE mechanic_bookings MODIFY COLUMN status VARCHAR(50) DEFAULT 'pending';

-- Update orders (if needed, but usually simpler)
ALTER TABLE orders MODIFY COLUMN status VARCHAR(50) DEFAULT 'pending';

-- Update spare_parts_orders
ALTER TABLE spare_parts_orders MODIFY COLUMN status VARCHAR(50) DEFAULT 'pending';
