<?php
// Dedicated, standalone script for shop retrieval to fix the Server 500 error.
header('Content-Type: application/json');

// Disable error display for production-like JSON response but catch everything in a try-catch
ini_set('display_errors', 0);

try {
    // 1. Establish Database Connection (Standard XAMPP credentials)
    $db_conn = new mysqli("127.0.0.1", "root", "", "roadmithra");
    
    if ($db_conn->connect_error) {
        echo json_encode([
            "success" => false, 
            "message" => "Database connection failed. Please ensure MySQL is started in XAMPP."
        ]);
        exit;
    }

    // 2. Query for all Mechanic and Spare Parts shops
    // We fetch all types to ensure the filtering on the app side works correctly
    $query = "SELECT id, shop_name, shop_type FROM shop_owners ORDER BY shop_name ASC";
    $result = $db_conn->query($query);

    $shops_data = [];
    if ($result) {
        while ($row = $result->fetch_assoc()) {
            $shops_data[] = [
                "id" => (int)$row['id'],
                "label" => $row['shop_name'],
                "shop_type" => $row['shop_type']
            ];
        }
    }

    // 3. Return successful JSON response
    echo json_encode([
        "success" => true,
        "message" => "Successfully retrieved " . count($shops_data) . " shops.",
        "data" => [
            "shops" => $shops_data
        ]
    ]);

} catch (Exception $e) {
    // 4. Catch any unexpected crashes and return them as JSON instead of a 500 error
    echo json_encode([
        "success" => false, 
        "message" => "Internal Server Error: " . $e->getMessage()
    ]);
} finally {
    if (isset($db_conn)) {
        $db_conn->close();
    }
}
?>
