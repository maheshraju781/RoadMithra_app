package com.SIMATS.roadapp.auth;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.customer.CustomerDashboardActivity;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.tasks.CancellationTokenSource;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class OtpVerifyActivity extends AppCompatActivity {
    private EditText etOtp, etName, etEmail;
    private Button btnVerify, btnDetectLocation;
    private ProgressBar progressBar, progressLocation;
    private TextView tvLocationStatus;
    private LinearLayout layoutLocation;
    private String phone;
    private int expectedOtp;
    private boolean isNew;
    private double userLat = 0, userLng = 0;
    private String userAddress = "";
    private FusedLocationProviderClient fusedLocationClient;

    private static final int LOCATION_PERMISSION_CODE = 1001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_otp_verify);

        phone = getIntent().getStringExtra("phone");
        expectedOtp = getIntent().getIntExtra("otp", 0);
        isNew = getIntent().getBooleanExtra("is_new", false);

        etOtp = findViewById(R.id.etOtp);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        btnVerify = findViewById(R.id.btnVerify);
        progressBar = findViewById(R.id.progressBar);
        tvLocationStatus = findViewById(R.id.tvLocationStatus);
        btnDetectLocation = findViewById(R.id.btnDetectLocation);
        progressLocation = findViewById(R.id.progressLocation);
        layoutLocation = findViewById(R.id.layoutLocation);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        tvSubtitle.setText("Enter the code sent to " + phone);

        if (isNew) {
            etName.setVisibility(View.VISIBLE);
            etEmail.setVisibility(View.VISIBLE);
            layoutLocation.setVisibility(View.VISIBLE);
            btnVerify.setText("Register & Verify");
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Show OTP in toast for development
        Toast.makeText(this, "OTP: " + expectedOtp, Toast.LENGTH_LONG).show();

        // Location detect button
        btnDetectLocation.setOnClickListener(v -> detectLocation());

        btnVerify.setOnClickListener(v -> {
            String otp = etOtp.getText().toString().trim();
            if (otp.length() != 4) {
                etOtp.setError("Enter 4 digit OTP");
                return;
            }
            if (Integer.parseInt(otp) != expectedOtp) {
                etOtp.setError("Invalid OTP");
                return;
            }
            if (isNew) {
                if (etName.getText().toString().trim().isEmpty()) {
                    etName.setError("Enter your name");
                    return;
                }
                String email = etEmail.getText().toString().trim();
                if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
                    etEmail.setError("Enter a valid email address");
                    return;
                }
                if (userLat == 0 && userLng == 0) {
                    Toast.makeText(this, "Please detect your location first", Toast.LENGTH_SHORT).show();
                    return;
                }
            }
            verifyAndLogin();
        });

        findViewById(R.id.tvResend).setOnClickListener(v ->
                Toast.makeText(this, "OTP resent: " + expectedOtp, Toast.LENGTH_SHORT).show());
    }

    private void detectLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_CODE);
            return;
        }

        progressLocation.setVisibility(View.VISIBLE);
        btnDetectLocation.setEnabled(false);
        tvLocationStatus.setText("Detecting location...");

        CancellationTokenSource cts = new CancellationTokenSource();
        fusedLocationClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, cts.getToken())
                .addOnSuccessListener(this, location -> {
                    progressLocation.setVisibility(View.GONE);
                    btnDetectLocation.setEnabled(true);
                    if (location != null) {
                        userLat = location.getLatitude();
                        userLng = location.getLongitude();
                        getAddressFromLocation(userLat, userLng);
                    } else {
                        // Fallback to last known location
                        fusedLocationClient.getLastLocation().addOnSuccessListener(this, lastLoc -> {
                            if (lastLoc != null) {
                                userLat = lastLoc.getLatitude();
                                userLng = lastLoc.getLongitude();
                                getAddressFromLocation(userLat, userLng);
                            } else {
                                tvLocationStatus.setText("Could not detect location. Try again.");
                                tvLocationStatus.setTextColor(getResources().getColor(R.color.colorRed));
                            }
                        });
                    }
                })
                .addOnFailureListener(this, e -> {
                    progressLocation.setVisibility(View.GONE);
                    btnDetectLocation.setEnabled(true);
                    tvLocationStatus.setText("Location failed: " + e.getMessage());
                    tvLocationStatus.setTextColor(getResources().getColor(R.color.colorRed));
                });
    }

    private void getAddressFromLocation(double lat, double lng) {
        try {
            Geocoder geocoder = new Geocoder(this, Locale.getDefault());
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                StringBuilder sb = new StringBuilder();
                for (int i = 0; i <= addr.getMaxAddressLineIndex(); i++) {
                    if (i > 0) sb.append(", ");
                    sb.append(addr.getAddressLine(i));
                }
                userAddress = sb.toString();
                tvLocationStatus.setText(userAddress);
                tvLocationStatus.setTextColor(getResources().getColor(R.color.colorGreen));
            } else {
                userAddress = String.format(Locale.US, "%.6f, %.6f", lat, lng);
                tvLocationStatus.setText("Location: " + userAddress);
                tvLocationStatus.setTextColor(getResources().getColor(R.color.colorGreen));
            }
        } catch (Exception e) {
            userAddress = String.format(Locale.US, "%.6f, %.6f", lat, lng);
            tvLocationStatus.setText("Location: " + userAddress);
            tvLocationStatus.setTextColor(getResources().getColor(R.color.colorGreen));
        }
        btnDetectLocation.setText("CHANGE");
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_CODE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                detectLocation();
            } else {
                Toast.makeText(this, "Location permission is required for registration", Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void verifyAndLogin() {
        progressBar.setVisibility(View.VISIBLE);
        btnVerify.setEnabled(false);

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.VERIFY_OTP,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject customer = json.getJSONObject("data").getJSONObject("customer");
                            SessionManager session = new SessionManager(this);
                            session.saveCustomerSession(
                                    customer.getInt("id"),
                                    customer.getString("name"),
                                    customer.getString("phone"),
                                    customer.optString("email", "")
                            );
                            Intent intent = new Intent(this, CustomerDashboardActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                            btnVerify.setEnabled(true);
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        btnVerify.setEnabled(true);
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    btnVerify.setEnabled(true);
                    String errorMsg = "Network error: " + (error.getMessage() != null ? error.getMessage() : error.toString());
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", phone);
                params.put("is_new", isNew ? "true" : "false");
                if (isNew) {
                    params.put("name", etName.getText().toString().trim());
                    params.put("email", etEmail.getText().toString().trim());
                    params.put("latitude", String.valueOf(userLat));
                    params.put("longitude", String.valueOf(userLng));
                    params.put("address", userAddress);
                }
                return params;
            }
        };
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
