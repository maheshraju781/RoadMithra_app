package com.SIMATS.roadapp.owner;

import android.content.Intent;
import android.graphics.Color;
import com.SIMATS.roadapp.R;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class OrdersListActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private OrderAdapter adapter;
    private List<JSONObject> orderList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        ((TextView) findViewById(R.id.tvTitle)).setText("Customer Orders");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OrderAdapter();
        recyclerView.setAdapter(adapter);

        // Hide search for now or implement search later
        findViewById(R.id.etSearch).setVisibility(View.GONE);

        loadOrders();
    }

    private void loadOrders() {
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        String url = AppConfig.OWNER_API + "?action=get_shop_orders&shop_id=" + session.getShopId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("orders");
                            orderList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                orderList.add(array.getJSONObject(i));
                            }

                            if (orderList.isEmpty()) {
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

    class OrderAdapter extends RecyclerView.Adapter<OrderAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_owner_order, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject order = orderList.get(position);
                h.tvOrderId.setText("Order #" + order.getString("id"));
                h.tvCustomer.setText("Customer: " + order.optString("customer_name_db", "N/A"));
                h.tvDetails.setText("Items: " + order.getInt("items_count") + " | Total: ₹" + order.optString("total_amount", "0"));
                h.tvTime.setText("Received: " + order.optString("ordered_at", ""));
                
                String statusRaw = order.getString("status").toUpperCase();
                String displayStatus = getDisplayStatus(statusRaw);

                h.tvStatus.setText(displayStatus);
                h.tvStatus.setTextColor(getStatusColor(displayStatus));

                if ("PENDING".equals(statusRaw)) {
                    h.btnAssign.setVisibility(View.VISIBLE);
                    h.btnAssign.setOnClickListener(v -> {
                        Intent intent = new Intent(OrdersListActivity.this, AssignDeliveryActivity.class);
                        try {
                            // Determine if this is a standard order for delivery or generic
                            // Both are treated as orders for 'assign_order' type usually
                            intent.putExtra("order_id", order.getInt("id"));
                            intent.putExtra("booking_table", "orders"); // AssignDeliveryActivity needs to know map
                            intent.putExtra("assign_type", "order");
                            startActivity(intent);
                        } catch (Exception e) {}
                    });
                } else {
                    h.btnAssign.setVisibility(View.GONE);
                }
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return orderList.size(); }

        private String getDisplayStatus(String status) {
            switch (status) {
                case "PENDING": return "PENDING";
                case "ASSIGNED": 
                case "ACCEPTED_BY_OWNER":
                    return "ACCEPTED";
                case "CONFIRMED":
                case "SHIPPED":
                case "OUT_FOR_DELIVERY":
                case "ON_THE_WAY":
                case "ARRIVED":
                case "START_WORK":
                case "IN_PROGRESS":
                    return "ON GOING";
                case "DELIVERED":
                case "COMPLETED":
                case "COMPLETE_JOB":
                     return "COMPLETED";
                case "CANCELLED": return "CANCELLED";
                default: return status;
            }
        }

        private int getStatusColor(String status) {
            switch (status) {
                case "COMPLETED": return Color.parseColor("#4CAF50"); // Green
                case "CANCELLED": return Color.parseColor("#F44336"); // Red
                case "ACCEPTED": return Color.parseColor("#2196F3"); // Blue
                case "ON GOING": return Color.parseColor("#FF9800"); // Orange
                case "PENDING": return Color.parseColor("#FFC107"); // Amber
                default: return Color.DKGRAY;
            }
        }

        class VH extends RecyclerView.ViewHolder {
            TextView tvOrderId, tvStatus, tvCustomer, tvDetails, tvTime;
            Button btnAssign;
            VH(View v) {
                super(v);
                tvOrderId = v.findViewById(R.id.tvOrderId);
                tvStatus = v.findViewById(R.id.tvStatus);
                tvCustomer = v.findViewById(R.id.tvCustomerName);
                tvDetails = v.findViewById(R.id.tvDetails);
                tvTime = v.findViewById(R.id.tvTime);
                btnAssign = v.findViewById(R.id.btnAssign);
            }
        }
    }
}
