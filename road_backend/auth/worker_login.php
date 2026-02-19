<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $worker_id = isset($_POST['worker_id']) ? trim($_POST['worker_id']) : '';
    $password = isset($_POST['password']) ? trim($_POST['password']) : '';
    $fcm_token = isset($_POST['fcm_token']) ? trim($_POST['fcm_token']) : '';

    if (empty($worker_id) || empty($password)) {
        sendResponse(false, "Worker ID and password are required");
    }

    $stmt = $conn->prepare("SELECT w.id, w.shop_id, w.name, w.worker_id, w.phone, w.type, w.is_available, w.is_approved, s.shop_name, s.shop_type FROM workers w LEFT JOIN shop_owners s ON w.shop_id = s.id WHERE w.worker_id = ? AND w.password = ?");
    if ($stmt === false) {
        sendResponse(false, "SQL Error: " . $conn->error);
    }

    $stmt->bind_param("ss", $worker_id, $password);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result->num_rows > 0) {
        $worker = $result->fetch_assoc();
        
        // Added approval check
        if ($worker['is_approved'] == 0) {
            sendResponse(false, "Your account is pending admin approval");
        }

        // Update FCM token
        if (!empty($fcm_token)) {
            $update = $conn->prepare("UPDATE workers SET fcm_token = ? WHERE id = ?");
            $update->bind_param("si", $fcm_token, $worker['id']);
            $update->execute();
            $update->close();
        }
        sendResponse(true, "Login successful", ["worker" => $worker]);
    } else {
        sendResponse(false, "Invalid Worker ID or password");
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
