package com.SIMATS.roadapp.worker;

import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class WorkerRegisterActivity extends AppCompatActivity {
    private EditText etName, etEmail, etPhone, etPassword, etShopName;
    private Spinner spinnerType;
    private TextView tvShopLabel, tvShopHint;
    private ProgressBar progressBar;

    // Specialization options for Common Problem workers
    private final String[] types = {"Puncture Expert", "Battery Technician", "Towing Driver"};

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worker_register);

        etName      = findViewById(R.id.etName);
        etEmail     = findViewById(R.id.etEmail);
        etPhone     = findViewById(R.id.etPhone);
        etPassword  = findViewById(R.id.etPassword);
        etShopName  = findViewById(R.id.etShopName);
        spinnerType = findViewById(R.id.spinnerType);
        progressBar = findViewById(R.id.progressBar);
        tvShopLabel = findViewById(R.id.tvShopLabel);
        tvShopHint  = findViewById(R.id.tvShopHint);

        // Hide old spinnerShop if it exists
        View oldShopSpinner = findViewById(R.id.spinnerShop);
        if (oldShopSpinner != null) oldShopSpinner.setVisibility(View.GONE);
        View shopLoading = findViewById(R.id.shopLoading);
        if (shopLoading != null) shopLoading.setVisibility(View.GONE);

        // Worker type spinner - only 3 specializations
        spinnerType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));

        // Update label when specialization changes
        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                updateShopSection(types[position]);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Initialize with first selection
        updateShopSection(types[0]);

        // Back
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Register button
        findViewById(R.id.btnRegister).setOnClickListener(v -> {
            if (validate()) register();
        });
    }

    private void updateShopSection(String specialization) {
        // For these types, user enters their own shop/business name
        String hint = "";
        switch (specialization) {
            case "Puncture Expert":
                hint = "Enter your puncture shop / business name";
                break;
            case "Battery Technician":
                hint = "Enter your battery store / business name";
                break;
            case "Towing Driver":
                hint = "Enter your towing service / business name";
                break;
        }
        if (tvShopLabel != null)  tvShopLabel.setText("Enter Your Shop Name");
        if (tvShopHint != null)   tvShopHint.setText(hint);
        if (etShopName != null)   etShopName.setHint(hint.isEmpty() ? "Shop / Business Name" : hint);
    }

    private boolean validate() {
        if (etName.getText().toString().trim().isEmpty()) {
            etName.setError("Name is required"); return false;
        }
        if (etPhone.getText().toString().trim().isEmpty()) {
            etPhone.setError("Phone is required"); return false;
        }
        if (etPassword.getText().toString().trim().isEmpty()) {
            etPassword.setError("Password is required"); return false;
        }
        if (etShopName != null && etShopName.getText().toString().trim().isEmpty()) {
            etShopName.setError("Shop / Business name is required"); return false;
        }
        return true;
    }

    private void register() {
        progressBar.setVisibility(View.VISIBLE);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_REGISTER,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_LONG).show();
                        if (json.getBoolean("success")) finish();
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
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
                params.put("name",     etName.getText().toString().trim());
                params.put("email",    etEmail.getText().toString().trim());
                params.put("phone",    etPhone.getText().toString().trim());
                params.put("password", etPassword.getText().toString().trim());

                String selectedType = spinnerType.getSelectedItem().toString();
                String normalizedType = "puncture_expert";
                switch (selectedType) {
                    case "Puncture Expert":     normalizedType = "puncture_expert"; break;
                    case "Battery Technician":  normalizedType = "battery_technician"; break;
                    case "Towing Driver":       normalizedType = "towing_driver"; break;
                }
                params.put("type", normalizedType);

                // Shop name entered by the worker
                if (etShopName != null) {
                    params.put("shop_name", etShopName.getText().toString().trim());
                }
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
