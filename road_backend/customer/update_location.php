<?php
require_once __DIR__ . '/../config/database.php';

// Update customer location
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $latitude = isset($_POST['latitude']) ? (double)$_POST['latitude'] : 0;
    $longitude = isset($_POST['longitude']) ? (double)$_POST['longitude'] : 0;

    if ($customer_id <= 0) {
        sendResponse(false, "Customer ID is required");
    }

    $stmt = $conn->prepare("UPDATE customers SET latitude = ?, longitude = ? WHERE id = ?");
    $stmt->bind_param("ddi", $latitude, $longitude, $customer_id);
    $stmt->execute();
    $stmt->close();

    sendResponse(true, "Location updated");
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
