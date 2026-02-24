package com.SIMATS.roadapp.customer;

import android.content.Intent;
import com.SIMATS.roadapp.R;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class TrackingActivity extends AppCompatActivity {
    private TextView tvStatus, tvOrderDetails, tvShopName, tvWorkerName, tvWorkerPhone;
    private View cardWorker;
    private ProgressBar progressBar;
    private int bookingId, orderId;
    private MapView map;
    private IMapController mapController;
    private Marker workerMarker, customerMarker;
    private Handler handler = new Handler();
    private Runnable updateTask;
    private int workerId = -1;
    private double customerLat, customerLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // OSMDroid configuration
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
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

        map = findViewById(R.id.mapFragment);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        mapController = map.getController();
        mapController.setZoom(15.0);

        if (workerId != -1) {
            startTracking();
        } else {
            loadStatus();
        }
        locationHelper = new com.SIMATS.roadapp.LocationHelper(this);
    }

    private com.SIMATS.roadapp.LocationHelper locationHelper;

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
        if (map == null || customerLat == 0) return;
        GeoPoint customerLoc = new GeoPoint(customerLat, customerLng);
        if (customerMarker == null) {
            customerMarker = new Marker(map);
            customerMarker.setPosition(customerLoc);
            customerMarker.setTitle("My Location");
            customerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            map.getOverlays().add(customerMarker);
            mapController.setCenter(customerLoc);
        } else {
            customerMarker.setPosition(customerLoc);
        }
        map.invalidate();
    }

    private void startTracking() {
        if (updateTask != null) return;
        updateTask = new Runnable() {
            @Override
            public void run() {
                fetchWorkerLocation();
                updateCustomerLocation();
                handler.postDelayed(this, 10000); // Poll every 10 seconds
            }
        };
        handler.post(updateTask);
    }

    private void updateCustomerLocation() {
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new com.SIMATS.roadapp.LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String address) {
                    updateCustomerLocationOnServer(lat, lng);
                    if (customerMarker != null) {
                        customerMarker.setPosition(new org.osmdroid.util.GeoPoint(lat, lng));
                        map.invalidate();
                    }
                }
                @Override public void onLocationError(String error) {}
            });
        }
    }

    private void updateCustomerLocationOnServer(double lat, double lng) {
        String url = AppConfig.CUSTOMER_UPDATE_LOCATION;
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        int customerId = session.getUserId();
        
        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {}, error -> {}) {
            @Override
            protected java.util.Map<String, String> getParams() {
                java.util.HashMap<String, String> params = new java.util.HashMap<>();
                params.put("customer_id", String.valueOf(customerId));
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lng));
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void fetchWorkerLocation() {
        if (workerId == -1) return;
        String url = AppConfig.OWNER_API + "?action=track_worker&worker_id=" + workerId + "&shop_id=" + 0; 
        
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
        if (map == null || lat == 0) return;
        GeoPoint workerLoc = new GeoPoint(lat, lng);
        if (workerMarker == null) {
            workerMarker = new Marker(map);
            workerMarker.setPosition(workerLoc);
            workerMarker.setTitle("Worker");
            workerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            map.getOverlays().add(workerMarker);
        } else {
            workerMarker.setPosition(workerLoc);
        }
        map.invalidate();
    }

    private int getStatusColor(String status) {
        switch (status) {
            case "COMPLETED": case "DELIVERED": return getResources().getColor(R.color.colorGreen);
            case "CANCELLED": return getResources().getColor(R.color.colorRed);
            default: return getResources().getColor(R.color.colorOrange);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        map.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handler != null && updateTask != null) {
            handler.removeCallbacks(updateTask);
        }
    }
}
