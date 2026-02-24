<?php
require_once 'config/database.php';

$sql = "ALTER TABLE mechanic_bookings MODIFY shop_id INT NULL";
if ($conn->query($sql)) {
    echo "Table mechanic_bookings updated successfully: shop_id is now NULLable.\n";
} else {
    echo "Error updating table: " . $conn->error . "\n";
}

$conn->close();
?>
