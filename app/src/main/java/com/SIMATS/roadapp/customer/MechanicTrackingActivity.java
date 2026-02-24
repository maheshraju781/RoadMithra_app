package com.SIMATS.roadapp.customer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.preference.PreferenceManager;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.JsonObjectRequest;

import org.json.JSONObject;
import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;

import java.util.ArrayList;

public class MechanicTrackingActivity extends AppCompatActivity {

    private MapView map;
    private IMapController mapController;
    private Marker mechanicMarker, customerMarker;
    private CountDownTimer countDownTimer;

    private TextView tvMechanicName, tvMechanicRating, tvReviewCount, tvArrivalTime;
    private TextView tvOnWay, tvArrived, tvWorking;
    private View dotAccepted, dotOnWay, dotArrived, dotWorking, line1, line2, line3;
    private Button btnCall, btnMessage;

    private int bookingId;
    private String mechanicName = "Mechanic";
    private String mechanicPhone = "";
    private double mechanicLat = 0, mechanicLng = 0;
    private double customerLat = 0, customerLng = 0;
    private String currentStatus = "accepted";

    // Poll every 15 seconds
    private static final long POLL_INTERVAL = 15000;
    private android.os.Handler pollHandler = new android.os.Handler();
    private Runnable pollRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // OSMDroid configuration
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_mechanic_tracking);

        bookingId   = getIntent().getIntExtra("booking_id", 0);
        customerLat = getIntent().getDoubleExtra("customer_lat", 0);
        customerLng = getIntent().getDoubleExtra("customer_lng", 0);

        // Bind views
        tvMechanicName   = findViewById(R.id.tvMechanicName);
        tvMechanicRating = findViewById(R.id.tvMechanicRating);
        tvReviewCount    = findViewById(R.id.tvReviewCount);
        tvArrivalTime    = findViewById(R.id.tvArrivalTime);
        tvOnWay          = findViewById(R.id.tvOnWay);
        tvArrived        = findViewById(R.id.tvArrived);
        tvWorking        = findViewById(R.id.tvWorking);
        dotAccepted      = findViewById(R.id.dotAccepted);
        dotOnWay         = findViewById(R.id.dotOnWay);
        dotArrived       = findViewById(R.id.dotArrived);
        dotWorking       = findViewById(R.id.dotWorking);
        line1            = findViewById(R.id.line1);
        line2            = findViewById(R.id.line2);
        line3            = findViewById(R.id.line3);
        btnCall          = findViewById(R.id.btnCall);
        btnMessage       = findViewById(R.id.btnMessage);

        // Back button
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Home button
        findViewById(R.id.btnHome).setOnClickListener(v -> {
            Intent intent = new Intent(this, CustomerDashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        });

        // Call button
        btnCall.setOnClickListener(v -> {
            if (!mechanicPhone.isEmpty()) {
                if (ActivityCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
                    startActivity(new Intent(Intent.ACTION_CALL, Uri.parse("tel:" + mechanicPhone)));
                } else {
                    startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + mechanicPhone)));
                }
            } else {
                Toast.makeText(this, "Mechanic phone not available yet", Toast.LENGTH_SHORT).show();
            }
        });

        // Message button
        btnMessage.setOnClickListener(v -> {
            if (!mechanicPhone.isEmpty()) {
                Intent smsIntent = new Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:" + mechanicPhone));
                smsIntent.putExtra("sms_body", "Hi, I need help with my vehicle.");
                startActivity(smsIntent);
            } else {
                Toast.makeText(this, "Contact not available yet", Toast.LENGTH_SHORT).show();
            }
        });

        // Map
        map = findViewById(R.id.mapFragment);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        mapController = map.getController();
        mapController.setZoom(14.0);

        locationHelper = new com.SIMATS.roadapp.LocationHelper(this);

        // Show customer location
        if (customerLat != 0 && customerLng != 0) {
            GeoPoint customerPos = new GeoPoint(customerLat, customerLng);
            customerMarker = new Marker(map);
            customerMarker.setPosition(customerPos);
            customerMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            customerMarker.setTitle("You");
            map.getOverlays().add(customerMarker);
            mapController.setCenter(customerPos);
        }

        // Start simulated arrival countdown (15 min default, will update with real data)
        startArrivalCountdown(15 * 60 * 1000L);

        // Start polling
        startPolling();
    }

    private com.SIMATS.roadapp.LocationHelper locationHelper;

    private void startPolling() {
        pollRunnable = new Runnable() {
            @Override
            public void run() {
                fetchBookingStatus();
                updateCustomerLocation();
                pollHandler.postDelayed(this, POLL_INTERVAL);
            }
        };
        pollHandler.post(pollRunnable);
    }

    private void updateCustomerLocation() {
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new com.SIMATS.roadapp.LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String address) {
                    updateCustomerLocationOnServer(lat, lng);
                    if (customerMarker != null) {
                        customerMarker.setPosition(new GeoPoint(lat, lng));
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
        
        com.android.volley.toolbox.StringRequest request = new com.android.volley.toolbox.StringRequest(Request.Method.POST, url,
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

    private void fetchBookingStatus() {
        if (bookingId <= 0) return;
        String url = AppConfig.BASE_URL + "customer/track_mechanic.php?booking_id=" + bookingId;

        JsonObjectRequest req = new JsonObjectRequest(Request.Method.GET, url, null,
                response -> {
                    try {
                        if (response.optBoolean("success", false)) {
                            JSONObject data = response.getJSONObject("data");
                            mechanicName  = data.optString("mechanic_name", "Mechanic");
                            mechanicPhone = data.optString("mechanic_phone", "");
                            String status = data.optString("status", "accepted");
                            String shopName = data.optString("shop_name", "Independent");
                            mechanicLat   = data.optDouble("mechanic_lat", 0);
                            mechanicLng   = data.optDouble("mechanic_lng", 0);

                            runOnUiThread(() -> {
                                tvMechanicName.setText(mechanicName);
                                tvMechanicRating.setText("4.8");
                                tvReviewCount.setText(shopName);
                                updateStatus(status);
                                updateMechanicMarker();
                            });
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    // Silently ignore polling errors
                });

        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    private void updateStatus(String status) {
        currentStatus = status;
        int purple = Color.parseColor("#6B35D6");
        int grey   = Color.parseColor("#DDDDDD");
        int textPurple = Color.parseColor("#6B35D6");
        int textGrey   = Color.parseColor("#BBBBBB");

        // Reset all
        dotAccepted.setBackgroundResource(R.drawable.bg_status_inactive);
        dotOnWay.setBackgroundResource(R.drawable.bg_status_inactive);
        dotArrived.setBackgroundResource(R.drawable.bg_status_inactive);
        dotWorking.setBackgroundResource(R.drawable.bg_status_inactive);
        tvOnWay.setTextColor(textGrey);
        tvArrived.setTextColor(textGrey);
        tvWorking.setTextColor(textGrey);
        line1.setBackgroundColor(grey);
        line2.setBackgroundColor(grey);
        line3.setBackgroundColor(grey);

        switch (status.toLowerCase()) {
            case "pending":
            case "accepted_by_owner":
                // If worker_id is assigned (which it is for common problems), show waiting message
                if (mechanicName != null && !mechanicName.equalsIgnoreCase("Mechanic")) {
                    tvMechanicName.setText(mechanicName + " notified! Waiting for acceptance...");
                    tvReviewCount.setText("(Waiting for confirmation)");
                } else {
                    tvMechanicName.setText("Searching for mechanic...");
                    tvReviewCount.setText("(Pending Assignment)");
                }
                break;

            case "in_progress":
            case "working":
                dotWorking.setBackgroundResource(R.drawable.bg_status_active);
                tvWorking.setTextColor(textPurple);
                tvWorking.setTypeface(null, android.graphics.Typeface.BOLD);
                line1.setBackgroundColor(purple);
                line2.setBackgroundColor(purple);
                line3.setBackgroundColor(purple);
                dotArrived.setBackgroundResource(R.drawable.bg_status_active);
                tvArrived.setTextColor(textPurple);
                dotOnWay.setBackgroundResource(R.drawable.bg_status_active);
                tvOnWay.setTextColor(textPurple);
                dotAccepted.setBackgroundResource(R.drawable.bg_status_active);
                break;

            case "arrived":
                dotArrived.setBackgroundResource(R.drawable.bg_status_active);
                tvArrived.setTextColor(textPurple);
                line1.setBackgroundColor(purple);
                line2.setBackgroundColor(purple);
                dotOnWay.setBackgroundResource(R.drawable.bg_status_active);
                tvOnWay.setTextColor(textPurple);
                dotAccepted.setBackgroundResource(R.drawable.bg_status_active);
                break;

            case "on_the_way":
                dotOnWay.setBackgroundResource(R.drawable.bg_status_active);
                tvOnWay.setTextColor(textPurple);
                tvOnWay.setTypeface(null, android.graphics.Typeface.BOLD);
                line1.setBackgroundColor(purple);
                dotAccepted.setBackgroundResource(R.drawable.bg_status_active);
                break;

            case "assigned":
                // Mechanic assigned but hasn't accepted yet
                tvMechanicName.setText("Mechanic found! Waiting for acceptance...");
                tvReviewCount.setText("(Waiting for confirmation)");
                break;

            case "accepted":
            default:
                dotAccepted.setBackgroundResource(R.drawable.bg_status_active);
                tvReviewCount.setText("(Order Accepted)");
                break;
        }
    }

    private void updateMechanicMarker() {
        if (map == null || mechanicLat == 0 || mechanicLng == 0) return;
        GeoPoint mechPos = new GeoPoint(mechanicLat, mechanicLng);
        
        if (mechanicMarker == null) {
            mechanicMarker = new Marker(map);
            mechanicMarker.setTitle("Mechanic");
            mechanicMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM);
            map.getOverlays().add(mechanicMarker);
        }
        mechanicMarker.setPosition(mechPos);

        // Zoom to fit both
        if (customerLat != 0 && customerLng != 0) {
            ArrayList<GeoPoint> points = new ArrayList<>();
            points.add(new GeoPoint(customerLat, customerLng));
            points.add(mechPos);
            
            // Simple approach: center and zoom such that both are visible
            // OSMDroid doesn't have a direct "newLatLngBounds" equivalent that works exactly like Google's in one call easily without a layout listener
            // but we can at least center it.
            mapController.animateTo(mechPos);
        } else {
            mapController.animateTo(mechPos);
        }
        map.invalidate();
    }

    private void startArrivalCountdown(long millis) {
        if (countDownTimer != null) countDownTimer.cancel();
        countDownTimer = new CountDownTimer(millis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                long mins = (millisUntilFinished / 1000) / 60;
                long secs = (millisUntilFinished / 1000) % 60;
                tvArrivalTime.setText(String.format("%02d:%02d", mins, secs));
            }
            @Override
            public void onFinish() {
                tvArrivalTime.setText("Arrived!");
            }
        }.start();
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
        if (countDownTimer != null) countDownTimer.cancel();
        if (pollHandler != null && pollRunnable != null) pollHandler.removeCallbacks(pollRunnable);
    }
}
