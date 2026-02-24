package com.SIMATS.roadapp.admin;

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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageCommonShopsActivity extends AppCompatActivity {
    private RecyclerView rvCommonShops;
    private ProgressBar progressBar;
    private TextView tvEmpty;
    private List<JSONObject> shopList = new ArrayList<>();
    private ShopAdapter adapter;
    private String filter = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_common_shops);

        filter = getIntent().getStringExtra("filter");
        if (filter == null) filter = "all";

        rvCommonShops = findViewById(R.id.rvCommonShops);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        
        if (filter.equals("pending")) {
            ((TextView) findViewById(R.id.tvTitle)).setText("Pending Common Shops");
        }

        findViewById(R.id.btnFilterAll).setOnClickListener(v -> { filter = "all"; loadShops(); });
        findViewById(R.id.btnFilterPending).setOnClickListener(v -> { filter = "pending"; loadShops(); });
        findViewById(R.id.btnFilterApproved).setOnClickListener(v -> { filter = "approved"; loadShops(); });

        rvCommonShops.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ShopAdapter();
        rvCommonShops.setAdapter(adapter);

        loadShops();
    }

    private void loadShops() {
        progressBar.setVisibility(View.VISIBLE);
        String url = AppConfig.ADMIN_API + "?action=get_common_problem_workers&status=" + filter;
        
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            shopList.clear();
                            JSONArray arr = json.getJSONArray("workers");
                            for (int i = 0; i < arr.length(); i++) {
                                shopList.add(arr.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                            tvEmpty.setVisibility(shopList.isEmpty() ? View.VISIBLE : View.GONE);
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

    private void action(int workerId, String action) {
        String url = AppConfig.ADMIN_API;
        StringRequest request = new StringRequest(Request.Method.POST, url,
                response -> {
                    Toast.makeText(this, "Action updated", Toast.LENGTH_SHORT).show();
                    loadShops();
                },
                error -> Toast.makeText(this, "Error updating", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", action.equals("approve") ? "approve_worker" : "reject_worker");
                params.put("worker_id", String.valueOf(workerId));
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class ShopAdapter extends RecyclerView.Adapter<ShopAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new ViewHolder(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_common_shop, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject shop = shopList.get(position);
                int id = shop.getInt("id");
                holder.tvShopName.setText(shop.optString("shop_name", "Unknown Shop"));
                holder.tvOwnerName.setText("Owner: " + shop.getString("name"));
                holder.tvPhone.setText("Phone: " + shop.getString("phone"));
                
                String type = shop.getString("type").replace("_", " ");
                holder.tvType.setText(type.substring(0, 1).toUpperCase() + type.substring(1));

                boolean approved = shop.getInt("is_approved") == 1;
                holder.tvStatus.setText(approved ? "APPROVED" : "PENDING");
                holder.tvStatus.setBackgroundResource(approved ? R.drawable.bg_status_active : R.drawable.bg_status_inactive);
                
                holder.layoutActions.setVisibility(approved ? View.GONE : View.VISIBLE);

                holder.btnApprove.setOnClickListener(v -> action(id, "approve"));
                holder.btnReject.setOnClickListener(v -> action(id, "reject"));

            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return shopList.size(); }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvShopName, tvOwnerName, tvPhone, tvType, tvStatus;
            Button btnApprove, btnReject;
            LinearLayout layoutActions;
            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvShopName = itemView.findViewById(R.id.tvShopName);
                tvOwnerName = itemView.findViewById(R.id.tvOwnerName);
                tvPhone = itemView.findViewById(R.id.tvPhone);
                tvType = itemView.findViewById(R.id.tvType);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                btnApprove = itemView.findViewById(R.id.btnApprove);
                btnReject = itemView.findViewById(R.id.btnReject);
                layoutActions = itemView.findViewById(R.id.layoutActions);
            }
        }
    }
}
