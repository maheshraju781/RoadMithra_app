<?php
require_once __DIR__ . '/../config/database.php';

// Verify OTP and Register/Login Customer
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
    $name = isset($_POST['name']) ? trim($_POST['name']) : '';
    $email = isset($_POST['email']) ? trim($_POST['email']) : '';
    $is_new = isset($_POST['is_new']) ? $_POST['is_new'] : 'false';
    $fcm_token = isset($_POST['fcm_token']) ? trim($_POST['fcm_token']) : '';
    $latitude = isset($_POST['latitude']) ? (double)$_POST['latitude'] : 0;
    $longitude = isset($_POST['longitude']) ? (double)$_POST['longitude'] : 0;

    if (empty($phone)) {
        sendResponse(false, "Phone number is required");
    }

    if ($is_new == 'true') {
        // Register new customer
        if (empty($name)) {
            sendResponse(false, "Name is required for new registration");
        }
        
        $stmt = $conn->prepare("INSERT INTO customers (name, phone, email, latitude, longitude, fcm_token) VALUES (?, ?, ?, ?, ?, ?)");
        if ($stmt === false) { sendResponse(false, "SQL Error (Register): " . $conn->error); }
        $stmt->bind_param("sssdds", $name, $phone, $email, $latitude, $longitude, $fcm_token);
        if ($stmt->execute()) {
            $customer_id = $stmt->insert_id;
            $stmt->close();
            $stmt2 = $conn->prepare("SELECT id, name, phone, email, latitude, longitude, profile_image FROM customers WHERE id = ?");
            if ($stmt2 === false) { sendResponse(false, "SQL Error (Details): " . $conn->error); }
            $stmt2->bind_param("i", $customer_id);
            $stmt2->execute();
            $customer = $stmt2->get_result()->fetch_assoc();
            $stmt2->close();
            sendResponse(true, "Registration successful", ["customer" => $customer]);
        } else {
            sendResponse(false, "Registration failed: " . $stmt->error);
        }
    } else {
        // Login existing customer
        $stmt = $conn->prepare("SELECT id, name, phone, email, latitude, longitude, profile_image FROM customers WHERE phone = ?");
        if ($stmt === false) { sendResponse(false, "SQL Error (Login): " . $conn->error); }
        $stmt->bind_param("s", $phone);
        $stmt->execute();
        $result = $stmt->get_result();
        if ($result->num_rows > 0) {
            $customer = $result->fetch_assoc();
            // Update FCM token
            if (!empty($fcm_token)) {
                $update = $conn->prepare("UPDATE customers SET fcm_token = ? WHERE id = ?");
                $update->bind_param("si", $fcm_token, $customer['id']);
                $update->execute();
                $update->close();
            }
            sendResponse(true, "Login successful", ["customer" => $customer]);
        } else {
            sendResponse(false, "Customer not found");
        }
        $stmt->close();
    }
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
