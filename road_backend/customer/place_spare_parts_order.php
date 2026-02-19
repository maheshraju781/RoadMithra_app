<?php
header('Content-Type: application/json');
require_once '../config/database.php';

// Get POST data
$customer_id = isset($_POST['customer_id']) ? intval($_POST['customer_id']) : 0;
$items = isset($_POST['items']) ? $_POST['items'] : '[]'; // JSON array
$payment_method = isset($_POST['payment_method']) ? $_POST['payment_method'] : 'cod';
$delivery_address = isset($_POST['customer_address']) ? $_POST['customer_address'] : '';
$customer_name = isset($_POST['customer_name']) ? $_POST['customer_name'] : '';
$customer_phone = isset($_POST['customer_phone']) ? $_POST['customer_phone'] : '';
$customer_lat = isset($_POST['customer_lat']) ? (double)$_POST['customer_lat'] : 0;
$customer_lng = isset($_POST['customer_lng']) ? (double)$_POST['customer_lng'] : 0;
$total_amount = isset($_POST['total_amount']) ? (double)$_POST['total_amount'] : 0;

// Validate required fields
if ($customer_id == 0 || empty($items) || $items == '[]') {
    sendResponse(false, "Missing required fields");
}

// Decode items
$items_array = json_decode($items, true);
if (!is_array($items_array) || count($items_array) == 0) {
    sendResponse(false, "Invalid items data");
}

try {
    // Start transaction
    $conn->begin_transaction();
    
    // Insert order
    $query = "INSERT INTO spare_parts_orders 
              (customer_id, total_amount, payment_method, delivery_address, 
               customer_name, customer_phone, customer_lat, customer_lng, status, payment_status) 
              VALUES 
              (?, ?, ?, ?, ?, ?, ?, ?, 'pending', 'pending')";
    
    $stmt = $conn->prepare($query);
    if (!$stmt) throw new Exception("Order query failed: " . $conn->error);
    
    $stmt->bind_param("idssssdd", $customer_id, $total_amount, $payment_method, $delivery_address, 
                                 $customer_name, $customer_phone, $customer_lat, $customer_lng);
    
    if (!$stmt->execute()) throw new Exception("Failed to insert order: " . $stmt->error);
    
    $order_id = $conn->insert_id;
    $stmt->close();
    
    // Insert order items
    $item_query = "INSERT INTO spare_parts_order_items 
                   (order_id, shop_id, part_id, part_name, quantity, price, brand, size) 
                   VALUES (?, ?, ?, ?, ?, ?, ?, ?)";
    
    $item_stmt = $conn->prepare($item_query);
    if (!$item_stmt) throw new Exception("Item query failed: " . $conn->error);
    
    foreach ($items_array as $item) {
        $shop_id = $item['shop_id'];
        $part_id = $item['part_id'];
        $part_name = $item['part_name'];
        $qty = intval($item['quantity']);
        $price = (double)$item['price'];
        $brand = isset($item['brand']) ? $item['brand'] : '';
        $size = isset($item['size']) ? $item['size'] : '';
        
        $item_stmt->bind_param("iiisidss", $order_id, $shop_id, $part_id, $part_name, $qty, $price, $brand, $size);
        if (!$item_stmt->execute()) throw new Exception("Failed to insert item: " . $item_stmt->error);
        
        // Update stock
        $update_stock = "UPDATE spare_parts SET quantity = quantity - ? WHERE id = ?";
        $stock_stmt = $conn->prepare($update_stock);
        $stock_stmt->bind_param("ii", $qty, $part_id);
        if (!$stock_stmt->execute()) throw new Exception("Stock update failed: " . $stock_stmt->error);
        $stock_stmt->close();
    }
    $item_stmt->close();
    
    // Send notifications to all unique shops in the order
    $unique_shops = array_unique(array_column($items_array, 'shop_id'));
    foreach ($unique_shops as $s_id) {
        $notif_query = "INSERT INTO notifications (user_id, user_type, title, message) VALUES (?, 'owner', 'New Spare Part Order', 'You have received a new order. Check your dashboard for details.')";
        $n_stmt = $conn->prepare($notif_query);
        $n_stmt->bind_param("i", $s_id);
        $n_stmt->execute();
        $n_stmt->close();
    }
    
    // Commit transaction
    $conn->commit();
    
    sendResponse(true, "Order placed successfully", ["order_id" => $order_id]);
    
} catch (Exception $e) {
    // Rollback on error
    $conn->rollback();
    sendResponse(false, "Database error: " . $e->getMessage());
}
?>
