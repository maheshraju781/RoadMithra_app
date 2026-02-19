package com.SIMATS.roadapp.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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
import java.util.List;

public class ManageBookingsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private BookingAdapter adapter;
    private List<JSONObject> bookingList = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        TextView tvTitle = findViewById(R.id.tvTitle);
        tvTitle.setText("Service Requests");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.layoutCheckout).setVisibility(View.GONE);

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new BookingAdapter();
        recyclerView.setAdapter(adapter);

        android.widget.EditText etSearch = findViewById(R.id.etSearch);
        etSearch.setVisibility(View.VISIBLE);
        etSearch.setHint("Search requests...");
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { filter(s.toString()); }
            @Override public void afterTextChanged(android.text.Editable s) {}
        });

        loadBookings();
    }

    private List<JSONObject> filteredList = new ArrayList<>();

    private void filter(String text) {
        filteredList.clear();
        if (text.isEmpty()) {
            filteredList.addAll(bookingList);
        } else {
            for (JSONObject item : bookingList) {
                if (item.optString("customer_name").toLowerCase().contains(text.toLowerCase()) ||
                    item.optString("service_name").toLowerCase().contains(text.toLowerCase())) {
                    filteredList.add(item);
                }
            }
        }
        adapter.notifyDataSetChanged();
        findViewById(R.id.tvEmpty).setVisibility(filteredList.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private void loadBookings() {
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);
        findViewById(R.id.tvEmpty).setVisibility(View.GONE);
        String url = AppConfig.ADMIN_API + "?action=get_bookings";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    findViewById(R.id.progressBar).setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("bookings");
                            bookingList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                bookingList.add(array.getJSONObject(i));
                            }
                            filter("");
                        } else {
                            Toast.makeText(this, "Error: " + json.getString("message"), Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "JSON Parse Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        e.printStackTrace();
                    }
                }, error -> {
                    findViewById(R.id.progressBar).setVisibility(View.GONE);
                    Toast.makeText(this, "Network error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class BookingAdapter extends RecyclerView.Adapter<BookingAdapter.ViewHolder> {
        @NonNull
        @Override
        public ViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View view = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_booking, parent, false);
            return new ViewHolder(view);
        }

        @Override
        public void onBindViewHolder(@NonNull ViewHolder holder, int position) {
            try {
                JSONObject booking = filteredList.get(position);
                holder.tvBookingId.setText("Booking #" + booking.optString("id"));
                holder.tvServiceName.setText(booking.optString("service_name", "Unknown Service"));
                holder.tvCustomerName.setText(booking.optString("customer_name", "Unknown Customer"));
                holder.tvShopName.setText(booking.optString("shop_name", "Unknown Shop"));
                holder.tvTime.setText(booking.optString("booked_at"));
                
                String status = booking.optString("status", "PENDING").toUpperCase();
                holder.tvStatus.setText(status);
                if (status.equals("COMPLETED")) {
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorGreen));
                } else if (status.equals("CANCELLED")) {
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorRed));
                } else {
                    holder.tvStatus.setTextColor(getResources().getColor(R.color.colorOrange));
                }
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() {
            return filteredList.size();
        }

        class ViewHolder extends RecyclerView.ViewHolder {
            TextView tvBookingId, tvStatus, tvServiceName, tvCustomerName, tvShopName, tvTime;

            public ViewHolder(@NonNull View itemView) {
                super(itemView);
                tvBookingId = itemView.findViewById(R.id.tvBookingId);
                tvStatus = itemView.findViewById(R.id.tvStatus);
                tvServiceName = itemView.findViewById(R.id.tvServiceName);
                tvCustomerName = itemView.findViewById(R.id.tvCustomerName);
                tvShopName = itemView.findViewById(R.id.tvShopName);
                tvTime = itemView.findViewById(R.id.tvTime);
            }
        }
    }
}
