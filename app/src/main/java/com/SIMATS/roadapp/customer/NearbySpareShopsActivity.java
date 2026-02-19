package com.SIMATS.roadapp.customer;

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
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class NearbySpareShopsActivity extends AppCompatActivity {
    private RecyclerView rvShops;
    private ProgressBar progressBar;
    private TextView tvNoShops, tvLocation;
    private String vehicleType;
    private double myLat, myLng;
    private String address;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_nearby_spare_shops);

        vehicleType = getIntent().getStringExtra("vehicle_type");
        myLat = getIntent().getDoubleExtra("latitude", 0);
        myLng = getIntent().getDoubleExtra("longitude", 0);
        address = getIntent().getStringExtra("address");

        rvShops = findViewById(R.id.rvShops);
        progressBar = findViewById(R.id.progressBar);
        tvNoShops = findViewById(R.id.tvNoShops);
        tvLocation = findViewById(R.id.tvLocation);
        
        if (address != null) tvLocation.setText(address);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCart).setOnClickListener(v -> {
            Intent intent = new Intent(this, CartActivity.class);
            startActivity(intent);
        });

        rvShops.setLayoutManager(new LinearLayoutManager(this));
        loadShops();
    }

    private void loadShops() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoShops.setVisibility(View.GONE);
        
        // Use 20km radius as requested
        String url = AppConfig.GET_NEARBY_SHOPS + "?latitude=" + myLat + "&longitude=" + myLng + "&shop_type=spare_parts&radius=20";
        if (vehicleType != null) url += "&vehicle_type=" + vehicleType;

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray shops = json.getJSONObject("data").getJSONArray("shops");
                            if (shops.length() == 0) {
                                tvNoShops.setVisibility(View.VISIBLE);
                            } else {
                                List<JSONObject> list = new ArrayList<>();
                                for (int i = 0; i < shops.length(); i++) list.add(shops.getJSONObject(i));
                                rvShops.setAdapter(new ShopAdapter(list));
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    String errorMsg = "Network error: " + (error.getMessage() != null ? error.getMessage() : error.toString());
                    Toast.makeText(this, errorMsg, Toast.LENGTH_LONG).show();
                });
        request.setRetryPolicy(VolleySingleton.getDefaultRetryPolicy());
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class ShopAdapter extends RecyclerView.Adapter<ShopAdapter.VH> {
        List<JSONObject> shops;
        ShopAdapter(List<JSONObject> shops) { this.shops = shops; }

        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_shop, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int pos) {
            try {
                JSONObject shop = shops.get(pos);
                h.tvName.setText(shop.getString("shop_name"));
                h.tvAddress.setText(shop.optString("address", "No address"));
                h.tvPhone.setText(shop.optString("phone", "No phone"));
                double dist = shop.optDouble("distance", 0);
                h.tvDistance.setText(String.format("%.1f km", dist));
                
                int isOpen = shop.optInt("is_open", 1);
                h.tvStatus.setText(isOpen == 1 ? "Open" : "Closed");
                h.tvStatus.setTextColor(isOpen == 1 ? 0xFF4CAF50 : 0xFFF44336);

                h.itemView.setOnClickListener(v -> {
                    try {
                        Intent intent = new Intent(NearbySpareShopsActivity.this, ShopPartsActivity.class);
                        intent.putExtra("shop_id", shop.getInt("id"));
                        intent.putExtra("shop_name", shop.getString("shop_name"));
                        intent.putExtra("vehicle_type", vehicleType);
                        intent.putExtra("latitude", myLat);
                        intent.putExtra("longitude", myLng);
                        intent.putExtra("address", address);
                        startActivity(intent);
                    } catch (Exception e) { e.printStackTrace(); }
                });
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return shops.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvAddress, tvPhone, tvDistance, tvStatus;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvName);
                tvAddress = v.findViewById(R.id.tvAddress);
                tvPhone = v.findViewById(R.id.tvPhone);
                tvDistance = v.findViewById(R.id.tvDistance);
                tvStatus = v.findViewById(R.id.tvStatus);
            }
        }
    }
}
