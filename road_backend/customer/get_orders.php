<?php
require_once __DIR__ . '/../config/database.php';

// Get customer's bookings and orders
if ($_SERVER['REQUEST_METHOD'] == 'GET' || $_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_REQUEST['customer_id']) ? (int)$_REQUEST['customer_id'] : 0;
    $type = isset($_REQUEST['type']) ? trim($_REQUEST['type']) : 'all'; // bookings, orders, all

    if ($customer_id <= 0) {
        sendResponse(false, "Customer ID is required");
    }

    $data = [];

    if ($type == 'bookings' || $type == 'all') {
        // Fetch standard service bookings
        $stmt = $conn->prepare("SELECT sb.*, s.name as service_name, so.shop_name, so.phone as shop_phone, w.name as worker_name, w.phone as worker_phone, w.latitude as worker_lat, w.longitude as worker_lng, 'standard' as booking_type FROM service_bookings sb LEFT JOIN services s ON sb.service_id = s.id JOIN shop_owners so ON sb.shop_id = so.id LEFT JOIN workers w ON sb.worker_id = w.id WHERE sb.customer_id = ? ORDER BY sb.booked_at DESC");
        $stmt->bind_param("i", $customer_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $bookings = [];
        while ($row = $result->fetch_assoc()) {
            $bookings[] = $row;
        }
        $stmt->close();

        // Fetch mechanic bookings
        $mStmt = $conn->prepare("SELECT mb.*, CONCAT(mb.vehicle_type, ': ', mb.problem_type) as service_name, so.shop_name, so.phone as shop_phone, w.name as worker_name, w.phone as worker_phone, w.latitude as worker_lat, w.longitude as worker_lng, 'mechanic' as booking_type, mb.created_at as booked_at FROM mechanic_bookings mb JOIN shop_owners so ON mb.shop_id = so.id LEFT JOIN workers w ON mb.worker_id = w.id WHERE mb.customer_id = ? ORDER BY mb.created_at DESC");
        $mStmt->bind_param("i", $customer_id);
        $mStmt->execute();
        $mResult = $mStmt->get_result();
        while ($row = $mResult->fetch_assoc()) {
            $bookings[] = $row;
        }
        $mStmt->close();

        // Sort combined bookings by date
        usort($bookings, function($a, $b) {
            return strcmp($b['booked_at'], $a['booked_at']);
        });

        $data['bookings'] = $bookings;
    }

    if ($type == 'orders' || $type == 'all') {
        // Fetch Standard Orders
        $stmt = $conn->prepare("SELECT o.*, so.shop_name, so.phone as shop_phone, w.name as worker_name, w.phone as worker_phone, w.latitude as worker_lat, w.longitude as worker_lng, 'standard' as order_type FROM orders o JOIN shop_owners so ON o.shop_id = so.id LEFT JOIN workers w ON o.worker_id = w.id WHERE o.customer_id = ? ORDER BY o.ordered_at DESC");
        $stmt->bind_param("i", $customer_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $orders = [];
        while ($row = $result->fetch_assoc()) {
            $itemStmt = $conn->prepare("SELECT oi.*, sp.name as part_name FROM order_items oi JOIN spare_parts sp ON oi.part_id = sp.id WHERE oi.order_id = ?");
            $itemStmt->bind_param("i", $row['id']);
            $itemStmt->execute();
            $itemResult = $itemStmt->get_result();
            $items = [];
            while ($item = $itemResult->fetch_assoc()) $items[] = $item;
            $row['items'] = $items;
            $row['items_count'] = count($items);
            $orders[] = $row;
            $itemStmt->close();
        }
        $stmt->close();

        // Fetch Enhanced Orders
        $stmt = $conn->prepare("SELECT *, 'enhanced' as order_type FROM spare_parts_orders WHERE customer_id = ? ORDER BY created_at DESC");
        $stmt->bind_param("i", $customer_id);
        $stmt->execute();
        $result = $stmt->get_result();
        while ($row = $result->fetch_assoc()) {
            $row['ordered_at'] = $row['created_at']; // Alias for sorting/consistency
            $row['shop_name'] = "Multi-Shop Order"; // Default label
            
            // Get items
            $itemStmt = $conn->prepare("SELECT * FROM spare_parts_order_items WHERE order_id = ?");
            $itemStmt->bind_param("i", $row['id']);
            $itemStmt->execute();
            $items = [];
            $ir = $itemStmt->get_result();
            while ($item = $ir->fetch_assoc()) $items[] = $item;
            $row['items'] = $items;
            $row['items_count'] = count($items);
            
            // If it's only one shop, get the name
            if ($row['items_count'] > 0) {
                $firstShopId = $items[0]['shop_id'];
                $shopRes = $conn->query("SELECT shop_name FROM shop_owners WHERE id = $firstShopId");
                if ($shopRes && $shopRes->num_rows > 0) {
                    $row['shop_name'] = $shopRes->fetch_assoc()['shop_name'];
                    if ($row['items_count'] > 1) $row['shop_name'] .= " + other shops";
                }
            }
            
            $orders[] = $row;
            $itemStmt->close();
        }
        $stmt->close();

        // Sort combined orders
        usort($orders, function($a, $b) {
            return strcmp($b['ordered_at'], $a['ordered_at']);
        });

        $data['orders'] = $orders;
    }

    sendResponse(true, "Data fetched", $data);
} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
