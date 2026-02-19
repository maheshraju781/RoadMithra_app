-- ==========================================
-- FINAL WORKER REGISTRATION FIX
-- Run this script to fix ALL worker registration issues
-- ==========================================

USE roadmithra;
START TRANSACTION;

-- 1. Ensure shop_id allows NULL (for freelancers)
ALTER TABLE workers MODIFY COLUMN shop_id INT NULL;

-- 2. Add email column (if missing)
-- Note: We use a stored procedure block or just duplicate add with ignore logic via IF NOT EXISTS if supported, 
-- but on basic MySQL, ADD COLUMN IF NOT EXISTS works on newer versions. 
-- If your MySQL is old, this line might fail if column exists. 
-- But typically this syntax is fine.
ALTER TABLE workers ADD COLUMN IF NOT EXISTS email VARCHAR(150) NULL AFTER name;

-- 3. Add approval status (if missing)
ALTER TABLE workers ADD COLUMN IF NOT EXISTS is_approved TINYINT(1) DEFAULT 0 AFTER is_available;

-- 4. Fix worker type column to support matched string types from App
ALTER TABLE workers MODIFY COLUMN type VARCHAR(50) NOT NULL;

-- 5. Reset any bad data if necessary (optional)
-- UPDATE workers SET shop_id = NULL WHERE shop_id = 0;

COMMIT;

-- Verify commands
DESCRIBE workers;
SELECT * FROM workers ORDER BY id DESC LIMIT 5;
