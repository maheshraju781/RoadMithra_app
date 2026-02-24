package com.SIMATS.roadapp.admin;

import android.content.Intent;
import android.os.Bundle;
import android.widget.*;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.network.AppConfig;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.RoleSelectionActivity;
import com.SIMATS.roadapp.SessionManager;
import com.android.volley.Request;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import org.json.JSONObject;

public class AdminDashboardActivity extends AppCompatActivity {
    private TextView tvMechanicOwners, tvSparePartOwners, tvPending, tvCustomers, tvOrders, tvCommonShopsCount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_admin_dashboard);

        SessionManager session = new SessionManager(this);
        ((TextView) findViewById(R.id.tvAdminName)).setText("Admin: " + session.getUserName());

        tvMechanicOwners = findViewById(R.id.tvMechanicOwners);
        tvSparePartOwners = findViewById(R.id.tvSparePartOwners);
        tvPending = findViewById(R.id.tvPending);
        tvCustomers = findViewById(R.id.tvCustomers);
        tvOrders = findViewById(R.id.tvOrders);
        tvCommonShopsCount = findViewById(R.id.tvCommonShopsCount);

        findViewById(R.id.cardCommonShopsStat).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageCommonShopsActivity.class);
            intent.putExtra("filter", "approved");
            startActivity(intent);
        });

        findViewById(R.id.cardMechanicOwners).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageOwnersActivity.class);
            intent.putExtra("type", "mechanic");
            intent.putExtra("filter", "all");
            startActivity(intent);
        });

        findViewById(R.id.cardSparePartOwners).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageOwnersActivity.class);
            intent.putExtra("type", "spare_parts");
            intent.putExtra("filter", "all");
            startActivity(intent);
        });

        findViewById(R.id.cardPending).setOnClickListener(v -> {
            new AlertDialog.Builder(this)
                .setTitle("Pending Approvals")
                .setItems(new String[]{"Mechanic Owners", "Spare Part Owners", "Standard Workers", "Common Problem Shops"}, (dialog, which) -> {
                    Intent intent;
                    if (which == 0) {
                        intent = new Intent(this, ManageOwnersActivity.class);
                        intent.putExtra("filter", "pending");
                        intent.putExtra("type", "mechanic");
                        startActivity(intent);
                    } else if (which == 1) {
                        intent = new Intent(this, ManageOwnersActivity.class);
                        intent.putExtra("filter", "pending");
                        intent.putExtra("type", "spare_parts");
                        startActivity(intent);
                    } else if (which == 2) {
                        intent = new Intent(this, ManageWorkersActivity.class);
                        intent.putExtra("filter", "pending");
                        startActivity(intent);
                    } else {
                        intent = new Intent(this, ManageCommonShopsActivity.class);
                        intent.putExtra("filter", "pending");
                        startActivity(intent);
                    }
                })
                .show();
        });

        findViewById(R.id.cardCustomers).setOnClickListener(v ->
                startActivity(new Intent(this, ManageCustomersActivity.class)));

        findViewById(R.id.cardOrders).setOnClickListener(v ->
                startActivity(new Intent(this, ManageOrdersActivity.class)));

        findViewById(R.id.cardManageMechanicOwners).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageOwnersActivity.class);
            intent.putExtra("type", "mechanic");
            startActivity(intent);
        });

        findViewById(R.id.cardManageSpareOwners).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageOwnersActivity.class);
            intent.putExtra("type", "spare_parts");
            startActivity(intent);
        });

        findViewById(R.id.cardManageWorkers).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageWorkersActivity.class);
            intent.putExtra("filter", "approved");
            startActivity(intent);
        });

        findViewById(R.id.cardManageCommonShops).setOnClickListener(v -> {
            Intent intent = new Intent(this, ManageCommonShopsActivity.class);
            intent.putExtra("filter", "all");
            startActivity(intent);
        });

        findViewById(R.id.btnLogout).setOnClickListener(v -> {
            session.logout();
            Intent intent = new Intent(this, RoleSelectionActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        loadStats();
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadStats();
    }

    private void loadStats() {
        String url = AppConfig.ADMIN_API + "?action=get_stats";
        StringRequest request = new StringRequest(Request.Method.GET, url,
                response -> {
                    try {
                        JSONObject json = new JSONObject(response);
                        if (json.getBoolean("success")) {
                            JSONObject data = json.getJSONObject("data");
                            tvMechanicOwners.setText(String.valueOf(data.optInt("mechanic_owners", 0)));
                            tvSparePartOwners.setText(String.valueOf(data.optInt("spare_parts_owners", 0)));
                            tvPending.setText(String.valueOf(data.optInt("pending_approvals", 0)));
                            tvCustomers.setText(String.valueOf(data.optInt("total_customers", 0)));
                            tvOrders.setText(String.valueOf(data.optInt("total_orders", 0)));
                            tvCommonShopsCount.setText(String.valueOf(data.optInt("common_problem_workers", 0)));
                        } else {
                            Toast.makeText(this, json.getString("message"), Toast.LENGTH_SHORT).show();
                        }
                    } catch (Exception e) {
                        Toast.makeText(this, "JSON Error: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Toast.makeText(this, "Network Error: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                });
        com.SIMATS.roadapp.network.VolleySingleton.getInstance(this).addToRequestQueue(request);
    }
}
