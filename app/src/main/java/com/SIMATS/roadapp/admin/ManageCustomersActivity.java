package com.SIMATS.roadapp.admin;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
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

public class ManageCustomersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private CustomerAdapter adapter;
    private List<JSONObject> customerList = new ArrayList<>();
    private List<JSONObject> filteredList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("Registered Customers");

        android.widget.EditText etSearch = findViewById(R.id.etSearch);
        etSearch.setHint("Search customers...");
        etSearch.setVisibility(View.VISIBLE);
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        findViewById(R.id.layoutCheckout).setVisibility(View.GONE);
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new CustomerAdapter();
        recyclerView.setAdapter(adapter);

        loadCustomers();
    }

    private void filter(String text) {
        filteredList.clear();
        if (text.isEmpty()) {
            filteredList.addAll(customerList);
        } else {
            for (JSONObject c : customerList) {
                if (c.optString("name").toLowerCase().contains(text.toLowerCase()) ||
                    c.optString("phone").contains(text)) {
                    filteredList.add(c);
                }
            }
        }
        adapter.notifyDataSetChanged();
        findViewById(R.id.tvEmpty).setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void loadCustomers() {
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        String url = AppConfig.ADMIN_API + "?action=get_customers";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    findViewById(R.id.progressBar).setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("customers");
                            customerList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                customerList.add(array.getJSONObject(i));
                            }
                            filter("");
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                }, error -> {
                    findViewById(R.id.progressBar).setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void showCustomerDetails(JSONObject customer) {
        String name = customer.optString("name", "N/A");
        String phone = customer.optString("phone", "N/A");
        String email = customer.optString("email", "N/A");
        double lat = customer.optDouble("latitude", 0);
        double lng = customer.optDouble("longitude", 0);
        String joined = customer.optString("created_at", "N/A");
        if (joined.contains(" ")) joined = joined.split(" ")[0];

        String locationText;
        if (lat != 0 && lng != 0) {
            locationText = "Location: " + String.format("%.6f, %.6f", lat, lng);
        } else {
            locationText = "Location: Not available";
        }

        String details = "Name: " + name + "\n\n"
                + "Phone: " + phone + "\n\n"
                + "Email: " + (email.equals("null") || email.isEmpty() ? "Not provided" : email) + "\n\n"
                + locationText + "\n\n"
                + "Joined: " + joined;

        AlertDialog.Builder builder = new AlertDialog.Builder(this)
                .setTitle("Customer Details")
                .setMessage(details)
                .setNegativeButton("Close", null);

        // Add call button
        final String finalPhone = phone;
        builder.setPositiveButton("Call", (d, w) -> {
            Intent callIntent = new Intent(Intent.ACTION_DIAL);
            callIntent.setData(Uri.parse("tel:" + finalPhone));
            startActivity(callIntent);
        });

        // Add map button if location exists
        if (lat != 0 && lng != 0) {
            final double fLat = lat;
            final double fLng = lng;
            final String fName = name;
            builder.setNeutralButton("View on Map", (d, w) -> {
                String uri = "geo:" + fLat + "," + fLng + "?q=" + fLat + "," + fLng + "(" + fName + ")";
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(uri));
                mapIntent.setPackage("com.google.android.apps.maps");
                try {
                    startActivity(mapIntent);
                } catch (Exception e) {
                    Intent browserIntent = new Intent(Intent.ACTION_VIEW,
                            Uri.parse("https://maps.google.com/?q=" + fLat + "," + fLng));
                    startActivity(browserIntent);
                }
            });
        }

        builder.show();
    }

    class CustomerAdapter extends RecyclerView.Adapter<CustomerAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_customer, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject customer = filteredList.get(position);
                holder.tvName.setText(customer.getString("name"));
                holder.tvPhone.setText(customer.getString("phone"));
                holder.tvJoinedDate.setText("Joined: " + customer.getString("created_at").split(" ")[0]);

                holder.itemView.setOnClickListener(v -> showCustomerDetails(customer));
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() {
            return filteredList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvName, tvPhone, tvJoinedDate;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvName = itemView.findViewById(R.id.tvName);
                tvPhone = itemView.findViewById(R.id.tvPhone);
                tvJoinedDate = itemView.findViewById(R.id.tvJoinedDate);
            }
        }
    }
}
