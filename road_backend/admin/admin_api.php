<?php
require_once __DIR__ . '/../config/database.php';

$action = '';
if (isset($_GET['action'])) $action = $_GET['action'];
else if (isset($_POST['action'])) $action = $_POST['action'];
else if (isset($_REQUEST['action'])) $action = $_REQUEST['action'];

$action = strtolower(trim($action));

// Debug log for every request
$logFile = __DIR__ . '/admin_debug.log';
$logMsg = date('[Y-m-d H:i:s] ') . "Action: $action, Method: " . $_SERVER['REQUEST_METHOD'] . ", Params: " . json_encode($_REQUEST) . PHP_EOL;
@file_put_contents($logFile, $logMsg, FILE_APPEND);

switch ($action) {
    case 'get_owners':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : 'all';
        $type   = isset($_REQUEST['type'])   ? trim($_REQUEST['type'])   : 'all';

        $query = "SELECT id, shop_name, owner_name, email, phone, shop_type, address, is_open, is_approved, created_at FROM shop_owners WHERE 1=1";
        
        if ($status == 'pending') {
            $query .= " AND is_approved = 0";
        } else if ($status == 'approved') {
            $query .= " AND is_approved = 1";
        }

        if ($type != 'all') {
            $query .= " AND shop_type = '" . $conn->real_escape_string($type) . "'";
        }

        $query .= " ORDER BY created_at DESC";
        $result = $conn->query($query);
        $owners = [];
        while ($row = $result->fetch_assoc()) {
            $owners[] = $row;
        }
        sendResponse(true, "Owners fetched", ["owners" => $owners]);
        break;

    case 'approve_owner':
        $owner_id = isset($_POST['owner_id']) ? (int)$_POST['owner_id'] : 0;
        $stmt = $conn->prepare("UPDATE shop_owners SET is_approved = 1 WHERE id = ?");
        $stmt->bind_param("i", $owner_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Owner approved");
        break;

    case 'reject_owner':
        $owner_id = isset($_POST['owner_id']) ? (int)$_POST['owner_id'] : 0;
        $stmt = $conn->prepare("UPDATE shop_owners SET is_approved = 0 WHERE id = ?");
        $stmt->bind_param("i", $owner_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Owner rejected");
        break;

    case 'delete_owner':
        $owner_id = isset($_POST['owner_id']) ? (int)$_POST['owner_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM shop_owners WHERE id = ?");
        $stmt->bind_param("i", $owner_id);
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Owner deleted");
        break;

    case 'get_stats':
        $data = [
            'total_owners' => 0,
            'mechanic_owners' => 0,
            'spare_parts_owners' => 0,
            'pending_approvals' => 0,
            'pending_owners' => 0,
            'pending_workers' => 0,
            'total_customers' => 0,
            'total_orders' => 0,
            'total_bookings' => 0,
            'mechanic_shops' => 0,
            'spare_parts_shops' => 0,
            'mechanic_workers' => 0,
            'delivery_workers' => 0
        ];

        try {
            $res = $conn->query("SELECT COUNT(*) as c FROM shop_owners");
            if ($res) $data['total_owners'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE shop_type = 'mechanic'");
            if ($res) $data['mechanic_owners'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE shop_type = 'spare_parts'");
            if ($res) $data['spare_parts_owners'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE is_approved = 0");
            if ($res) $data['pending_owners'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM workers WHERE is_approved = 0");
            if ($res) $data['pending_workers'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM workers WHERE is_common_problem = 1 AND is_approved = 1");
            if ($res) $data['common_problem_workers'] = (int)$res->fetch_assoc()['c'];

            $data['pending_approvals'] = $data['pending_owners'] + $data['pending_workers'];

            $res = $conn->query("SELECT COUNT(*) as c FROM customers");
            if ($res) $data['total_customers'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM orders");
            if ($res) $data['total_orders'] = (int)$res->fetch_assoc()['c'];

            // Combine standard service bookings and mechanic assistance requests
            $res1 = $conn->query("SELECT COUNT(*) as c FROM service_bookings");
            $res2 = $conn->query("SELECT COUNT(*) as c FROM mechanic_bookings");
            $c1 = $res1 ? (int)$res1->fetch_assoc()['c'] : 0;
            $c2 = $res2 ? (int)$res2->fetch_assoc()['c'] : 0;
            $data['total_bookings'] = $c1 + $c2;

            $res = $conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE shop_type = 'mechanic' AND is_approved = 1");
            if ($res) $data['mechanic_shops'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM shop_owners WHERE shop_type = 'spare_parts' AND is_approved = 1");
            if ($res) $data['spare_parts_shops'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM workers WHERE type IN ('mechanic', 'towing_driver', 'puncture_expert', 'battery_technician', 'assistant') AND is_approved = 1");
            if ($res) $data['mechanic_workers'] = (int)$res->fetch_assoc()['c'];

            $res = $conn->query("SELECT COUNT(*) as c FROM workers WHERE type = 'delivery' AND is_approved = 1");
            if ($res) $data['delivery_workers'] = (int)$res->fetch_assoc()['c'];
            
        } catch (Exception $e) {
            // Silently continue if some tables/columns missing during migration
        }

        sendResponse(true, "Stats fetched", $data);
        break;

    case 'get_workers':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : 'all';
        $type   = isset($_REQUEST['type'])   ? trim($_REQUEST['type'])   : 'all';

        $query = "SELECT w.id, w.name, w.worker_id, w.email, w.phone, w.type, w.shop_id,
                         w.is_approved, w.created_at, w.shop_name, w.is_common_problem,
                         COALESCE(so.shop_name, w.shop_name, 'Independent') AS display_shop_name,
                         COALESCE(so.shop_type, '') AS shop_type
                  FROM workers w
                  LEFT JOIN shop_owners so ON w.shop_id = so.id
                  WHERE (w.is_common_problem = 0 OR w.is_common_problem IS NULL)";

        if ($status == 'pending') {
            $query .= " AND w.is_approved = 0";
        } else if ($status == 'approved') {
            $query .= " AND w.is_approved = 1";
        }

        if ($type != 'all') {
            if ($type == 'mechanic') {
                $query .= " AND w.type IN ('mechanic', 'towing_driver', 'puncture_expert', 'battery_technician', 'assistant')";
            } else {
                $query .= " AND w.type = '" . $conn->real_escape_string($type) . "'";
            }
        }

        $query .= " ORDER BY w.created_at DESC";
        $result = $conn->query($query);
        $workers = [];
        while ($row = $result->fetch_assoc()) {
            $workers[] = $row;
        }
        sendResponse(true, "Workers fetched", ["workers" => $workers]);
        break;

    case 'get_common_problem_workers':
        $status = isset($_REQUEST['status']) ? trim($_REQUEST['status']) : 'all';
        $query = "SELECT id, name, worker_id, email, phone, type, shop_name, is_approved, created_at 
                  FROM workers 
                  WHERE is_common_problem = 1";
        
        if ($status == 'pending') {
            $query .= " AND is_approved = 0";
        } else if ($status == 'approved') {
            $query .= " AND is_approved = 1";
        }
        
        $query .= " ORDER BY created_at DESC";
        $result = $conn->query($query);
        $workers = [];
        while ($row = $result->fetch_assoc()) {
            $workers[] = $row;
        }
        sendResponse(true, "Common problem workers fetched", ["workers" => $workers]);
        break;

    case 'approve_worker':
        $worker_id     = isset($_POST['worker_id']) ? (int)$_POST['worker_id'] : 0;
        $assign_shop   = isset($_POST['shop_id'])   ? (int)$_POST['shop_id']   : 0;
        if ($assign_shop > 0) {
            $stmt = $conn->prepare("UPDATE workers SET is_approved = 1, shop_id = ? WHERE id = ?");
            $stmt->bind_param("ii", $assign_shop, $worker_id);
        } else {
            $stmt = $conn->prepare("UPDATE workers SET is_approved = 1 WHERE id = ?");
            $stmt->bind_param("i", $worker_id);
        }
        $stmt->execute();
        $stmt->close();
        sendResponse(true, "Worker approved");
        break;

    case 'reject_worker':
        $worker_id = isset($_POST['worker_id']) ? (int)$_POST['worker_id'] : 0;
        if ($worker_id <= 0) sendResponse(false, "Invalid worker ID");
        
        $stmt = $conn->prepare("DELETE FROM workers WHERE id = ?");
        if (!$stmt) {
            sendResponse(false, "SQL Prepare Failed: " . $conn->error);
        }
        
        $stmt->bind_param("i", $worker_id);
        if ($stmt->execute()) {
            $stmt->close();
            sendResponse(true, "Worker rejected and successfully removed from database");
        } else {
            $err = $stmt->error;
            $stmt->close();
            sendResponse(false, "Failed to delete worker: " . $err);
        }
        break;
        
    case 'delete_worker':
        $worker_id = isset($_POST['worker_id']) ? (int)$_POST['worker_id'] : 0;
        $stmt = $conn->prepare("DELETE FROM workers WHERE id = ?");
        $stmt->bind_param("i", $worker_id);
        $stmt->execute();
        sendResponse(true, "Worker deleted");
        break;

    case 'get_customers':
        $query = "SELECT id, name, phone, email, latitude, longitude, profile_image, created_at FROM customers ORDER BY created_at DESC";
        $result = $conn->query($query);
        $customers = [];
        while ($row = $result->fetch_assoc()) {
            $customers[] = $row;
        }
        sendResponse(true, "Customers fetched", ["customers" => $customers]);
        break;

    case 'get_service_requests':
    case 'get_service_bookings':
    case 'get_bookings':
    case 'bookings':
        // Joining with shop_owners and workers to get the shop name
        $query = "(SELECT sb.id, 'service' as request_type, sb.status, sb.booked_at, sb.customer_name, 
                   COALESCE(so.shop_name, w.shop_name, 'Unknown') as shop_name, 
                   COALESCE(s.name, sb.issue_title, 'Standard Service') as service_name 
                   FROM service_bookings sb 
                   LEFT JOIN shop_owners so ON sb.shop_id = so.id 
                   LEFT JOIN workers w ON sb.worker_id = w.id
                   LEFT JOIN services s ON sb.service_id = s.id)
                  UNION ALL
                  (SELECT mb.id, 'mechanic' as request_type, mb.status, mb.created_at as booked_at, mb.customer_name, 
                   COALESCE(so.shop_name, w.shop_name, 'Common Problem Service') as shop_name, 
                   COALESCE(mb.problem_type, 'Mechanic Assistance') as service_name 
                   FROM mechanic_bookings mb 
                   LEFT JOIN shop_owners so ON mb.shop_id = so.id
                   LEFT JOIN workers w ON mb.worker_id = w.id)
                  ORDER BY booked_at DESC";
        $result = $conn->query($query);
        if (!$result) {
            sendResponse(false, "Database query error: " . $conn->error);
        }
        $bookings = [];
        while ($row = $result->fetch_assoc()) {
            $bookings[] = $row;
        }
        sendResponse(true, "Bookings fetched", ["bookings" => $bookings]);
        break;

    case 'get_spare_orders':
        $query = "SELECT id, customer_id, shop_id, status, total_amount, payment_method, ordered_at as created_at, 'standard' as order_type 
                  FROM orders 
                  UNION ALL 
                  SELECT id, customer_id, NULL as shop_id, status, total_amount, payment_method, created_at, 'enhanced' as order_type 
                  FROM spare_parts_orders 
                  ORDER BY created_at DESC";
        $result = $conn->query($query);
        if (!$result) {
            sendResponse(false, "Database query error: " . $conn->error);
        }
        $orders = [];
        while ($row = $result->fetch_assoc()) {
            // Fetch customer name
            $cId = $row['customer_id'];
            $cRes = $conn->query("SELECT name FROM customers WHERE id = $cId");
            $row['customer_name'] = ($cRes && $cRes->num_rows > 0) ? $cRes->fetch_assoc()['name'] : 'Unknown';
            
            // Fetch shop name if shop_id exists
            if ($row['shop_id']) {
                $sId = $row['shop_id'];
                $sRes = $conn->query("SELECT shop_name FROM shop_owners WHERE id = $sId");
                $row['shop_name'] = ($sRes && $sRes->num_rows > 0) ? $sRes->fetch_assoc()['shop_name'] : 'Unknown';
            } else {
                $row['shop_name'] = 'Multi-Shop Order';
            }
            $orders[] = $row;
        }
        sendResponse(true, "Orders fetched", ["orders" => $orders]);
        break;

    default:
        $received = json_encode([
            'file' => 'admin_api.php',
            'action' => $action,
            'get' => $_GET,
            'post' => $_POST
        ]);
        sendResponse(false, "Invalid action: [" . $action . "]. Received: " . $received);
}
$conn->close();
?>
