package com.SIMATS.roadapp;

import android.content.Intent;
import android.os.Bundle;
import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.auth.AdminLoginActivity;
import com.SIMATS.roadapp.auth.CustomerLoginActivity;
import com.SIMATS.roadapp.auth.OwnerLoginActivity;
import com.SIMATS.roadapp.auth.WorkerLoginActivity;
import com.SIMATS.roadapp.admin.AdminDashboardActivity;
import com.SIMATS.roadapp.customer.CustomerDashboardActivity;
import com.SIMATS.roadapp.owner.OwnerDashboardActivity;
import com.SIMATS.roadapp.worker.WorkerDashboardActivity;

public class RoleSelectionActivity extends AppCompatActivity {
    private SessionManager session;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        session = new SessionManager(this);

        setContentView(R.layout.activity_role_selection);

        findViewById(R.id.cardCustomer).setOnClickListener(v ->
                startActivity(new Intent(this, CustomerLoginActivity.class)));

        findViewById(R.id.cardMechanicOwner).setOnClickListener(v -> {
            Intent intent = new Intent(this, OwnerLoginActivity.class);
            intent.putExtra("shop_type", "mechanic");
            startActivity(intent);
        });

        findViewById(R.id.cardSpareOwner).setOnClickListener(v -> {
            Intent intent = new Intent(this, OwnerLoginActivity.class);
            intent.putExtra("shop_type", "spare_parts");
            startActivity(intent);
        });

        findViewById(R.id.cardWorker).setOnClickListener(v ->
                startActivity(new Intent(this, WorkerLoginActivity.class)));

        findViewById(R.id.cardAdmin).setOnClickListener(v ->
                startActivity(new Intent(this, AdminLoginActivity.class)));
    }

    private void redirectToDashboard() {
        Intent intent;
        switch (session.getUserType()) {
            case "customer":
                intent = new Intent(this, CustomerDashboardActivity.class);
                break;
            case "owner":
                intent = new Intent(this, OwnerDashboardActivity.class);
                break;
            case "worker":
                intent = new Intent(this, WorkerDashboardActivity.class);
                break;
            case "admin":
                intent = new Intent(this, AdminDashboardActivity.class);
                break;
            default:
                return;
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}
