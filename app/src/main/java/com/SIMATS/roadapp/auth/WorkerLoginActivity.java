package com.SIMATS.roadapp.auth;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.worker.WorkerDashboardActivity;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class WorkerLoginActivity extends AppCompatActivity {
    private EditText etWorkerId, etPassword;
    private ProgressBar progressBar;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worker_login);

        etWorkerId = findViewById(R.id.etWorkerId);
        etPassword = findViewById(R.id.etPassword);
        progressBar = findViewById(R.id.progressBar);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnLogin).setOnClickListener(v -> {
            String workerId = etWorkerId.getText().toString().trim();
            String password = etPassword.getText().toString().trim();
            if (workerId.isEmpty() || password.isEmpty()) {
                Toast.makeText(this, "Fill all fields", Toast.LENGTH_SHORT).show();
                return;
            }
            login(workerId, password);
        });

        findViewById(R.id.tvRegister).setOnClickListener(v -> {
            startActivity(new Intent(this, com.SIMATS.roadapp.worker.WorkerRegisterActivity.class));
        });
    }

    private void login(String workerId, String password) {
        progressBar.setVisibility(View.VISIBLE);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_LOGIN,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject worker = json.getJSONObject("data").getJSONObject("worker");
                            int shopId = worker.isNull("shop_id") ? 0 : worker.optInt("shop_id", 0);
                            String shopName = worker.isNull("shop_name") ? "Freelancer" : worker.optString("shop_name", "Freelancer");
                            
                            new SessionManager(this).saveWorkerSession(
                                    worker.getInt("id"), 
                                    worker.getString("name"),
                                    worker.getString("phone"), 
                                    worker.getString("worker_id"),
                                    shopId, 
                                    shopName,
                                    worker.getString("type"));
                            Intent intent = new Intent(this, WorkerDashboardActivity.class);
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
                params.put("worker_id", workerId);
                params.put("password", password);
                return params;
            }
        };
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
