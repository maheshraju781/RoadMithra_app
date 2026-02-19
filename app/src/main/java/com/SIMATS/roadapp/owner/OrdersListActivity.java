package com.SIMATS.roadapp.owner;

import android.content.Intent;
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
                h.tvCustomer.setText("Customer: " + order.getString("customer_name_db"));
                h.tvDetails.setText("Items: " + order.getInt("items_count") + " | Total: ₹" + order.getString("total_amount"));
                h.tvTime.setText("Received: " + order.getString("ordered_at"));
                
                String status = order.getString("status").toUpperCase();
                h.tvStatus.setText(status);
                h.tvStatus.setTextColor(getStatusColor(status));

                if ("PENDING".equals(status)) {
                    h.btnAssign.setVisibility(View.VISIBLE);
                    h.btnAssign.setOnClickListener(v -> {
                        Intent intent = new Intent(OrdersListActivity.this, AssignDeliveryActivity.class);
                        try {
                            intent.putExtra("order_id", order.getInt("id"));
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

        private int getStatusColor(String status) {
            switch (status) {
                case "DELIVERED": return androidx.core.content.ContextCompat.getColor(OrdersListActivity.this, R.color.colorGreen);
                case "CANCELLED": return androidx.core.content.ContextCompat.getColor(OrdersListActivity.this, R.color.colorRed);
                case "ASSIGNED": return androidx.core.content.ContextCompat.getColor(OrdersListActivity.this, R.color.colorBlue);
                default: return androidx.core.content.ContextCompat.getColor(OrdersListActivity.this, R.color.colorOrange);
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

