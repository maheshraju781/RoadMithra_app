<?php
// Disable error display for cleaner JSON responses
ini_set('display_errors', 0);
error_reporting(E_ALL);

// Enable logging to file for debugging 500 errors
$logFile = __DIR__ . '/worker_debug.log';

function logStep($msg) {
    global $logFile;
    // Try to write to local directory first
    if (!@file_put_contents($logFile, date('[Y-m-d H:i:s] ') . $msg . PHP_EOL, FILE_APPEND)) {
        // Fallback to temp dir if permission denied
        $tmpLog = sys_get_temp_dir() . '/worker_debug.log';
        @file_put_contents($tmpLog, date('[Y-m-d H:i:s] ') . $msg . PHP_EOL, FILE_APPEND);
    }
}

// Catch fatal errors that stop script execution
register_shutdown_function(function() {
    $error = error_get_last();
    if ($error && ($error['type'] === E_ERROR || $error['type'] === E_PARSE || $error['type'] === E_CORE_ERROR || $error['type'] === E_COMPILE_ERROR)) {
        logStep("FATAL ERROR: " . $error['message'] . " in " . $error['file'] . " on line " . $error['line']);
        // Attempt to return JSON even on crash
        if (!headers_sent()) {
            header('Content-Type: application/json');
            echo json_encode(["success" => false, "message" => "Server Fatal Error: " . $error['message']]);
        }
    }
});

logStep("Starting request processing...");

try {
    if (!file_exists(__DIR__ . '/../config/database.php')) {
        throw new Exception("Config file not found at: " . __DIR__ . '/../config/database.php');
    }
    require_once __DIR__ . '/../config/database.php';
} catch (Exception $e) {
    logStep("Config Load Failed: " . $e->getMessage());
    die(json_encode(["success" => false, "message" => "Configuration Error: " . $e->getMessage()]));
}

// Worker Registration
try {
    if ($_SERVER['REQUEST_METHOD'] == 'POST') {
        // Collect inputs
        $name     = isset($_POST['name'])     ? trim($_POST['name'])     : '';
        $email    = isset($_POST['email'])    ? trim($_POST['email'])    : '';
        $phone    = isset($_POST['phone'])    ? trim($_POST['phone'])    : '';
        $password = isset($_POST['password']) ? trim($_POST['password']) : '';
        $type     = isset($_POST['type'])     ? trim($_POST['type'])     : 'Mechanic';
        $shop_id  = isset($_POST['shop_id'])  ? (int)$_POST['shop_id']  : 0;

        logStep("Received data: Name=$name, Phone=$phone, Type=$type, ShopId=$shop_id");

        if (empty($name) || empty($phone) || empty($password)) {
            logStep("Error: Missing fields");
            sendResponse(false, "Required fields are missing");
        }

        // Check if worker already exists with this phone
        $checkStmt = $conn->prepare("SELECT id FROM workers WHERE phone = ?");
        if ($checkStmt === false) throw new Exception("SQL Prepare Failed (Check Phone): " . $conn->error);
        $checkStmt->bind_param("s", $phone);
        $checkStmt->execute();
        $checkStmt->store_result();
        if ($checkStmt->num_rows > 0) {
            $checkStmt->close();
            logStep("Error: Phone exists");
            sendResponse(false, "A worker with this phone number is already registered.");
        }
        $checkStmt->close();

        // Map UI type to database type
        $type_map = [
            "Mechanic"            => "mechanic",
            "Towing Driver"       => "towing_driver",
            "Assistant"           => "assistant",
            "Delivery Staff"      => "delivery",
            "Puncture Expert"     => "puncture_expert",
            "Battery Technician"  => "battery_technician"
        ];
        $db_type = isset($type_map[$type]) ? $type_map[$type] : strtolower($type);

        // Generate a new Worker ID with collision checking
        $worker_id = "";
        $is_unique = false;
        while (!$is_unique) {
            $worker_id = "WKR" . rand(1000, 9999);
            $idCheck = $conn->query("SELECT id FROM workers WHERE worker_id = '$worker_id'");
            if ($idCheck->num_rows == 0) $is_unique = true;
        }

        // Validate shop exists (don't strictly require is_approved = 1 here, let admin decide during approval)
        $final_shop_id = null;
        if ($shop_id > 0) {
            $shopRes = $conn->query("SELECT id FROM shop_owners WHERE id = $shop_id");
            if ($shopRes && $shopRes->num_rows > 0) {
                $final_shop_id = $shop_id;
            } else {
                logStep("Warning: Selected shop_id $shop_id not found in shop_owners table.");
            }
        }

        // Insert worker (use separate queries to handle NULL shop_id correctly for MySQLi)
        if ($final_shop_id !== null) {
            $query = "INSERT INTO workers (worker_id, name, email, phone, password, type, shop_id, is_available, is_approved) 
                      VALUES (?, ?, ?, ?, ?, ?, ?, 1, 0)";
            $stmt = $conn->prepare($query);
            if ($stmt === false) throw new Exception("SQL Prepare Error (Insert Linked): " . $conn->error);
            $stmt->bind_param("ssssssi", $worker_id, $name, $email, $phone, $password, $db_type, $final_shop_id);
        } else {
            $query = "INSERT INTO workers (worker_id, name, email, phone, password, type, shop_id, is_available, is_approved) 
                      VALUES (?, ?, ?, ?, ?, ?, NULL, 1, 0)";
            $stmt = $conn->prepare($query);
            if ($stmt === false) throw new Exception("SQL Prepare Error (Insert Indep): " . $conn->error);
            $stmt->bind_param("ssssss", $worker_id, $name, $email, $phone, $password, $db_type);
        }

        if ($stmt->execute()) {
            logStep("Success: Registered $worker_id [Phone: $phone] linked to shop_id: " . ($final_shop_id ?? 'NULL'));
            sendResponse(true, "Registration successful! Your Worker ID is: $worker_id. Please wait for admin approval.", ["worker_id" => $worker_id]);
        } else {
            logStep("Execute Failed: " . $stmt->error);
            throw new Exception("Database execution failed: " . $stmt->error);
        }
        $stmt->close();

    } else {
        sendResponse(false, "Invalid request method. Only POST is allowed.");
    }
} catch (Throwable $e) {
    logStep("FATAL ERROR: " . $e->getMessage() . " in " . $e->getFile() . ":" . $e->getLine());
    sendResponse(false, "Registration Failed: " . $e->getMessage());
}
$conn->close();
?>
