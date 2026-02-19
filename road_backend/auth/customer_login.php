<?php
require_once __DIR__ . '/../config/database.php';

// Customer Login with Phone Number
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';

    if (empty($phone)) {
        sendResponse(false, "Phone number is required");
    }

    // Check if customer exists
    $stmt = $conn->prepare("SELECT id, name, phone, email, profile_image FROM customers WHERE phone = ?");
    
    if ($stmt === false) {
        sendResponse(false, "SQL Prepare Error: " . $conn->error . ". (Make sure you imported the database!)");
    }

    $stmt->bind_param("s", $phone);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result->num_rows > 0) {
        $customer = $result->fetch_assoc();
        $otp = rand(1000, 9999);
        sendResponse(true, "OTP sent successfully", [
            "otp" => $otp,
            "customer" => $customer,
            "is_new" => false
        ]);
    } else {
        $otp = rand(1000, 9999);
        sendResponse(true, "OTP sent successfully", [
            "otp" => $otp,
            "phone" => $phone,
            "is_new" => true
        ]);
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
