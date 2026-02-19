<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $shop_name = isset($_POST['shop_name']) ? trim($_POST['shop_name']) : '';
    $owner_name = isset($_POST['owner_name']) ? trim($_POST['owner_name']) : '';
    $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
    $email = isset($_POST['email']) ? trim($_POST['email']) : '';
    $password = isset($_POST['password']) ? trim($_POST['password']) : '';
    $shop_type = isset($_POST['shop_type']) ? trim($_POST['shop_type']) : '';
    $latitude = isset($_POST['latitude']) ? (double)$_POST['latitude'] : 0;
    $longitude = isset($_POST['longitude']) ? (double)$_POST['longitude'] : 0;
    $address = isset($_POST['address']) ? trim($_POST['address']) : '';

    if (empty($shop_name) || empty($owner_name) || empty($phone) || empty($password) || empty($shop_type)) {
        sendResponse(false, "All required fields must be filled");
    }

    // Check if phone already exists
    $check = $conn->prepare("SELECT id FROM shop_owners WHERE phone = ?");
    $check->bind_param("s", $phone);
    $check->execute();
    if ($check->get_result()->num_rows > 0) {
        sendResponse(false, "Phone number already registered");
    }
    $check->close();

    $stmt = $conn->prepare("INSERT INTO shop_owners (shop_name, owner_name, phone, email, password, shop_type, latitude, longitude, address, is_approved) VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, 0)");
    $stmt->bind_param("ssssssdds", $shop_name, $owner_name, $phone, $email, $password, $shop_type, $latitude, $longitude, $address);

    if ($stmt->execute()) {
        sendResponse(true, "Registration successful. You can now login.", ["owner_id" => $stmt->insert_id]);
    } else {
        sendResponse(false, "Registration failed: " . $stmt->error);
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
