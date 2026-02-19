<?php
require_once __DIR__ . '/../config/database.php';

// Towing request
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $shop_id = isset($_POST['shop_id']) ? (int)$_POST['shop_id'] : 0;
    $vehicle_type = isset($_POST['vehicle_type']) ? trim($_POST['vehicle_type']) : '2-wheeler';
    $customer_lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
    $customer_lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;
    $customer_address = isset($_POST['customer_address']) ? trim($_POST['customer_address']) : '';
    $customer_phone = isset($_POST['customer_phone']) ? trim($_POST['customer_phone']) : '';
    $payment_method = isset($_POST['payment_method']) ? trim($_POST['payment_method']) : 'cod';

    if ($customer_id <= 0 || $shop_id <= 0) {
        sendResponse(false, "Customer and Shop IDs are required");
    }

    // Handle vehicle image upload
    $vehicle_image = '';
    if (isset($_FILES['vehicle_image']) && $_FILES['vehicle_image']['error'] == 0) {
        $upload_dir = __DIR__ . '/../uploads/towing/';
        if (!is_dir($upload_dir)) {
            mkdir($upload_dir, 0777, true);
        }
        $filename = time() . '_' . basename($_FILES['vehicle_image']['name']);
        $target = $upload_dir . $filename;
        if (move_uploaded_file($_FILES['vehicle_image']['tmp_name'], $target)) {
            $vehicle_image = 'uploads/towing/' . $filename;
        }
    }

    $stmt = $conn->prepare("INSERT INTO towing_requests (customer_id, shop_id, vehicle_type, vehicle_image, customer_lat, customer_lng, customer_address, customer_phone, payment_method) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)");
    $stmt->bind_param("iissddss", $customer_id, $shop_id, $vehicle_type, $vehicle_image, $customer_lat, $customer_lng, $customer_address, $customer_phone, $payment_method);

    if ($stmt->execute()) {
        sendResponse(true, "Towing request sent", ["request_id" => $stmt->insert_id]);
    } else {
        sendResponse(false, "Request failed: " . $stmt->error);
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
