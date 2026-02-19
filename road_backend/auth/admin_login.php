<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $username = isset($_POST['username']) ? trim($_POST['username']) : '';
    $password = isset($_POST['password']) ? trim($_POST['password']) : '';

    if (empty($username) || empty($password)) {
        sendResponse(false, "Username and password are required");
    }

    $stmt = $conn->prepare("SELECT id, username, email FROM admin WHERE username = ? AND password = ?");
    if ($stmt === false) {
        sendResponse(false, "SQL Error: " . $conn->error);
    }

    $stmt->bind_param("ss", $username, $password);
    $stmt->execute();
    $result = $stmt->get_result();

    if ($result->num_rows > 0) {
        $admin = $result->fetch_assoc();
        sendResponse(true, "Login successful", ["admin" => $admin]);
    } else {
        sendResponse(false, "Invalid credentials");
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
