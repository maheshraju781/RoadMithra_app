<?php
require_once __DIR__ . '/config/database.php';

$sql = "ALTER TABLE mechanic_bookings MODIFY COLUMN payment_method VARCHAR(50) DEFAULT 'cod';";
if ($conn->query($sql)) {
    echo "mechanic_bookings.payment_method updated to VARCHAR(50)\n";
} else {
    echo "Error updating mechanic_bookings: " . $conn->error . "\n";
}

$sql2 = "ALTER TABLE orders MODIFY COLUMN payment_method VARCHAR(50) DEFAULT 'cod';";
if ($conn->query($sql2)) {
    echo "orders.payment_method updated to VARCHAR(50)\n";
} else {
    echo "Error updating orders: " . $conn->error . "\n";
}

$conn->close();
?>
