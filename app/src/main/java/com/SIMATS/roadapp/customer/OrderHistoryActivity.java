package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.*;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;
import android.view.LayoutInflater;
import android.view.ViewGroup;
import androidx.annotation.NonNull;

public class OrderHistoryActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private UnifiedAdapter adapter;
    private List<JSONObject> itemList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);
        ((TextView) findViewById(R.id.tvTitle)).setText("My Orders & Bookings");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new UnifiedAdapter();
        recyclerView.setAdapter(adapter);

        loadOrders();
    }

    private void loadOrders() {
        SessionManager session = new SessionManager(this);
        String url = AppConfig.GET_ORDERS + "?customer_id=" + session.getUserId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            JSONArray bookings = data.getJSONArray("bookings");
                            JSONArray orders = data.getJSONArray("orders");
                            
                            itemList.clear();
                            // Add bookings
                            for (int i = 0; i < bookings.length(); i++) {
                                JSONObject b = bookings.getJSONObject(i);
                                b.put("_type", "booking");
                                itemList.add(b);
                            }
                            // Add orders
                            for (int i = 0; i < orders.length(); i++) {
                                JSONObject o = orders.getJSONObject(i);
                                o.put("_type", "order");
                                itemList.add(o);
                            }

                            if (itemList.isEmpty()) {
                                findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
                            } else {
                                findViewById(R.id.tvEmpty).setVisibility(View.GONE);
                                adapter.notifyDataSetChanged();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error loading: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        com.SIMATS.roadapp.network.VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class UnifiedAdapter extends RecyclerView.Adapter<RecyclerView.ViewHolder> {
        private static final int TYPE_BOOKING = 1;
        private static final int TYPE_ORDER = 2;

        @Override
        public int getItemViewType(int position) {
            String type = itemList.get(position).optString("_type");
            return "booking".equals(type) ? TYPE_BOOKING : TYPE_ORDER;
        }

        @NonNull
        @Override
        public RecyclerView.ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            if (viewType == TYPE_BOOKING) {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_booking, parent, false);
                return new BookingVH(v);
            } else {
                View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_order, parent, false);
                return new OrderVH(v);
            }
        }

        @Override
        public void onBindViewHolder(@NonNull RecyclerView.ViewHolder holder, int position) {
            JSONObject item = itemList.get(position);
            try {
                if (holder instanceof BookingVH) {
                    BookingVH h = (BookingVH) holder;
                    h.tvId.setText("Booking #" + item.getString("id"));
                    h.tvService.setText(item.getString("service_name"));
                    h.tvShop.setText("Shop: " + item.getString("shop_name"));
                    h.tvTime.setText("Booked on: " + item.getString("booked_at"));
                    String status = item.getString("status").toUpperCase();
                    h.tvStatus.setText(status);
                    h.tvStatus.setTextColor(getStatusColor(status));
                    
                    h.itemView.setOnClickListener(v -> {
                        try {
                            String bookingType = item.optString("booking_type", "standard");
                            if ("mechanic".equals(bookingType)) {
                                // Mechanic bookings go to MechanicTrackingActivity
                                Intent i = new Intent(OrderHistoryActivity.this, MechanicTrackingActivity.class);
                                i.putExtra("booking_id", item.getInt("id"));
                                i.putExtra("customer_lat", item.optDouble("customer_lat", 0));
                                i.putExtra("customer_lng", item.optDouble("customer_lng", 0));
                                startActivity(i);
                            } else {
                                // Standard service bookings go to TrackingActivity
                                Intent i = new Intent(OrderHistoryActivity.this, TrackingActivity.class);
                                i.putExtra("booking_id", item.getInt("id"));
                                startActivity(i);
                            }
                        } catch (Exception e) { e.printStackTrace(); }
                    });
                } else {
                    OrderVH h = (OrderVH) holder;
                    h.tvId.setText("Order #" + item.getString("id"));
                    h.tvShop.setText("Shop: " + item.getString("shop_name"));
                    h.tvAmount.setText("Total: ₹" + item.getString("total_amount"));
                    h.tvTime.setText("Ordered on: " + item.getString("ordered_at"));
                    String status = item.getString("status").toUpperCase();
                    h.tvStatus.setText(status);
                    h.tvStatus.setTextColor(getStatusColor(status));

                    h.itemView.setOnClickListener(v -> {
                        Intent i = new Intent(OrderHistoryActivity.this, TrackingActivity.class);
                        try {
                            i.putExtra("order_id", item.getInt("id"));
                            startActivity(i);
                        } catch (Exception e) {}
                    });
                }
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return itemList.size(); }

        private int getStatusColor(String status) {
            switch (status) {
                case "COMPLETED": case "DELIVERED": return getResources().getColor(R.color.colorGreen);
                case "CANCELLED": return getResources().getColor(R.color.colorRed);
                default: return getResources().getColor(R.color.colorOrange);
            }
        }

        class BookingVH extends RecyclerView.ViewHolder {
            TextView tvId, tvStatus, tvService, tvShop, tvTime;
            BookingVH(View v) {
                super(v);
                tvId = v.findViewById(R.id.tvBookingId);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvService = v.findViewById(R.id.tvServiceName);
                tvShop = v.findViewById(R.id.tvShopName);
                tvTime = v.findViewById(R.id.tvTime);
            }
        }

        class OrderVH extends RecyclerView.ViewHolder {
            TextView tvId, tvStatus, tvShop, tvAmount, tvTime;
            OrderVH(View v) {
                super(v);
                tvId = v.findViewById(R.id.tvOrderId);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvShop = v.findViewById(R.id.tvShopName);
                tvAmount = v.findViewById(R.id.tvAmount);
                tvTime = v.findViewById(R.id.tvTime);
            }
        }
    }
}

