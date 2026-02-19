-- Fix Worker Registration
USE roadmithra;
START TRANSACTION;

-- 1. Modify workers table to allow NULL shop_id (for freelancers/independent workers)
ALTER TABLE workers MODIFY COLUMN shop_id INT NULL;

-- 2. Add email column (missing in initial schema but used in registration)
ALTER TABLE workers ADD COLUMN IF NOT EXISTS email VARCHAR(150) NULL AFTER name;

-- 3. Add is_approved column (used in login/registration for admin workflow)
ALTER TABLE workers ADD COLUMN IF NOT EXISTS is_approved TINYINT(1) DEFAULT 0 AFTER is_available;

-- 4. Change 'type' column to VARCHAR to support all worker roles (Mechanic, Towing, etc.)
ALTER TABLE workers MODIFY COLUMN type VARCHAR(50) NOT NULL;

COMMIT;
