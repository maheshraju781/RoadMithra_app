<?php
require_once __DIR__ . '/road_backend/config/database.php';

$id = 9; // Test Pending Shop ID
$stmt = $conn->query("SELECT is_approved FROM shop_owners WHERE id = " . $id);

if ($stmt && $stmt->num_rows > 0) {
    $row = $stmt->fetch_assoc();
    echo "Status of ID " . $id . ": " . $row['is_approved'] . "\n";
} else {
    echo "ID " . $id . " Not Found\n";
}
?>
