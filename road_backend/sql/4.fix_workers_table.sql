-- Migration: Fix Workers Table for Registration
-- Add missing columns and make shop_id nullable

USE roadmithra;

-- 1. Add missing columns
ALTER TABLE workers 
ADD COLUMN IF NOT EXISTS email VARCHAR(150) AFTER name,
ADD COLUMN IF NOT EXISTS status VARCHAR(50) DEFAULT 'available' AFTER longitude,
ADD COLUMN IF NOT EXISTS is_approved TINYINT(1) DEFAULT 0 AFTER status;

-- 2. Modify shop_id to be nullable
ALTER TABLE workers MODIFY COLUMN shop_id INT NULL;

-- 3. Update the type to VARCHAR for flexibility
ALTER TABLE workers MODIFY COLUMN type VARCHAR(50) NOT NULL;
