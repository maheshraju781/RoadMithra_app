<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
    $password = isset($_POST['password']) ? trim($_POST['password']) : '';
    $fcm_token = isset($_POST['fcm_token']) ? trim($_POST['fcm_token']) : '';

    if (empty($phone) || empty($password)) {
        sendResponse(false, "Phone and password are required");
    }

    $stmt = $conn->prepare("SELECT id, shop_name, owner_name, email, phone, shop_type, latitude, longitude, address, is_open, is_approved FROM shop_owners WHERE phone = ? AND password = ?");
    if ($stmt === false) {
        sendResponse(false, "SQL Error: " . $conn->error);
    }

    $stmt->bind_param("ss", $phone, $password);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result->num_rows > 0) {
        $owner = $result->fetch_assoc();
        if ($owner['is_approved'] == 0) {
            sendResponse(false, "Your account is pending admin approval");
        }
        // Update FCM token
        if (!empty($fcm_token)) {
            $update = $conn->prepare("UPDATE shop_owners SET fcm_token = ? WHERE id = ?");
            $update->bind_param("si", $fcm_token, $owner['id']);
            $update->execute();
            $update->close();
        }
        sendResponse(true, "Login successful", ["owner" => $owner]);
    } else {
        // Check if phone even exists
        $check = $conn->prepare("SELECT id FROM shop_owners WHERE phone = ?");
        $check->bind_param("s", $phone);
        $check->execute();
        if ($check->get_result()->num_rows > 0) {
            sendResponse(false, "Incorrect password");
        } else {
            sendResponse(false, "Account not found. Please register first.");
        }
        $check->close();
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
