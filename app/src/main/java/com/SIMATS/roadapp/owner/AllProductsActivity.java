package com.SIMATS.roadapp.owner;

import android.content.DialogInterface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.*;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.SessionManager;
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

public class AllProductsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private ProductAdapter adapter;
    private List<JSONObject> productList = new ArrayList<>();
    private SessionManager session;
    private ProgressBar progressBar;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_all_products);

        session = new SessionManager(this);

        ((TextView) findViewById(R.id.tvTitle)).setText("My Products / Inventory");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        progressBar = findViewById(R.id.progressBar);
        tvEmpty = findViewById(R.id.tvEmpty);

        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new ProductAdapter();
        recyclerView.setAdapter(adapter);

        findViewById(R.id.fabAddProduct).setOnClickListener(v -> showAddProductDialog());

        loadProducts();
    }

    private void loadProducts() {
        String url = AppConfig.OWNER_API + "?action=get_inventory&shop_id=" + session.getShopId();
        progressBar.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    progressBar.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("inventory");
                            productList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                productList.add(array.getJSONObject(i));
                            }

                            if (productList.isEmpty()) {
                                tvEmpty.setVisibility(View.VISIBLE);
                            } else {
                                tvEmpty.setVisibility(View.GONE);
                                adapter.notifyDataSetChanged();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    progressBar.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void showAddProductDialog() {
        AlertDialog.Builder builder = new AlertDialog.Builder(this);
        // Use standard View inflation
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_product, null);
        builder.setView(view);

        final AlertDialog dialog = builder.create();
        
        // Find views (Using standard EditText)
        EditText etName = view.findViewById(R.id.etName);
        EditText etPrice = view.findViewById(R.id.etPrice);
        EditText etQuantity = view.findViewById(R.id.etQuantity);
        EditText etCategory = view.findViewById(R.id.etCategory);
        EditText etDescription = view.findViewById(R.id.etDescription);
        Button btnAdd = view.findViewById(R.id.btnAdd);

        btnAdd.setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            String price = etPrice.getText().toString().trim();
            String quantity = etQuantity.getText().toString().trim();
            String category = etCategory.getText().toString().trim();
            String desc = etDescription.getText().toString().trim();

            if (name.isEmpty() || price.isEmpty() || quantity.isEmpty()) {
                Toast.makeText(this, "Please fill required fields", Toast.LENGTH_SHORT).show();
                return;
            }

            addProduct(name, price, quantity, category, desc, dialog);
        });

        dialog.show();
    }

    private void addProduct(String name, String price, String quantity, String category, String desc, AlertDialog dialog) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_API,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            Toast.makeText(this, "Product Added!", Toast.LENGTH_SHORT).show();
                            dialog.dismiss();
                            loadProducts(); // Update the view products
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error parsing response", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "add_item");
                params.put("shop_id", String.valueOf(session.getShopId()));
                params.put("name", name);
                params.put("price", price);
                params.put("quantity", quantity);
                params.put("category", category); // Optional
                params.put("description", desc); // Optional
                return params;
            }
        };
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
                String cat = product.optString("category", "");
                h.tvCategory.setText(cat.isEmpty() ? "General" : cat);
                h.tvPrice.setText("₹" + product.getString("price"));
                h.tvStock.setText("Stock: " + product.getString("quantity"));
                
                h.btnEdit.setOnClickListener(v -> showProductOptions(product));
                h.itemView.setOnClickListener(v -> showProductOptions(product));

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

    private void showProductOptions(JSONObject product) {
        String[] options = {"View Details", "Edit Product (Coming Soon)", "Delete Product (Coming Soon)"};
        new AlertDialog.Builder(this)
            .setTitle(product.optString("name"))
            .setItems(options, (dialog, which) -> {
                if (which == 0) {
                    new AlertDialog.Builder(this)
                        .setTitle("Product Details")
                        .setMessage("Name: " + product.optString("name") + 
                                  "\nPrice: ₹" + product.optString("price") + 
                                  "\nQuantity: " + product.optString("quantity") +
                                  "\nCategory: " + product.optString("category"))
                        .setPositiveButton("Close", null)
                        .show();
                }
            })
            .show();
    }
}
