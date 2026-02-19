package com.SIMATS.roadapp;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_splash);

        // Professional delay for splash screen
        new Handler(Looper.getMainLooper()).postDelayed(() -> {
            SessionManager session = new SessionManager(SplashActivity.this);
            if (session.isLoggedIn()) {
                redirectToDashboard(session);
            } else {
                startActivity(new Intent(SplashActivity.this, RoleSelectionActivity.class));
                finish();
            }
        }, 2000); // 2 seconds
    }

    private void redirectToDashboard(SessionManager session) {
        Intent intent;
        switch (session.getUserType()) {
            case "customer": intent = new Intent(this, com.SIMATS.roadapp.customer.CustomerDashboardActivity.class); break;
            case "owner": intent = new Intent(this, com.SIMATS.roadapp.owner.OwnerDashboardActivity.class); break;
            case "worker": intent = new Intent(this, com.SIMATS.roadapp.worker.WorkerDashboardActivity.class); break;
            case "admin": intent = new Intent(this, com.SIMATS.roadapp.admin.AdminDashboardActivity.class); break;
            default: intent = new Intent(this, RoleSelectionActivity.class); break;
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }
}

