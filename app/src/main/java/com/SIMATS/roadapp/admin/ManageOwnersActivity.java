package com.SIMATS.roadapp.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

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

public class ManageOwnersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private OwnerAdapter adapter;
    private List<JSONObject> ownerList = new ArrayList<>();
    private String filter = "all";
    private String type = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        filter = getIntent().getStringExtra("filter");
        if (filter == null) filter = "all";
        
        type = getIntent().getStringExtra("type");
        if (type == null) type = "all";

        TextView tvTitle = findViewById(R.id.tvTitle);
        String title = filter.equals("pending") ? "Pending" : "Manage";
        if (type.equals("mechanic")) title += " Mechanic Shops";
        else if (type.equals("spare_parts")) title += " Spare Part Shops";
        else title += " Shop Owners";
        tvTitle.setText(title);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new OwnerAdapter();
        recyclerView.setAdapter(adapter);

        loadOwners();
    }

    private void loadOwners() {
        String url = AppConfig.ADMIN_API + "?action=get_owners&status=" + filter + "&type=" + type;
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("owners");
                            ownerList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                ownerList.add(array.getJSONObject(i));
                            }
                            adapter.notifyDataSetChanged();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void handleOwnerAction(int ownerId, String action) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.ADMIN_API,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                            loadOwners();
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", action);
                params.put("owner_id", String.valueOf(ownerId));
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class OwnerAdapter extends RecyclerView.Adapter<OwnerAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_owner, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject owner = ownerList.get(position);
                int id = owner.getInt("id");
                holder.tvShopName.setText(owner.getString("shop_name"));
                holder.tvOwnerDetails.setText(owner.getString("owner_name") + " | " + owner.getString("phone"));
                holder.tvShopType.setText(owner.getString("shop_type").toUpperCase());
                holder.tvAddress.setText("Address: " + owner.getString("address"));
                
                int isApproved = owner.getInt("is_approved");
                if (isApproved == 1) {
                    holder.tvStatus.setText("APPROVED");
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorGreen));
                    holder.btnApprove.setVisibility(View.GONE);
                } else {
                    holder.tvStatus.setText("PENDING");
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorOrange));
                    holder.btnApprove.setVisibility(View.VISIBLE);
                }

                holder.btnApprove.setOnClickListener(v -> handleOwnerAction(id, "approve_owner"));
                holder.btnReject.setOnClickListener(v -> handleOwnerAction(id, "delete_owner"));

            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() {
            return ownerList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvShopName, tvOwnerDetails, tvShopType, tvAddress, tvStatus;
            Button btnApprove, btnReject;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvShopName = itemView.findViewById(R.id.tvShopName);
                tvOwnerDetails = itemView.findViewById(R.id.tvOwnerDetails);
                tvShopType = itemView.findViewById(R.id.tvShopType);
                tvAddress = itemView.findViewById(R.id.tvAddress);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                btnApprove = itemView.findViewById(R.id.btnApprove);
                btnReject = itemView.findViewById(R.id.btnReject);
            }
        }
    }
}
