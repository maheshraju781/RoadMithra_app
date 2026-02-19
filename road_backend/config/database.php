<?php
// Start output buffering to catch any unplanned warnings/errors
ob_start();

// Disable HTML error display
ini_set('display_errors', 0);
error_reporting(E_ALL);

// Database Configuration
$host = "127.0.0.1";
$username = "root";
$password = "";
$database = "roadmithra";

try {
    $conn = new mysqli($host, $username, $password, $database);
    if ($conn->connect_error) {
        throw new Exception("Connection failed: " . $conn->connect_error);
    }
} catch (Exception $e) {
    ob_end_clean();
    header('Content-Type: application/json');
    die(json_encode([
        "success" => false, 
        "message" => "DATABASE ERROR: MySQL is not running on your computer. Please Open XAMPP and START MySQL.",
        "debug" => $e->getMessage()
    ]));
}

$conn->set_charset("utf8mb4");

// Helper function to send JSON response
function sendResponse($success, $message, $data = null) {
    // Capture any stray output for debugging if needed, then clean the buffer
    $leaked_output = ob_get_contents();
    ob_end_clean();
    
    // Restart buffering just in case, though we are about to exit
    ob_start();

    header('Content-Type: application/json');
    $response = ["success" => $success, "message" => $message];
    
    // Ensure data is always an object/array if not null
    if ($data !== null) {
        $response["data"] = $data;
    }
    
    // If there were warnings, add them to the response for debugging (only if not successful, to avoid pollution)
    if (!$success && !empty($leaked_output)) {
        $response["debug_info"] = trim(strip_tags($leaked_output));
    }
    
    echo json_encode($response);
    exit;
}

// Helper to calculate distance
function calculateDistance($lat1, $lon1, $lat2, $lon2) {
    $earthRadius = 6371; // km
    $dLat = deg2rad($lat2 - $lat1);
    $dLon = deg2rad($lon1 - $lon2);
    $a = sin($dLat / 2) * sin($dLat / 2) +
         cos(deg2rad($lat1)) * cos(deg2rad($lat2)) *
         sin($dLon / 2) * sin($dLon / 2);
    $c = 2 * atan2(sqrt($a), sqrt(1 - $a));
    return $earthRadius * $c;
}
?>
