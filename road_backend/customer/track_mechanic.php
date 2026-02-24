<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'GET') {
    $booking_id = isset($_GET['booking_id']) ? (int)$_GET['booking_id'] : 0;

    if ($booking_id <= 0) {
        sendResponse(false, "Invalid booking ID");
        exit;
    }

    // Fetch mechanic booking details
    $stmt = $conn->prepare("
        SELECT 
            mb.id,
            mb.status,
            mb.customer_lat,
            mb.customer_lng,
            w.name AS mechanic_name,
            w.phone AS mechanic_phone,
            w.id AS mechanic_id,
            COALESCE(so.shop_name, w.shop_name, 'Independent') AS shop_name
        FROM mechanic_bookings mb
        LEFT JOIN workers w ON mb.worker_id = w.id
        LEFT JOIN shop_owners so ON mb.shop_id = so.id
        WHERE mb.id = ?
    ");
    $stmt->bind_param("i", $booking_id);
    $stmt->execute();
    $result = $stmt->get_result();
    $booking = $result->fetch_assoc();
    $stmt->close();

    if (!$booking) {
        sendResponse(false, "Booking not found");
        exit;
    }

    // If a mechanic is assigned, try to get their current location
    $mechanic_lat = 0;
    $mechanic_lng = 0;
    if (!empty($booking['mechanic_id'])) {
        $locStmt = $conn->prepare("SELECT latitude, longitude FROM workers WHERE id = ?");
        $locStmt->bind_param("i", $booking['mechanic_id']);
        $locStmt->execute();
        $locResult = $locStmt->get_result();
        $mechRow = $locResult->fetch_assoc();
        $locStmt->close();
        if ($mechRow) {
            $mechanic_lat = $mechRow['latitude'] ?? 0;
            $mechanic_lng = $mechRow['longitude'] ?? 0;
        }
    }

    sendResponse(true, "Tracking data fetched", [
        "booking_id"     => $booking['id'],
        "status"         => $booking['status'] ?? 'accepted',
        "mechanic_name"  => $booking['mechanic_name'] ?? 'Mechanic',
        "mechanic_phone" => $booking['mechanic_phone'] ?? '',
        "shop_name"      => $booking['shop_name'] ?? 'Independent',
        "mechanic_lat"   => (float)$mechanic_lat,
        "mechanic_lng"   => (float)$mechanic_lng,
        "customer_lat"   => (float)$booking['customer_lat'],
        "customer_lng"   => (float)$booking['customer_lng'],
    ]);

} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
