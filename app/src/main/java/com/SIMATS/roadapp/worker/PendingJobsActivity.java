package com.SIMATS.roadapp.worker;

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
import com.SIMATS.roadapp.SessionManager;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.network.VolleySingleton;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import org.json.JSONArray;
import org.json.JSONObject;
import java.util.ArrayList;
import java.util.List;

public class PendingJobsActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private JobAdapter adapter;
    private List<JSONObject> jobList = new ArrayList<>();
    private SessionManager session;
    private String filterType = "pending";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        session = new SessionManager(this);
        filterType = getIntent().getStringExtra("filter_type");
        if (filterType == null) filterType = "pending";

        String title = "Pending Requests";
        if ("active".equals(filterType)) title = "Active Jobs";
        else if ("completed".equals(filterType)) title = "Completed Jobs";
        ((TextView) findViewById(R.id.tvTitle)).setText(title);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new JobAdapter();
        recyclerView.setAdapter(adapter);

        loadPendingJobs();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadPendingJobs();
    }

    private void loadPendingJobs() {
        String url = AppConfig.WORKER_API + "?action=get_jobs&type=" + filterType + "&worker_id=" + session.getUserId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray jobs = json.getJSONObject("data").getJSONArray("jobs");
                            jobList.clear();
                            for (int i = 0; i < jobs.length(); i++) {
                                jobList.add(jobs.getJSONObject(i));
                            }
                            if (jobList.isEmpty()) {
                                findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
                                String emptyMsg = "No pending requests right now";
                                if ("active".equals(filterType)) emptyMsg = "No active jobs";
                                else if ("completed".equals(filterType)) emptyMsg = "No completed jobs yet";
                                ((TextView) findViewById(R.id.tvEmpty)).setText(emptyMsg);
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

    class JobAdapter extends RecyclerView.Adapter<JobAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_pending_job, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject job = jobList.get(position);
                String sName = job.optString("service_name");
                if (sName.isEmpty() || "null".equalsIgnoreCase(sName)) sName = "Spare Parts Order";
                h.tvTitle.setText(sName);
                h.tvCustomer.setText("Customer: " + job.optString("customer_name", "Unknown"));
                h.tvAddress.setText("Location: " + job.optString("customer_address", "Unknown"));
                h.tvStatus.setText("Status: " + job.optString("status", "assigned").toUpperCase());

                // Click to view details & accept
                h.itemView.setOnClickListener(v -> {
                    try {
                        String bookingTable = job.optString("booking_table", "service");
                        boolean isService = !"orders".equalsIgnoreCase(bookingTable) && !"spare_parts".equalsIgnoreCase(bookingTable);
                        
                        Intent intent = new Intent(PendingJobsActivity.this, CustomerDetailsActivity.class);
                        intent.putExtra("job_id", job.getInt("id"));
                        intent.putExtra("is_booking", isService);
                        intent.putExtra("booking_table", bookingTable);
                        intent.putExtra("status", job.optString("status", "assigned"));
                        intent.putExtra("customer_id", job.getInt("customer_id"));
                        intent.putExtra("lat", job.optDouble("customer_lat", 0));
                        intent.putExtra("lng", job.optDouble("customer_lng", 0));
                        intent.putExtra("name", job.optString("customer_name", "Unknown"));
                        intent.putExtra("phone", job.optString("customer_phone_db", job.optString("customer_phone", "")));
                        
                        String serviceName = job.optString("service_name");
                        if (serviceName.isEmpty() || "null".equalsIgnoreCase(serviceName)) {
                            serviceName = "Spare Parts Order";
                        }
                        intent.putExtra("title", serviceName);
                        intent.putExtra("vehicle_type", job.optString("vehicle_type", "N/A"));
                        intent.putExtra("photos", job.optString("photos", "[]"));
                        intent.putExtra("videos", job.optString("videos", "[]"));
                        startActivity(intent);
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                });
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        @Override
        public int getItemCount() { return jobList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvTitle, tvCustomer, tvAddress, tvStatus;
            VH(View v) {
                super(v);
                tvTitle = v.findViewById(R.id.tvJobTitle);
                tvCustomer = v.findViewById(R.id.tvJobCustomer);
                tvAddress = v.findViewById(R.id.tvJobAddress);
                tvStatus = v.findViewById(R.id.tvJobStatus);
            }
        }
    }
}
