<?php
require_once __DIR__ . '/../config/database.php';

// Book a mechanic service
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $shop_id = isset($_POST['shop_id']) ? (int)$_POST['shop_id'] : 0;
    $service_id = isset($_POST['service_id']) ? (int)$_POST['service_id'] : 0;
    $vehicle_type = isset($_POST['vehicle_type']) ? trim($_POST['vehicle_type']) : '2-wheeler';
    $issue_title = isset($_POST['issue_title']) ? trim($_POST['issue_title']) : '';
    $issue_description = isset($_POST['issue_description']) ? trim($_POST['issue_description']) : '';
    $customer_lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
    $customer_lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;
    $customer_address = isset($_POST['customer_address']) ? trim($_POST['customer_address']) : '';
    $customer_name = isset($_POST['customer_name']) ? trim($_POST['customer_name']) : '';
    $customer_phone = isset($_POST['customer_phone']) ? trim($_POST['customer_phone']) : '';
    $payment_method = isset($_POST['payment_method']) ? trim($_POST['payment_method']) : 'cod';

    if ($customer_id <= 0 || $shop_id <= 0) {
        sendResponse(false, "Customer ID and Shop ID are required");
    }

    // Handle image upload
    $issue_image = '';
    $upload_dir = __DIR__ . '/../uploads/issues/';
    if (!is_dir($upload_dir)) {
        mkdir($upload_dir, 0777, true);
    }

    if (isset($_FILES['issue_image']) && $_FILES['issue_image']['error'] == 0) {
        $filename = time() . '_' . basename($_FILES['issue_image']['name']);
        $target = $upload_dir . $filename;
        if (move_uploaded_file($_FILES['issue_image']['tmp_name'], $target)) {
            $issue_image = 'uploads/issues/' . $filename;
        }
    } else if (isset($_POST['base64_image']) && !empty($_POST['base64_image'])) {
        $data = $_POST['base64_image'];
        $filename = "img_" . time() . ".jpg";
        $target = $upload_dir . $filename;
        $decodedData = base64_decode($data);
        if (file_put_contents($target, $decodedData)) {
            $issue_image = 'uploads/issues/' . $filename;
        }
    }

    // Get service price
    $amount = 0;
    if ($service_id > 0) {
        $priceStmt = $conn->prepare("SELECT price FROM services WHERE id = ?");
        if ($priceStmt) {
            $priceStmt->bind_param("i", $service_id);
            $priceStmt->execute();
            $priceStmt->bind_result($svc_price);
            if ($priceStmt->fetch()) {
                $amount = $svc_price;
            }
            $priceStmt->close();
        }
    }

    // Use NULL if service_id is 0 to avoid FK constraint issues
    // Using a typed integer or null for bind_param
    $final_service_id = ($service_id > 0) ? (int)$service_id : NULL;

    $query = "INSERT INTO service_bookings (customer_id, shop_id, service_id, vehicle_type, issue_title, issue_description, issue_image, customer_lat, customer_lng, customer_address, customer_name, customer_phone, payment_method, amount) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)";
    $stmt = $conn->prepare($query);
    
    if (!$stmt) {
        sendResponse(false, "SQL Prepare Error: " . $conn->error);
    }

    // Explicitly casting variables for safety
    $cust_id = (int)$customer_id;
    $sh_id = (int)$shop_id;
    $v_type = (string)$vehicle_type;
    $i_title = (string)$issue_title;
    $i_desc = (string)$issue_description;
    $i_img = (string)$issue_image;
    $c_lat = (double)$customer_lat;
    $c_lng = (double)$customer_lng;
    $c_addr = (string)$customer_address;
    $c_name = (string)$customer_name;
    $c_phone = (string)$customer_phone;
    $p_meth = (string)$payment_method;
    $amt = (double)$amount;

    $stmt->bind_param("iiissssddssssd", $cust_id, $sh_id, $final_service_id, $v_type, $i_title, $i_desc, $i_img, $c_lat, $c_lng, $c_addr, $c_name, $c_phone, $p_meth, $amt);

    if ($stmt->execute()) {
        $booking_id = $stmt->insert_id;
        sendResponse(true, "Service booked successfully", ["booking_id" => $booking_id]);
    } else {
        sendResponse(false, "DB Execute Error: " . $stmt->error);
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
