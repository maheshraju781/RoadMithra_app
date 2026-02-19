<?php
require_once __DIR__ . '/road_backend/config/database.php';

// Add is_approved column
$sql1 = "ALTER TABLE workers ADD COLUMN is_approved TINYINT(1) DEFAULT 0";
if ($conn->query($sql1) === TRUE) {
    echo "Column is_approved created successfully\n";
} else {
    echo "Error creating column: " . $conn->error . "\n";
}

// Update type enum to include relevant roles
// Note: We use MODIFY COLUMN to redefine the ENUM
$sql2 = "ALTER TABLE workers MODIFY COLUMN type ENUM('mechanic', 'delivery', 'towing_driver', 'assistant', 'spare_parts', 'Mechanic', 'Towing Driver', 'Assistant') DEFAULT 'mechanic'";
if ($conn->query($sql2) === TRUE) {
    echo "Column type updated successfully\n";
} else {
    echo "Error updating type column: " . $conn->error . "\n";
}

$conn->close();
?>
