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
 * Displays available workers by specialization type and handles booking flows:
 *
 *  puncture_expert   → confirm booking → MechanicTrackingActivity (track worker)
 *  battery_technician → show details + Book & Pay → PaymentMethodActivity
 *  towing_driver      → show details + estimated amount → confirm → booking sent
 */
public class NearbyWorkersActivity extends AppCompatActivity {

    private RecyclerView rvWorkers;
    private ProgressBar progressBar;
    private TextView tvEmpty, tvTitle;
    private String workerType, problemType, vehicleType;
    private double myLat = 0, myLng = 0;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_workers);

        workerType  = getIntent().getStringExtra("worker_type");   // puncture_expert / battery_technician / towing_driver
        problemType = getIntent().getStringExtra("problem_type");   // puncture / battery / towing
        vehicleType = getIntent().getStringExtra("vehicle_type");   // 2_wheeler / 4_wheeler

        session     = new SessionManager(this);
        rvWorkers   = findViewById(R.id.rvWorkers);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty     = findViewById(R.id.tvEmpty);
        tvTitle     = findViewById(R.id.tvTitle);

        // Dynamic title
        if ("puncture_expert".equals(workerType))         tvTitle.setText("Nearby Puncture Experts");
        else if ("battery_technician".equals(workerType)) tvTitle.setText("Nearby Battery Technicians");
        else if ("towing_driver".equals(workerType))      tvTitle.setText("Nearby Towing Services");
        else                                               tvTitle.setText("Available Workers");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        rvWorkers.setLayoutManager(new LinearLayoutManager(this));

        myLat = getIntent().getDoubleExtra("latitude", 0);
        myLng = getIntent().getDoubleExtra("longitude", 0);

        if (myLat != 0 && myLng != 0) {
            loadWorkers();
        } else {
            // Get location then load workers
            LocationHelper locHelper = new LocationHelper(this);
            if (locHelper.hasLocationPermission()) {
                locHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                    @Override public void onLocationReceived(double lat, double lng, String address) {
                        myLat = lat; myLng = lng;
                        loadWorkers();
                    }
                    @Override public void onLocationError(String err) {
                        loadWorkers(); // Load without distance filter
                    }
                });
            } else {
                locHelper.requestPermission(this);
                loadWorkers();
            }
        }
    }

    private void loadWorkers() {
        progressBar.setVisibility(View.VISIBLE);
        tvEmpty.setVisibility(View.GONE);

        String url = AppConfig.GET_NEARBY_WORKERS
                + "?worker_type=" + workerType
                + "&latitude=" + myLat
                + "&longitude=" + myLng
                + "&radius=10";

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
                                tvEmpty.setText("No available " + getWorkerLabel() + " found nearby.\nPlease try again later.");
                            } else {
                                tvEmpty.setVisibility(View.GONE);
                                rvWorkers.setAdapter(new WorkerAdapter(list));
                            }
                        } else {
                            tvEmpty.setVisibility(View.VISIBLE);
                            tvEmpty.setText("Error: " + json.optString("message", "Could not load workers"));
                        }
                    } catch (Exception e) {
                        tvEmpty.setVisibility(View.VISIBLE);
                        tvEmpty.setText("Failed to load workers. Please check your connection.");
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    tvEmpty.setVisibility(View.VISIBLE);
                    tvEmpty.setText("Network error. Ensure XAMPP is running and you are on the same Wi-Fi.");
                });
        req.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    private String getWorkerLabel() {
        if (workerType == null) return "Workers";
        switch (workerType) {
            case "puncture_expert":    return "Puncture Experts";
            case "battery_technician": return "Battery Technicians";
            case "towing_driver":      return "Towing Drivers";
            default:                   return "Workers";
        }
    }

    // ═══════════════════════════ RecyclerView Adapter ═══════════════════════════
    class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.VH> {
        final List<JSONObject> workers;
        WorkerAdapter(List<JSONObject> w) { workers = w; }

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

                String shopName = w.optString("shop_name", "");
                if (shopName.isEmpty() || "null".equalsIgnoreCase(shopName)) {
                    shopName = w.optString("type", "");
                }
                h.tvShop.setText(shopName);
                h.tvPhone.setText(w.optString("phone", ""));

                double dist = w.optDouble("distance", -1);
                h.tvDistance.setText(dist >= 0 ? String.format("%.1f km away", dist) : "Nearby");

                boolean available = "1".equals(w.optString("is_available", "1"));
                h.tvStatus.setText(available ? "✅ Available" : "⏳ Busy");
                h.tvStatus.setTextColor(available ?
                        getColor(R.color.colorGreen) : getColor(R.color.colorRed));

                // Only show amount for towing
                if ("towing_driver".equals(workerType)) {
                    double amount = w.optDouble("service_amount", 0);
                    h.tvAmount.setVisibility(View.VISIBLE);
                    h.tvAmount.setText(amount > 0 ? "💰 Est. ₹" + (int) amount : "💰 Price on request");
                } else {
                    h.tvAmount.setVisibility(View.GONE);
                }

                // Card click → booking flow
                h.itemView.setOnClickListener(v -> handleWorkerClick(w));

                // Call button
                h.btnCall.setOnClickListener(v -> {
                    String ph = w.optString("phone", "");
                    if (!ph.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + ph)));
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

    // ═══════════════════════════ Booking Flows ═══════════════════════════

    private void handleWorkerClick(JSONObject worker) {
        try {
            int    wId      = worker.optInt("id", 0);
            String wName    = worker.optString("name", "Worker");
            String shop     = worker.optString("shop_name", "");
            String phone    = worker.optString("phone", "");
            double wLat     = worker.optDouble("latitude", 0);
            double wLng     = worker.optDouble("longitude", 0);
            double amount   = worker.optDouble("service_amount", 0);

            switch (workerType != null ? workerType : "") {
                case "puncture_expert":
                    showPunctureConfirmDialog(wId, wName, shop, phone, wLat, wLng);
                    break;
                case "battery_technician":
                    showBatteryDetailsDialog(wId, wName, shop, phone, wLat, wLng);
                    break;
                case "towing_driver":
                    showTowingDetailsDialog(wId, wName, shop, phone, wLat, wLng, amount);
                    break;
            }
        } catch (Exception e) { e.printStackTrace(); }
    }

    // ──────────── Puncture ────────────
    private void showPunctureConfirmDialog(int wId, String name, String shop,
                                           String phone, double wLat, double wLng) {
        String msg = "🔧 Expert: " + name
                + "\n🏪 Shop: " + (shop.isEmpty() || "null".equalsIgnoreCase(shop) ? "Independent" : shop)
                + "\n📞 " + phone
                + "\n\nThey will come to your location and fix the puncture.";
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Book Puncture Repair")
                .setMessage(msg)
                .setPositiveButton("✅ Confirm Booking", (d, w) -> bookWorker(wId, "puncture", 0, wLat, wLng))
                .setNeutralButton("📞 Call", (d, w) -> {
                    if (!phone.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ──────────── Battery ────────────
    private void showBatteryDetailsDialog(int wId, String name, String shop,
                                          String phone, double wLat, double wLng) {
        String msg = "🔋 Technician: " + name
                + "\n🏪 Shop: " + (shop.isEmpty() || "null".equalsIgnoreCase(shop) ? "Independent" : shop)
                + "\n📞 " + phone
                + "\n\nThey will inspect, jump-start or replace your battery on-site.";
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Battery Technician Details")
                .setMessage(msg)
                .setPositiveButton("📲 Book & Pay", (d, w) -> {
                    // Send booking then go to payment
                    bookWorker(wId, "battery", 0, wLat, wLng);
                })
                .setNeutralButton("📞 Call", (d, w) -> {
                    if (!phone.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ──────────── Towing ────────────
    private void showTowingDetailsDialog(int wId, String name, String shop,
                                         String phone, double wLat, double wLng, double amount) {
        String amountStr = amount > 0 ? "₹" + (int) amount : "Price on request";
        String msg = "🚛 Driver: " + name
                + "\n🏪 Service: " + (shop.isEmpty() || "null".equalsIgnoreCase(shop) ? "Towing Service" : shop)
                + "\n📞 " + phone
                + "\n💰 Estimated Cost: " + amountStr
                + "\n\nConfirm to send a booking request to this driver.";
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Towing Service Details")
                .setMessage(msg)
                .setPositiveButton("✅ Confirm Booking", (d, w) -> bookWorker(wId, "towing", amount, wLat, wLng))
                .setNeutralButton("📞 Call", (d, w) -> {
                    if (!phone.isEmpty()) startActivity(new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + phone)));
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    // ──────────── Unified booking API call ────────────
    private void bookWorker(int workerId, String problem, double amount, double wLat, double wLng) {
        progressBar.setVisibility(View.VISIBLE);

        StringRequest req = new StringRequest(Request.Method.POST, AppConfig.BOOK_COMMON_PROBLEM,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            int bookingId = 0;
                            JSONObject data = json.optJSONObject("data");
                            if (data != null) bookingId = data.optInt("booking_id", 0);

                            Toast.makeText(this,
                                    "✅ Request sent! The worker has been notified.",
                                    Toast.LENGTH_LONG).show();

                            if ("puncture".equals(problem) || "towing".equals(problem)) {
                                // Track the worker on a map
                                Intent intent = new Intent(this, MechanicTrackingActivity.class);
                                intent.putExtra("booking_id",   bookingId);
                                intent.putExtra("worker_lat",   wLat);
                                intent.putExtra("worker_lng",   wLng);
                                intent.putExtra("customer_lat", myLat);
                                intent.putExtra("customer_lng", myLng);
                                startActivity(intent);
                                finish();
                            } else if ("battery".equals(problem)) {
                                // Payment flow
                                Intent intent = new Intent(this, PaymentMethodActivity.class);
                                intent.putExtra("booking_id",   bookingId);
                                intent.putExtra("problem_type", "battery");
                                intent.putExtra("service_name", "Battery Service");
                                intent.putExtra("amount",       (double) 500);
                                intent.putExtra("latitude",     myLat);
                                intent.putExtra("longitude",    myLng);
                                startActivity(intent);
                                finish();
                            }
                        } else {
                            Toast.makeText(this, json.optString("message", "Booking failed. Try again."), Toast.LENGTH_SHORT).show();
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
                p.put("problem_type",  problem);
                p.put("vehicle_type",  vehicleType != null ? vehicleType : "");
                p.put("amount",        String.valueOf(amount));
                p.put("customer_lat",  String.valueOf(myLat));
                p.put("customer_lng",  String.valueOf(myLng));
                return p;
            }
        };
        req.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }
}
