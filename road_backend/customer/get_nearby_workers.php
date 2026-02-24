<?php
header('Content-Type: application/json');
require_once __DIR__ . '/../config/database.php';

$lat = isset($_GET['latitude']) ? (double)$_GET['latitude'] : 0;
$lng = isset($_GET['longitude']) ? (double)$_GET['longitude'] : 0;
$type = isset($_GET['worker_type']) ? $_GET['worker_type'] : '';
$radius = isset($_GET['radius']) ? (int)$_GET['radius'] : 10; // Default 10km

if (!$type) {
    die(json_encode(["success" => false, "message" => "Worker type is required"]));
}

// Map common names to DB types if necessary
$type_map = [
    "puncture_expert" => "puncture_expert",
    "battery_technician" => "battery_technician",
    "towing_driver" => "towing_driver"
];
$db_type = isset($type_map[$type]) ? $type_map[$type] : $type;

// Query for workers near coordinates using Haversine formula
$query = "SELECT w.*, 
          (6371 * acos(cos(radians(?)) * cos(radians(latitude)) * cos(radians(longitude) - radians(?)) + sin(radians(?)) * sin(radians(latitude)))) AS distance 
          FROM workers w 
          WHERE w.type = ? AND w.is_approved = 1 AND w.is_available = 1
          HAVING distance <= ? 
          ORDER BY distance ASC";

$stmt = $conn->prepare($query);
$stmt->bind_param("dddsi", $lat, $lng, $lat, $db_type, $radius);
$stmt->execute();
$result = $stmt->get_result();

$workers = [];
while ($row = $result->fetch_assoc()) {
    // Remove password from response
    unset($row['password']);
    $workers[] = $row;
}

echo json_encode(["success" => true, "data" => ["workers" => $workers]]);
$stmt->close();
$conn->close();
?>
