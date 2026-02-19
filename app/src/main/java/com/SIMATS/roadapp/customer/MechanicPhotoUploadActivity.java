package com.SIMATS.roadapp.customer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Environment;
import android.util.Log;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import androidx.annotation.NonNull;
import androidx.core.content.FileProvider;
import com.SIMATS.roadapp.R;

import java.io.File;
import java.io.IOException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class MechanicPhotoUploadActivity extends AppCompatActivity {
    private ArrayList<Uri> selectedImages = new ArrayList<>();
    private Uri currentPhotoUri;
    private TextView tvMediaCount;
    private View btnCamera, btnGallery;

    private final ActivityResultLauncher<String> requestPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), isGranted -> {
                if (isGranted) {
                    launchCamera();
                } else {
                    Toast.makeText(this, "Camera permission required", Toast.LENGTH_SHORT).show();
                }
            });

    private final ActivityResultLauncher<Uri> cameraLauncher =
            registerForActivityResult(new ActivityResultContracts.TakePicture(), success -> {
                if (success) {
                    if (currentPhotoUri != null) {
                        selectedImages.add(currentPhotoUri);
                        updateUI();
                        Toast.makeText(this, "Photo added!", Toast.LENGTH_SHORT).show();
                    }
                }
            });

    private final ActivityResultLauncher<String> galleryLauncher =
            registerForActivityResult(new ActivityResultContracts.GetContent(), uri -> {
                if (uri != null) {
                    selectedImages.add(uri);
                    updateUI();
                    Toast.makeText(this, "Image selected!", Toast.LENGTH_SHORT).show();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mechanic_photo_upload);

        tvMediaCount = findViewById(R.id.tvMediaCount);
        btnCamera = findViewById(R.id.btnCamera);
        btnGallery = findViewById(R.id.btnGallery);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnCamera.setOnClickListener(v -> {
            if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
                launchCamera();
            } else {
                requestPermissionLauncher.launch(Manifest.permission.CAMERA);
            }
        });

        btnGallery.setOnClickListener(v -> {
            galleryLauncher.launch("image/*");
        });

        findViewById(R.id.btnSkip).setOnClickListener(v -> {
            selectedImages.clear(); // Ensure empty if skipped
            navigateToNext();
        });
        
        findViewById(R.id.btnNext).setOnClickListener(v -> navigateToNext());
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        if (currentPhotoUri != null) {
            outState.putString("currentPhotoUri", currentPhotoUri.toString());
        }
        ArrayList<String> imageStrings = new ArrayList<>();
        for (Uri uri : selectedImages) imageStrings.add(uri.toString());
        outState.putStringArrayList("selectedImages", imageStrings);
    }

    @Override
    protected void onRestoreInstanceState(@NonNull Bundle savedInstanceState) {
        super.onRestoreInstanceState(savedInstanceState);
        String uriString = savedInstanceState.getString("currentPhotoUri");
        if (uriString != null) currentPhotoUri = Uri.parse(uriString);
        
        ArrayList<String> imageStrings = savedInstanceState.getStringArrayList("selectedImages");
        if (imageStrings != null) {
            selectedImages.clear();
            for (String s : imageStrings) selectedImages.add(Uri.parse(s));
            updateUI();
        }
    }

    private void launchCamera() {
        Log.d("Camera", "launchCamera called");
        try {
            File photoFile = createImageFile();
            if (photoFile != null) {
                String pkgName = getPackageName();
                String authority = pkgName + ".provider";
                Log.d("Camera", "Using authority: " + authority);
                
                currentPhotoUri = FileProvider.getUriForFile(this, authority, photoFile);
                cameraLauncher.launch(currentPhotoUri);
            } else {
                Toast.makeText(this, "Could not create file", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception e) {
            Log.e("Camera", "Launch failed", e);
            Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }

    private File createImageFile() throws IOException {
        String timeStamp = new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(new Date());
        String imageFileName = "JPEG_" + timeStamp + "_";
        File storageDir = getExternalFilesDir(Environment.DIRECTORY_PICTURES);
        
        if (storageDir != null && !storageDir.exists()) {
            storageDir.mkdirs();
        }
        
        return File.createTempFile(imageFileName, ".jpg", storageDir);
    }

    private void updateUI() {
        if (!selectedImages.isEmpty()) {
            tvMediaCount.setVisibility(View.VISIBLE);
            tvMediaCount.setText(selectedImages.size() + " files selected");
            
            findViewById(R.id.btnNext).setAlpha(1.0f);
            findViewById(R.id.btnNext).setEnabled(true);
        } else {
            tvMediaCount.setVisibility(View.GONE);
        }
    }

    private void navigateToNext() {
        Intent intent = new Intent(this, MechanicConfirmBookingActivity.class);
        if (getIntent().getExtras() != null) {
            intent.putExtras(getIntent().getExtras());
        }

        ArrayList<String> imageStrings = new ArrayList<>();
        for (Uri uri : selectedImages) {
            imageStrings.add(uri.toString());
        }
        intent.putStringArrayListExtra("selected_images", imageStrings);
        
        startActivity(intent);
    }
}
