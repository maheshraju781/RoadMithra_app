package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.SIMATS.roadapp.network.MediaUploadHelper;
import android.net.Uri;
import java.util.ArrayList;
import java.util.List;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class MechanicConfirmBookingActivity extends AppCompatActivity {
    private ProgressBar progressBar;
    private String shopName, vehicleType, problemType, problemDesc, address;
    private int shopId;
    private double lat, lng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mechanic_confirm_booking);

        shopId = getIntent().getIntExtra("shop_id", 0);
        shopName = getIntent().getStringExtra("shop_name");
        vehicleType = getIntent().getStringExtra("vehicle_type");
        problemType = getIntent().getStringExtra("problem_type");
        problemDesc = getIntent().getStringExtra("problem_description");
        lat = getIntent().getDoubleExtra("latitude", 0);
        lng = getIntent().getDoubleExtra("longitude", 0);
        address = getIntent().getStringExtra("address");

        progressBar = findViewById(R.id.progressBar);
        ((TextView) findViewById(R.id.tvShopName)).setText(shopName);
        ((TextView) findViewById(R.id.tvVehicleType)).setText(vehicleType);
        ((TextView) findViewById(R.id.tvProblemType)).setText(problemType != null && !problemType.isEmpty() ? problemType : "Detailed below");
        ((TextView) findViewById(R.id.tvAddress)).setText(address != null ? address : "No address provided");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnBook).setOnClickListener(v -> confirmBooking());
    }

    private void confirmBooking() {
        ArrayList<String> imageStrings = getIntent().getStringArrayListExtra("selected_images");
        if (imageStrings != null && !imageStrings.isEmpty()) {
            progressBar.setVisibility(View.VISIBLE);
            List<Uri> uris = new ArrayList<>();
            for (String s : imageStrings) uris.add(Uri.parse(s));

            MediaUploadHelper.uploadMedia(this, uris, new MediaUploadHelper.UploadCallback() {
                @Override
                public void onSuccess(List<String> urls) {
                    sendBookingRequest(urls);
                }

                @Override
                public void onFailure(String error) {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(MechanicConfirmBookingActivity.this, "Media upload failed: " + error, Toast.LENGTH_SHORT).show();
                    // Still try to book or stop? The user might want to book anyway. 
                    // Let's stop to be safe or ask. For now, let's just proceed with empty list as fallback or stop.
                    // User said "if I upload it should display", so upload is important.
                }
            });
        } else {
            sendBookingRequest(new ArrayList<>());
        }
    }

    private void sendBookingRequest(List<String> mediaUrls) {
        progressBar.setVisibility(View.VISIBLE);
        SessionManager session = new SessionManager(this);
        
        String url = AppConfig.BOOK_MECHANIC;

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.optJSONObject("data");
                            int bookingId = 0;
                            if (data != null) {
                                bookingId = data.optInt("booking_id", 0);
                                if (bookingId == 0) {
                                    // Try string format
                                    try { bookingId = Integer.parseInt(data.optString("booking_id", "0")); } catch (Exception ignored) {}
                                }
                            }
                            Toast.makeText(this, "Mechanic assistance requested! Waiting for assignment...", Toast.LENGTH_LONG).show();
                            Intent intent = new Intent(this, MechanicTrackingActivity.class);
                            intent.putExtra("booking_id", bookingId);
                            intent.putExtra("customer_lat", lat);
                            intent.putExtra("customer_lng", lng);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Response processing error", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    String errorMsg = "Network error: " + (error.getMessage() != null ? error.getMessage() : error.toString());
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("customer_id", String.valueOf(session.getUserId()));
                params.put("shop_id", String.valueOf(shopId));
                params.put("vehicle_type", vehicleType);
                params.put("problem_type", problemType != null ? problemType : "Other");
                params.put("problem_description", problemDesc);
                params.put("customer_lat", String.valueOf(lat));
                params.put("customer_lng", String.valueOf(lng));
                params.put("customer_address", address);
                params.put("customer_name", session.getUserName());
                params.put("customer_phone", session.getUserPhone());
                params.put("problem_unknown", getIntent().getBooleanExtra("problem_unknown", false) ? "1" : "0");
                params.put("photos", new JSONArray(mediaUrls).toString()); 
                params.put("videos", "[]"); // For now treating all as photos/media in one list or detect later
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
