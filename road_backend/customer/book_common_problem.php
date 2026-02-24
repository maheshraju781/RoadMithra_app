<?php
header('Content-Type: application/json');
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] !== 'POST') {
    die(json_encode(["success" => false, "message" => "Only POST requests are allowed"]));
}

$customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
$worker_id = isset($_POST['worker_id']) ? (int)$_POST['worker_id'] : 0;
$problem_type = isset($_POST['problem_type']) ? $_POST['problem_type'] : '';
$vehicle_type = isset($_POST['vehicle_type']) ? $_POST['vehicle_type'] : '';
$amount = isset($_POST['amount']) ? (double)$_POST['amount'] : 0;
$lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
$lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;

if (!$customer_id || !$worker_id || !$problem_type) {
    die(json_encode(["success" => false, "message" => "Missing required fields"]));
}

// Fetch customer details
$custRes = $conn->query("SELECT name, phone FROM customers WHERE id = $customer_id");
$cust = $custRes->fetch_assoc();
$customer_name = $cust ? $cust['name'] : 'Unknown';
$customer_phone = $cust ? $cust['phone'] : '';

// Fetch worker details (to get shop_id if available)
$workRes = $conn->query("SELECT shop_id, type FROM workers WHERE id = $worker_id");
$work = $workRes->fetch_assoc();
$shop_id = $work ? $work['shop_id'] : null;

// Insert into mechanic_bookings
$query = "INSERT INTO mechanic_bookings 
          (customer_id, shop_id, worker_id, vehicle_type, problem_type, customer_lat, customer_lng, customer_name, customer_phone, amount, status) 
          VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, 'pending')";

$stmt = $conn->prepare($query);
$stmt->bind_param("iiissddssd", $customer_id, $shop_id, $worker_id, $vehicle_type, $problem_type, $lat, $lng, $customer_name, $customer_phone, $amount);

if ($stmt->execute()) {
    $booking_id = $stmt->insert_id;
    
    // Notify worker (logic goes here, but for now we just return success)
    
    echo json_encode([
        "success" => true, 
        "message" => "Booking successful",
        "data" => ["booking_id" => $booking_id]
    ]);
} else {
    echo json_encode(["success" => false, "message" => "Booking failed: " . $stmt->error]);
}

$stmt->close();
$conn->close();
?>
