<?php
header('Content-Type: application/json');
require_once '../config/database.php';
ob_clean(); // Prevent whitespace before JSON

// Get parameters
$shop_id = isset($_GET['shop_id']) ? intval($_GET['shop_id']) : 0;
$vehicle_type = isset($_GET['vehicle_type']) ? $_GET['vehicle_type'] : 'both';
$category = isset($_GET['category']) ? $_GET['category'] : '';
$search = isset($_GET['search']) ? $_GET['search'] : '';

if ($shop_id == 0) {
    sendResponse(false, "Shop ID is required");
}

try {
    // Build query using MySQLi
    $query = "SELECT id, shop_id, name, description, price, quantity as stock, 
              image_url, category, vehicle_type, brand, size 
              FROM spare_parts 
              WHERE shop_id = ? 
              AND (vehicle_type = ? OR vehicle_type = 'both')";
    
    $params = [$shop_id, $vehicle_type];
    $types = "is";
    
    if (!empty($category) && $category != 'All') {
        $query .= " AND category = ?";
        $params[] = $category;
        $types .= "s";
    }
    
    if (!empty($search)) {
        $query .= " AND (name LIKE ? OR description LIKE ? OR brand LIKE ?)";
        $search_param = '%' . $search . '%';
        $params[] = $search_param;
        $params[] = $search_param;
        $params[] = $search_param;
        $types .= "sss";
    }
    
    $query .= " ORDER BY name ASC";
    
    // Prepare statement
    $stmt = $conn->prepare($query);
    if (!$stmt) {
        sendResponse(false, "Query preparation failed: " . $conn->error);
    }
    
    // Bind parameters dynamically
    if (!empty($params)) {
        $stmt->bind_param($types, ...$params);
    }
    
    $stmt->execute();
    
    // Use bind_result instead of get_result for better compatibility
    $stmt->store_result();
    $stmt->bind_result($id, $shop_id, $name, $description, $price, $quantity, $image_url, $category, $vehicle_type, $brand, $size);
    
    $parts = [];
    while ($stmt->fetch()) {
        $parts[] = [
            "id" => $id,
            "shop_id" => $shop_id,
            "name" => $name,
            "description" => $description,
            "price" => $price,
            "stock" => $quantity,
            "image_url" => $image_url,
            "category" => $category,
            "vehicle_type" => $vehicle_type,
            "brand" => $brand,
            "size" => $size
        ];
    }
    
    sendResponse(true, "Parts fetched", ["parts" => $parts, "count" => count($parts)]);
    
} catch (Exception $e) {
    sendResponse(false, "Database error: " . $e->getMessage());
}
?>
