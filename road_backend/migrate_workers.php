<?php
require_once 'config/database.php';

$sql = "ALTER TABLE workers ADD COLUMN IF NOT EXISTS shop_name VARCHAR(255) DEFAULT NULL";
if ($conn->query($sql)) {
    echo "Column shop_name added successfully\n";
} else {
    echo "Error adding column: " . $conn->error . "\n";
}

$sql = "ALTER TABLE workers ADD COLUMN IF NOT EXISTS is_common_problem TINYINT(1) DEFAULT 0";
if ($conn->query($sql)) {
    echo "Column is_common_problem added successfully\n";
} else {
    echo "Error adding column: " . $conn->error . "\n";
}

$conn->close();
?>
