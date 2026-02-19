<?php
require_once __DIR__ . '/../config/database.php';

// Get spare parts for a shop
if ($_SERVER['REQUEST_METHOD'] == 'GET' || $_SERVER['REQUEST_METHOD'] == 'POST') {
    $shop_id = isset($_REQUEST['shop_id']) ? (int)$_REQUEST['shop_id'] : 0;
    $category = isset($_REQUEST['category']) ? trim($_REQUEST['category']) : '';
    $search = isset($_REQUEST['search']) ? trim($_REQUEST['search']) : '';

    $query = "SELECT sp.*, so.shop_name FROM spare_parts sp JOIN shop_owners so ON sp.shop_id = so.id WHERE sp.quantity > 0";
    $params = [];
    $types = "";

    if ($shop_id > 0) {
        $query .= " AND sp.shop_id = ?";
        $params[] = $shop_id;
        $types .= "i";
    }
    if (!empty($category)) {
        $query .= " AND sp.category = ?";
        $params[] = $category;
        $types .= "s";
    }
    if (!empty($search)) {
        $query .= " AND sp.name LIKE ?";
        $params[] = "%" . $search . "%";
        $types .= "s";
    }
    $query .= " ORDER BY sp.name ASC";

    $stmt = $conn->prepare($query);
    if (!empty($params)) {
        $stmt->bind_param($types, ...$params);
    }
    $stmt->execute();
    $result = $stmt->get_result();

    $parts = [];
    while ($row = $result->fetch_assoc()) {
        $parts[] = $row;
    }

    sendResponse(true, "Parts fetched", ["parts" => $parts]);
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
