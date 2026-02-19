package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class BookServiceActivity extends AppCompatActivity {
    private EditText etVehicleType, etIssueTitle, etIssueDesc;
    private Spinner spinnerPayment;
    private ProgressBar progressBar;
    private int shopId;
    private double lat, lng;
    
    private final androidx.activity.result.ActivityResultLauncher<Intent> paymentLauncher = 
        registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.StartActivityForResult(),
        result -> {
            // UPI app returns, usually we assume success or check for response codes
            // In a real app, you'd check the status data. Here we follow original logic to finish.
            finish();
        });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_book_service);

        shopId = getIntent().getIntExtra("shop_id", 0);
        lat = getIntent().getDoubleExtra("latitude", 0);
        lng = getIntent().getDoubleExtra("longitude", 0);

        String shopName = getIntent().getStringExtra("shop_name");
        String vehicleType = getIntent().getStringExtra("vehicle_type");
        ((TextView) findViewById(R.id.tvShopName)).setText(shopName);
        ((TextView) findViewById(R.id.tvTitle)).setText("Book Service");

        etVehicleType = findViewById(R.id.etVehicleType);
        if (vehicleType != null) {
            etVehicleType.setText(vehicleType.replace("_", " "));
            etVehicleType.setEnabled(false);
        }
        etIssueTitle = findViewById(R.id.etIssueTitle);
        etIssueDesc = findViewById(R.id.etIssueDesc);
        spinnerPayment = findViewById(R.id.spinnerPayment);
        progressBar = findViewById(R.id.progressBar);

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item,
                new String[]{"Cash", "UPI", "Online"});
        spinnerPayment.setAdapter(adapter);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnBook).setOnClickListener(v -> bookService());
    }

    private void bookService() {
        String vehicleType = etVehicleType.getText().toString().trim();
        String issueTitle = etIssueTitle.getText().toString().trim();
        if (vehicleType.isEmpty() || issueTitle.isEmpty()) {
            Toast.makeText(this, "Fill vehicle type and issue", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        SessionManager session = new SessionManager(this);

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.BOOK_SERVICE,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_LONG).show();
                        if (json.getBoolean("success")) {
                            String method = spinnerPayment.getSelectedItem().toString().toLowerCase();
                            if (method.equals("upi") || method.equals("online")) {
                                openUPIApp("RoadMithra Service", "1.00"); // Standard test amount or service price
                            } else {
                                finish();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("customer_id", String.valueOf(session.getUserId()));
                params.put("shop_id", String.valueOf(shopId));
                params.put("customer_name", session.getUserName());
                params.put("customer_phone", session.getUserPhone());
                params.put("vehicle_type", vehicleType.replace(" ", "-"));
                params.put("issue_title", issueTitle);
                params.put("issue_description", etIssueDesc.getText().toString().trim());
                params.put("customer_lat", String.valueOf(lat));
                params.put("customer_lng", String.valueOf(lng));
                params.put("payment_method", spinnerPayment.getSelectedItem().toString().toLowerCase().equals("cash") ? "cod" : "online");
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void openUPIApp(String name, String amount) {
        Uri uri = Uri.parse("upi://pay").buildUpon()
                .appendQueryParameter("pa", "merchant@upi") // Replace with actual merchant ID
                .appendQueryParameter("pn", name)
                .appendQueryParameter("mc", "")
                .appendQueryParameter("tid", "RM" + System.currentTimeMillis())
                .appendQueryParameter("tr", "RM" + System.currentTimeMillis())
                .appendQueryParameter("tn", "RoadMithra Service Payment")
                .appendQueryParameter("am", amount)
                .appendQueryParameter("cu", "INR")
                .build();

        android.content.Intent upiPayIntent = new android.content.Intent(android.content.Intent.ACTION_VIEW);
        upiPayIntent.setData(uri);

        android.content.Intent chooser = android.content.Intent.createChooser(upiPayIntent, "Pay with...");
        paymentLauncher.launch(chooser);
    }

}
