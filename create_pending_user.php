<?php
require_once __DIR__ . '/road_backend/config/database.php';

// Corrected Column List (Added email)
$stmt = $conn->prepare("INSERT INTO shop_owners (shop_name, owner_name, phone, email, password, shop_type, latitude, longitude, address, is_approved) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)");
$name = "Test Pending Shop";
$owner = "Tester";
$phone = "9888777666";
$email = "test@test.com";
$pass = "123";
$type = "mechanic";
$lat = 12.0;
$lng = 77.0;
$addr = "Test Address";

$stmt->bind_param("ssssssdds", $name, $owner, $phone, $email, $pass, $type, $lat, $lng, $addr);

if ($stmt->execute()) {
    echo "Created Pending Owner ID: " . $stmt->insert_id . "\n";
} else {
    echo "Error: " . $stmt->error . "\n";
}
$stmt->close();
?>
