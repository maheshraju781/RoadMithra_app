package com.SIMATS.roadapp.admin;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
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
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ManageWorkersActivity extends AppCompatActivity {
    private RecyclerView recyclerView;
    private WorkerAdapter adapter;
    private List<JSONObject> workerList = new ArrayList<>();
    private List<JSONObject> shopList   = new ArrayList<>();
    private String filterStatus = "all";
    private String filterType   = "all";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);

        if (getIntent().hasExtra("filter")) filterStatus = getIntent().getStringExtra("filter");
        if (getIntent().hasExtra("type"))   filterType   = getIntent().getStringExtra("type");

        TextView tvTitle = findViewById(R.id.tvTitle);
        String title = filterStatus.equals("pending") ? "Pending" : "Manage";
        if (!filterType.equals("all")) {
            title += " " + (filterType.equals("mechanic") ? "Mechanics" : "Delivery Staff");
        } else {
            title += " Workers";
        }
        tvTitle.setText(title);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
        findViewById(R.id.layoutCheckout).setVisibility(View.GONE);
        findViewById(R.id.etSearch).setVisibility(View.GONE);

        recyclerView = findViewById(R.id.rvItems);
        recyclerView.setLayoutManager(new LinearLayoutManager(this));
        adapter = new WorkerAdapter();
        recyclerView.setAdapter(adapter);

        loadShops(); // Load shops first, then load workers
    }

    /** Fetch all approved shops so admin can assign workers */
    private void loadShops() {
        String url = AppConfig.BASE_URL + "worker/get_shops.php";
        StringRequest req = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray arr = json.getJSONObject("data").getJSONArray("shops");
                            shopList.clear();
                            for (int i = 0; i < arr.length(); i++) shopList.add(arr.getJSONObject(i));
                        }
                    } catch (Exception e) { e.printStackTrace(); }
                    loadWorkers(); // Load workers after shops are ready
                },
                error -> loadWorkers());
        VolleySingleton.getInstance(this).addToRequestQueue(req);
    }

    private void loadWorkers() {
        String url = AppConfig.ADMIN_API + "?action=get_workers&status=" + filterStatus + "&type=" + filterType;
        findViewById(R.id.progressBar).setVisibility(View.VISIBLE);

        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    findViewById(R.id.progressBar).setVisibility(View.GONE);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONArray array = json.getJSONObject("data").getJSONArray("workers");
                            workerList.clear();
                            for (int i = 0; i < array.length(); i++) {
                                workerList.add(array.getJSONObject(i));
                            }
                            findViewById(R.id.tvEmpty).setVisibility(workerList.isEmpty() ? View.VISIBLE : View.GONE);
                            adapter.notifyDataSetChanged();
                        }
                    } catch (Exception e) {
                        android.util.Log.e("ADMIN_WORKER", "Parse error in loadWorkers", e);
                    }
                },
                error -> {
                    findViewById(R.id.progressBar).setVisibility(View.GONE);
                    Toast.makeText(this, "Network Error", Toast.LENGTH_SHORT).show();
                });
        request.setShouldCache(false); // Force fresh data
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    /** Approve a worker, optionally assigning them to a specific shop */
    private void showApproveDialog(int workerId, String workerName, int currentShopId) {
        if (shopList.isEmpty()) {
            // No shops loaded — just approve without shop assignment
            handleWorkerAction(workerId, "approve_worker", 0);
            return;
        }

        // Build shop names array for spinner
        List<String> shopNames = new ArrayList<>();
        List<Integer> shopIds  = new ArrayList<>();
        shopNames.add("-- Keep current shop --");
        shopIds.add(0);
        for (JSONObject s : shopList) {
            try {
                shopNames.add(s.getString("shop_name") + " (" + s.getString("shop_type") + ")");
                shopIds.add(s.getInt("id"));
            } catch (Exception ignored) {}
        }

        // Set current index if worker already has a shop
        int currentIndex = 0;
        if (currentShopId > 0) {
            for (int i = 0; i < shopIds.size(); i++) {
                if (shopIds.get(i) == currentShopId) { currentIndex = i; break; }
            }
        }

        View dialogView = getLayoutInflater().inflate(android.R.layout.select_dialog_item, null);
        Spinner spinner = new Spinner(this);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, shopNames);
        spinner.setAdapter(adapter);
        spinner.setSelection(currentIndex);

        new AlertDialog.Builder(this)
                .setTitle("Approve: " + workerName)
                .setMessage("Assign to a shop (optional):")
                .setView(spinner)
                .setPositiveButton("Approve", (d, w) -> {
                    int selectedShopId = shopIds.get(spinner.getSelectedItemPosition());
                    handleWorkerAction(workerId, "approve_worker", selectedShopId);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void handleWorkerAction(int workerId, String action, int shopId) {
        android.util.Log.d("ADMIN_WORKER", "handleWorkerAction: id=" + workerId + " action=" + action + " shopId=" + shopId);
        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.ADMIN_API,
                response -> {
                    android.util.Log.d("ADMIN_WORKER", "Response: " + response);
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            Toast.makeText(this, json.optString("message", "Action successful"), Toast.LENGTH_SHORT).show();
                            loadWorkers();
                        } else {
                            Toast.makeText(this, "Error: " + json.optString("message", "Operation failed"), Toast.LENGTH_LONG).show();
                        }
                    } catch (Exception e) {
                        android.util.Log.e("ADMIN_WORKER", "Parse error: " + e.getMessage() + " raw: " + response);
                        Toast.makeText(this, "Parse Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                }, error -> {
                    android.util.Log.e("ADMIN_WORKER", "Network error: " + (error != null ? error.toString() : "null"));
                    if (error != null && error.networkResponse != null) {
                        android.util.Log.e("ADMIN_WORKER", "Status: " + error.networkResponse.statusCode);
                    }
                    Toast.makeText(this, "Network error: " + (error != null ? error.getMessage() : "unknown"), Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", action);
                params.put("worker_id", String.valueOf(workerId));
                if (shopId > 0) params.put("shop_id", String.valueOf(shopId));
                android.util.Log.d("ADMIN_WORKER", "Sending params: " + params.toString());
                return params;
            }

            @Override
            public String getBodyContentType() {
                return "application/x-www-form-urlencoded; charset=UTF-8";
            }
        };
        request.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                10000, 0, 1.0f));
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    /** Dedicated method to delete a worker - used by reject button */
    private void deleteWorker(int workerId, String workerName) {
        android.util.Log.d("ADMIN_WORKER", "deleteWorker called for id=" + workerId + " name=" + workerName);
        Toast.makeText(this, "Removing " + workerName + "...", Toast.LENGTH_SHORT).show();

        StringRequest request = new StringRequest(Request.Method.POST, AppConfig.ADMIN_API,
                response -> {
                    android.util.Log.d("ADMIN_WORKER", "Delete response: " + response);
                    try {
                        JSONObject json = new JSONObject(response);
                        Toast.makeText(this, json.optString("message", "Done"), Toast.LENGTH_SHORT).show();
                        if (json.optBoolean("success", false)) {
                            // Remove from local list immediately
                            int removedIndex = -1;
                            for (int i = 0; i < workerList.size(); i++) {
                                if (workerList.get(i).optInt("id", -1) == workerId) {
                                    removedIndex = i;
                                    break;
                                }
                            }

                            if (removedIndex != -1) {
                                workerList.remove(removedIndex);
                                adapter.notifyItemRemoved(removedIndex);
                                // IMPORTANT: notify range changed so positions are recalculated
                                adapter.notifyItemRangeChanged(removedIndex, workerList.size());
                            }
                            
                            if (workerList.isEmpty()) {
                                findViewById(R.id.tvEmpty).setVisibility(View.VISIBLE);
                            }
                        }
                    } catch (Exception e) {
                        android.util.Log.e("ADMIN_WORKER", "Delete parse error", e);
                        Toast.makeText(this, "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        loadWorkers(); // fallback: reload
                    }
                }, error -> {
                    android.util.Log.e("ADMIN_WORKER", "Delete network error", error);
                    Toast.makeText(this, "Network error during delete", Toast.LENGTH_SHORT).show();
                }) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("action", "reject_worker");
                params.put("worker_id", String.valueOf(workerId));
                android.util.Log.d("ADMIN_WORKER", "Delete params: " + params);
                return params;
            }

            @Override
            public String getBodyContentType() {
                return "application/x-www-form-urlencoded; charset=UTF-8";
            }
        };
        request.setRetryPolicy(new com.android.volley.DefaultRetryPolicy(
                10000, 0, 1.0f));
        VolleySingleton.getInstance(this).addToRequestQueue(request);
    }

    class WorkerAdapter extends RecyclerView.Adapter<WorkerAdapter.VH> {
        @NonNull
        @Override
        public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
            View v = LayoutInflater.from(parent.getContext()).inflate(R.layout.item_admin_worker, parent, false);
            return new VH(v);
        }

        @Override
        public void onBindViewHolder(@NonNull VH h, int position) {
            try {
                JSONObject worker = workerList.get(position);
                int id = worker.getInt("id");
                int shopId = worker.optInt("shop_id", 0);

                h.tvName.setText(worker.getString("name"));

                // Show: WorkerID | Phone | Shop
                String shopName = worker.optString("shop_name", "Independent");
                String details  = worker.optString("worker_id", "") + " | " + worker.optString("phone", "")
                                + "\nShop: " + shopName;
                h.tvDetails.setText(details);
                h.tvType.setText(worker.getString("type").toUpperCase());

                boolean isApproved = worker.getInt("is_approved") == 1;
                h.tvStatus.setText(isApproved ? "APPROVED" : "PENDING");
                h.tvStatus.setTextColor(isApproved ?
                    h.itemView.getContext().getResources().getColor(R.color.colorGreen) :
                    h.itemView.getContext().getResources().getColor(R.color.colorAccent));

                if (isApproved) {
                    if (shopId > 0) {
                        h.btnApprove.setText("Change Shop");
                    } else {
                        h.btnApprove.setText("Assign Shop");
                    }
                    h.btnApprove.setVisibility(View.VISIBLE);
                    h.btnReject.setText("Remove");
                    h.btnReject.setVisibility(View.VISIBLE);
                } else {
                    h.btnApprove.setText("Approve");
                    h.btnApprove.setVisibility(View.VISIBLE);
                    h.btnReject.setText("Reject");
                    h.btnReject.setVisibility(View.VISIBLE);
                }

                h.btnApprove.setOnClickListener(v ->
                        showApproveDialog(id, worker.optString("name", "Worker"), shopId));
                h.btnReject.setOnClickListener(v -> {
                    final int wId = id;
                    final String wName = worker.optString("name", "Worker");
                    android.util.Log.d("ADMIN_WORKER", "Reject button clicked for id=" + wId);
                    deleteWorker(wId, wName);
                });

            } catch (Exception e) { e.printStackTrace(); }
        }

        @Override
        public int getItemCount() { return workerList.size(); }

        class VH extends RecyclerView.ViewHolder {
            TextView tvName, tvDetails, tvType, tvStatus;
            Button btnApprove, btnReject;

            VH(View v) {
                super(v);
                tvName    = v.findViewById(R.id.tvWorkerName);
                tvDetails = v.findViewById(R.id.tvWorkerDetails);
                tvType    = v.findViewById(R.id.tvWorkerType);
                tvStatus  = v.findViewById(R.id.tvStatus);
                btnApprove = v.findViewById(R.id.btnApprove);
                btnReject  = v.findViewById(R.id.btnReject);
            }
        }
    }
}
