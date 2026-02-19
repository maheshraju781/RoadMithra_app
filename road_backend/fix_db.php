<?php
// fix_db.php - One-click fix for Worker Registration
error_reporting(E_ALL);
ini_set('display_errors', 1);

require_once 'config/database.php';

echo "<h1>Applying Database Fixes...</h1>";

$queries = [
    "ALTER TABLE workers MODIFY COLUMN shop_id INT NULL",
    "ALTER TABLE workers ADD COLUMN IF NOT EXISTS email VARCHAR(150) NULL AFTER name",
    "ALTER TABLE workers ADD COLUMN IF NOT EXISTS is_approved TINYINT(1) DEFAULT 0 AFTER is_available",
    "ALTER TABLE workers MODIFY COLUMN type VARCHAR(50) NOT NULL"
];

foreach ($queries as $sql) {
    echo "<p>Executing: $sql ... ";
    try {
        if ($conn->query($sql) === TRUE) {
            echo "<b style='color:green'>SUCCESS</b>";
        } else {
            // Check if error is just "duplicate column" which is fine for older MySQL
            if (strpos($conn->error, "Duplicate column") !== false) {
                 echo "<b style='color:orange'>ALREADY EXISTS</b>";
            } else {
                 echo "<b style='color:red'>ERROR: " . $conn->error . "</b>";
            }
        }
    } catch (Exception $e) {
        echo "<b style='color:red'>EXCEPTION: " . $e->getMessage() . "</b>";
    }
    echo "</p>";
}

echo "<h2>Verifying Table Structure:</h2>";
$result = $conn->query("DESCRIBE workers");
echo "<table border='1'><tr><th>Field</th><th>Type</th><th>Null</th></tr>";
while ($row = $result->fetch_assoc()) {
    $color = ($row['Field'] == 'email' || $row['Field'] == 'is_approved' || ($row['Field'] == 'shop_id' && $row['Null'] == 'YES')) ? 'lightgreen' : 'white';
    echo "<tr style='background-color:$color'><td>{$row['Field']}</td><td>{$row['Type']}</td><td>{$row['Null']}</td></tr>";
}
echo "</table>";

echo "<h3><a href='worker/worker_register.php'>Test Worker Register API</a> (This link is for API testing only)</h3>";
?>
