package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class RequestAssistanceActivity extends AppCompatActivity {
    private ViewFlipper viewFlipper;
    private Button btnNextStep;
    private TextView step1, step2, step3;
    private View line1, line2;
    private LinearLayout cardCar, cardBike;
    private Button btnBreakFail, btnClutch, btnEngine, btnNotFind;
    private EditText etAddress;
    private TextView sumVehicle, sumProblem;
    private ImageView ivPreview;
    private String encodedImage = "";
    
    private final androidx.activity.result.ActivityResultLauncher<Intent> galleryLauncher = 
        registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                android.net.Uri uri = result.getData().getData();
                try {
                    android.graphics.Bitmap bitmap;
                    if (android.os.Build.VERSION.SDK_INT >= 28) {
                        android.graphics.ImageDecoder.Source source = android.graphics.ImageDecoder.createSource(getContentResolver(), uri);
                        bitmap = android.graphics.ImageDecoder.decodeBitmap(source);
                    } else {
                        @SuppressWarnings("deprecation")
                        android.graphics.Bitmap legacyBitmap = android.provider.MediaStore.Images.Media.getBitmap(getContentResolver(), uri);
                        bitmap = legacyBitmap;
                    }
                    processBitmap(bitmap);
                } catch (Exception e) { e.printStackTrace(); }
            }
        });

    private final androidx.activity.result.ActivityResultLauncher<Intent> cameraLauncher = 
        registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
        result -> {
            if (result.getResultCode() == RESULT_OK && result.getData() != null) {
                android.graphics.Bitmap bitmap = (android.graphics.Bitmap) result.getData().getExtras().get("data");
                processBitmap(bitmap);
            }
        });
    
    private int currentStep = 0;
    private String selectedVehicle = "Car";
    private String selectedProblem = "Engine";
    private LocationHelper locationHelper;
    private SessionManager session;
    private int shopId;
    private double lat, lng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_assistance);

        session = new SessionManager(this);
        locationHelper = new LocationHelper(this);
        shopId = getIntent().getIntExtra("shop_id", 0);
        if (shopId == 0) {
            fetchNearestShop();
        }

        viewFlipper = findViewById(R.id.viewFlipper);
        btnNextStep = findViewById(R.id.btnNextStep);
        step1 = findViewById(R.id.step1);
        step2 = findViewById(R.id.step2);
        step3 = findViewById(R.id.step3);
        line1 = findViewById(R.id.line1);
        line2 = findViewById(R.id.line2);

        cardCar = findViewById(R.id.cardCar);
        cardBike = findViewById(R.id.cardBike);
        btnBreakFail = findViewById(R.id.btnBreakFail);
        btnClutch = findViewById(R.id.btnClutch);
        btnEngine = findViewById(R.id.btnEngine);
        btnNotFind = findViewById(R.id.btnNotFind);
        etAddress = findViewById(R.id.etAddress);
        sumVehicle = findViewById(R.id.sumVehicle);
        sumProblem = findViewById(R.id.sumProblem);

        // Step 2: Upload logic
        findViewById(R.id.btnUpload).setOnClickListener(v -> showImagePickerDialog());
        // Step 1: Vehicle Selection
        cardCar.setOnClickListener(v -> selectVehicle("Car"));
        cardBike.setOnClickListener(v -> selectVehicle("Bike"));
        selectVehicle("Car"); // Default

        // Step 1: Problem Selection
        btnBreakFail.setOnClickListener(v -> selectProblem("Break Fail", btnBreakFail));
        btnClutch.setOnClickListener(v -> selectProblem("Clutch Down", btnClutch));
        btnEngine.setOnClickListener(v -> selectProblem("Engine", btnEngine));
        btnNotFind.setOnClickListener(v -> selectProblem("Not Find", btnNotFind));
        selectProblem("Engine", btnEngine); // Default

        findViewById(R.id.btnBack).setOnClickListener(v -> {
            if (currentStep > 0) goBack();
            else finish();
        });

        btnNextStep.setOnClickListener(v -> {
            if (currentStep < 2) goNext();
            else confirmBooking();
        });

        // Get initial location for Step 3
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double latitude, double longitude, String address) {
                    lat = latitude;
                    lng = longitude;
                    etAddress.setText(address);
                }
                @Override public void onLocationError(String error) {}
            });
        }
    }

    private void selectVehicle(String type) {
        selectedVehicle = type;
        cardCar.setSelected(type.equals("Car"));
        cardBike.setSelected(type.equals("Bike"));
        
        // Update icons/colors manually if needed, or use selector in XML
        ((ImageView)cardCar.getChildAt(0)).setColorFilter(type.equals("Car") ? 
            androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue) : 0xFF757575);
        ((TextView)cardCar.getChildAt(1)).setTextColor(type.equals("Car") ? 
            androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue) : 0xFF757575);
            
        ((ImageView)cardBike.getChildAt(0)).setColorFilter(type.equals("Bike") ? 
            androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue) : 0xFF757575);
        ((TextView)cardBike.getChildAt(1)).setTextColor(type.equals("Bike") ? 
            androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue) : 0xFF757575);
    }

    private void selectProblem(String problem, Button btn) {
        selectedProblem = problem;
        btnBreakFail.setSelected(false);
        btnClutch.setSelected(false);
        btnEngine.setSelected(false);
        btnNotFind.setSelected(false);
        btn.setSelected(true);
        
        btnBreakFail.setTextColor(0xFF757575);
        btnClutch.setTextColor(0xFF757575);
        btnEngine.setTextColor(0xFF757575);
        btnNotFind.setTextColor(0xFF757575);
        btn.setTextColor(androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue));
    }

    private void goNext() {
        currentStep++;
        viewFlipper.setDisplayedChild(currentStep);
        updateStepUI();
        if (currentStep == 2) {
            btnNextStep.setText("Confirm Booking");
            sumVehicle.setText(selectedVehicle);
            sumProblem.setText(selectedProblem);
        }
    }

    private void goBack() {
        currentStep--;
        viewFlipper.setDisplayedChild(currentStep);
        updateStepUI();
        btnNextStep.setText("Next Step");
    }

    private void updateStepUI() {
        step1.setSelected(currentStep >= 0);
        step2.setSelected(currentStep >= 1);
        step3.setSelected(currentStep >= 2);
        
        step1.setTextColor(currentStep >= 0 ? 0xFFFFFFFF : 0xFF757575);
        step2.setTextColor(currentStep >= 1 ? 0xFFFFFFFF : 0xFF757575);
        step3.setTextColor(currentStep >= 2 ? 0xFFFFFFFF : 0xFF757575);
        
        line1.setBackgroundColor(currentStep >= 1 ? androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue) : 0xFFE0E0E0);
        line2.setBackgroundColor(currentStep >= 2 ? androidx.core.content.ContextCompat.getColor(this, R.color.colorBlue) : 0xFFE0E0E0);
    }

    private void showImagePickerDialog() {
        String[] options = {"Take Photo", "Choose from Gallery", "Cancel"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Add Photo")
                .setItems(options, (dialog, which) -> {
                    if (which == 0) {
                        Intent intent = new Intent(android.provider.MediaStore.ACTION_IMAGE_CAPTURE);
                        cameraLauncher.launch(intent);
                    } else if (which == 1) {
                        Intent intent = new Intent(Intent.ACTION_PICK, android.provider.MediaStore.Images.Media.EXTERNAL_CONTENT_URI);
                        galleryLauncher.launch(intent);
                    }
                })
                .show();
    }

    private void processBitmap(android.graphics.Bitmap bitmap) {
        // Encode and show small preview if desired
        java.io.ByteArrayOutputStream baos = new java.io.ByteArrayOutputStream();
        bitmap.compress(android.graphics.Bitmap.CompressFormat.JPEG, 70, baos);
        byte[] bytes = baos.toByteArray();
        encodedImage = android.util.Base64.encodeToString(bytes, android.util.Base64.DEFAULT);
        Toast.makeText(this, "Image selected successfully", Toast.LENGTH_SHORT).show();
    }

    private void confirmBooking() {
        ProgressBar pb = new ProgressBar(this); // Or show a dialog
        Toast.makeText(this, "Booking your assistant...", Toast.LENGTH_SHORT).show();
        
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.BOOK_MECHANIC,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            // Parse booking_id from data object
                            JSONObject data = json.optJSONObject("data");
                            int bookingId = 0;
                            if (data != null) {
                                bookingId = data.optInt("booking_id", 0);
                                if (bookingId == 0) {
                                    try { bookingId = Integer.parseInt(data.optString("booking_id", "0")); } catch (Exception ignored) {}
                                }
                            }
                            Toast.makeText(this, "Assistance requested! Searching for nearby mechanic...", Toast.LENGTH_LONG).show();
                            // Navigate to tracking screen
                            Intent intent = new Intent(RequestAssistanceActivity.this, MechanicTrackingActivity.class);
                            intent.putExtra("booking_id", bookingId);
                            intent.putExtra("customer_lat", lat);
                            intent.putExtra("customer_lng", lng);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error processing response", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    String errorMsg = "Network error";
                    if (error.networkResponse != null && error.networkResponse.data != null) {
                        try {
                            String responseBody = new String(error.networkResponse.data, "utf-8");
                            JSONObject data = new JSONObject(responseBody);
                            errorMsg = data.getString("message");
                        } catch (Exception e) {
                            errorMsg = "Server Error: " + error.networkResponse.statusCode;
                        }
                    }
                    Toast.makeText(this, errorMsg, Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("customer_id", String.valueOf(session.getUserId()));
                params.put("shop_id", String.valueOf(shopId));
                params.put("customer_name", session.getUserName());
                params.put("customer_phone", session.getUserPhone());
                // Map vehicle selection to book_mechanic_service.php expected format
                params.put("vehicle_type", selectedVehicle.equalsIgnoreCase("bike") ? "2-wheeler" : "4-wheeler");
                params.put("problem_type", selectedProblem);
                params.put("problem_description", "Emergency assistance via app");
                params.put("problem_unknown", "0");
                params.put("customer_lat", String.valueOf(lat));
                params.put("customer_lng", String.valueOf(lng));
                params.put("customer_address", etAddress.getText().toString());
                params.put("payment_method", "cod");
                params.put("photos", "[]");
                params.put("videos", "[]");
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void fetchNearestShop() {
        if (!locationHelper.hasLocationPermission()) return;
        
        locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
            @Override
            public void onLocationReceived(double latitude, double longitude, String address) {
                lat = latitude;
                lng = longitude;
                etAddress.setText(address);
                
                String url = AppConfig.GET_NEARBY_SHOPS + "?latitude=" + lat + "&longitude=" + lng + "&shop_type=mechanic&radius=20";
                StringRequest request = new StringRequest(Request.Method.GET, url,
                        response -> {
                            try {
                                JSONObject json = new JSONObject(response);
                                if (json.getBoolean("success")) {
                                    org.json.JSONArray shops = json.getJSONObject("data").getJSONArray("shops");
                                    if (shops.length() > 0) {
                                        JSONObject nearest = shops.getJSONObject(0);
                                        shopId = nearest.getInt("id");
                                        Toast.makeText(RequestAssistanceActivity.this, "Found nearest: " + nearest.getString("shop_name"), Toast.LENGTH_SHORT).show();
                                    }
                                }
                            } catch (Exception e) {}
                        }, error -> {});
                VolleySingleton.getInstance(RequestAssistanceActivity.this).addToRequestQueue(request);
            }
            @Override public void onLocationError(String error) {}
        });
    }
}
