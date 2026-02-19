<?php
require_once __DIR__ . '/../config/database.php';

if ($_SERVER['REQUEST_METHOD'] == 'POST') {
    $action = isset($_POST['action']) ? trim($_POST['action']) : '';
    $customer_id = isset($_POST['customer_id']) ? (int)$_POST['customer_id'] : 0;
    $part_id = isset($_POST['part_id']) ? (int)$_POST['part_id'] : 0;
    $shop_id = isset($_POST['shop_id']) ? (int)$_POST['shop_id'] : 0;
    $quantity = isset($_POST['quantity']) ? (int)$_POST['quantity'] : 1;

    if ($customer_id <= 0) {
        sendResponse(false, "Customer ID is required");
    }

    switch ($action) {
        case 'add':
            if ($part_id <= 0 || $shop_id <= 0) {
                sendResponse(false, "Part ID and Shop ID are required");
            }
            // Check if item already in cart
            $check = $conn->prepare("SELECT id, quantity FROM cart WHERE customer_id = ? AND part_id = ?");
            $check->bind_param("ii", $customer_id, $part_id);
            $check->execute();
            $existing = $check->get_result();
            if ($existing->num_rows > 0) {
                $row = $existing->fetch_assoc();
                $newQty = $row['quantity'] + $quantity;
                $update = $conn->prepare("UPDATE cart SET quantity = ? WHERE id = ?");
                $update->bind_param("ii", $newQty, $row['id']);
                $update->execute();
                $update->close();
            } else {
                $insert = $conn->prepare("INSERT INTO cart (customer_id, part_id, shop_id, quantity) VALUES (?, ?, ?, ?)");
                $insert->bind_param("iiii", $customer_id, $part_id, $shop_id, $quantity);
                $insert->execute();
                $insert->close();
            }
            $check->close();
            sendResponse(true, "Item added to cart");
            break;

        case 'update':
            $cart_id = isset($_POST['cart_id']) ? (int)$_POST['cart_id'] : 0;
            if ($cart_id <= 0) {
                sendResponse(false, "Cart ID is required");
            }
            if ($quantity <= 0) {
                $del = $conn->prepare("DELETE FROM cart WHERE id = ? AND customer_id = ?");
                $del->bind_param("ii", $cart_id, $customer_id);
                $del->execute();
                $del->close();
                sendResponse(true, "Item removed from cart");
            } else {
                $update = $conn->prepare("UPDATE cart SET quantity = ? WHERE id = ? AND customer_id = ?");
                $update->bind_param("iii", $quantity, $cart_id, $customer_id);
                $update->execute();
                $update->close();
                sendResponse(true, "Cart updated");
            }
            break;

        case 'remove':
            $cart_id = isset($_POST['cart_id']) ? (int)$_POST['cart_id'] : 0;
            $del = $conn->prepare("DELETE FROM cart WHERE id = ? AND customer_id = ?");
            $del->bind_param("ii", $cart_id, $customer_id);
            $del->execute();
            $del->close();
            sendResponse(true, "Item removed from cart");
            break;

        case 'clear':
            $del = $conn->prepare("DELETE FROM cart WHERE customer_id = ?");
            $del->bind_param("i", $customer_id);
            $del->execute();
            $del->close();
            sendResponse(true, "Cart cleared");
            break;

        default:
            sendResponse(false, "Invalid action");
    }
} else if ($_SERVER['REQUEST_METHOD'] == 'GET') {
    // Get cart items
    $customer_id = isset($_GET['customer_id']) ? (int)$_GET['customer_id'] : 0;
    if ($customer_id <= 0) {
        sendResponse(false, "Customer ID is required");
    }
    $stmt = $conn->prepare("SELECT c.id as cart_id, c.quantity, c.shop_id, sp.id as part_id, sp.name, sp.price, sp.image_url, sp.category, so.shop_name FROM cart c JOIN spare_parts sp ON c.part_id = sp.id JOIN shop_owners so ON c.shop_id = so.id WHERE c.customer_id = ?");
    $stmt->bind_param("i", $customer_id);
    $stmt->execute();
    $result = $stmt->get_result();
    $items = [];
    $total = 0;
    while ($row = $result->fetch_assoc()) {
        $row['subtotal'] = $row['price'] * $row['quantity'];
        $total += $row['subtotal'];
        $items[] = $row;
    }
    sendResponse(true, "Cart fetched", ["items" => $items, "total" => $total]);
    $stmt->close();
}
$conn->close();
?>
