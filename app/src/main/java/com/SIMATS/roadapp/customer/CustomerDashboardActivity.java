package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.SIMATS.roadapp.RoleSelectionActivity;
import com.SIMATS.roadapp.SessionManager;

public class CustomerDashboardActivity extends AppCompatActivity {
    private SessionManager session;
    private LocationHelper locationHelper;
    
    private final androidx.activity.result.ActivityResultLauncher<String> requestPermissionLauncher =
        registerForActivityResult(new androidx.activity.result.contract.ActivityResultContracts.RequestPermission(), isGranted -> {
            if (isGranted) {
                recreate();
            }
        });

    private final android.os.Handler refreshHandler = new android.os.Handler(android.os.Looper.getMainLooper());
    private final Runnable refreshRunnable = new Runnable() {
        @Override
        public void run() {
            updateDashboard();
            refreshHandler.postDelayed(this, 30000); // 30 seconds
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_customer_dashboard);

        session = new SessionManager(this);
        locationHelper = new LocationHelper(this);

        // Greeting
        TextView tvGreeting = findViewById(R.id.tvGreeting);
        tvGreeting.setText("Hello, " + session.getUserName() + " \uD83D\uDC4B");

        // Get location
        TextView tvLocation = findViewById(R.id.tvLocation);
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double latitude, double longitude, String address) {
                    tvLocation.setText(address);
                }

                @Override
                public void onLocationError(String error) {
                    tvLocation.setText("Location unavailable");
                }
            });
        } else {
            requestPermissionLauncher.launch(android.Manifest.permission.ACCESS_FINE_LOCATION);
        }



        // Emergency button
        findViewById(R.id.btnEmergency).setOnClickListener(v -> showEmergencyOptions());

        // Service cards
        findViewById(R.id.cardMechanic).setOnClickListener(v -> {
            showVehicleTypeDialog(vehicleType -> {
                Intent intent = new Intent(this, LocationSelectionActivity.class);
                intent.putExtra("service_type", "mechanic");
                intent.putExtra("vehicle_type", vehicleType);
                startActivity(intent);
            });
        });

        findViewById(R.id.cardSpares).setOnClickListener(v -> {
            showVehicleTypeDialog(vehicleType -> {
                Intent intent = new Intent(this, LocationSelectionActivity.class);
                intent.putExtra("service_type", "spare_parts");
                intent.putExtra("vehicle_type", vehicleType);
                startActivity(intent);
            });
        });

        // Common problems
        findViewById(R.id.btnPuncture).setOnClickListener(v -> openCommonProblem("puncture"));
        findViewById(R.id.btnBattery).setOnClickListener(v -> openCommonProblem("battery"));
        findViewById(R.id.btnTowing).setOnClickListener(v -> openCommonProblem("towing"));

        // View all bookings
        findViewById(R.id.tvViewAll).setOnClickListener(v ->
                startActivity(new Intent(this, OrderHistoryActivity.class)));

        // Profile Button (Header)
        findViewById(R.id.btnProfile).setOnClickListener(v -> showProfileDialog());
    }

    private void updateDashboard() {
        // Refresh location or status if needed
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double lat, double lng, String addr) {
                    ((TextView) findViewById(R.id.tvLocation)).setText(addr);
                }
                @Override public void onLocationError(String e) {}
            });
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        refreshHandler.post(refreshRunnable);
    }

    @Override
    protected void onPause() {
        super.onPause();
        refreshHandler.removeCallbacks(refreshRunnable);
    }

    private void openCommonProblem(String type) {
        switch (type) {
            case "puncture":
                // Puncture: ask vehicle type, then find nearby puncture experts
                showVehicleTypeDialog(vehicleType -> {
                    Intent intent = new Intent(this, NearbyWorkersActivity.class);
                    intent.putExtra("worker_type", "puncture_expert");
                    intent.putExtra("problem_type", "puncture");
                    intent.putExtra("vehicle_type", vehicleType);
                    startActivity(intent);
                });
                break;
            case "battery":
                // Battery: go directly to nearby battery technicians (then show shop/details + payment)
                Intent batteryIntent = new Intent(this, NearbyWorkersActivity.class);
                batteryIntent.putExtra("worker_type", "battery_technician");
                batteryIntent.putExtra("problem_type", "battery");
                startActivity(batteryIntent);
                break;
            case "towing":
                // Towing: go directly to nearby towing drivers (confirm booking)
                Intent towingIntent = new Intent(this, NearbyWorkersActivity.class);
                towingIntent.putExtra("worker_type", "towing_driver");
                towingIntent.putExtra("problem_type", "towing");
                startActivity(towingIntent);
                break;
        }
    }

    private void showVehicleTypeDialog(VehicleSelectionCallback callback) {
        androidx.appcompat.app.AlertDialog.Builder builder = new androidx.appcompat.app.AlertDialog.Builder(this);
        builder.setTitle("Select Vehicle Type");
        
        String[] options = {"2 Wheeler", "4 Wheeler"};
        builder.setItems(options, (dialog, which) -> {
            String vehicleType = which == 0 ? "2_wheeler" : "4_wheeler";
            callback.onVehicleSelected(vehicleType);
        });
        
        builder.setNegativeButton("Cancel", null);
        builder.show();
    }

    interface VehicleSelectionCallback {
        void onVehicleSelected(String vehicleType);
    }

    private void showEmergencyOptions() {
        String[] options = {"Call Police (100)", "Call Ambulance (108)", "Call Fire Station (103)", "Request Roadside Assistance"};
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Emergency Help Needed?")
                .setItems(options, (dialog, which) -> {
                    String number = "";
                    switch (which) {
                        case 0: number = "100"; break;
                        case 1: number = "108"; break;
                        case 2: number = "103"; break;
                        case 3:
                            showVehicleTypeDialog(vehicleType -> {
                                Intent intent = new Intent(this, RequestAssistanceActivity.class);
                                intent.putExtra("vehicle_type", vehicleType);
                                intent.putExtra("is_emergency", true);
                                startActivity(intent);
                            });
                            return;
                    }
                    if (!number.isEmpty()) {
                        Intent intent = new Intent(Intent.ACTION_DIAL);
                        intent.setData(android.net.Uri.parse("tel:" + number));
                        startActivity(intent);
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showProfileDialog() {
        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Profile")
                .setMessage("Name: " + session.getUserName() + "\nPhone: " + session.getUserPhone())
                .setPositiveButton("OK", null)
                .setNeutralButton("Settings", (d, w) -> {
                    // Placeholder for Settings if needed, or just toast for now
                    Toast.makeText(this, "Settings coming soon", Toast.LENGTH_SHORT).show();
                })
                .setNegativeButton("Logout", (d, w) -> {
                    session.logout();
                    Intent intent = new Intent(this, RoleSelectionActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                })
                .show();
    }
}
