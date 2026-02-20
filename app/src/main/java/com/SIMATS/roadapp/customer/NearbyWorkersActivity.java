package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.*;

/**
 * Shows nearby workers of a specific type (puncture_expert, battery_technician, towing_driver).
 *
 * Flow per type:
 *  - puncture_expert  → Worker card click → Book mechanic via MechanicConfirmBookingActivity → MechanicTrackingActivity
 *  - battery_technician → Worker card click → Show worker details + Book → PaymentMethodActivity
 *  - towing_driver    → Worker card click → Show towing details + amount → Confirm → booking request sent
 */
public class NearbyWorkersActivity extends AppCompatActivity {

    private RecyclerView rvWorkers;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvTitle;
    private String workerType, problemType, vehicleType;
    private double myLat, myLng;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_workers);

        workerType  = getIntent().getStringExtra("worker_type");   // e.g. "puncture_expert"
        problemType = getIntent().getStringExtra("problem_type");   // e.g. "puncture"
        vehicleType = getIntent().getStringExtra("vehicle_type");   // e.g. "2_wheeler"

        session    = new SessionManager(this);
        rvWorkers  = findViewById(R.id.rvWorkers);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty    = findViewById(R.id.tvEmpty);
        tvTitle    = findViewById(R.id.tvTitle);

        // Set title by type
        if ("puncture_expert".equals(workerType))      tvTitle.setText("Nearby Puncture Repair");
        else if ("battery_technician".equals(workerType)) tvTitle.setText("Nearby Battery Technicians");
        else if ("towing_driver".equals(workerType))   tvTitle.setText("Nearby Towing Services");
        else                                            tvTitle.setText("Nearby Workers");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        rvWorkers.setLayoutManager(new LinearLayoutManager(this));

        // Get location then load workers
        LocationHelper loc = new LocationHelper(this);
        if (loc.hasLocationPermission()) {
            loc.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String address) {
                    myLat = lat; myLng = lng;
                    loadWorkers();
                }
                @Override
                public void onLocationError(String err) {
                    Toast.makeText(NearbyWorkersActivity.this, "Location error: " + err, Toast.LENGTH_SHORT).show();
                    loadWorkers(); // fallback with 0,0
                }
            });
        } else {
            loc.requestPermission(this);
            loadWorkers();
        }
    }

    private void loadWorkers() {
        progressBar.setVisibility(View.VISIBLE);
        String url = AppConfig.BASE_URL + "customer/get_nearby_workers.php?worker_type=" + workerType
                + "&latitude=" + myLat + "&longitude=" + myLng + "&radius=50";

        StringRequest req = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray arr = json.getJSONObject("data").getJSONArray("workers");
                            List<JSONObject> list = new ArrayList<>();
                            for (int i = 0; i < arr.length(); i++) list.add(arr.getJSONObject(i));

                            if (list.isEmpty()) {
                                tvEmpty.setVisibility(View.VISIBLE);
                                tvEmpty.setText("No " + getWorkerLabel() + " found nearby.\nPlease try again later.");
                            } else {
                                tvEmpty.setVisibility(View.GONE);
                                rvWorkers.setAdapter(new WorkerAdapter(list));
                            }
                        } else {
                            tvEmpty.setVisibility(View.VISIBLE);
                            tvEmpty.setText("Error: " + json.optString("message", "Unknown error"));
                        }
                    } catch (Exception e) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        tvEmpty.setText("Failed to load workers: " + e.getMessage());
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText("Network error. Please check your connection.");
                });
        req.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    private String getWorkerLabel() {
        switch (workerType != null ? workerType : "") {
            case "puncture_expert":    return "Puncture Experts";
            case "battery_technician": return "Battery Technicians";
            case "towing_driver":      return "Towing Drivers";
            default:                   return "Workers";
        }
    }

    // ─────────────────────────── Adapter ────────────────────────────
    class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.VH> {
        final List<JSONObject> workers;
        WorkerAdapter(List<JSONObject> workers) { this.workers = workers; }

        @NonNull @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext())
                    .inflate(R.layout.item_worker_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            try {
                JSONObject w = workers.get(pos);
                h.tvName.setText(w.optString("name", "Worker"));
                h.tvShop.setText(w.optString("shop_name", w.optString("specialization", "")));
                h.tvPhone.setText(w.optString("phone", ""));

                double dist = w.optDouble("distance", -1);
                h.tvDistance.setText(dist >= 0 ? String.format("%.1f km away", dist) : "Nearby");

                String status = w.optString("is_available", "1").equals("1") ? "Available" : "Busy";
                h.tvStatus.setText(status);
                h.tvStatus.setTextColor(status.equals("Available") ?
                        getColor(R.color.colorGreen) : getColor(R.color.colorRed));

                // Pricing display for towing
                if ("towing_driver".equals(workerType)) {
                    double amount = w.optDouble("service_amount", 0);
                    h.tvAmount.setVisibility(View.VISIBLE);
                    h.tvAmount.setText(amount > 0 ? "₹" + (int) amount + " (est.)" : "Price on request");
                } else {
                    h.tvAmount.setVisibility(View.GONE);
                }

                h.itemView.setOnClickListener(v -> handleWorkerClick(w));

                // Call button
                h.btnCall.setOnClickListener(v -> {
                    String phone = w.optString("phone", "");
                    if (!phone.isEmpty()) {
                        startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
                    }
                });

            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override public int getItemCount() { return workers.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvShop, tvPhone, tvDistance, tvStatus, tvAmount;
            Button btnCall;
            VH(View v) {
                super(v);
                tvName     = v.findViewById(R.id.tvWorkerName);
                tvShop     = v.findViewById(R.id.tvWorkerShop);
                tvPhone    = v.findViewById(R.id.tvWorkerPhone);
                tvDistance = v.findViewById(R.id.tvWorkerDistance);
                tvStatus   = v.findViewById(R.id.tvWorkerStatus);
                tvAmount   = v.findViewById(R.id.tvWorkerAmount);
                btnCall    = v.findViewById(R.id.btnCallWorker);
            }
        }
    }

    private void handleWorkerClick(JSONObject worker) {
        try {
            int workerId   = worker.optInt("id", 0);
            String name    = worker.optString("name", "Worker");
            String shop    = worker.optString("shop_name", "");
            String phone   = worker.optString("phone", "");
            double workerLat = worker.optDouble("latitude", 0);
            double workerLng = worker.optDouble("longitude", 0);
            String address = worker.optString("address", "");
            double amount  = worker.optDouble("service_amount", 0);

            switch (workerType != null ? workerType : "") {
                case "puncture_expert":
                    // ─── Puncture: confirm booking → MechanicTrackingActivity ───
                    showPunctureBookingDialog(workerId, name, shop, phone, workerLat, workerLng, address);
                    break;

                case "battery_technician":
                    // ─── Battery: Show details → Book → PaymentMethod ───
                    showBatteryDetailsDialog(workerId, name, shop, phone, workerLat, workerLng, address);
                    break;

                case "towing_driver":
                    // ─── Towing: Show details + amount → Confirm → booking request ───
                    showTowingDetailsDialog(workerId, name, shop, phone, workerLat, workerLng, address, amount);
                    break;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ─────────────────── Puncture Flow ───────────────────
    private void showPunctureBookingDialog(int wid, String name, String shop, String phone,
                                           double lat, double lng, String address) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Book Puncture Repair")
            .setMessage("🔧 Worker: " + name +
                        "\n🏪 Shop: " + (shop.isEmpty() ? "Independent" : shop) +
                        "\n📞 Phone: " + phone +
                        "\nThey will come to your location and fix the puncture.")
            .setPositiveButton("Confirm Booking", (d, w) -> bookPunctureWorker(wid, name, shop, lat, lng))
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void bookPunctureWorker(int workerId, String workerName, String shopName, double wLat, double wLng) {
        progressBar.setVisibility(View.VISIBLE);
        String url = AppConfig.BASE_URL + "customer/book_common_problem.php";
        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            int bookingId = json.optJSONObject("data") != null ?
                                    json.optJSONObject("data").optInt("booking_id", 0) : 0;
                            Toast.makeText(this, "Puncture expert booked! Tracking their location...", Toast.LENGTH_LONG).show();
                            // Go to tracking screen
                            Intent intent = new Intent(this, MechanicTrackingActivity.class);
                            intent.putExtra("booking_id", bookingId);
                            intent.putExtra("booking_type", "puncture");
                            intent.putExtra("worker_lat", wLat);
                            intent.putExtra("worker_lng", wLng);
                            intent.putExtra("customer_lat", myLat);
                            intent.putExtra("customer_lng", myLng);
                            startActivity(intent);
                            finish();
                        } else {
                            Toast.makeText(this, json.optString("message", "Booking failed"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> p = new HashMap<>();
                p.put("customer_id",   String.valueOf(session.getUserId()));
                p.put("worker_id",     String.valueOf(workerId));
                p.put("problem_type",  "puncture");
                p.put("vehicle_type",  vehicleType != null ? vehicleType : "");
                p.put("customer_lat",  String.valueOf(myLat));
                p.put("customer_lng",  String.valueOf(myLng));
                return p;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    // ─────────────────── Battery Flow ───────────────────
    private void showBatteryDetailsDialog(int wid, String name, String shop, String phone,
                                          double lat, double lng, String address) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Battery Technician Details")
            .setMessage("🔋 Technician: " + name +
                        "\n🏪 Shop: " + (shop.isEmpty() ? "Independent" : shop) +
                        "\n📞 Phone: " + phone +
                        "\n📍 " + (address.isEmpty() ? "Nearby" : address) +
                        "\n\nThey will inspect, jump-start or replace your battery.")
            .setPositiveButton("Book & Pay", (d, w) -> {
                // Go to PaymentMethodActivity for battery service
                Intent intent = new Intent(this, PaymentMethodActivity.class);
                intent.putExtra("worker_id",    wid);
                intent.putExtra("worker_name",  name);
                intent.putExtra("shop_name",    shop);
                intent.putExtra("problem_type", "battery");
                intent.putExtra("service_name", "Battery Service");
                intent.putExtra("amount",       500.0); // default amount; could be dynamic
                intent.putExtra("customer_lat", myLat);
                intent.putExtra("customer_lng", myLng);
                startActivity(intent);
            })
            .setNeutralButton("📞 Call", (d, w) -> {
                if (!phone.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    // ─────────────────── Towing Flow ───────────────────
    private void showTowingDetailsDialog(int wid, String name, String shop, String phone,
                                         double lat, double lng, String address, double amount) {
        String amountStr = amount > 0 ? "₹" + (int) amount : "Price on request";
        new androidx.appcompat.app.AlertDialog.Builder(this)
            .setTitle("Towing Service Details")
            .setMessage("🚛 Driver: " + name +
                        "\n🏪 Service: " + (shop.isEmpty() ? "Towing Service" : shop) +
                        "\n📞 Phone: " + phone +
                        "\n💰 Estimated Amount: " + amountStr +
                        "\n\nConfirming will send a booking request to the driver.")
            .setPositiveButton("Confirm Booking", (d, w) -> bookTowingWorker(wid, name, shop, amount, lat, lng))
            .setNeutralButton("📞 Call", (d, w) -> {
                if (!phone.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
            })
            .setNegativeButton("Cancel", null)
            .show();
    }

    private void bookTowingWorker(int workerId, String workerName, String shopName, double amount, double wLat, double wLng) {
        progressBar.setVisibility(View.VISIBLE);
        String url = AppConfig.BASE_URL + "customer/book_common_problem.php";
        StringRequest req = new StringRequest(Request.Method.POST, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            Toast.makeText(this,
                                    "✅ Towing request sent to " + workerName + "!\nThey will contact you shortly.",
                                    Toast.LENGTH_LONG).show();
                            finish();
                        } else {
                            Toast.makeText(this, json.optString("message", "Booking failed"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error. Please try again.", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> p = new HashMap<>();
                p.put("customer_id",   String.valueOf(session.getUserId()));
                p.put("worker_id",     String.valueOf(workerId));
                p.put("problem_type",  "towing");
                p.put("amount",        String.valueOf(amount));
                p.put("customer_lat",  String.valueOf(myLat));
                p.put("customer_lng",  String.valueOf(myLng));
                return p;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }
}
