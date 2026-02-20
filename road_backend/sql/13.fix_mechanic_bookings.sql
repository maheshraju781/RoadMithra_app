-- Migration 13: Fix mechanic_bookings table for full tracking workflow
-- Run this in phpMyAdmin SQL tab
USE roadmithra;

-- 1. Change vehicle_type from strict ENUM to VARCHAR to accept '2-wheeler', '4-wheeler', '2_wheeler', '4_wheeler'
ALTER TABLE mechanic_bookings 
    MODIFY COLUMN vehicle_type VARCHAR(50) NOT NULL DEFAULT '4-wheeler';

-- 2. Expand status column to include all tracking statuses
ALTER TABLE mechanic_bookings 
    MODIFY COLUMN status VARCHAR(50) DEFAULT 'pending';

-- 3. Add completed_at if not exists
ALTER TABLE mechanic_bookings 
    ADD COLUMN IF NOT EXISTS completed_at TIMESTAMP NULL;

-- 4. Also fix service_bookings status to include accepted_by_owner, on_the_way, arrived statuses
ALTER TABLE service_bookings 
    MODIFY COLUMN status VARCHAR(50) DEFAULT 'pending';

-- Done!
SELECT 'Migration 13 complete - mechanic_bookings fixed!' as STATUS;
