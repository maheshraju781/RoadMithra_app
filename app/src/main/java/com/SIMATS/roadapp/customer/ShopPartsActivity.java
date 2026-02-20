package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
import com.bumptech.glide.Glide;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class ShopPartsActivity extends AppCompatActivity {
    private RecyclerView rvParts;
    private ProgressBar progressBar;
    private TextView tvNoParts, tvShopName;
    private EditText etSearch;
    private ChipGroup chipGroupCategories;
    private int shopId;
    private String vehicleType;
    private List<JSONObject> allParts = new ArrayList<>();
    private List<JSONObject> displayedParts = new ArrayList<>();
    private PartAdapter adapter;
    private String currentCategory = "All";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_parts);

        shopId = getIntent().getIntExtra("shop_id", 0);
        String shopName = getIntent().getStringExtra("shop_name");
        vehicleType = getIntent().getStringExtra("vehicle_type");

        tvShopName = findViewById(R.id.tvShopName);
        if (shopName != null) tvShopName.setText(shopName);

        rvParts = findViewById(R.id.rvParts);
        progressBar = findViewById(R.id.progressBar);
        tvNoParts = findViewById(R.id.tvNoParts);
        etSearch = findViewById(R.id.etSearch);
        chipGroupCategories = findViewById(R.id.chipGroupCategories);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCart).setOnClickListener(v -> {
            Intent intent = new Intent(this, CartSummaryActivity.class);
            intent.putExtra("latitude", getIntent().getDoubleExtra("latitude", 0));
            intent.putExtra("longitude", getIntent().getDoubleExtra("longitude", 0));
            intent.putExtra("address", getIntent().getStringExtra("address"));
            startActivity(intent);
        });

        rvParts.setLayoutManager(new LinearLayoutManager(this));
        adapter = new PartAdapter();
        rvParts.setAdapter(adapter);

        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filterParts(s.toString());
            }
            @Override
            public void afterTextChanged(Editable s) {}
        });

        chipGroupCategories.setOnCheckedChangeListener((group, checkedId) -> {
            Chip chip = group.findViewById(checkedId);
            if (chip != null) {
                currentCategory = chip.getText().toString();
                filterParts(etSearch.getText().toString());
            }
        });

        loadParts();
    }

    private void loadParts() {
        progressBar.setVisibility(View.VISIBLE);
        tvNoParts.setVisibility(View.GONE);

        String url = AppConfig.GET_SHOP_PARTS + "?shop_id=" + shopId + "&vehicle_type=" + vehicleType;

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("parts");
                            allParts.clear();
                            for (int i = 0; i < array.length(); i++) {
                                allParts.add(array.getJSONObject(i));
                            }
                            filterParts(etSearch.getText().toString());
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

    private void filterParts(String query) {
        displayedParts.clear();
        String lowerQuery = query.toLowerCase();

        for (JSONObject part : allParts) {
            String name = part.optString("name", "").toLowerCase();
            String cat = part.optString("category", "");
            
            boolean matchesSearch = name.contains(lowerQuery);
            boolean matchesCategory = currentCategory.equals("All") || cat.equalsIgnoreCase(currentCategory);
            
            if (matchesSearch && matchesCategory) {
                displayedParts.add(part);
            }
        }

        tvNoParts.setVisibility(displayedParts.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    class PartAdapter extends RecyclerView.Adapter<PartAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_part_enhanced, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject part = displayedParts.get(position);
                h.tvName.setText(part.getString("name"));
                h.tvCategory.setText(part.getString("category"));
                h.tvPrice.setText("₹" + part.getString("price"));
                
                String brand = part.optString("brand", "");
                String size = part.optString("size", "");
                String brandSize = brand + (size.isEmpty() ? "" : " | " + size);
                h.tvBrand.setText(brandSize);

                String imgUrl = part.optString("image_url", "");
                if (!imgUrl.isEmpty()) {
                    Glide.with(h.itemView.getContext())
                            .load(imgUrl)
                            .placeholder(R.drawable.ic_car)
                            .into(h.ivImage);
                }

                h.btnAddToCart.setOnClickListener(v -> {
                    try {
                        part.put("shop_id", shopId);
                        CartManager.getInstance().addItem(part);
                        Toast.makeText(ShopPartsActivity.this, "Added to cart", Toast.LENGTH_SHORT).show();
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });

            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return displayedParts.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvPrice, tvBrand;
            ImageView ivImage;
            Button btnAddToCart;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvPartName);
                tvCategory = v.findViewById(R.id.tvCategory);
                tvPrice = v.findViewById(R.id.tvPrice);
                tvBrand = v.findViewById(R.id.tvBrand);
                ivImage = v.findViewById(R.id.ivPartImage);
                btnAddToCart = v.findViewById(R.id.btnAddToCart);
            }
        }
    }
}
