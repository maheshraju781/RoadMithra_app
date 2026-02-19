<?php
header('Content-Type: application/json');
require_once '../config/database.php';

// Get POST data
$customer_id = isset($_POST['customer_id']) ? intval($_POST['customer_id']) : 0;
$shop_id = isset($_POST['shop_id']) ? intval($_POST['shop_id']) : 0;
$vehicle_type = isset($_POST['vehicle_type']) ? $_POST['vehicle_type'] : '';
$problem_type = isset($_POST['problem_type']) ? $_POST['problem_type'] : '';
$problem_description = isset($_POST['problem_description']) ? $_POST['problem_description'] : '';
$problem_unknown = isset($_POST['problem_unknown']) ? intval($_POST['problem_unknown']) : 0;
$customer_lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
$customer_lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;
$customer_address = isset($_POST['customer_address']) ? $_POST['customer_address'] : '';
$customer_name = isset($_POST['customer_name']) ? $_POST['customer_name'] : '';
$customer_phone = isset($_POST['customer_phone']) ? $_POST['customer_phone'] : '';
$payment_method = isset($_POST['payment_method']) ? $_POST['payment_method'] : 'cod';

// Handle photos
$photos = isset($_POST['photos']) ? $_POST['photos'] : '[]';
$videos = isset($_POST['videos']) ? $_POST['videos'] : '[]';

// Validate required fields
if ($customer_id == 0 || $shop_id == 0 || empty($vehicle_type)) {
    sendResponse(false, "Missing required fields");
}

try {
    // Insert mechanic booking using MySQLi
    $query = "INSERT INTO mechanic_bookings 
              (customer_id, shop_id, vehicle_type, problem_type, problem_description, 
               problem_unknown, customer_lat, customer_lng, customer_address, 
               customer_name, customer_phone, photos, videos, payment_method, status) 
              VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending')";
    
    $stmt = $conn->prepare($query);
    if (!$stmt) {
        sendResponse(false, "Query preparation failed: " . $conn->error);
    }
    
    $stmt->bind_param("iisssiddssssss", $customer_id, $shop_id, $vehicle_type, $problem_type, 
                                     $problem_description, $problem_unknown, $customer_lat, 
                                     $customer_lng, $customer_address, $customer_name, 
                                     $customer_phone, $photos, $videos, $payment_method);
    
    if ($stmt->execute()) {
        $booking_id = $conn->insert_id;
        sendResponse(true, "Booking created successfully", ["booking_id" => (string)$booking_id]);
    } else {
        sendResponse(false, "Failed to create booking: " . $stmt->error);
    }
    
    $stmt->close();
} catch (Exception $e) {
    sendResponse(false, "Database error: " . $e->getMessage());
}
?>
