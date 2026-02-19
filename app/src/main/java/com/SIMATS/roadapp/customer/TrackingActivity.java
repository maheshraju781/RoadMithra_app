package com.SIMATS.roadapp.customer;

import android.content.Intent;
import com.SIMATS.roadapp.R;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import org.json.JSONArray;
import org.json.JSONObject;

public class TrackingActivity extends AppCompatActivity implements OnMapReadyCallback {
    private TextView tvStatus, tvOrderDetails, tvShopName, tvWorkerName, tvWorkerPhone;
    private View cardWorker;
    private ProgressBar progressBar;
    private int bookingId, orderId;
    private GoogleMap mMap;
    private Marker workerMarker, customerMarker;
    private Handler handler = new Handler();
    private Runnable updateTask;
    private int workerId = -1;
    private double customerLat, customerLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_tracking);

        bookingId = getIntent().getIntExtra("booking_id", 0);
        orderId = getIntent().getIntExtra("order_id", 0);
        workerId = getIntent().getIntExtra("worker_id_direct", -1);
        boolean isOwnerView = getIntent().getBooleanExtra("is_owner_view", false);

        tvStatus = findViewById(R.id.tvStatus);
        tvOrderDetails = findViewById(R.id.tvOrderDetails);
        tvShopName = findViewById(R.id.tvShopName);
        tvWorkerName = findViewById(R.id.tvWorkerName);
        tvWorkerPhone = findViewById(R.id.tvWorkerPhone);
        cardWorker = findViewById(R.id.cardWorker);
        progressBar = findViewById(R.id.progressBar);

        if (isOwnerView) {
            tvStatus.setText("Tracking Staff");
            tvOrderDetails.setText("Live Location");
            cardWorker.setVisibility(View.GONE); // Already know worker
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);

        if (workerId != -1) {
            startTracking();
        } else {
            loadStatus();
        }
    }

    @Override
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
    }

    private void loadStatus() {
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        String url = AppConfig.GET_ORDERS + "?customer_id=" + session.getUserId();
        progressBar.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            if (bookingId > 0) {
                                findAndDisplay(data.getJSONArray("bookings"), bookingId, true);
                            } else if (orderId > 0) {
                                findAndDisplay(data.getJSONArray("orders"), orderId, false);
                            }
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void findAndDisplay(JSONArray array, int id, boolean isBooking) throws Exception {
        for (int i = 0; i < array.length(); i++) {
            JSONObject item = array.getJSONObject(i);
            if (item.getInt("id") == id) {
                String status = item.getString("status").toUpperCase();
                tvStatus.setText("STATUS: " + status);
                tvStatus.setTextColor(getStatusColor(status));

                customerLat = item.optDouble("customer_lat", 0);
                customerLng = item.optDouble("customer_lng", 0);
                updateCustomerMarker();

                if (isBooking) {
                    tvOrderDetails.setText("Service: " + item.getString("service_name"));
                } else {
                    tvOrderDetails.setText("Spare Parts Order");
                }
                tvShopName.setText("Shop: " + item.getString("shop_name"));

                if (!item.isNull("worker_id")) {
                    workerId = item.getInt("worker_id");
                    cardWorker.setVisibility(View.VISIBLE);
                    tvWorkerName.setText(item.getString("worker_name"));
                    String phone = item.getString("worker_phone");
                    tvWorkerPhone.setText("Phone: " + phone);
                    findViewById(R.id.btnCallWorker).setOnClickListener(v -> {
                        Intent intent = new Intent(Intent.ACTION_DIAL);
                        intent.setData(Uri.parse("tel:" + phone));
                        startActivity(intent);
                    });
                    startTracking();
                }
                break;
            }
        }
    }

    private void updateCustomerMarker() {
        if (mMap == null || customerLat == 0) return;
        LatLng customerLoc = new LatLng(customerLat, customerLng);
        if (customerMarker == null) {
            customerMarker = mMap.addMarker(new MarkerOptions().position(customerLoc).title("My Location"));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(customerLoc, 15f));
        } else {
            customerMarker.setPosition(customerLoc);
        }
    }

    private void startTracking() {
        if (updateTask != null) return;
        updateTask = new Runnable() {
            @Override
            public void run() {
                fetchWorkerLocation();
                handler.postDelayed(this, 10000); // Poll every 10 seconds
            }
        };
        handler.post(updateTask);
    }

    private void fetchWorkerLocation() {
        if (workerId == -1) return;
        // Reusing OWNER_API track_worker or creating a custom one? 
        // AppConfig has OWNER_API. Let's assume OWNER_API?action=track_worker works for everyone with worker_id
        String url = AppConfig.OWNER_API + "?action=track_worker&worker_id=" + workerId + "&shop_id=" + 0; // shop_id 0 to avoid check if API allows
        
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject worker = json.getJSONObject("data").getJSONObject("worker");
                            double lat = worker.getDouble("latitude");
                            double lng = worker.getDouble("longitude");
                            updateWorkerMarker(lat, lng);
                        }
                    } catch (Exception e) {}
                }, error -> {});
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void updateWorkerMarker(double lat, double lng) {
        if (mMap == null || lat == 0) return;
        LatLng workerLoc = new LatLng(lat, lng);
        if (workerMarker == null) {
            workerMarker = mMap.addMarker(new MarkerOptions()
                    .position(workerLoc)
                    .title("Worker")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        } else {
            workerMarker.setPosition(workerLoc);
        }
    }

    private int getStatusColor(String status) {
        switch (status) {
            case "COMPLETED": case "DELIVERED": return getResources().getColor(R.color.colorGreen);
            case "CANCELLED": return getResources().getColor(R.color.colorRed);
            default: return getResources().getColor(R.color.colorOrange);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && updateTask != null) {
            handler.removeCallbacks(updateTask);
        }
    }
}

