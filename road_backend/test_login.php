<?php
// TEST LOGIN SCRIPT - Check what's wrong with login
header('Content-Type: application/json');

echo "=== TESTING DATABASE CONNECTION ===\n\n";

// Test 1: Check database connection
$host = "127.0.0.1";
$username = "root";
$password = "";
$database = "roadmithra";

try {
    $conn = new mysqli($host, $username, $password, $database);
    if ($conn->connect_error) {
        die(json_encode([
            "success" => false,
            "error" => "Database connection failed: " . $conn->connect_error,
            "tip" => "Make sure XAMPP MySQL is running!"
        ]));
    }
    echo "✅ Database connected successfully!\n\n";
} catch (Exception $e) {
    die(json_encode([
        "success" => false,
        "error" => $e->getMessage(),
        "tip" => "Start MySQL in XAMPP Control Panel"
    ]));
}

// Test 2: Check if database exists
$result = $conn->query("SELECT DATABASE()");
$currentDb = $result->fetch_row()[0];
echo "Current Database: $currentDb\n\n";

// Test 3: Check if tables exist
echo "=== CHECKING TABLES ===\n";
$tables = ['customers', 'shop_owners', 'workers', 'admin'];
foreach ($tables as $table) {
    $check = $conn->query("SHOW TABLES LIKE '$table'");
    if ($check->num_rows > 0) {
        $count = $conn->query("SELECT COUNT(*) as c FROM $table")->fetch_assoc()['c'];
        echo "✅ $table exists ($count rows)\n";
    } else {
        echo "❌ $table NOT FOUND!\n";
    }
}

// Test 4: Check admin user
echo "\n=== CHECKING ADMIN USER ===\n";
$adminCheck = $conn->query("SELECT * FROM admin LIMIT 1");
if ($adminCheck && $adminCheck->num_rows > 0) {
    $admin = $adminCheck->fetch_assoc();
    echo "✅ Admin exists:\n";
    echo "   Username: {$admin['username']}\n";
    echo "   Password: {$admin['password']}\n";
} else {
    echo "❌ No admin user found!\n";
    echo "   Run this SQL:\n";
    echo "   INSERT INTO admin (username, password) VALUES ('admin', 'admin123');\n";
}

// Test 5: Check shop owners
echo "\n=== CHECKING SHOP OWNERS ===\n";
$owners = $conn->query("SELECT id, shop_name, phone, password, is_approved FROM shop_owners LIMIT 5");
if ($owners && $owners->num_rows > 0) {
    echo "Found " . $owners->num_rows . " shop owners:\n";
    while ($row = $owners->fetch_assoc()) {
        $status = $row['is_approved'] == 1 ? '✅ APPROVED' : '❌ NOT APPROVED';
        echo "   ID: {$row['id']}, Shop: {$row['shop_name']}, Phone: {$row['phone']}, Password: {$row['password']} $status\n";
    }
} else {
    echo "❌ No shop owners found!\n";
    echo "   Register a shop owner first or run seed data SQL.\n";
}

// Test 6: Check workers
echo "\n=== CHECKING WORKERS ===\n";
$workers = $conn->query("SELECT id, name, worker_id, phone, password, is_approved FROM workers LIMIT 5");
if ($workers && $workers->num_rows > 0) {
    echo "Found " . $workers->num_rows . " workers:\n";
    while ($row = $workers->fetch_assoc()) {
        $status = $row['is_approved'] == 1 ? '✅ APPROVED' : '❌ NOT APPROVED';
        echo "   ID: {$row['id']}, Name: {$row['name']}, Worker ID: {$row['worker_id']}, Phone: {$row['phone']}, Password: {$row['password']} $status\n";
    }
} else {
    echo "❌ No workers found!\n";
}

// Test 7: Check customers
echo "\n=== CHECKING CUSTOMERS ===\n";
$customers = $conn->query("SELECT id, name, phone FROM customers LIMIT 5");
if ($customers && $customers->num_rows > 0) {
    echo "Found " . $customers->num_rows . " customers:\n";
    while ($row = $customers->fetch_assoc()) {
        echo "   ID: {$row['id']}, Name: {$row['name']}, Phone: {$row['phone']}\n";
    }
} else {
    echo "❌ No customers found! (This is OK - customers register via app)\n";
}

echo "\n=== TEST COMPLETE ===\n";
echo "\nTo test login:\n";
echo "1. Admin: username='admin' password='admin123'\n";
echo "2. Shop Owner: Use phone and password from above\n";
echo "3. Worker: Use worker_id and password from above\n";
echo "4. Customer: Enter any phone number (OTP-based)\n";

$conn->close();
?>
