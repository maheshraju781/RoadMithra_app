-- Fix worker-shop association
-- Run this in phpMyAdmin after updating the backend
USE roadmithra;

-- Add current_lat / current_lng columns to workers if not present yet (used by tracking screen)
ALTER TABLE workers
    ADD COLUMN IF NOT EXISTS current_lat  DOUBLE DEFAULT 0 AFTER longitude,
    ADD COLUMN IF NOT EXISTS current_lng  DOUBLE DEFAULT 0 AFTER current_lat;

-- Show all workers with their current shop assignment (for manual review)
SELECT 
    w.id,
    w.worker_id,
    w.name,
    w.phone,
    w.type,
    w.shop_id,
    w.is_approved,
    COALESCE(so.shop_name, 'Independent / No Shop') AS shop_name,
    COALESCE(so.shop_type, 'N/A')                  AS shop_type
FROM workers w
LEFT JOIN shop_owners so ON w.shop_id = so.id
ORDER BY w.created_at DESC;

-- HOW TO MANUALLY ASSIGN A WORKER TO A SHOP:
-- UPDATE workers SET shop_id = <shop_id_here>, is_approved = 1 WHERE id = <worker_id_here>;

-- Example: Assign worker id=5 to shop id=2 and approve them:
-- UPDATE workers SET shop_id = 2, is_approved = 1 WHERE id = 5;
