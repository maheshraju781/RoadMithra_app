-- Update Workers Table to use VARCHAR for flexible worker types
USE roadmithra;

-- We use VARCHAR(50) to support any worker type without schema changes
-- Supported types include: mechanic, towing_driver, assistant, delivery, puncture_expert, battery_technician, etc.
-- This provides flexibility without requiring ALTER TABLE for each new type

ALTER TABLE workers MODIFY COLUMN type VARCHAR(50) NOT NULL;
