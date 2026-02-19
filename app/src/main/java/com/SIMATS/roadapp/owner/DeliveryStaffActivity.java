package com.SIMATS.roadapp.owner;

import android.content.Intent;
import android.net.Uri;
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

public class DeliveryStaffActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private WorkerAdapter adapter;
    private List<JSONObject> fullWorkerList = new ArrayList<>();
    private List<JSONObject> displayList = new ArrayList<>();
    private EditText etSearch;
    private SessionManager session;
    private String workerTag = "Worker"; // Mechanic or Delivery Staff

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_manage_workers);

        session = new SessionManager(this);
        String shopType = session.getShopType();
        workerTag = shopType.equalsIgnoreCase("mechanic") ? "Mechanic" : "Delivery Staff";
        
        ((TextView) findViewById(R.id.tvTitle)).setText("Manage " + workerTag + "s");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        etSearch = findViewById(R.id.etSearch);
        etSearch.setHint("Search " + workerTag + "s...");
        etSearch.addTextChangedListener(new android.text.TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}
            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                filter(s.toString());
            }
            @Override
            public void afterTextChanged(android.text.Editable s) {}
        });

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WorkerAdapter();
        recyclerView.setAdapter(adapter);

        findViewById(R.id.layoutAddWorker).setOnClickListener(v -> showAddWorkerDialog());

        loadWorkers();
    }

    private void loadWorkers() {
        String url = AppConfig.OWNER_API + "?action=get_workers&shop_id=" + session.getShopId();
        ProgressBar pb = findViewById(R.id.progressBar);
        pb.setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    pb.setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("workers");
                            fullWorkerList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                fullWorkerList.add(array.getJSONObject(i));
                            }
                            filter(etSearch.getText().toString());
                        }
                    } catch (Exception e) {
                        e.printStackTrace();
                    }
                },
                error -> {
                    pb.setVisibility(View.GONE);
                    Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show();
                });
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void filter(String query) {
        displayList.clear();
        if (query.isEmpty()) {
            displayList.addAll(fullWorkerList);
        } else {
            for (JSONObject w : fullWorkerList) {
                if (w.optString("name", "").toLowerCase().contains(query.toLowerCase()) ||
                    w.optString("worker_id", "").toLowerCase().contains(query.toLowerCase())) {
                    displayList.add(w);
                }
            }
        }
        findViewById(R.id.tvEmpty).setVisibility(displayList.isEmpty() ? View.VISIBLE : View.GONE);
        adapter.notifyDataSetChanged();
    }

    private void showAddWorkerDialog() {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_worker, null);
        EditText etName = view.findViewById(R.id.etName);
        EditText etPhone = view.findViewById(R.id.etPhone);
        EditText etWorkerId = view.findViewById(R.id.etWorkerId);
        EditText etPassword = view.findViewById(R.id.etPassword);
        TextView tvLabel = view.findViewById(R.id.tvDialogTitle);
        tvLabel.setText("Add New " + workerTag);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("Add", (dialog, which) -> {
                    String name = etName.getText().toString().trim();
                    String phone = etPhone.getText().toString().trim();
                    String wId = etWorkerId.getText().toString().trim();
                    String pass = etPassword.getText().toString().trim();
                    
                    if (name.isEmpty() || phone.isEmpty() || wId.isEmpty() || pass.isEmpty()) {
                        Toast.makeText(this, "All fields are required", Toast.LENGTH_SHORT).show();
                        return;
                    }
                    performWorkerAction("add_worker", 0, name, phone, wId, pass);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showEditDialog(JSONObject worker) {
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_add_worker, null);
        EditText etName = view.findViewById(R.id.etName);
        EditText etPhone = view.findViewById(R.id.etPhone);
        EditText etWorkerId = view.findViewById(R.id.etWorkerId);
        EditText etPassword = view.findViewById(R.id.etPassword);
        TextView tvLabel = view.findViewById(R.id.tvDialogTitle);
        
        tvLabel.setText("Edit " + workerTag);
        etName.setText(worker.optString("name"));
        etPhone.setText(worker.optString("phone"));
        etWorkerId.setText(worker.optString("worker_id"));
        etPassword.setHint("Leave blank to keep current");

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setView(view)
                .setPositiveButton("Update", (dialog, which) -> {
                    performWorkerAction("update_worker", worker.optInt("id"), 
                            etName.getText().toString().trim(), 
                            etPhone.getText().toString().trim(),
                            etWorkerId.getText().toString().trim(),
                            etPassword.getText().toString().trim());
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void performWorkerAction(String action, int dbId, String name, String phone, String wId, String pass) {
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_API,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        if (json.getBoolean("success")) loadWorkers();
                    } catch (Exception e) {}
                },
                error -> Toast.makeText(this, "Network error", Toast.LENGTH_SHORT).show()) {
            @Override
            protected java.util.Map<String, String> getParams() {
                java.util.Map<String, String> params = new java.util.HashMap<>();
                params.put("action", action);
                params.put("shop_id", String.valueOf(session.getShopId()));
                if (dbId > 0) params.put("worker_db_id", String.valueOf(dbId));
                params.put("name", name);
                params.put("phone", phone);
                params.put("worker_id", wId);
                params.put("password", pass);
                return params;
            }
        };
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    private void deleteWorker(int dbId) {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Delete " + workerTag)
                .setMessage("Are you sure you want to remove this " + workerTag.toLowerCase() + "?")
                .setPositiveButton("Delete", (dialog, which) -> {
                    StringRequest request = new StringRequest(Request.Method.POST, AppConfig.OWNER_API,
                            response -> {
                                try {
                                    JSONObject json = new JSONObject(response);
                                    if (json.getBoolean("success")) {
                                        loadWorkers();
                                    }
                                    Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                                } catch (Exception e) {}
                            },
                            error -> {}) {
                        @Override
                        protected java.util.Map<String, String> getParams() {
                            java.util.Map<String, String> params = new java.util.HashMap<>();
                            params.put("action", "delete_worker");
                            params.put("shop_id", String.valueOf(session.getShopId()));
                            params.put("worker_db_id", String.valueOf(dbId));
                            return params;
                        }
                    };
                    VolleySingleton.getInstance(this).addToRequestQueue(request);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            return new VH(LayoutInflater.from(parent.getContext()).inflate(R.layout.item_owner_worker, parent, false));
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject worker = displayList.get(position);
                h.tvName.setText(worker.getString("name"));
                h.tvStatus.setText("ID: " + worker.getString("worker_id") + " | " + worker.optString("status", "Available"));
                
                h.btnCall.setOnClickListener(v -> {
                    Intent intent = new Intent(Intent.ACTION_DIAL, Uri.parse("tel:" + worker.optString("phone")));
                    startActivity(intent);
                });
                
                h.btnTrack.setOnClickListener(v -> {
                    Intent intent = new Intent(DeliveryStaffActivity.this, com.SIMATS.roadapp.customer.TrackingActivity.class);
                    intent.putExtra("worker_id_direct", worker.optInt("id"));
                    intent.putExtra("is_owner_view", true);
                    startActivity(intent);
                });

                h.btnMore.setOnClickListener(v -> {
                    PopupMenu popup = new PopupMenu(DeliveryStaffActivity.this, v);
                    popup.getMenu().add("Edit");
                    popup.getMenu().add("Delete");
                    popup.setOnMenuItemClickListener(item -> {
                        if (item.getTitle().equals("Edit")) showEditDialog(worker);
                        else deleteWorker(worker.optInt("id"));
                        return true;
                    });
                    popup.show();
                });

            } catch (Exception e) {}
        }

        @Override
        public int getItemCount() { return displayList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvStatus;
            ImageView btnCall, btnTrack, btnMore;
            VH(View v) {
                super(v);
                tvName = v.findViewById(R.id.tvWorkerName);
                tvStatus = v.findViewById(R.id.tvWorkerStatus);
                btnCall = v.findViewById(R.id.btnCall);
                btnTrack = v.findViewById(R.id.btnTrack);
                btnMore = v.findViewById(R.id.btnMore);
            }
        }
    }
}

