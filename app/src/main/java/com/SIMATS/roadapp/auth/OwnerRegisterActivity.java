package com.SIMATS.roadapp.auth;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class OwnerRegisterActivity extends AppCompatActivity {
    private EditText etShopName, etOwnerName, etPhone, etEmail, etPassword, etAddress;
    private ProgressBar progressBar;
    private String shopType;
    private double latitude = 0, longitude = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_register);

        shopType = getIntent().getStringExtra("shop_type");
        etShopName = findViewById(R.id.etShopName);
        etOwnerName = findViewById(R.id.etOwnerName);
        etPhone = findViewById(R.id.etPhone);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etAddress = findViewById(R.id.etAddress);
        progressBar = findViewById(R.id.progressBar);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("mechanic".equals(shopType) ? "Register Mechanic Shop" : "Register Spare Parts Shop");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Get current location
        LocationHelper locHelper = new LocationHelper(this);
        if (locHelper.hasLocationPermission()) {
            locHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String address) {
                    latitude = lat;
                    longitude = lng;
                    if (etAddress.getText().toString().isEmpty()) etAddress.setText(address);
                }
                @Override
                public void onLocationError(String error) {}
            });
        } else {
            locHelper.requestPermission(this);
        }

        findViewById(R.id.btnRegister).setOnClickListener(v -> register());
    }

    private void register() {
        String shopName = etShopName.getText().toString().trim();
        String ownerName = etOwnerName.getText().toString().trim();
        String phone = etPhone.getText().toString().trim();
        String password = etPassword.getText().toString().trim();

        if (shopName.isEmpty() || ownerName.isEmpty() || phone.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Fill all required fields", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_REGISTER,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_LONG).show();
                        if (json.getBoolean("success")) finish();
                    } catch (Exception e) {
                        Toast.makeText(this, "Error", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    String errorMsg = "Network error:\n" + (error.getMessage() != null ? error.getMessage() : error.toString());
                    errorMsg += "\nURL: " + AppConfig.OWNER_REGISTER;
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("shop_name", shopName);
                params.put("owner_name", ownerName);
                params.put("phone", phone);
                params.put("email", etEmail.getText().toString().trim());
                params.put("password", password);
                params.put("shop_type", shopType);
                params.put("latitude", String.valueOf(latitude));
                params.put("longitude", String.valueOf(longitude));
                params.put("address", etAddress.getText().toString().trim());
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
