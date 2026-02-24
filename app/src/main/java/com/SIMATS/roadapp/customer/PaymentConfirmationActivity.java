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
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class PaymentConfirmationActivity extends AppCompatActivity {
    private ProgressBar progressBar;
    private String paymentMethod, address;
    private double totalAmount, lat, lng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_confirmation);

        paymentMethod = getIntent().getStringExtra("payment_method");
        totalAmount = getIntent().getDoubleExtra("total_amount", 0);
        lat = getIntent().getDoubleExtra("latitude", 0);
        lng = getIntent().getDoubleExtra("longitude", 0);
        address = getIntent().getStringExtra("address");

        progressBar = findViewById(R.id.progressBar);
        TextView tvMethod = findViewById(R.id.tvPaymentMethod);
        TextView tvAmount = findViewById(R.id.tvTotalAmount);
        TextView tvAddr = findViewById(R.id.tvAddress);

        tvMethod.setText(paymentMethod.equals("online") ? "Online Payment" : "Cash on Delivery");
        tvAmount.setText("₹" + (int)totalAmount);
        tvAddr.setText(address != null ? address : "No address provided");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnConfirm).setOnClickListener(v -> {
            if (getIntent().getIntExtra("booking_id", 0) > 0) {
                confirmServicePayment();
            } else {
                placeOrder();
            }
        });
    }

    private void confirmServicePayment() {
        progressBar.setVisibility(View.VISIBLE);
        int bookingId = getIntent().getIntExtra("booking_id", 0);
        SessionManager session = new SessionManager(this);

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.CONFIRM_SERVICE_PAYMENT,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            Toast.makeText(this, "Order Confirmed!", Toast.LENGTH_SHORT).show();
                            
                            // Go to tracking if it was a booking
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
                        Toast.makeText(this, "Process error after success", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network Error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("booking_id", String.valueOf(bookingId));
                params.put("customer_id", String.valueOf(session.getUserId()));
                params.put("payment_method", paymentMethod);
                params.put("amount", String.valueOf(totalAmount));
                return params;
            }
        };
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void placeOrder() {
        progressBar.setVisibility(View.VISIBLE);
        SessionManager session = new SessionManager(this);
        
        String url = AppConfig.PLACE_SPARE_ORDER;

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            CartManager.getInstance().clear();
                            Intent intent = new Intent(this, OrderSuccessActivity.class);
                            intent.putExtra("order_id", json.getString("order_id"));
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Order success, but processing error", Toast.LENGTH_SHORT).show();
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
                params.put("payment_method", paymentMethod);
                params.put("total_amount", String.valueOf(totalAmount));
                params.put("customer_address", address);
                params.put("customer_name", session.getUserName());
                params.put("customer_phone", session.getUserPhone());
                params.put("customer_lat", String.valueOf(lat));
                params.put("customer_lng", String.valueOf(lng));
                
                JSONArray itemsArr = new JSONArray();
                List<JSONObject> items = CartManager.getInstance().getItems();
                for (JSONObject item : items) {
                    try {
                        JSONObject obj = new JSONObject();
                        obj.put("part_id", item.getInt("id"));
                        obj.put("shop_id", item.getInt("shop_id"));
                        obj.put("part_name", item.getString("name"));
                        obj.put("quantity", item.getInt("quantity"));
                        obj.put("price", item.getDouble("price"));
                        obj.put("brand", item.optString("brand", ""));
                        obj.put("size", item.optString("size", ""));
                        itemsArr.put(obj);
                    } catch (Exception e) {}
                }
                params.put("items", itemsArr.toString());
                
                return params;
            }
        };
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
