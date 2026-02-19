<?php
require_once __DIR__ . '/../config/database.php';

// Place a spare parts order
if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $shop_id = isset($_POST['shop_id']) ? (int)$_POST['shop_id'] : 0;
    $payment_method = isset($_POST['payment_method']) ? trim($_POST['payment_method']) : 'cash';
    $total_amount = isset($_POST['total_amount']) ? (double)$_POST['total_amount'] : 0;
    $items_json = isset($_POST['items']) ? $_POST['items'] : '';

    if ($customer_id <= 0 || $shop_id <= 0 || empty($items_json)) {
        sendResponse(false, "Invalid order data");
    }

    $items = json_decode($items_json, true);
    if (empty($items)) {
        sendResponse(false, "No items in cart");
    }

    // Start transaction
    $conn->begin_transaction();

    try {
        $stmt = $conn->prepare("INSERT INTO orders (customer_id, shop_id, total_amount, payment_method, status) VALUES (?, ?, ?, ?, 'pending')");
        $stmt->bind_param("iids", $customer_id, $shop_id, $total_amount, $payment_method);
        $stmt->execute();
        $order_id = $stmt->insert_id;
        $stmt->close();

        $itemStmt = $conn->prepare("INSERT INTO order_items (order_id, part_id, quantity, price) VALUES (?, ?, ?, ?)");
        foreach ($items as $item) {
            $part_id = (int)$item['part_id'];
            $qty = (int)$item['quantity'];
            $price = (double)$item['price'];
            $itemStmt->bind_param("iiid", $order_id, $part_id, $qty, $price);
            $itemStmt->execute();

            // Update inventory
            $conn->query("UPDATE spare_parts SET quantity = quantity - $qty WHERE id = $part_id");
        }
        $itemStmt->close();

        // Create notification for shop owner
        $notifStmt = $conn->prepare("INSERT INTO notifications (user_id, user_type, title, message) VALUES (?, 'owner', 'New Order', 'You have received a new order for spare parts.')");
        $notifStmt->bind_param("i", $shop_id);
        $notifStmt->execute();
        $notifStmt->close();

        $conn->commit();
        sendResponse(true, "Order placed successfully. Shop owner will confirm soon.", ["order_id" => $order_id]);
    } catch (Exception $e) {
        $conn->rollback();
        sendResponse(false, "Failed to place order: " . $e->getMessage());
    }

} else {
    sendResponse(false, "Invalid request method");
}
$conn->close();
?>
