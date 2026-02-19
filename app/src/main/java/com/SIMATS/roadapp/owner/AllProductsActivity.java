package com.SIMATS.roadapp.owner;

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

public class AllProductsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private List<JSONObject> productList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        ((TextView) findViewById(R.id.tvTitle)).setText("My Products / Inventory");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter();
        recyclerView.setAdapter(adapter);

        loadProducts();
    }

    private void loadProducts() {
        com.SIMATS.roadapp.SessionManager session = new com.SIMATS.roadapp.SessionManager(this);
        String url = AppConfig.OWNER_API + "?action=get_inventory&shop_id=" + session.getShopId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("inventory");
                            productList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                productList.add(array.getJSONObject(i));
                            }

                            if (productList.isEmpty()) {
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

    class ProductAdapter extends RecyclerView.Adapter<ProductAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_owner_product, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject product = productList.get(position);
                h.tvName.setText(product.getString("name"));
                h.tvCategory.setText(product.getString("category"));
                h.tvPrice.setText("₹" + product.getString("price"));
                h.tvStock.setText("Stock: " + product.getString("quantity"));
                
                h.btnEdit.setOnClickListener(v -> {
                    Toast.makeText(AllProductsActivity.this, "Feature coming soon: Edit product", Toast.LENGTH_SHORT).show();
                });
            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return productList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvCategory, tvPrice, tvStock;
            ImageView btnEdit;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvProductName);
                tvCategory = v.findViewById(R.id.tvCategory);
                tvPrice = v.findViewById(R.id.tvPrice);
                tvStock = v.findViewById(R.id.tvStock);
                btnEdit = v.findViewById(R.id.btnEdit);
            }
        }
    }
}

