package com.SIMATS.roadapp.worker;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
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
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import org.json.JSONObject;
import java.util.HashMap;
import java.util.Map;

public class CustomerDetailsActivity extends AppCompatActivity implements OnMapReadyCallback {
    private double customerLat, customerLng;
    private String customerName, customerPhone, jobTitle, currentStatus, bookingTable;
    private int jobId;
    private boolean isBooking;
    private GoogleMap mMap;
    private View cardCustomerInfo, cardMap;
    private Button btnAction, btnReject;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_details);

        jobId = getIntent().getIntExtra("job_id", 0);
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
        ((TextView) findViewById(R.id.tvJobInfo)).setText("Job: " + jobTitle);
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

        btnAction.setOnClickListener(v -> performNextAction());
        btnReject.setOnClickListener(v -> performNextAction("decline_job"));

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager().findFragmentById(R.id.mapFragment);
        if (mapFragment != null) mapFragment.getMapAsync(this);
    }

    private void updateButtonUI() {
        // Show/Hide sensitive details based on acceptance
        if ("assigned".equalsIgnoreCase(currentStatus)) {
            cardCustomerInfo.setVisibility(View.GONE);
            cardMap.setVisibility(View.GONE);
            btnReject.setVisibility(View.VISIBLE);
        } else {
            cardCustomerInfo.setVisibility(View.VISIBLE);
            cardMap.setVisibility(View.VISIBLE);
            btnReject.setVisibility(View.GONE);
        }

        switch (currentStatus.toLowerCase()) {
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
            case "assigned": action = "accept_job"; break;
            case "accepted": action = "start_trip"; break;
            case "on_the_way": action = "arrive"; break;
            case "arrived": action = "start_work"; break;
            case "in_progress": action = isBooking ? "complete_booking" : "complete_order"; break;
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
                                case "complete_booking":
                                case "complete_order":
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
    public void onMapReady(GoogleMap googleMap) {
        mMap = googleMap;
        if (customerLat != 0) {
            LatLng loc = new LatLng(customerLat, customerLng);
            mMap.addMarker(new MarkerOptions().position(loc).title("Customer Location"));
            mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(loc, 15f));
        }
    }
}
