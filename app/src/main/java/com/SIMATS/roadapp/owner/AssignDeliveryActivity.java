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

public class AssignDeliveryActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private WorkerAdapter adapter;
    private List<JSONObject> workerList = new ArrayList<>();
    private int bookingId, orderId;
    private String assignType, bookingType;
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        session = new SessionManager(this);
        bookingId = getIntent().getIntExtra("booking_id", 0);
        orderId = getIntent().getIntExtra("order_id", 0);
        bookingType = getIntent().getStringExtra("booking_type");
        if (bookingType == null) bookingType = "standard";
        assignType = (bookingId > 0) ? "booking" : "order";

        ((TextView) findViewById(R.id.tvTitle)).setText(
                "standard".equals(bookingType) || "order".equals(assignType) ? 
                "Select Delivery Worker" : "Select Mechanic Worker");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WorkerAdapter();
        recyclerView.setAdapter(adapter);

        loadWorkers();
    }

    private void loadWorkers() {
        // For mechanic bookings, only show mechanic workers; for orders, show delivery workers
        String workerType = "";
        if ("mechanic".equals(bookingType)) {
            workerType = "mechanic";
        } else if ("order".equals(assignType)) {
            workerType = "delivery";
        }
        String url = AppConfig.OWNER_API + "?action=get_workers&shop_id=" + session.getShopId() 
                     + (!workerType.isEmpty() ? "&worker_type=" + workerType : "");
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("workers");
                            workerList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                JSONObject worker = array.getJSONObject(i);
                                // Filter based on type if needed, but usually shop owners know
                                workerList.add(worker);
                            }

                            if (workerList.isEmpty()) {
                                findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
                                ((TextView) findViewById(R.id.tvEmpty)).setText("No workers added yet");
                            } else {
                                findViewById(R.id.tvEmpty).setVisibility(View.GONE);
                                adapter.notifyDataSetChanged();
                            }
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }, error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void assignWorker(int workerId) {
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_API,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        if (json.getBoolean("success")) {
                            finish();
                        }
                    } catch (Exception e) {}
                }, error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "assign_worker");
                params.put("shop_id", String.valueOf(session.getShopId()));
                params.put("worker_id", String.valueOf(workerId));
                params.put("assign_type", assignType);
                if (bookingId > 0) {
                    params.put("booking_id", String.valueOf(bookingId));
                    params.put("booking_type", bookingType);
                }
                if (orderId > 0) params.put("order_id", String.valueOf(orderId));
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_owner_worker, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject worker = workerList.get(position);
                h.tvName.setText(worker.getString("name"));
                boolean available = worker.getInt("is_available") == 1;
                h.tvStatus.setText(available ? "Status: Available" : "Status: Busy");
                h.tvStatus.setTextColor(available ? 
                    androidx.core.content.ContextCompat.getColor(AssignDeliveryActivity.this, R.color.colorGreen) : 
                    androidx.core.content.ContextCompat.getColor(AssignDeliveryActivity.this, R.color.colorRed));

                h.itemView.setOnClickListener(v -> {
                    if (!available) {
                        Toast.makeText(AssignDeliveryActivity.this, "Worker is currently busy", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    new androidx.appcompat.app.AlertDialog.Builder(AssignDeliveryActivity.this)
                            .setTitle("Confirm Assignment")
                            .setMessage("Do you want to assign this task to " + h.tvName.getText() + "?")
                            .setPositiveButton("Yes", (d, w) -> {
                                try {
                                    assignWorker(worker.getInt("id"));
                                } catch (Exception e) {}
                            })
                            .setNegativeButton("No", null)
                            .show();
                });

                h.btnCall.setOnClickListener(v -> {
                    try {
                        String phone = worker.getString("phone");
                        android.content.Intent intent = new android.content.Intent(android.content.Intent.ACTION_DIAL);
                        intent.setData(android.net.Uri.parse("tel:" + phone));
                        startActivity(intent);
                    } catch (Exception e) {}
                });
            } catch (Exception e) {}
        }

        @Override
        public int getItemCount() { return workerList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvStatus;
            ImageView btnCall;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvWorkerName);
                tvStatus = v.findViewById(R.id.tvWorkerStatus);
                btnCall = v.findViewById(R.id.btnCall);
            }
        }
    }
}
