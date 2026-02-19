package com.SIMATS.roadapp.customer;

import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.google.android.material.chip.Chip;
import com.google.android.material.chip.ChipGroup;
// import com.squareup.picasso.Picasso;

import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class CartActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private PartAdapter adapter;
    private List<JSONObject> fullPartList = new ArrayList<>();
    private List<JSONObject> displayList = new ArrayList<>();
    private Map<Integer, JSONObject> cartMap = new HashMap<>();
    private int shopId;
    private String currentCategory = "All";
    private String currentVehicleType = "2-Wheeler"; // Default
    private TextView tvCartSummary;
    private View layoutCheckout;
    private EditText etSearch;
    private TextView btn2Wheeler, btn4Wheeler;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_spare_parts);

        shopId = getIntent().getIntExtra("shop_id", 0);
        String shopName = getIntent().getStringExtra("shop_name");
        String vType = getIntent().getStringExtra("vehicle_type");
        if(vType != null) currentVehicleType = vType.equals("2_wheeler") ? "2-Wheeler" : "4-Wheeler";

        tvCartSummary = findViewById(R.id.tvCartSummary);
        layoutCheckout = findViewById(R.id.layoutCheckout);
        etSearch = findViewById(R.id.etSearch);
        btn2Wheeler = findViewById(R.id.btn2Wheeler);
        btn4Wheeler = findViewById(R.id.btn4Wheeler);
        recyclerView = findViewById(R.id.rvItems);
        
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.btnCheckout).setOnClickListener(v -> showCheckoutDialog());

        // Header Title
        // ((TextView)findViewById(R.id.tvTitle)).setText(shopName != null ? shopName : "Spare Parts");

        // Vehicle Toggle
        updateVehicleToggleUI();
        btn2Wheeler.setOnClickListener(v -> {
            currentVehicleType = "2-Wheeler";
            updateVehicleToggleUI();
            // In real app, re-fetch or filter by vehicle type here
        });
        btn4Wheeler.setOnClickListener(v -> {
            currentVehicleType = "4-Wheeler";
            updateVehicleToggleUI();
        });

        // Chips
        ChipGroup chipGroup = findViewById(R.id.chipGroupCategories);
        chipGroup.setOnCheckedChangeListener((group, checkedId) -> {
            Chip chip = group.findViewById(checkedId);
            if (chip != null) {
                currentCategory = chip.getText().toString();
                filterParts(etSearch.getText().toString());
            }
        });

        // Search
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

        // Grid Layout (2 columns)
        recyclerView.setLayoutManager(new GridLayoutManager(this, 2));
        adapter = new PartAdapter();
        recyclerView.setAdapter(adapter);

        loadParts();
    }

    private void updateVehicleToggleUI() {
        if (currentVehicleType.equals("2-Wheeler")) {
            btn2Wheeler.setBackgroundResource(R.drawable.bg_vehicle_selected);
            btn2Wheeler.setTextColor(getResources().getColor(android.R.color.white));
            btn4Wheeler.setBackgroundResource(R.drawable.bg_vehicle_unselected);
            btn4Wheeler.setTextColor(getResources().getColor(R.color.colorTextPrimary));
        } else {
            btn2Wheeler.setBackgroundResource(R.drawable.bg_vehicle_unselected);
            btn2Wheeler.setTextColor(getResources().getColor(R.color.colorTextPrimary));
            btn4Wheeler.setBackgroundResource(R.drawable.bg_vehicle_selected);
            btn4Wheeler.setTextColor(getResources().getColor(android.R.color.white));
        }
    }

    private void filterParts(String query) {
        displayList.clear();
        String lowQuery = query.toLowerCase();
        
        for (JSONObject part : fullPartList) {
            String name = part.optString("name", "").toLowerCase();
            String cat = part.optString("category", "");
            
            boolean matchesSearch = name.contains(lowQuery);
            boolean matchesCategory = currentCategory.equals("All") || cat.equalsIgnoreCase(currentCategory);
            
            if (matchesSearch && matchesCategory) {
                displayList.add(part);
            }
        }
        
        if (displayList.isEmpty()) {
            findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
        } else {
            findViewById(R.id.tvEmpty).setVisibility(View.GONE);
        }
        
        adapter.notifyDataSetChanged();
    }

    private void loadParts() {
        String url = AppConfig.GET_PARTS + "?shop_id=" + shopId;
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("parts");
                            fullPartList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                fullPartList.add(array.getJSONObject(i));
                            }
                            filterParts(""); // Initial filter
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

    class PartAdapter extends RecyclerView.Adapter<PartAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_part_card, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject part = displayList.get(position);
                int id = part.getInt("id");
                
                h.tvName.setText(part.getString("name"));
                h.tvCategory.setText(part.getString("category").toUpperCase());
                h.tvPrice.setText("₹" + part.getString("price"));
                
                // Image loading placeholder (Glide)
                String imgUrl = part.optString("image_url", "");
                if (!imgUrl.isEmpty()) {
                     com.bumptech.glide.Glide.with(h.itemView.getContext())
                         .load(imgUrl)
                         .placeholder(R.drawable.ic_search)
                         .into(h.ivImage);
                } else {
                    h.ivImage.setImageResource(R.drawable.ic_search); // Placeholder
                }
                
                boolean inCart = cartMap.containsKey(id);
                h.btnAdd.setVisibility(inCart ? View.GONE : View.VISIBLE);
                h.btnRemove.setVisibility(inCart ? View.VISIBLE : View.GONE);

                h.btnAdd.setOnClickListener(v -> {
                    cartMap.put(id, part);
                    notifyItemChanged(position);
                    updateCartSummary();
                });

                h.btnRemove.setOnClickListener(v -> {
                    cartMap.remove(id);
                    notifyItemChanged(position);
                    updateCartSummary();
                });

            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return displayList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvPrice;
            ImageView ivImage;
            View btnAdd, btnRemove;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvPartName);
                tvCategory = v.findViewById(R.id.tvCategoryTag);
                tvPrice = v.findViewById(R.id.tvPrice);
                ivImage = v.findViewById(R.id.ivPartImage);
                btnAdd = v.findViewById(R.id.btnAdd);
                btnRemove = v.findViewById(R.id.btnRemove);
            }
        }
    }

    private void updateCartSummary() {
        if (cartMap.isEmpty()) {
            layoutCheckout.setVisibility(View.GONE);
        } else {
            layoutCheckout.setVisibility(View.VISIBLE);
            int count = cartMap.size();
            double total = 0;
            for (JSONObject part : cartMap.values()) {
                total += part.optDouble("price", 0);
            }
            tvCartSummary.setText("Cart: " + count + " items | Total: ₹" + (int)total);
        }
    }

    private void showCheckoutDialog() {
        String[] methods = {"Cash on Delivery", "UPI", "Online Payment"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Select Payment Method")
                .setItems(methods, (dialog, which) -> {
                    placeOrder(methods[which].toLowerCase());
                })
                .show();
    }

    private void placeOrder(String paymentMethod) {
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.PLACE_ORDER,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_LONG).show();
                        if (json.getBoolean("success")) {
                            finish();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error processing response", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected java.util.Map<String, String> getParams() {
                java.util.Map<String, String> params = new java.util.HashMap<>();
                params.put("customer_id", String.valueOf(session.getUserId()));
                params.put("shop_id", String.valueOf(shopId));
                params.put("payment_method", paymentMethod);
                
                JSONArray items = new JSONArray();
                for (JSONObject part : cartMap.values()) {
                    try {
                        JSONObject item = new JSONObject();
                        item.put("part_id", part.getInt("id"));
                        item.put("quantity", 1);
                        item.put("price", part.getDouble("price"));
                        items.put(item);
                    } catch (Exception e) {}
                }
                params.put("items", items.toString());
                
                double total = 0;
                for (JSONObject part : cartMap.values()) total += part.optDouble("price", 0);
                params.put("total_amount", String.valueOf(total));
                
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
