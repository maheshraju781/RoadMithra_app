package com.SIMATS.roadapp.owner;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ManageBookingsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private BookingAdapter adapter;
    private List<JSONObject> bookingList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        ((TextView) findViewById(R.id.tvTitle)).setText("Service Bookings");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookingAdapter();
        recyclerView.setAdapter(adapter);

        loadBookings();
    }
    @Override
    protected void onResume() {
        super.onResume();
        loadBookings();
    }

    private void loadBookings() {
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        String url = AppConfig.OWNER_API + "?action=get_bookings&shop_id=" + session.getShopId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("bookings");
                            bookingList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                bookingList.add(array.getJSONObject(i));
                            }

                            if (bookingList.isEmpty()) {
                                findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
                            } else {
                                findViewById(R.id.tvEmpty).setVisibility(View.GONE);
                                adapter.notifyDataSetChanged();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void handleBookingAction(JSONObject booking, String action) {
        String url = AppConfig.OWNER_API;
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        if (json.getBoolean("success")) {
                            if (action.equalsIgnoreCase("accept_booking")) {
                                Intent intent = new Intent(ManageBookingsActivity.this, AssignDeliveryActivity.class);
                                try {
                                    intent.putExtra("booking_id", booking.getInt("id"));
                                    intent.putExtra("booking_type", booking.optString("booking_type", "standard"));
                                    startActivity(intent);
                                } catch (Exception e) {}
                            }
                            loadBookings();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Action error", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected java.util.Map<String, String> getParams() {
                java.util.Map<String, String> params = new java.util.HashMap<>();
                params.put("action", action);
                params.put("shop_id", String.valueOf(session.getShopId()));
                
                String type = booking.optString("booking_type", "standard");
                if ("spare_parts".equalsIgnoreCase(type) || "order".equalsIgnoreCase(type)) {
                    params.put("order_id", booking.optString("id"));
                } else {
                    params.put("booking_id", booking.optString("id"));
                }
                params.put("booking_type", type);
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_owner_booking, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject booking = bookingList.get(position);
                h.tvId.setText("Booking #" + booking.optString("id", "?"));
                
                String serviceName = booking.optString("service_name");
                if (serviceName.isEmpty() || "null".equalsIgnoreCase(serviceName)) {
                    serviceName = booking.optString("issue_title");
                    if (serviceName.isEmpty() || "null".equalsIgnoreCase(serviceName)) {
                         serviceName = "Spare Parts Order"; // Default for orders
                    }
                }
                h.tvService.setText("Service: " + serviceName);
                
                h.tvCustomer.setText("Customer: " + booking.optString("customer_name", "Unknown"));
                
                String phone = booking.has("customer_phone") && !booking.isNull("customer_phone") 
                        ? booking.optString("customer_phone") 
                        : booking.optString("customer_phone_db", "N/A");
                h.tvPhone.setText("Phone: " + phone);

                h.tvAddress.setText("Location: " + booking.optString("customer_address", "Unknown Location"));
                h.tvTime.setText("For: " + booking.optString("booked_at", "Date N/A"));
                
                String status = booking.optString("status", "PENDING").trim().toUpperCase();
                h.tvStatus.setText(status);
                h.tvStatus.setTextColor(getStatusColor(status));

                h.btnViewLocation.setOnClickListener(v -> {
                    try {
                        double lat = booking.optDouble("customer_lat", 0);
                        double lng = booking.optDouble("customer_lng", 0);
                        if (lat != 0 && lng != 0) {
                            String uri = "geo:" + lat + "," + lng + "?q=" + lat + "," + lng + "(Customer Location)";
                            Intent intent = new Intent(Intent.ACTION_VIEW, android.net.Uri.parse(uri));
                            intent.setPackage("com.google.android.apps.maps");
                            startActivity(intent);
                        } else {
                            Toast.makeText(ManageBookingsActivity.this, "Location not available", Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(ManageBookingsActivity.this, "Map error", Toast.LENGTH_SHORT).show();
                    }
                });

                h.tvStatus.setOnClickListener(v -> {
                    if ("PENDING".equals(status) || "ACCEPTED_BY_OWNER".equals(status)) {
                        h.btnAssign.performClick();
                    }
                });

                if ("PENDING".equals(status) || "ACCEPTED_BY_OWNER".equals(status)) {
                    h.btnAccept.setVisibility(View.GONE);
                    h.btnReject.setVisibility(View.VISIBLE);
                    h.btnAssign.setVisibility(View.VISIBLE);
                    
                    h.btnReject.setOnClickListener(v -> handleBookingAction(booking, "reject_booking"));
                    h.btnAssign.setOnClickListener(v -> {
                        Intent intent = new Intent(ManageBookingsActivity.this, AssignDeliveryActivity.class);
                        try {
                            String type = booking.optString("booking_type", "standard");
                            if ("spare_parts".equalsIgnoreCase(type) || "order".equalsIgnoreCase(type)) {
                                intent.putExtra("order_id", booking.getInt("id"));
                            } else {
                                intent.putExtra("booking_id", booking.getInt("id"));
                            }
                            intent.putExtra("booking_type", type);
                            startActivity(intent);
                        } catch (Exception e) {}
                    });
                } else {
                    h.btnAccept.setVisibility(View.GONE);
                    h.btnReject.setVisibility(View.GONE);
                    h.btnAssign.setVisibility(View.GONE);
                }
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return bookingList.size(); }

        private int getStatusColor(String status) {
            switch (status) {
                case "COMPLETED": return androidx.core.content.ContextCompat.getColor(ManageBookingsActivity.this, R.color.colorGreen);
                case "CANCELLED": 
                case "REJECTED": return androidx.core.content.ContextCompat.getColor(ManageBookingsActivity.this, R.color.colorRed);
                case "ASSIGNED": return androidx.core.content.ContextCompat.getColor(ManageBookingsActivity.this, R.color.colorBlue);
                case "ACCEPTED_BY_OWNER": return androidx.core.content.ContextCompat.getColor(ManageBookingsActivity.this, R.color.colorOrange);
                case "ACCEPTED": return androidx.core.content.ContextCompat.getColor(ManageBookingsActivity.this, R.color.colorGreen);
                default: return androidx.core.content.ContextCompat.getColor(ManageBookingsActivity.this, R.color.colorOrange);
            }
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvId, tvStatus, tvService, tvCustomer, tvTime, tvPhone, tvAddress;
            Button btnAssign, btnViewLocation, btnAccept, btnReject;
            VH(View v) {
                super(v);
                tvId = v.findViewById(R.id.tvBookingId);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvService = v.findViewById(R.id.tvServiceName);
                tvCustomer = v.findViewById(R.id.tvCustomerName);
                tvPhone = v.findViewById(R.id.tvCustomerPhone);
                tvAddress = v.findViewById(R.id.tvCustomerAddress);
                tvTime = v.findViewById(R.id.tvTime);
                btnAssign = v.findViewById(R.id.btnAssign);
                btnViewLocation = v.findViewById(R.id.btnViewLocation);
                btnAccept = v.findViewById(R.id.btnAccept);
                btnReject = v.findViewById(R.id.btnReject);
            }
        }
    }
}
