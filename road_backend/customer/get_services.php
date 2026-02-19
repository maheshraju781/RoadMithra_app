<?php
require_once __DIR__ . '/../config/database.php';

// Get services for a specific shop
if ($_SERVER['REQUEST_METHOD'] == 'GET' || $_SERVER['REQUEST_METHOD'] == 'POST') {
    $shop_id = isset($_REQUEST['shop_id']) ? (int)$_REQUEST['shop_id'] : 0;

    if ($shop_id <= 0) {
        sendResponse(false, "Shop ID is required");
    }

    $stmt = $conn->prepare("SELECT s.*, so.shop_name FROM services s JOIN shop_owners so ON s.shop_id = so.id WHERE s.shop_id = ? AND s.is_available = 1 ORDER BY s.name ASC");
    $stmt->bind_param("i", $shop_id);
    $stmt->execute();
    $result = $stmt->get_result();

    $services = [];
    while ($row = $result->fetch_assoc()) {
        $services[] = $row;
    }

    sendResponse(true, "Services fetched", ["services" => $services]);
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
