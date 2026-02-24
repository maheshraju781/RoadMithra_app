package com.SIMATS.roadapp.customer;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.SIMATS.roadapp.LocationHelper;
import com.SIMATS.roadapp.R;

import org.osmdroid.api.IMapController;
import org.osmdroid.config.Configuration;
import org.osmdroid.events.DelayedMapListener;
import org.osmdroid.events.MapListener;
import org.osmdroid.events.ScrollEvent;
import org.osmdroid.events.ZoomEvent;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;

public class LocationSelectionActivity extends AppCompatActivity {

    private EditText etAddress;
    private LocationHelper locationHelper;
    private MapView map;
    private IMapController mapController;
    private double lat = 0, lng = 0;
    private String serviceType;
    private String vehicleType;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        
        // OSMDroid configuration
        Configuration.getInstance().load(this, PreferenceManager.getDefaultSharedPreferences(this));
        setContentView(R.layout.activity_location_selection);

        serviceType = getIntent().getStringExtra("service_type");
        vehicleType = getIntent().getStringExtra("vehicle_type");

        etAddress = findViewById(R.id.etAddress);
        locationHelper = new LocationHelper(this);

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        map = findViewById(R.id.map);
        map.setTileSource(TileSourceFactory.MAPNIK);
        map.setMultiTouchControls(true);
        mapController = map.getController();
        mapController.setZoom(15.0);

        findViewById(R.id.btnCurrentLocation).setOnClickListener(v -> fetchCurrentLocation());

        etAddress.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                searchLocation(v.getText().toString());
                return true;
            }
            return false;
        });
        
        findViewById(R.id.btnSearchAddress).setOnClickListener(v -> searchLocation(etAddress.getText().toString()));

        findViewById(R.id.btnConfirmLocation).setOnClickListener(v -> {
            String address = etAddress.getText().toString().trim();
            if (address.isEmpty() || lat == 0 || lng == 0) {
                Toast.makeText(this, "Please select a location on the map", Toast.LENGTH_SHORT).show();
                return;
            }
            navigateToShops(address);
        });

        // Set listener for map drag (camera movement) using DelayedMapListener to avoid too many updates
        map.addMapListener(new DelayedMapListener(new MapListener() {
            @Override
            public boolean onScroll(ScrollEvent event) {
                updatePositionFromMap();
                return true;
            }

            @Override
            public boolean onZoom(ZoomEvent event) {
                updatePositionFromMap();
                return true;
            }
        }, 500));

        // Initial location
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fetchCurrentLocation();
        } else {
             locationHelper.requestPermission(this);
        }
    }

    private void updatePositionFromMap() {
        GeoPoint center = (GeoPoint) map.getMapCenter();
        lat = center.getLatitude();
        lng = center.getLongitude();
        
        if (!etAddress.hasFocus()) {
            updateAddressFromLocation(lat, lng);
        }
    }

    private void searchLocation(String query) {
        if (query == null || query.isEmpty()) return;
        
        Toast.makeText(this, "Searching...", Toast.LENGTH_SHORT).show();
        new Thread(() -> {
            try {
                android.location.Geocoder geocoder = new android.location.Geocoder(this, java.util.Locale.getDefault());
                java.util.List<android.location.Address> addresses = geocoder.getFromLocationName(query, 1);
                if (addresses != null && !addresses.isEmpty()) {
                    android.location.Address addr = addresses.get(0);
                    lat = addr.getLatitude();
                    lng = addr.getLongitude();
                    
                    runOnUiThread(() -> {
                        GeoPoint pos = new GeoPoint(lat, lng);
                        mapController.animateTo(pos);
                    });
                } else {
                    runOnUiThread(() -> Toast.makeText(this, "Location not found", Toast.LENGTH_SHORT).show());
                }
            } catch (Exception e) {
                runOnUiThread(() -> Toast.makeText(this, "Search error", Toast.LENGTH_SHORT).show());
            }
        }).start();
    }

    private void fetchCurrentLocation() {
        if (locationHelper.hasLocationPermission()) {
            locationHelper.getCurrentLocation(new LocationHelper.LocationListener() {
                @Override
                public void onLocationReceived(double latitude, double longitude, String address) {
                    lat = latitude;
                    lng = longitude;
                    
                    GeoPoint currentLocation = new GeoPoint(latitude, longitude);
                    mapController.animateTo(currentLocation);
                    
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
            String passedShopType = getIntent().getStringExtra("shop_type");
            intent.putExtra("shop_type", passedShopType != null ? passedShopType : "mechanic");
        } else if ("worker".equals(serviceType)) {
            intent = new Intent(this, NearbyWorkersActivity.class);
            intent.putExtra("worker_type", getIntent().getStringExtra("worker_type"));
            intent.putExtra("problem_type", getIntent().getStringExtra("problem_type"));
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
    public void onResume() {
        super.onResume();
        map.onResume();
    }

    @Override
    public void onPause() {
        super.onPause();
        map.onPause();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LocationHelper.LOCATION_PERMISSION_REQUEST) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                fetchCurrentLocation();
            } else {
                Toast.makeText(this, "Permission denied", Toast.LENGTH_SHORT).show();
            }
        }
    }
}
