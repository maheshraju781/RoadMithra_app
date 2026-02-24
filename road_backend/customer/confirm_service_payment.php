<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $booking_id = isset($_POST['booking_id']) ? (int)$_POST['booking_id'] : 0;
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $payment_method = isset($_POST['payment_method']) ? trim($_POST['payment_method']) : 'online';
    $amount = isset($_POST['amount']) ? (double)$_POST['amount'] : 0.0;

    if ($booking_id <= 0 || $customer_id <= 0) {
        sendResponse(false, "Invalid booking or customer ID");
        exit;
    }

    // Update the booking with payment info and change status if it was pending
    // Usually, status changes from 'pending' to 'assigned' or 'confirmed'
    // For common problems, it's already 'assigned' in book_common_problem.php if a worker was selected.
    
    $stmt = $conn->prepare("UPDATE mechanic_bookings SET status = 'confirmed', payment_method = ?, amount = ? WHERE id = ? AND customer_id = ?");
    $stmt->bind_param("sdii", $payment_method, $amount, $booking_id, $customer_id);

    if ($stmt->execute()) {
        sendResponse(true, "Payment confirmed. Booking is now active.");
    } else {
        sendResponse(false, "Failed to confirm payment: " . $conn->error);
    }
    $stmt->close();
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
