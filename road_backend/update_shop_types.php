<?php
/**
 * One-time migration script to update shop_types ENUM
 * Run this once to add new shop types: fuel_station, battery_shop
 */

require_once __DIR__ . '/config/database.php';

echo "Starting database migration...\n";

// Alter the shop_owners table to add new shop types
$sql = "ALTER TABLE shop_owners MODIFY COLUMN shop_type ENUM('mechanic', 'spare_parts', 'puncture', 'towing', 'fuel_station', 'battery_shop') NOT NULL";

if ($conn->query($sql) === TRUE) {
    echo "✓ Successfully updated shop_type ENUM to include 'fuel_station' and 'battery_shop'\n";
    sendResponse(true, "Database migration completed successfully");
} else {
    echo "✗ Error updating shop_type: " . $conn->error . "\n";
    sendResponse(false, "Migration failed: " . $conn->error);
}

$conn->close();
?>
