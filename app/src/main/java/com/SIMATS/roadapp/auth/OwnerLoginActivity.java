package com.SIMATS.roadapp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.owner.OwnerDashboardActivity;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class OwnerLoginActivity extends AppCompatActivity {
    private EditText etPhone, etPassword;
    private ProgressBar progressBar;
    private String shopType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_owner_login);

        shopType = getIntent().getStringExtra("shop_type");
        etPhone = findViewById(R.id.etPhone);
        etPassword = findViewById(R.id.etPassword);
        progressBar = findViewById(R.id.progressBar);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("mechanic".equals(shopType) ? "Mechanic Shop Login" : "Spare Parts Shop Login");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnLogin).setOnClickListener(v -> {
            String phone = etPhone.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (phone.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            login(phone, password);
        });

        findViewById(R.id.tvRegister).setOnClickListener(v -> {
            Intent intent = new Intent(this, OwnerRegisterActivity.class);
            intent.putExtra("shop_type", shopType);
            startActivity(intent);
        });
    }

    private void login(String phone, String password) {
        progressBar.setVisibility(View.VISIBLE);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_LOGIN,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject owner = json.getJSONObject("data").getJSONObject("owner");
                            new SessionManager(this).saveOwnerSession(
                                    owner.getInt("id"), owner.getString("owner_name"),
                                    owner.getString("phone"), owner.getInt("id"),
                                    owner.getString("shop_name"), owner.getString("shop_type"),
                                    owner.getInt("is_open") == 1);
                            Intent intent = new Intent(this, OwnerDashboardActivity.class);
                            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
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
                params.put("password", password);
                return params;
            }
        };
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
