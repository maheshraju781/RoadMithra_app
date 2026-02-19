package com.SIMATS.roadapp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

public class CustomerLoginActivity extends AppCompatActivity {
    private EditText etPhone;
    private Button btnContinue;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_login);

        etPhone = findViewById(R.id.etPhone);
        btnContinue = findViewById(R.id.btnContinue);
        progressBar = findViewById(R.id.progressBar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        btnContinue.setOnClickListener(v -> {
            String phone = etPhone.getText().toString().trim();
            if (phone.length() != 10) {
                etPhone.setError("Enter valid 10 digit number");
                return;
            }
            sendOtp(phone);
        });
    }

    private void sendOtp(String phone) {
        progressBar.setVisibility(View.VISIBLE);
        btnContinue.setEnabled(false);

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.CUSTOMER_LOGIN,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    btnContinue.setEnabled(true);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            Intent intent = new Intent(this, OtpVerifyActivity.class);
                            intent.putExtra("phone", phone);
                            intent.putExtra("otp", data.getInt("otp"));
                            intent.putExtra("is_new", data.getBoolean("is_new"));
                            if (!data.getBoolean("is_new")) {
                                JSONObject customer = data.getJSONObject("customer");
                                intent.putExtra("customer_id", customer.getInt("id"));
                                intent.putExtra("customer_name", customer.getString("name"));
                            }
                            startActivity(intent);
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    btnContinue.setEnabled(true);
                    String errorMsg = "Connection Timeout.\n\n" +
                            "• Make sure XAMPP (Apache) is started.\n" +
                            "• Connect Phone & Laptop to SAME Wi-Fi.\n" +
                            "• IP Check: " + AppConfig.BASE_URL;
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("phone", phone);
                return params;
            }
        };
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
