<?php
header('Content-Type: application/json');
require_once 'config/database.php';

// Ensure upload directory exists
$upload_base = __DIR__ . '/uploads/mechanic_media/';
if (!is_dir($upload_base)) {
    mkdir($upload_base, 0777, true);
}

$response = ["success" => false, "files" => []];
$errors = [];

if ($_SERVER['REQUEST_METHOD'] == 'POST' && !empty($_FILES['media'])) {
    $media = $_FILES['media'];
    
    // Normalize to array if single file
    if (!is_array($media['name'])) {
        $files = [
            'name' => [$media['name']],
            'type' => [$media['type']],
            'tmp_name' => [$media['tmp_name']],
            'error' => [$media['error']],
            'size' => [$media['size']]
        ];
    } else {
        $files = $media;
    }
    
    $file_count = count($files['name']);
    
    for ($i = 0; $i < $file_count; $i++) {
        if ($files['error'][$i] === 0) {
            $ext = pathinfo($files['name'][$i], PATHINFO_EXTENSION);
            if (empty($ext)) $ext = 'jpg'; // Fallback
            
            $filename = uniqid('media_', true) . '.' . $ext;
            $target = $upload_base . $filename;
            
            if (move_uploaded_file($files['tmp_name'][$i], $target)) {
                // Return URL relative to road_backend
                $response['files'][] = 'uploads/mechanic_media/' . $filename;
            } else {
                $errors[] = "Failed to move file " . $files['name'][$i] . " to " . $target . ". Check directory permissions.";
            }
        } else {
            $errors[] = "PHP Upload Error (Code " . $files['error'][$i] . ") for " . $files['name'][$i] . ". 1=too large, 4=no file.";
        }
    }
    
    if (!empty($response['files'])) {
        $response['success'] = true;
        sendResponse(true, "Files uploaded successfully", ["urls" => $response['files']]);
    } else {
        sendResponse(false, "Upload failed. Details: " . implode(" | ", $errors));
    }
} else {
    $debug = "Method: " . $_SERVER['REQUEST_METHOD'] . ", Files keys: " . implode(", ", array_keys($_FILES));
    sendResponse(false, "No files received. " . $debug);
}
?>
