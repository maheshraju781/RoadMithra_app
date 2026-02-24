<?php
require_once __DIR__ . '/../config/database.php';

$action = isset($_REQUEST['action']) ? trim($_REQUEST['action']) : '';
$worker_id = isset($_REQUEST['worker_id']) ? (int)$_REQUEST['worker_id'] : 0;

if ($worker_id <= 0) {
    sendResponse(false, "Worker ID is required");
}

switch ($action) {
    // Get assigned jobs
    case 'get_jobs':
        $type = isset($_REQUEST['type']) ? trim($_REQUEST['type']) : 'all'; // pending, active, completed
        
        // Get worker type first
        $wStmt = $conn->prepare("SELECT type, shop_id FROM workers WHERE id = ?");
        $wStmt->bind_param("i", $worker_id);
        $wStmt->execute();
        $workerData = $wStmt->get_result()->fetch_assoc();
        $wStmt->close();
        
        if (!$workerData) {
            sendResponse(false, "Worker not found");
        }

        $jobs = [];
        if (in_array($workerData['type'], ['mechanic', 'puncture_expert', 'battery_technician', 'towing_driver'])) {
            // 1. Fetch from service_bookings
            $query1 = "SELECT sb.*, c.name as customer_name, c.phone as customer_phone_db, s.name as service_name, so.shop_name, 'service' as booking_table 
                       FROM service_bookings sb 
                       JOIN customers c ON sb.customer_id = c.id 
                       LEFT JOIN services s ON sb.service_id = s.id 
                       JOIN shop_owners so ON sb.shop_id = so.id 
                       WHERE sb.worker_id = ?";
            if ($type == 'pending') $query1 .= " AND sb.status IN ('assigned')";
            else if ($type == 'active') $query1 .= " AND sb.status IN ('accepted', 'confirmed', 'on_the_way', 'arrived', 'in_progress')";
            else if ($type == 'completed') $query1 .= " AND sb.status = 'completed'";
            
            $stmt1 = $conn->prepare($query1);
            $stmt1->bind_param("i", $worker_id);
            $stmt1->execute();
            $res1 = $stmt1->get_result();
            while ($row = $res1->fetch_assoc()) {
                $row['job_type'] = 'booking';
                $jobs[] = $row;
            }
            $stmt1->close();

            // 2. Fetch from mechanic_bookings
            $query2 = "SELECT mb.*, c.name as customer_name, c.phone as customer_phone_db, 
                              CONCAT(mb.vehicle_type, ': ', mb.problem_type) as service_name, 
                              COALESCE(so.shop_name, w.shop_name, 'Independent') as shop_name, 
                              'mechanic' as booking_table 
                       FROM mechanic_bookings mb 
                       JOIN customers c ON mb.customer_id = c.id 
                       LEFT JOIN workers w ON mb.worker_id = w.id
                       LEFT JOIN shop_owners so ON mb.shop_id = so.id 
                       WHERE mb.worker_id = ?";
            if ($type == 'pending') $query2 .= " AND mb.status IN ('pending', 'assigned')";
            else if ($type == 'active') $query2 .= " AND mb.status IN ('accepted', 'confirmed', 'on_the_way', 'arrived', 'in_progress')";
            else if ($type == 'completed') $query2 .= " AND mb.status = 'completed'";
            
            $stmt2 = $conn->prepare($query2);
            $stmt2->bind_param("i", $worker_id);
            $stmt2->execute();
            $res2 = $stmt2->get_result();
            while ($row = $res2->fetch_assoc()) {
                $row['job_type'] = 'booking';
                $row['booked_at'] = $row['created_at']; // UNIFY date column
                $jobs[] = $row;
            }
            $stmt2->close();
            
            // Sort by date desc
            usort($jobs, function($a, $b) {
                return strcmp($b['booked_at'] ?? $b['created_at'], $a['booked_at'] ?? $a['created_at']);
            });

        } else {
            // delivery worker
            $query = "SELECT o.*, c.name as customer_name, c.phone as customer_phone_db, so.shop_name FROM orders o JOIN customers c ON o.customer_id = c.id JOIN shop_owners so ON o.shop_id = so.id WHERE o.worker_id = ?";
            if ($type == 'pending') $query .= " AND o.status IN ('assigned')";
            else if ($type == 'active') $query .= " AND o.status IN ('out_for_delivery')";
            else if ($type == 'completed') $query .= " AND o.status = 'delivered'";
            $query .= " ORDER BY o.ordered_at DESC";
            
            $stmt = $conn->prepare($query);
            $stmt->bind_param("i", $worker_id);
            $stmt->execute();
            $result = $stmt->get_result();
            while ($row = $result->fetch_assoc()) {
                $row['job_type'] = 'delivery';
                // Get order items
                $itemStmt = $conn->prepare("SELECT oi.*, sp.name as part_name FROM order_items oi JOIN spare_parts sp ON oi.part_id = sp.id WHERE oi.order_id = ?");
                $itemStmt->bind_param("i", $row['id']);
                $itemStmt->execute();
                $items = [];
                $ir = $itemStmt->get_result();
                while ($item = $ir->fetch_assoc()) $items[] = $item;
                $row['items'] = $items;
                $jobs[] = $row;
                $itemStmt->close();
            }
            $stmt->close();
        }
        sendResponse(true, "Jobs fetched", ["jobs" => $jobs, "worker_type" => $workerData['type']]);
        break;

    // Accept a job
    case 'accept_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        
        if ($job_type == 'booking') {
            $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
            $stmt = $conn->prepare("UPDATE $table SET status = 'accepted' WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET status = 'confirmed' WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Job accepted");
        break;

    // Start trip
    case 'start_trip':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        
        if ($job_type == 'booking') {
            $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
            $stmt = $conn->prepare("UPDATE $table SET status = 'on_the_way' WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET status = 'out_for_delivery' WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Trip started");
        break;

    // Arrive at location
    case 'arrive':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        
        if ($job_type == 'booking') {
            $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
            $stmt = $conn->prepare("UPDATE $table SET status = 'arrived' WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET status = 'arrived' WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Arrived at location");
        break;

    // Start work (in progress)
    case 'start_work':
    case 'start_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        
        $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
        $stmt = $conn->prepare("UPDATE $table SET status = 'in_progress' WHERE id = ? AND worker_id = ?");
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Work started");
        break;

    // Complete a job
    case 'complete_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        
        if ($job_type == 'booking') {
            $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
            $stmt = $conn->prepare("UPDATE $table SET status = 'completed', completed_at = NOW() WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET status = 'delivered', delivered_at = NOW() WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        
        // Mark worker as available again
        $avail = $conn->prepare("UPDATE workers SET is_available = 1 WHERE id = ?");
        $avail->bind_param("i", $worker_id);
        $avail->execute();
        $avail->close();
        
        sendResponse(true, "Job completed");
        break;

    // Decline a job
    case 'decline_job':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $job_type = isset($_POST['job_type']) ? trim($_POST['job_type']) : 'booking';
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        
        if ($job_type == 'booking') {
            $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
            $stmt = $conn->prepare("UPDATE $table SET worker_id = NULL, status = 'accepted_by_owner' WHERE id = ? AND worker_id = ?");
        } else {
            $stmt = $conn->prepare("UPDATE orders SET worker_id = NULL, status = 'confirmed' WHERE id = ? AND worker_id = ?");
        }
        $stmt->bind_param("ii", $job_id, $worker_id);
        $stmt->execute();
        $stmt->close();
        
        $avail = $conn->prepare("UPDATE workers SET is_available = 1 WHERE id = ?");
        $avail->bind_param("i", $worker_id);
        $avail->execute();
        $avail->close();
        
        sendResponse(true, "Job declined");
        break;

    // Update worker location
    case 'update_location':
        $latitude = isset($_POST['latitude']) ? (double)$_POST['latitude'] : 0;
        $longitude = isset($_POST['longitude']) ? (double)$_POST['longitude'] : 0;
        $stmt = $conn->prepare("UPDATE workers SET latitude = ?, longitude = ? WHERE id = ?");
        $stmt->bind_param("ddi", $latitude, $longitude, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Location updated");
        break;
    // Get customer location
    case 'get_customer_location':
        $customer_id = isset($_REQUEST['customer_id']) ? (int)$_REQUEST['customer_id'] : 0;
        $stmt = $conn->prepare("SELECT latitude, longitude FROM customers WHERE id = ?");
        $stmt->bind_param("i", $customer_id);
        $stmt->execute();
        $res = $stmt->get_result()->fetch_assoc();
        $stmt->close();
        if ($res) {
            sendResponse(true, "Customer location fetched", $res);
        } else {
            sendResponse(false, "Customer not found");
        }
        break;

    // Toggle availability
    case 'toggle_availability':
        $is_available = isset($_POST['is_available']) ? (int)$_POST['is_available'] : 0;
        $stmt = $conn->prepare("UPDATE workers SET is_available = ? WHERE id = ?");
        $stmt->bind_param("ii", $is_available, $worker_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, $is_available ? "You are now online" : "You are now offline");
        break;

    // Get worker dashboard stats
    case 'get_dashboard':
        $today = date('Y-m-d');
        $wStmt = $conn->prepare("SELECT w.*, so.shop_name, so.shop_type FROM workers w LEFT JOIN shop_owners so ON w.shop_id = so.id WHERE w.id = ?");
        $wStmt->bind_param("i", $worker_id);
        $wStmt->execute();
        $worker = $wStmt->get_result()->fetch_assoc();
        $wStmt->close();

        if (!$worker) sendResponse(false, "Worker not found");

        $data = ['worker' => $worker];

        // Stats
        if (in_array($worker['type'], ['mechanic', 'puncture_expert', 'battery_technician', 'towing_driver'])) {
            $statsStmt = $conn->prepare("
                SELECT 
                    (SELECT COUNT(*) FROM service_bookings WHERE worker_id = ? AND DATE(booked_at) = ?) +
                    (SELECT COUNT(*) FROM mechanic_bookings WHERE worker_id = ? AND DATE(created_at) = ?) as total,
                    
                    (SELECT COUNT(*) FROM service_bookings WHERE worker_id = ? AND status = 'completed' AND DATE(booked_at) = ?) +
                    (SELECT COUNT(*) FROM mechanic_bookings WHERE worker_id = ? AND status = 'completed' AND DATE(created_at) = ?) as completed,
                    
                    (SELECT COUNT(*) FROM service_bookings WHERE worker_id = ? AND status = 'assigned') +
                    (SELECT COUNT(*) FROM mechanic_bookings WHERE worker_id = ? AND status = 'assigned') as pending,
                    
                    (SELECT COUNT(*) FROM service_bookings WHERE worker_id = ? AND status IN ('accepted','on_the_way','arrived','in_progress')) +
                    (SELECT COUNT(*) FROM mechanic_bookings WHERE worker_id = ? AND status IN ('accepted','on_the_way','arrived','in_progress')) as active
            ");
            $statsStmt->bind_param("isisisisiiii", 
                $worker_id, $today, $worker_id, $today,
                $worker_id, $today, $worker_id, $today,
                $worker_id, $worker_id,
                $worker_id, $worker_id
            );
        } else {
            $statsStmt = $conn->prepare("SELECT COUNT(*) as total, SUM(CASE WHEN status = 'delivered' THEN 1 ELSE 0 END) as completed, SUM(CASE WHEN status = 'assigned' THEN 1 ELSE 0 END) as pending, SUM(CASE WHEN status = 'out_for_delivery' THEN 1 ELSE 0 END) as active FROM orders WHERE worker_id = ? AND DATE(ordered_at) = ?");
            $statsStmt->bind_param("is", $worker_id, $today);
        }
        $statsStmt->execute();
        $stats = $statsStmt->get_result()->fetch_assoc();
        $data['today_total'] = (int)$stats['total'];
        $data['today_completed'] = (int)$stats['completed'];
        $data['pending_jobs'] = (int)$stats['pending'] ?? 0;
        $data['active_jobs'] = (int)$stats['active'] ?? 0;
        $statsStmt->close();

        // Active Assignment
        $active_assignment = null;
        if (in_array($worker['type'], ['mechanic', 'puncture_expert', 'battery_technician', 'towing_driver'])) {
            // Check service_bookings
            $activeStmt1 = $conn->prepare("SELECT sb.*, c.name as customer_name, c.phone as customer_phone, s.name as service_name, 'service' as booking_table FROM service_bookings sb JOIN customers c ON sb.customer_id = c.id LEFT JOIN services s ON sb.service_id = s.id WHERE sb.worker_id = ? AND sb.status IN ('pending', 'assigned', 'accepted', 'confirmed', 'on_the_way', 'arrived', 'in_progress') LIMIT 1");
            $activeStmt1->bind_param("i", $worker_id);
            $activeStmt1->execute();
            $active_assignment = $activeStmt1->get_result()->fetch_assoc();
            $activeStmt1->close();

            if (!$active_assignment) {
                // Check mechanic_bookings
                $activeStmt2 = $conn->prepare("SELECT mb.*, c.name as customer_name, c.phone as customer_phone, CONCAT(mb.vehicle_type, ': ', mb.problem_type) as service_name, 'mechanic' as booking_table FROM mechanic_bookings mb JOIN customers c ON mb.customer_id = c.id WHERE mb.worker_id = ? AND mb.status IN ('pending', 'assigned', 'accepted', 'confirmed', 'on_the_way', 'arrived', 'in_progress') LIMIT 1");
                $activeStmt2->bind_param("i", $worker_id);
                $activeStmt2->execute();
                $active_assignment = $activeStmt2->get_result()->fetch_assoc();
                if ($active_assignment) {
                    $active_assignment['booked_at'] = $active_assignment['created_at'];
                }
                $activeStmt2->close();
            }
        } else {
            $activeStmt = $conn->prepare("SELECT o.*, c.name as customer_name, c.phone as customer_phone FROM orders o JOIN customers c ON o.customer_id = c.id WHERE o.worker_id = ? AND o.status IN ('assigned', 'out_for_delivery') LIMIT 1");
            $activeStmt->bind_param("i", $worker_id);
            $activeStmt->execute();
            $active_assignment = $activeStmt->get_result()->fetch_assoc();
            $activeStmt->close();
        }
        $data['active_assignment'] = $active_assignment;

        sendResponse(true, "Dashboard data", $data);
        break;

    case 'complete_booking':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $booking_table = isset($_POST['booking_table']) ? trim($_POST['booking_table']) : 'service';
        $table = ($booking_table == 'mechanic') ? 'mechanic_bookings' : 'service_bookings';
        
        $stmt = $conn->prepare("UPDATE $table SET status = 'completed', completed_at = NOW() WHERE id = ? AND worker_id = ?");
        $stmt->bind_param("ii", $job_id, $worker_id);
        if ($stmt->execute()) {
             $conn->query("UPDATE workers SET is_available = 1 WHERE id = $worker_id");
             sendResponse(true, "Service booking marked as completed");
        } else sendResponse(false, "Failed to update booking");
        break;

    case 'complete_order':
        $job_id = isset($_POST['job_id']) ? (int)$_POST['job_id'] : 0;
        $stmt = $conn->prepare("UPDATE orders SET status = 'delivered', delivered_at = NOW() WHERE id = ? AND worker_id = ?");
        $stmt->bind_param("ii", $job_id, $worker_id);
        if ($stmt->execute()) {
             $conn->query("UPDATE workers SET is_available = 1 WHERE id = $worker_id");
             sendResponse(true, "Order marked as delivered");
        } else sendResponse(false, "Failed to update order");
        break;

    default:
        $received = json_encode([
            'file' => 'worker_api.php',
            'action' => $action,
            'get' => $_GET,
            'post' => $_POST
        ]);
        sendResponse(false, "Invalid action: [" . $action . "]. Received: " . $received);
}
$conn->close();
?>
