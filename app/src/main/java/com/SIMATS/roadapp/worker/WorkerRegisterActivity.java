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
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class WorkerRegisterActivity extends AppCompatActivity {
    private EditText etName, etEmail, etPhone, etPassword;
    private Spinner spinnerType, spinnerShop;
    private ProgressBar progressBar, shopLoading;

    // Shop data loaded from server
    private final List<JSONObject> fullShopList = new ArrayList<>();
    private final List<String> displayShopNames = new ArrayList<>();
    private final List<Integer> displayShopIds  = new ArrayList<>();
    private ArrayAdapter<String> shopAdapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worker_register);

        etName      = findViewById(R.id.etName);
        etEmail     = findViewById(R.id.etEmail);
        etPhone     = findViewById(R.id.etPhone);
        etPassword  = findViewById(R.id.etPassword);
        spinnerType = findViewById(R.id.spinnerType);
        spinnerShop = findViewById(R.id.spinnerShop);
        progressBar = findViewById(R.id.progressBar);
        shopLoading = findViewById(R.id.shopLoading);

        // Worker type spinner
        String[] types = {"Mechanic", "Towing Driver", "Assistant", "Delivery Staff", "Puncture Expert", "Battery Technician"};
        spinnerType.setAdapter(new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, types));

        // Setup shop adapter
        shopAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, displayShopNames);
        spinnerShop.setAdapter(shopAdapter);
        spinnerShop.setEnabled(false);

        // Update shops when specialization changes
        spinnerType.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                filterShopsByType(types[position]);
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {}
        });

        // Back
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Register button
        findViewById(R.id.btnRegister).setOnClickListener(v -> {
            if (validate()) register();
        });

        // Load shops from backend
        loadShops();
    }

    private void filterShopsByType(String specialization) {
        displayShopNames.clear();
        displayShopIds.clear();

        if (fullShopList.isEmpty()) {
            displayShopNames.add("Loading shops... Please wait");
            displayShopIds.add(0);
            shopAdapter.notifyDataSetChanged();
            loadShops(); // Auto-retry if still empty
            return;
        }

        String targetShopType = "";
        switch (specialization) {
            case "Delivery Staff":   targetShopType = "spare_parts"; break;
            case "Towing Driver":    targetShopType = "towing"; break;
            case "Puncture Expert":  targetShopType = "puncture"; break;
            case "Battery Technician": targetShopType = "battery_shop"; break;
            default: targetShopType = "mechanic"; // Mechanic, Assistant
        }

        displayShopNames.add("-- Select " + specialization + " Shop --");
        displayShopIds.add(0);

        for (JSONObject shop : fullShopList) {
            try {
                if (shop.getString("shop_type").equalsIgnoreCase(targetShopType)) {
                    displayShopNames.add(shop.getString("label"));
                    displayShopIds.add(shop.getInt("id"));
                }
            } catch (Exception ignored) {}
        }

        if (displayShopNames.size() == 1) { 
            displayShopNames.set(0, "No " + specialization + " shops registered");
        }

        shopAdapter.notifyDataSetChanged();
        spinnerShop.setEnabled(true);
        spinnerShop.setSelection(0);
    }

    private void loadShops() {
        shopLoading.setVisibility(View.VISIBLE);
        String url = AppConfig.BASE_URL + "worker/get_shops.php";

        StringRequest req = new StringRequest(Request.Method.GET, url,
                response -> {
                    shopLoading.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray arr = json.getJSONObject("data").getJSONArray("shops");
                            fullShopList.clear();
                            for (int i = 0; i < arr.length(); i++) {
                                fullShopList.add(arr.getJSONObject(i));
                            }
                            // Trigger initial filter
                            filterShopsByType(spinnerType.getSelectedItem().toString());
                            spinnerShop.setEnabled(true);
                        } else {
                            setErrorOnShopSpinner("Failed: " + json.optString("message", "unknown"));
                        }
                    } catch (Exception e) {
                        setErrorOnShopSpinner("Data parsing error");
                    }
                },
                error -> {
                    shopLoading.setVisibility(View.GONE);
                    String vError = "Error";
                    if (error instanceof com.android.volley.TimeoutError) vError = "Timeout (Server slow)";
                    else if (error instanceof com.android.volley.NoConnectionError) vError = "No Connection (Check Wi-Fi/IP)";
                    else if (error instanceof com.android.volley.ServerError) vError = "Server 500 Error";
                    else if (error instanceof com.android.volley.NetworkError) vError = "Network Error (Firewall?)";
                    
                    setErrorOnShopSpinner(vError + " - Tap to retry");
                    
                    // Allow clicking the spinner to retry loading if it failed
                    spinnerShop.setEnabled(true);
                    spinnerShop.setOnTouchListener((v, event) -> {
                        if (fullShopList.isEmpty()) {
                            loadShops();
                        }
                        return false;
                    });
                });

        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    private void setErrorOnShopSpinner(String message) {
        displayShopNames.clear();
        displayShopIds.clear();
        displayShopNames.add(message);
        displayShopIds.add(0);
        shopAdapter.notifyDataSetChanged();
        spinnerShop.setSelection(0);
    }

    private boolean validate() {
        if (etName.getText().toString().trim().isEmpty()) {
            etName.setError("Name is required");
            return false;
        }
        if (etPhone.getText().toString().trim().isEmpty()) {
            etPhone.setError("Phone is required");
            return false;
        }
        if (etPassword.getText().toString().trim().isEmpty()) {
            etPassword.setError("Password is required");
            return false;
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
                String normalizedType = "mechanic";
                switch (selectedType) {
                    case "Mechanic": normalizedType = "mechanic"; break;
                    case "Towing Driver": normalizedType = "towing_driver"; break;
                    case "Assistant": normalizedType = "assistant"; break;
                    case "Delivery Staff": normalizedType = "delivery"; break;
                    case "Puncture Expert": normalizedType = "puncture_expert"; break;
                    case "Battery Technician": normalizedType = "battery_technician"; break;
                }
                params.put("type", normalizedType);

                // Send selected shop_id
                int selectedShopIdx = spinnerShop.getSelectedItemPosition();
                int selectedShopId  = (selectedShopIdx >= 0 && selectedShopIdx < displayShopIds.size())
                        ? displayShopIds.get(selectedShopIdx) : 0;
                if (selectedShopId > 0) {
                    params.put("shop_id", String.valueOf(selectedShopId));
                }
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
