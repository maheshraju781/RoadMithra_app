package com.SIMATS.roadapp.worker;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.bumptech.glide.Glide;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;
import android.widget.ImageView;
import android.widget.LinearLayout;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

public class CustomerDetailsActivity extends AppCompatActivity {
    private double customerLat, customerLng;
    private String customerName, customerPhone, jobTitle, currentStatus, bookingTable;
    private int jobId, customerId;
    private boolean isBooking;
    private MapView map;
    private IMapController mapController;
    private View cardCustomerInfo, cardMap;
    private Button btnAction, btnReject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // OSMDroid configuration
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_customer_details);

        jobId = getIntent().getIntExtra("job_id", 0);
        customerId = getIntent().getIntExtra("customer_id", 0);
        isBooking = getIntent().getBooleanExtra("is_booking", true);
        bookingTable = getIntent().getStringExtra("booking_table");
        customerLat = getIntent().getDoubleExtra("lat", 0);
        customerLng = getIntent().getDoubleExtra("lng", 0);
        customerName = getIntent().getStringExtra("name");
        customerPhone = getIntent().getStringExtra("phone");
        jobTitle = getIntent().getStringExtra("title");
        currentStatus = getIntent().getStringExtra("status");
        if (currentStatus == null) currentStatus = "assigned";

        ((TextView) findViewById(R.id.tvCustomerName)).setText(customerName);
        ((TextView) findViewById(R.id.tvCustomerPhone)).setText("Phone: " + customerPhone);
        ((TextView) findViewById(R.id.tvJobInfo)).setText((isBooking ? "Service: " : "Order: ") + jobTitle);
        if (getIntent().hasExtra("vehicle_type")) {
            ((TextView) findViewById(R.id.tvVehicleInfo)).setText("Vehicle: " + getIntent().getStringExtra("vehicle_type"));
        }

        btnAction = findViewById(R.id.btnComplete);
        btnReject = findViewById(R.id.btnRejectJob);
        cardCustomerInfo = findViewById(R.id.cardCustomerInfo);
        cardMap = findViewById(R.id.cardMap);

        updateButtonUI();

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCallCustomer).setOnClickListener(v -> {
            Intent intent = new Intent(Intent.ACTION_DIAL);
            intent.setData(Uri.parse("tel:" + customerPhone));
            startActivity(intent);
        });

        findViewById(R.id.btnNavigateCustomer).setOnClickListener(v -> {
            String uri = "google.navigation:q=" + customerLat + "," + customerLng;
            Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
            intent.setPackage("com.google.android.apps.maps");
            if (intent.resolveActivity(getPackageManager()) != null) {
                startActivity(intent);
            } else {
                // Fallback to browser
                String url = "https://www.google.com/maps/dir/?api=1&destination=" + customerLat + "," + customerLng;
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
            }
        });

        locationHelper = new com.SIMATS.roadapp.LocationHelper(this);

        btnAction.setOnClickListener(v -> performNextAction());
        btnReject.setOnClickListener(v -> performNextAction("decline_job"));

        // Initialize Map
        map = findViewById(R.id.mapFragment);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        mapController = map.getController();
        mapController.setZoom(15.0);

        if (customerLat != 0) {
            GeoPoint customerPos = new GeoPoint(customerLat, customerLng);
            customerMarker = new Marker(map);
            customerMarker.setPosition(customerPos);
            customerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            customerMarker.setTitle("Customer: " + customerName);
            map.getOverlays().add(customerMarker);
            mapController.setCenter(customerPos);
        }

        startLiveTracking();
        displayMedia();
    }

    private com.SIMATS.roadapp.LocationHelper locationHelper;
    private Marker workerMarker, customerMarker;
    private android.os.Handler locationHandler = new android.os.Handler();
    private Runnable locationRunnable;

    private void startLiveTracking() {
        locationRunnable = new Runnable() {
            @Override
            public void run() {
                // 1. Update own location (worker)
                if (locationHelper.hasLocationPermission()) {
                    locationHelper.getCurrentLocation(new com.SIMATS.roadapp.LocationHelper.LocationListener() {
                        @Override
                        public void onLocationReceived(double lat, double lng, String address) {
                            updateWorkerLocationOnServer(lat, lng);
                            updateWorkerMarker(lat, lng);
                        }
                        @Override public void onLocationError(String error) {}
                    });
                }
                
                // 2. Fetch customer location
                if (customerId > 0) {
                    fetchCustomerLocation();
                }
                
                locationHandler.postDelayed(this, 10000); // 10s
            }
        };
        locationHandler.post(locationRunnable);
    }

    private void fetchCustomerLocation() {
        String url = AppConfig.WORKER_API + "?action=get_customer_location&customer_id=" + customerId;
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            double lat = data.getDouble("latitude");
                            double lng = data.getDouble("longitude");
                            if (lat != 0) {
                                customerLat = lat;
                                customerLng = lng;
                                updateCustomerMarker(lat, lng);
                            }
                        }
                    } catch (Exception e) {}
                }, error -> {});
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void updateCustomerMarker(double lat, double lng) {
        if (map == null) return;
        GeoPoint customerPos = new GeoPoint(lat, lng);
        if (customerMarker == null) {
            customerMarker = new Marker(map);
            customerMarker.setTitle("Customer: " + customerName);
            customerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            map.getOverlays().add(customerMarker);
        }
        customerMarker.setPosition(customerPos);
        map.invalidate();
    }

    private void updateWorkerLocationOnServer(double lat, double lng) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_API,
                response -> {}, error -> {}) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "update_location");
                params.put("worker_id", String.valueOf(new com.SIMATS.roadapp.SessionManager(CustomerDetailsActivity.this).getUserId()));
                params.put("latitude", String.valueOf(lat));
                params.put("longitude", String.valueOf(lng));
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void updateWorkerMarker(double lat, double lng) {
        if (map == null) return;
        GeoPoint workerLoc = new GeoPoint(lat, lng);
        if (workerMarker == null) {
            workerMarker = new Marker(map);
            workerMarker.setTitle("My Location");
            workerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            workerMarker.setIcon(getResources().getDrawable(R.drawable.ic_worker));
            map.getOverlays().add(workerMarker);
        }
        workerMarker.setPosition(workerLoc);
        map.invalidate();
    }

    private void displayMedia() {
        String photosStr = getIntent().getStringExtra("photos");
        String videosStr = getIntent().getStringExtra("videos");
        
        if (photosStr != null && !photosStr.isEmpty() && !photosStr.equals("[]")) {
            try {
                JSONArray photos = new JSONArray(photosStr);
                if (photos.length() > 0) {
                    findViewById(R.id.cardMedia).setVisibility(View.VISIBLE);
                    LinearLayout container = findViewById(R.id.layoutMediaContainer);
                    container.removeAllViews();

                    for (int i = 0; i < photos.length(); i++) {
                        String url = AppConfig.BASE_URL + photos.getString(i);
                        ImageView iv = new ImageView(this);
                        int size = (int) (100 * getResources().getDisplayMetrics().density);
                        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(size, size);
                        lp.setMargins(0, 0, 16, 0);
                        iv.setLayoutParams(lp);
                        iv.setScaleType(ImageView.ScaleType.CENTER_CROP);
                        
                        Glide.with(this).load(url).placeholder(R.drawable.bg_upload_dashed).into(iv);
                        
                        iv.setOnClickListener(v -> {
                             // Open full screen view or browser
                             Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
                             startActivity(intent);
                        });
                        
                        container.addView(iv);
                    }
                }
            } catch (Exception e) { e.printStackTrace(); }
        }
    }

    private void updateButtonUI() {
        // Show/Hide sensitive details based on acceptance
        if ("assigned".equalsIgnoreCase(currentStatus) || "pending".equalsIgnoreCase(currentStatus)) {
            cardCustomerInfo.setVisibility(View.GONE);
            cardMap.setVisibility(View.GONE);
            btnReject.setVisibility(View.VISIBLE);
        } else {
            cardCustomerInfo.setVisibility(View.VISIBLE);
            cardMap.setVisibility(View.VISIBLE);
            btnReject.setVisibility(View.GONE);
        }

        switch (currentStatus.toLowerCase()) {
            case "pending":
            case "assigned":
                btnAction.setText("Accept Job");
                break;
            case "accepted":
                btnAction.setText("Start Trip");
                break;
            case "on_the_way":
                btnAction.setText("Arrived");
                break;
            case "arrived":
                btnAction.setText("Start Work");
                break;
            case "in_progress":
                btnAction.setText("Complete Job");
                break;
            default:
                btnAction.setVisibility(View.GONE);
                break;
        }
    }

    private void performNextAction() {
        String action;
        switch (currentStatus.toLowerCase()) {
            case "pending":
            case "assigned": action = "accept_job"; break;
            case "accepted": action = "start_trip"; break;
            case "on_the_way": action = "arrive"; break;
            case "arrived": action = "start_work"; break;
            case "in_progress": action = "complete_job"; break;
            default: return;
        }
        performNextAction(action);
    }

    private void performNextAction(String action) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.WORKER_API,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            if (action.equalsIgnoreCase("decline_job")) {
                                Toast.makeText(this, "Job Declined", Toast.LENGTH_SHORT).show();
                                finish();
                                return;
                            }

                            // Update local status and UI
                            switch (action) {
                                case "accept_job": currentStatus = "accepted"; break;
                                case "start_trip": currentStatus = "on_the_way"; break;
                                case "arrive": currentStatus = "arrived"; break;
                                case "start_work": currentStatus = "in_progress"; break;
                                case "complete_job":
                                    Toast.makeText(this, "Job Finished!", Toast.LENGTH_SHORT).show();
                                    finish();
                                    return;
                            }
                            updateButtonUI();
                        }
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", action);
                params.put("worker_id", String.valueOf(new com.SIMATS.roadapp.SessionManager(CustomerDetailsActivity.this).getUserId()));
                params.put("job_id", String.valueOf(jobId));
                params.put("job_type", isBooking ? "booking" : "delivery");
                if (bookingTable != null) params.put("booking_table", bookingTable);
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    @Override
    public void onResume() {
        super.onResume();
        if (map != null) map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        if (map != null) map.onPause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (locationHandler != null && locationRunnable != null) {
            locationHandler.removeCallbacks(locationRunnable);
        }
    }
}
