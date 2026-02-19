package com.SIMATS.roadapp.customer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;

public class LocationSelectionActivity extends AppCompatActivity implements OnMapReadyCallback {

    private EditText etAddress;
    private LocationHelper locationHelper;
    private GoogleMap mMap;
    private double lat = 0, lng = 0;
    private String serviceType;
    private String vehicleType;
    private boolean isInitialLocationSet = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_location_selection);

        serviceType = getIntent().getStringExtra("service_type");
        vehicleType = getIntent().getStringExtra("vehicle_type");

        etAddress = findViewById(R.id.etAddress);
        locationHelper = new LocationHelper(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Auto-fetch in onMapReady instead, removing duplicate call here if it exists.
        findViewById(R.id.btnCurrentLocation).setOnClickListener(v -> fetchCurrentLocation());

        findViewById(R.id.btnConfirmLocation).setOnClickListener(v -> {
            String address = etAddress.getText().toString().trim();
            if (address.isEmpty() || lat == 0 || lng == 0) {
                Toast.makeText(this, "Please select a location on the map", Toast.LENGTH_SHORT).show();
                return;
            }
            navigateToShops(address);
        });

        // Initialize Map
        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        // Enable Map interactions explicitly
        mMap.getUiSettings().setZoomControlsEnabled(false);
        mMap.getUiSettings().setCompassEnabled(true);
        mMap.getUiSettings().setScrollGesturesEnabled(true);
        mMap.getUiSettings().setZoomGesturesEnabled(true);
        mMap.getUiSettings().setRotateGesturesEnabled(true);
        mMap.getUiSettings().setTiltGesturesEnabled(true);
        mMap.getUiSettings().setAllGesturesEnabled(true);

        // Check permissions and enable My Location layer
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            mMap.setMyLocationEnabled(true);
            mMap.getUiSettings().setMyLocationButtonEnabled(false); // We use our own button
            fetchCurrentLocation();
        } else {
             locationHelper.requestPermission(this);
             // Make sure gestures are enabled even if we don't have permission yet
             mMap.getUiSettings().setAllGesturesEnabled(true);
        }

        // Set listener for map drag (camera movement)
        mMap.setOnCameraIdleListener(() -> {
            LatLng center = mMap.getCameraPosition().target;
            lat = center.latitude;
            lng = center.longitude;
            updateAddressFromLocation(lat, lng);
        });
    }

    private void fetchCurrentLocation() {
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double latitude, double longitude, String address) {
                    lat = latitude;
                    lng = longitude;
                    
                    // Move map to this location
                    if (mMap != null) {
                        LatLng currentLocation = new LatLng(latitude, longitude);
                        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(currentLocation, 16f));
                    }
                    
                    etAddress.setText(address);
                }

                @Override
                public void onLocationError(String error) {
                    Toast.makeText(LocationSelectionActivity.this, error, Toast.LENGTH_SHORT).show();
                }
            });
        } else {
             locationHelper.requestPermission(this);
        }
    }

    private void updateAddressFromLocation(double latitude, double longitude) {
        new Thread(() -> {
            String address = locationHelper.getAddressFromLocation(latitude, longitude);
            runOnUiThread(() -> etAddress.setText(address));
        }).start();
    }

    private void navigateToShops(String address) {
        Intent intent;
        if ("mechanic".equals(serviceType)) {
            intent = new Intent(this, NearbyShopsActivity.class);
            
            // Check if there's a specific problem type mapped to a shop type from Dashboard
            String problemType = getIntent().getStringExtra("problem_type");
            if (problemType != null) {
                 String passedShopType = getIntent().getStringExtra("shop_type");
                 if (passedShopType != null) {
                     intent.putExtra("shop_type", passedShopType);
                 } else {
                     intent.putExtra("shop_type", "mechanic");
                 }
            } else {
                 String passedShopType = getIntent().getStringExtra("shop_type");
                 intent.putExtra("shop_type", passedShopType != null ? passedShopType : "mechanic");
            }
        } else {
            intent = new Intent(this, NearbySpareShopsActivity.class);
        }
        
        intent.putExtra("vehicle_type", vehicleType);
        intent.putExtra("latitude", lat);
        intent.putExtra("longitude", lng);
        intent.putExtra("address", address);
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                if (mMap != null) {
                    if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                        mMap.setMyLocationEnabled(true);
                    }
                }
                fetchCurrentLocation();
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
