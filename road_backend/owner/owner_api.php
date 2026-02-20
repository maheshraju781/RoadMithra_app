<?php
require_once __DIR__ . '/../config/database.php';

// Ensure no previous output (like whitespace from includes) pollutes the JSON
ob_clean();

$action = isset($_REQUEST['action']) ? trim($_REQUEST['action']) : '';
$shop_id = isset($_REQUEST['shop_id']) ? (int)$_REQUEST['shop_id'] : 0;

if ($shop_id <= 0 && !in_array($action, ['get_dashboard', 'track_worker'])) {
    sendResponse(false, "Shop ID is required");
}

switch ($action) {
    // ====== WORKERS MANAGEMENT ======
    case 'get_workers':
        $worker_type_filter = isset($_REQUEST['worker_type']) ? trim($_REQUEST['worker_type']) : '';
        if (!empty($worker_type_filter)) {
            $stmt = $conn->prepare("SELECT id, shop_id, name, worker_id, phone, type, is_available, latitude, longitude, 
                                          CASE WHEN is_available = 1 THEN 'Available' ELSE 'Busy' END as status 
                                   FROM workers WHERE shop_id = ? AND is_approved = 1 AND type = ?");
            $stmt->bind_param("is", $shop_id, $worker_type_filter);
        } else {
            $stmt = $conn->prepare("SELECT id, shop_id, name, worker_id, phone, type, is_available, latitude, longitude, 
                                          CASE WHEN is_available = 1 THEN 'Available' ELSE 'Busy' END as status 
                                   FROM workers WHERE shop_id = ? AND is_approved = 1");
            $stmt->bind_param("i", $shop_id);
        }
        $stmt->execute();
        $result = $stmt->get_result();
        $workers = [];
        while ($row = $result->fetch_assoc()) {
            $workers[] = $row;
        }
        sendResponse(true, "Workers fetched", ["workers" => $workers]);
        break;

    case 'add_worker':
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
        $worker_id_val = isset($_POST['worker_id']) ? trim($_POST['worker_id']) : '';
        $password = isset($_POST['password']) ? trim($_POST['password']) : '';
        
        if (empty($name) || empty($phone) || empty($worker_id_val) || empty($password)) {
            sendResponse(false, "Name, phone, worker ID, and password are required");
        }

        // Determine type from shop_owners
        $shopStmt = $conn->prepare("SELECT shop_type FROM shop_owners WHERE id = ?");
        $shopStmt->bind_param("i", $shop_id);
        $shopStmt->execute();
        $shop_type = $shopStmt->get_result()->fetch_assoc()['shop_type'];
        $shopStmt->close();

        // worker in the sense mechanic in mechanic show owner page and delivery person in spare parts shop owner page
        $type = ($shop_type == 'mechanic') ? 'mechanic' : 'delivery';
        
        $stmt = $conn->prepare("INSERT INTO workers (shop_id, name, worker_id, password, phone, type, is_approved) VALUES (?, ?, ?, ?, ?, ?, 1)");
        $stmt->bind_param("isssss", $shop_id, $name, $worker_id_val, $password, $phone, $type);
        if ($stmt->execute()) {
            sendResponse(true, "Worker added successfully", ["id" => $stmt->insert_id]);
        } else {
            sendResponse(false, "Failed to add worker (ID might be taken): " . $stmt->error);
        }
        break;

    case 'update_worker':
        $worker_db_id = isset($_POST['worker_db_id']) ? (int)$_POST['worker_db_id'] : 0;
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $phone = isset($_POST['phone']) ? trim($_POST['phone']) : '';
        $worker_id_val = isset($_POST['worker_id']) ? trim($_POST['worker_id']) : '';
        $password = isset($_POST['password']) ? trim($_POST['password']) : '';

        $query = "UPDATE workers SET name = ?, phone = ?";
        $params = [$name, $phone];
        $types = "ss";

        if (!empty($worker_id_val)) {
            $query .= ", worker_id = ?";
            $params[] = $worker_id_val;
            $types .= "s";
        }
        if (!empty($password)) {
            $query .= ", password = ?";
            $params[] = $password;
            $types .= "s";
        }

        $query .= " WHERE id = ? AND shop_id = ?";
        $params[] = $worker_db_id;
        $params[] = $shop_id;
        $types .= "ii";

        $stmt = $conn->prepare($query);
        $stmt->bind_param($types, ...$params);
        if ($stmt->execute()) {
            sendResponse(true, "Worker updated successfully");
        } else {
            sendResponse(false, "Failed to update worker: " . $stmt->error);
        }
        break;

    case 'delete_worker':
        $worker_db_id = isset($_POST['worker_db_id']) ? (int)$_POST['worker_db_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM workers WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $worker_db_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Worker deleted");
        break;

    // ====== SERVICES MANAGEMENT ======
    case 'get_services':
        $stmt = $conn->prepare("SELECT * FROM services WHERE shop_id = ? ORDER BY name ASC");
        $stmt->bind_param("i", $shop_id);
        $stmt->execute();
        $result = $stmt->get_result();
        $services = [];
        while ($row = $result->fetch_assoc()) {
            $services[] = $row;
        }
        sendResponse(true, "Services fetched", ["services" => $services]);
        break;

    case 'add_service':
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $category = isset($_POST['category']) ? trim($_POST['category']) : '';
        $stmt = $conn->prepare("INSERT INTO services (shop_id, name, description, price, category) VALUES (?, ?, ?, ?, ?)");
        $stmt->bind_param("issds", $shop_id, $name, $description, $price, $category);
        if ($stmt->execute()) {
            sendResponse(true, "Service added", ["service_id" => $stmt->insert_id]);
        } else {
            sendResponse(false, "Failed to add service");
        }
        break;

    case 'update_service':
        $service_id = isset($_POST['service_id']) ? (int)$_POST['service_id'] : 0;
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $is_available = isset($_POST['is_available']) ? (int)$_POST['is_available'] : 1;
        $stmt = $conn->prepare("UPDATE services SET name = ?, description = ?, price = ?, is_available = ? WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ssdiii", $name, $description, $price, $is_available, $service_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Service updated");
        break;

    case 'delete_service':
        $service_id = isset($_POST['service_id']) ? (int)$_POST['service_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM services WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $service_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Service deleted");
        break;

    // ====== INVENTORY MANAGEMENT ======
    case 'get_inventory':
        $filter = isset($_REQUEST['filter']) ? trim($_REQUEST['filter']) : 'all';
        $search = isset($_REQUEST['search']) ? trim($_REQUEST['search']) : '';
        $query = "SELECT * FROM spare_parts WHERE shop_id = ?";
        $params = [$shop_id];
        $types = "i";
        if ($filter == 'in_stock') {
            $query .= " AND quantity > 0";
        } else if ($filter == 'out_of_stock') {
            $query .= " AND quantity = 0";
        }
        if (!empty($search)) {
            $query .= " AND name LIKE ?";
            $params[] = "%" . $search . "%";
            $types .= "s";
        }
        $query .= " ORDER BY name ASC";
        $stmt = $conn->prepare($query);
        if (!empty($params)) {
            $stmt->bind_param($types, ...$params);
        }
        $stmt->execute();
        
        // Use bind_result instead of get_result
        $stmt->store_result();
        // Assuming columns: id, shop_id, name, description, price, quantity, brand, size, image_url, category...
        // We need to match the SELECT * columns. 
        // Safer approach: SELECT specific columns to match bind_result
        $stmt->close();

        // Re-prepare with specific columns to be safe with bind_result
        $query = "SELECT id, shop_id, name, description, price, quantity, category, image_url, brand, size, vehicle_type FROM spare_parts WHERE shop_id = ?";
         if ($filter == 'in_stock') {
            $query .= " AND quantity > 0";
        } else if ($filter == 'out_of_stock') {
            $query .= " AND quantity = 0";
        }
        if (!empty($search)) {
            $query .= " AND name LIKE ?";
        }
        $query .= " ORDER BY name ASC";
        
        $stmt = $conn->prepare($query);
        if (!empty($params)) {
            $stmt->bind_param($types, ...$params);
        }
        $stmt->execute();
        $stmt->store_result();
        $stmt->bind_result($id, $shop_id, $name, $description, $price, $quantity, $category, $image_url, $brand, $size, $vehicle_type);
        
        $items = [];
        $in_stock = 0;
        $out_of_stock = 0;
        while ($stmt->fetch()) {
            $row = [
                "id" => $id, "shop_id" => $shop_id, "name" => $name, "description" => $description,
                "price" => $price, "quantity" => $quantity, "category" => $category, 
                "image_url" => $image_url, "brand" => $brand, "size" => $size, "vehicle_type" => $vehicle_type
            ];
            $items[] = $row;
            if ($quantity > 0) $in_stock++;
            else $out_of_stock++;
        }
        sendResponse(true, "Inventory fetched", [
            "inventory" => $items,
            "total" => count($items),
            "in_stock" => $in_stock,
            "out_of_stock" => $out_of_stock
        ]);
        break;

    case 'add_item':
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $quantity = isset($_POST['quantity']) ? (int)$_POST['quantity'] : 0;
        $category = isset($_POST['category']) ? trim($_POST['category']) : '';
        
        $image_url = '';
        if (isset($_FILES['image']) && $_FILES['image']['error'] == 0) {
            $upload_dir = __DIR__ . '/../uploads/products/';
            if (!is_dir($upload_dir)) mkdir($upload_dir, 0777, true);
            $filename = time() . '_' . basename($_FILES['image']['name']);
            if (move_uploaded_file($_FILES['image']['tmp_name'], $upload_dir . $filename)) {
                $image_url = 'uploads/products/' . $filename;
            }
        }
        $stmt = $conn->prepare("INSERT INTO spare_parts (shop_id, name, description, price, quantity, image_url, category) VALUES (?, ?, ?, ?, ?, ?, ?)");
        $stmt->bind_param("issdiss", $shop_id, $name, $description, $price, $quantity, $image_url, $category);
        if ($stmt->execute()) {
            sendResponse(true, "Item added", ["item_id" => $stmt->insert_id]);
        } else {
            sendResponse(false, "Failed to add item");
        }
        break;

    case 'update_item':
        $item_id = isset($_POST['item_id']) ? (int)$_POST['item_id'] : 0;
        $name = isset($_POST['name']) ? trim($_POST['name']) : '';
        $description = isset($_POST['description']) ? trim($_POST['description']) : '';
        $price = isset($_POST['price']) ? (double)$_POST['price'] : 0;
        $quantity = isset($_POST['quantity']) ? (int)$_POST['quantity'] : 0;
        $category = isset($_POST['category']) ? trim($_POST['category']) : '';
        $stmt = $conn->prepare("UPDATE spare_parts SET name = ?, description = ?, price = ?, quantity = ?, category = ? WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ssdisii", $name, $description, $price, $quantity, $category, $item_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Item updated");
        break;

    case 'delete_item':
        $item_id = isset($_POST['item_id']) ? (int)$_POST['item_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM spare_parts WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $item_id, $shop_id);
        $stmt->execute();
        sendResponse(true, "Item deleted");
        break;

    // ====== SHOP STATUS ======
    case 'toggle_shop':
        $is_open = isset($_POST['is_open']) ? (int)$_POST['is_open'] : 0;
        $stmt = $conn->prepare("UPDATE shop_owners SET is_open = ? WHERE id = ?");
        $stmt->bind_param("ii", $is_open, $shop_id);
        $stmt->execute();
        sendResponse(true, $is_open ? "Shop opened" : "Shop closed");
        break;

    // ====== BOOKINGS / ORDERS ======
    case 'get_service_bookings':
    case 'get_bookings':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : '';
        $bookings = [];

        // 1. Fetch from service_bookings
        $q1 = "SELECT sb.*, c.name as customer_name_db, c.phone as customer_phone_db, 
                      COALESCE(s.name, sb.issue_title, 'Custom Issue') as service_name,
                      'standard' as booking_type
               FROM service_bookings sb 
               JOIN customers c ON sb.customer_id = c.id 
               LEFT JOIN services s ON sb.service_id = s.id 
               WHERE sb.shop_id = ?";
        if (!empty($status)) $q1 .= " AND sb.status = ?";
        
        $stmt1 = $conn->prepare($q1);
        if (!empty($status)) $stmt1->bind_param("is", $shop_id, $status);
        else $stmt1->bind_param("i", $shop_id);
        $stmt1->execute();
        $res1 = $stmt1->get_result();
        while ($row = $res1->fetch_assoc()) {
            $row['booked_at_formatted'] = $row['booked_at'];
            $bookings[] = $row;
        }
        $stmt1->close();

        // 2. Fetch from mechanic_bookings (Enhanced)
        $q2 = "SELECT mb.*, c.name as customer_name_db, c.phone as customer_phone_db,
                      CONCAT(mb.vehicle_type, ': ', mb.problem_type) as service_name,
                      'mechanic' as booking_type
               FROM mechanic_bookings mb
               JOIN customers c ON mb.customer_id = c.id
               WHERE mb.shop_id = ?";
        if (!empty($status)) $q2 .= " AND mb.status = ?";

        $stmt2 = $conn->prepare($q2);
        if (!empty($status)) $stmt2->bind_param("is", $shop_id, $status);
        else $stmt2->bind_param("i", $shop_id);
        $stmt2->execute();
        $res2 = $stmt2->get_result();
        while ($row = $res2->fetch_assoc()) {
            $row['booked_at'] = $row['created_at']; // UNIFY date column
            $row['booked_at_formatted'] = $row['created_at'];
            $bookings[] = $row;
        }
        $stmt2->close();

        // Sort by date descending
        usort($bookings, function($a, $b) {
            return strcmp($b['booked_at_formatted'], $a['booked_at_formatted']);
        });

        sendResponse(true, "Bookings fetched", ["bookings" => $bookings]);
        break;

    case 'get_shop_orders':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : '';
        
        // 1. Fetch Standard Orders
        $q1 = "SELECT o.*, c.name as customer_name_db, c.phone as customer_phone_db, 'standard' as order_type 
               FROM orders o 
               JOIN customers c ON o.customer_id = c.id 
               WHERE o.shop_id = ?";
        if (!empty($status)) $q1 .= " AND o.status = ?";
        
        $stmt1 = $conn->prepare($q1);
        if (!empty($status)) $stmt1->bind_param("is", $shop_id, $status);
        else $stmt1->bind_param("i", $shop_id);
        $stmt1->execute();
        $res1 = $stmt1->get_result();
        
        $orders = [];
        while ($row = $res1->fetch_assoc()) {
            // Get order items from standard table
            $itemStmt = $conn->prepare("SELECT oi.*, sp.name as part_name FROM order_items oi JOIN spare_parts sp ON oi.part_id = sp.id WHERE oi.order_id = ?");
            $itemStmt->bind_param("i", $row['id']);
            $itemStmt->execute();
            $items = [];
            $ir = $itemStmt->get_result();
            while ($item = $ir->fetch_assoc()) $items[] = $item;
            $row['items'] = $items;
            $row['items_count'] = count($items);
            $orders[] = $row;
            $itemStmt->close();
        }
        $stmt1->close();

        // 2. Fetch Enhanced Orders (where this shop has items)
        $q2 = "SELECT DISTINCT spo.*, c.name as customer_name_db, c.phone as customer_phone_db, 'enhanced' as order_type 
               FROM spare_parts_orders spo 
               JOIN spare_parts_order_items spoi ON spo.id = spoi.order_id 
               JOIN customers c ON spo.customer_id = c.id 
               WHERE spoi.shop_id = ?";
        if (!empty($status)) $q2 .= " AND spo.status = ?";
        
        $stmt2 = $conn->prepare($q2);
        if (!empty($status)) $stmt2->bind_param("is", $shop_id, $status);
        else $stmt2->bind_param("i", $shop_id);
        $stmt2->execute();
        $res2 = $stmt2->get_result();
        
        while ($row = $res2->fetch_assoc()) {
            // Get ONLY items for THIS shop from enhanced table
            $itemStmt = $conn->prepare("SELECT * FROM spare_parts_order_items WHERE order_id = ? AND shop_id = ?");
            $itemStmt->bind_param("ii", $row['id'], $shop_id);
            $itemStmt->execute();
            $items = [];
            $ir = $itemStmt->get_result();
            while ($item = $ir->fetch_assoc()) $items[] = $item;
            $row['items'] = $items;
            $row['items_count'] = count($items);
            // Rename columns to match standard format if necessary
            $row['ordered_at'] = $row['created_at']; 
            $orders[] = $row;
            $itemStmt->close();
        }
        $stmt2->close();

        // Sort by date
        usort($orders, function($a, $b) {
            return strcmp($b['ordered_at'], $a['ordered_at']);
        });

        sendResponse(true, "Orders fetched", ["orders" => $orders]);
        break;

    case 'assign_worker':
        $booking_id = isset($_POST['booking_id']) ? (int)$_POST['booking_id'] : 0;
        $order_id = isset($_POST['order_id']) ? (int)$_POST['order_id'] : 0;
        $worker_id = isset($_POST['worker_id']) ? (int)$_POST['worker_id'] : 0;
        $assign_type = isset($_POST['assign_type']) ? trim($_POST['assign_type']) : 'booking';
        $booking_type = isset($_POST['booking_type']) ? trim($_POST['booking_type']) : 'standard';

        if ($worker_id <= 0) sendResponse(false, "Worker ID is required");

        if ($assign_type == 'booking' && $booking_id > 0) {
            $table = ($booking_type == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
            
            $stmt = $conn->prepare("UPDATE $table SET worker_id = ?, status = 'assigned' WHERE id = ? AND shop_id = ?");
            $stmt->bind_param("iii", $worker_id, $booking_id, $shop_id);
            if ($stmt->execute() && $conn->affected_rows > 0) {
                // Mark worker as unavailable
                $wStmt = $conn->prepare("UPDATE workers SET is_available = 0 WHERE id = ?");
                $wStmt->bind_param("i", $worker_id);
                $wStmt->execute();
                $wStmt->close();
                sendResponse(true, "Worker assigned to $booking_type booking");
            } else {
                // If standard failed, maybe it's mechanic (fallback if type not provided correctly)
                if ($booking_type == 'standard') {
                    $stmt2 = $conn->prepare("UPDATE mechanic_bookings SET worker_id = ?, status = 'assigned' WHERE id = ? AND shop_id = ?");
                    $stmt2->bind_param("iii", $worker_id, $booking_id, $shop_id);
                    if ($stmt2->execute() && $conn->affected_rows > 0) {
                        $wStmt = $conn->prepare("UPDATE workers SET is_available = 0 WHERE id = ?");
                        $wStmt->bind_param("i", $worker_id);
                        $wStmt->execute();
                        $wStmt->close();
                        sendResponse(true, "Worker assigned to mechanic booking");
                    }
                }
                sendResponse(false, "Failed to assign worker: Booking not found or already assigned");
            }
        } else if ($assign_type == 'order' && $order_id > 0) {
            // Standard order or spare parts order?
            $stmt = $conn->prepare("UPDATE orders SET worker_id = ?, status = 'assigned' WHERE id = ? AND shop_id = ?");
            $stmt->bind_param("iii", $worker_id, $order_id, $shop_id);
            $stmt->execute();
            if ($conn->affected_rows > 0) {
                 $wStmt = $conn->prepare("UPDATE workers SET is_available = 0 WHERE id = ?");
                 $wStmt->bind_param("i", $worker_id);
                 $wStmt->execute();
                 $wStmt->close();
                 sendResponse(true, "Worker assigned to order");
            } else {
                // Potential spare_parts_orders update if applicable
                sendResponse(false, "Order not found");
            }
        } else {
            sendResponse(false, "Booking or Order ID is required");
        }
        break;

    case 'accept_booking':
        $booking_id = isset($_POST['booking_id']) ? (int)$_POST['booking_id'] : 0;
        $booking_type = isset($_POST['booking_type']) ? trim($_POST['booking_type']) : 'standard';
        $table = ($booking_type == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
        
        $stmt = $conn->prepare("UPDATE $table SET status = 'accepted_by_owner' WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $booking_id, $shop_id);
        if ($stmt->execute()) {
            sendResponse(true, "Booking accepted by owner");
        } else {
            sendResponse(false, "Failed to accept booking");
        }
        break;

    case 'reject_booking':
        $booking_id = isset($_POST['booking_id']) ? (int)$_POST['booking_id'] : 0;
        $booking_type = isset($_POST['booking_type']) ? trim($_POST['booking_type']) : 'standard';
        $table = ($booking_type == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
        
        $stmt = $conn->prepare("UPDATE $table SET status = 'rejected', worker_id = NULL WHERE id = ? AND shop_id = ?");
        $stmt->bind_param("ii", $booking_id, $shop_id);
        if ($stmt->execute()) {
            sendResponse(true, "Booking rejected");
        } else {
            sendResponse(false, "Failed to reject booking");
        }
        break;

    // ====== DASHBOARD STATS ======
    case 'get_dashboard':
        $shop_id = isset($_REQUEST['shop_id']) ? (int)$_REQUEST['shop_id'] : 0;
        if ($shop_id <= 0) sendResponse(false, "Shop ID is required");

        $today = date('Y-m-d');
        $data = [];

        // Shop info
        $shopStmt = $conn->prepare("SELECT * FROM shop_owners WHERE id = ?");
        $shopStmt->bind_param("i", $shop_id);
        $shopStmt->execute();
        $data['shop'] = $shopStmt->get_result()->fetch_assoc();
        $shopStmt->close();

        // Today's orders count
        $orderStmt = $conn->prepare("SELECT COUNT(*) as count, COALESCE(SUM(total_amount), 0) as revenue FROM orders WHERE shop_id = ? AND DATE(ordered_at) = ?");
        $orderStmt->bind_param("is", $shop_id, $today);
        $orderStmt->execute();
        $orderData = $orderStmt->get_result()->fetch_assoc();
        $data['today_orders'] = (int)$orderData['count'];
        $data['today_revenue'] = (double)$orderData['revenue'];
        $orderStmt->close();

        // Today's bookings count (Standard + Mechanic)
        $qBooking = "SELECT 
                        (SELECT COUNT(*) FROM service_bookings WHERE shop_id = ? AND DATE(booked_at) = ?) +
                        (SELECT COUNT(*) FROM mechanic_bookings WHERE shop_id = ? AND DATE(created_at) = ?) 
                     as total_bookings";
        $bookingStmt = $conn->prepare($qBooking);
        $bookingStmt->bind_param("isis", $shop_id, $today, $shop_id, $today);
        $bookingStmt->execute();
        $data['today_bookings'] = (int)$bookingStmt->get_result()->fetch_assoc()['total_bookings'];
        $bookingStmt->close();

        // Products count
        $prodStmt = $conn->prepare("SELECT COUNT(*) as count FROM spare_parts WHERE shop_id = ?");
        $prodStmt->bind_param("i", $shop_id);
        $prodStmt->execute();
        $data['total_products'] = (int)$prodStmt->get_result()->fetch_assoc()['count'];
        $prodStmt->close();

        // Workers count (Only approved)
        $workerStmt = $conn->prepare("SELECT COUNT(*) as total, COALESCE(SUM(CASE WHEN is_available = 1 THEN 1 ELSE 0 END), 0) as available FROM workers WHERE shop_id = ? AND is_approved = 1");
        $workerStmt->bind_param("i", $shop_id);
        $workerStmt->execute();
        $wData = $workerStmt->get_result()->fetch_assoc();
        $data['total_workers'] = (int)$wData['total'];
        $data['available_workers'] = (int)$wData['available'];
        $workerStmt->close();

        sendResponse(true, "Dashboard data", $data);
        break;

    // ====== TRACK WORKER ======
    case 'track_worker':
        $worker_id = isset($_REQUEST['worker_id']) ? (int)$_REQUEST['worker_id'] : 0;
        if ($shop_id > 0) {
            $stmt = $conn->prepare("SELECT id, name, phone, latitude, longitude, is_available FROM workers WHERE id = ? AND shop_id = ?");
            $stmt->bind_param("ii", $worker_id, $shop_id);
        } else {
            $stmt = $conn->prepare("SELECT id, name, phone, latitude, longitude, is_available FROM workers WHERE id = ?");
            $stmt->bind_param("i", $worker_id);
        }
        $stmt->execute();
        $worker = $stmt->get_result()->fetch_assoc();
        if ($worker) {
            sendResponse(true, "Worker location", ["worker" => $worker]);
        } else {
            sendResponse(false, "Worker not found");
        }
        break;

    default:
        $received = json_encode([
            'file' => 'owner_api.php',
            'action' => $action,
            'get' => $_GET,
            'post' => $_POST
        ]);
        sendResponse(false, "Invalid action: [" . $action . "]. Received: " . $received);
}
$conn->close();
?>
