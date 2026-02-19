<?php
$host = "127.0.0.1";
$username = "root";
$password = "";
$database = "roadmithra";

$start = microtime(true);
$conn = new mysqli($host, $username, $password, $database);
$end = microtime(true);

if ($conn->connect_error) {
    echo "Connection failed: " . $conn->connect_error . "\n";
} else {
    echo "Connected successfully in " . ($end - $start) . " seconds\n";
    $conn->close();
}
?>
