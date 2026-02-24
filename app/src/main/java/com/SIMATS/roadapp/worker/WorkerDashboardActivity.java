package com.SIMATS.roadapp.worker;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.RoleSelectionActivity;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONObject;
import java.util.*;

public class WorkerDashboardActivity extends AppCompatActivity {
    private SessionManager session;
    private LocationHelper locationHelper;
    private TextView tvPending, tvActive, tvCompleted, tvName, tvType, tvCurrentJobTitle, tvCurrentCustomer, tvOnlineStatus, tvPendingBadge;
    private Switch switchOnline;
    private View cardCurrentJob;
    private JSONObject activeJob = null;
    
    private final android.os.Handler refreshHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            loadDashboard();
            refreshHandler.postDelayed(this, 30000); // 30 seconds
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_worker_dashboard);

        session = new SessionManager(this);
        locationHelper = new LocationHelper(this);

        tvName = findViewById(R.id.tvWorkerName);
        tvType = findViewById(R.id.tvWorkerType);
        tvPending = findViewById(R.id.tvPending);
        tvActive = findViewById(R.id.tvActive);
        tvCompleted = findViewById(R.id.tvCompleted);
        tvOnlineStatus = findViewById(R.id.tvOnlineStatus);
        switchOnline = findViewById(R.id.switchOnline);

        cardCurrentJob = findViewById(R.id.cardCurrentJob);
        tvCurrentJobTitle = findViewById(R.id.tvCurrentJobTitle);
        tvCurrentCustomer = findViewById(R.id.tvCustomerName);

        tvPendingBadge = findViewById(R.id.tvPendingBadge);

        tvName.setText(session.getUserName());
        String shopType = session.getShopType();
        String typeLabel;
        switch (shopType) {
            case "puncture_expert":    typeLabel = "Puncture Expert";    break;
            case "battery_technician": typeLabel = "Battery Technician"; break;
            case "towing_driver":      typeLabel = "Towing Driver";      break;
            case "mechanic":           typeLabel = "Mechanic";           break;
            case "delivery":           typeLabel = "Delivery Staff";     break;
            default:                   typeLabel = shopType;             break;
        }
        tvType.setText(typeLabel);

        boolean isAvailable = session.isWorkerAvailable();
        switchOnline.setChecked(isAvailable);
        tvOnlineStatus.setText(isAvailable ? "Online" : "Offline");
        switchOnline.setOnCheckedChangeListener((btn, isChecked) -> toggleAvailability(isChecked));

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            session.logout();
            Intent intent = new Intent(this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        findViewById(R.id.btnViewDetails).setOnClickListener(v -> {
            if (activeJob != null) {
                try {
                    Intent intent = new Intent(this, CustomerDetailsActivity.class);
                    intent.putExtra("job_id", activeJob.getInt("id"));
                    intent.putExtra("is_booking", activeJob.has("service_name") || activeJob.has("booking_table"));
                    intent.putExtra("booking_table", activeJob.optString("booking_table", "service"));
                    intent.putExtra("status", activeJob.optString("status", "pending"));
                    intent.putExtra("lat", activeJob.optDouble("customer_lat", 0));
                    intent.putExtra("lng", activeJob.optDouble("customer_lng", 0));
                    intent.putExtra("name", activeJob.optString("customer_name", "Unknown"));
                    intent.putExtra("phone", activeJob.optString("customer_phone", ""));
                    intent.putExtra("title", activeJob.optString("service_name", "Spare Parts Delivery"));
                    intent.putExtra("vehicle_type", activeJob.optString("vehicle_type", "N/A"));
                    startActivity(intent);
                } catch (Exception e) {}
            }
        });

        loadDashboard();
        startLocationUpdates();

        // Pending jobs card (orange bar)
        findViewById(R.id.cardPendingJobs).setOnClickListener(v -> {
            Intent intent = new Intent(this, PendingJobsActivity.class);
            intent.putExtra("filter_type", "pending");
            startActivity(intent);
        });

        // Stats cards clicks
        findViewById(R.id.cardStatsPending).setOnClickListener(v -> {
            Intent intent = new Intent(this, PendingJobsActivity.class);
            intent.putExtra("filter_type", "pending");
            startActivity(intent);
        });

        findViewById(R.id.cardStatsActive).setOnClickListener(v -> {
            Intent intent = new Intent(this, PendingJobsActivity.class);
            intent.putExtra("filter_type", "active");
            startActivity(intent);
        });

        findViewById(R.id.cardStatsCompleted).setOnClickListener(v -> {
            Intent intent = new Intent(this, PendingJobsActivity.class);
            intent.putExtra("filter_type", "completed");
            startActivity(intent);
        });
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        loadDashboard();
        refreshHandler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshRunnable);
    }

    private void loadDashboard() {
        String url = AppConfig.WORKER_API + "?action=get_dashboard&worker_id=" + session.getUserId();
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            tvPending.setText(String.valueOf(data.getInt("pending_jobs")));
                            if (tvPendingBadge != null) tvPendingBadge.setText(String.valueOf(data.getInt("pending_jobs")));
                            tvActive.setText(String.valueOf(data.getInt("active_jobs")));
                            tvCompleted.setText(String.valueOf(data.getInt("today_completed")));

                            if (data.has("active_assignment") && !data.isNull("active_assignment")) {
                                activeJob = data.getJSONObject("active_assignment");
                                cardCurrentJob.setVisibility(View.VISIBLE);
                                tvCurrentJobTitle.setText(activeJob.has("service_name") ? 
                                    activeJob.getString("service_name") : "Spare Parts Delivery");
                                tvCurrentCustomer.setText("Customer: " + activeJob.getString("customer_name"));
                            } else {
                                activeJob = null;
                                cardCurrentJob.setVisibility(View.GONE);
                            }
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                }, error -> {});
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void toggleAvailability(boolean available) {
        session.setWorkerAvailable(available);
        tvOnlineStatus.setText(available ? "Online" : "Offline");
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_API,
                response -> {}, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "toggle_availability");
                params.put("worker_id", String.valueOf(session.getUserId()));
                params.put("is_available", available ? "1" : "0");
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void startLocationUpdates() {
        if (locationHelper.hasLocationPermission()) {
            locationHelper.startContinuousUpdates(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String address) {
                    updateLocationOnServer(lat, lng);
                }
                @Override
                public void onLocationError(String error) {}
            }, 30000);
        }
    }

    private void updateLocationOnServer(double lat, double lng) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_API,
                response -> {}, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "update_location");
                params.put("worker_id", String.valueOf(session.getUserId()));
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lng));
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        locationHelper.stopLocationUpdates();
    }
}
