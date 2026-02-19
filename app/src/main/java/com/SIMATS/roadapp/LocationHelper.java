package com.SIMATS.roadapp;

import android.Manifest;
import android.annotation.SuppressLint;
import android.app.Activity;
import android.content.Context;
import android.content.pm.PackageManager;
import android.location.Address;
import android.location.Geocoder;
import android.location.Location;
import android.os.Looper;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;

import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;

import java.io.IOException;
import java.util.List;
import java.util.Locale;

public class LocationHelper {
    public static final int LOCATION_PERMISSION_REQUEST = 1001;
    private FusedLocationProviderClient fusedClient;
    private LocationCallback locationCallback;
    private Context context;

    public interface LocationListener {
        void onLocationReceived(double latitude, double longitude, String address);
        void onLocationError(String error);
    }

    public LocationHelper(Context context) {
        this.context = context;
        fusedClient = com.google.android.gms.location.LocationServices.getFusedLocationProviderClient(context);
    }

    public boolean hasLocationPermission() {
        return ActivityCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    public void requestPermission(Activity activity) {
        ActivityCompat.requestPermissions(activity,
                new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                LOCATION_PERMISSION_REQUEST);
    }

    public void getCurrentLocation(LocationListener listener) {
        if (!hasLocationPermission()) {
            listener.onLocationError("Location permission not granted");
            return;
        }
        try {
            fusedClient.getLastLocation().addOnSuccessListener(location -> {
                if (location != null) {
                    String address = getAddressFromLocation(location.getLatitude(), location.getLongitude());
                    listener.onLocationReceived(location.getLatitude(), location.getLongitude(), address);
                } else {
                    requestSingleUpdate(listener);
                }
            }).addOnFailureListener(e -> listener.onLocationError(e.getMessage()));
        } catch (SecurityException e) {
            listener.onLocationError(e.getMessage());
        }
    }

    private void requestSingleUpdate(LocationListener listener) {
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 5000)
                .setWaitForAccurateLocation(false)
                .setMinUpdateIntervalMillis(2000)
                .setMaxUpdates(1)
                .build();
        try {
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    Location loc = locationResult.getLastLocation();
                    if (loc != null) {
                        String address = getAddressFromLocation(loc.getLatitude(), loc.getLongitude());
                        listener.onLocationReceived(loc.getLatitude(), loc.getLongitude(), address);
                    }
                    stopLocationUpdates();
                }
            };
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
        } catch (SecurityException e) {
            listener.onLocationError(e.getMessage());
        }
    }

    public void startContinuousUpdates(LocationListener listener, long intervalMs) {
        LocationRequest request = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, intervalMs)
                .setMinUpdateIntervalMillis(intervalMs / 2)
                .build();
        try {
            locationCallback = new LocationCallback() {
                @Override
                public void onLocationResult(@NonNull LocationResult locationResult) {
                    Location loc = locationResult.getLastLocation();
                    if (loc != null) {
                        String address = getAddressFromLocation(loc.getLatitude(), loc.getLongitude());
                        listener.onLocationReceived(loc.getLatitude(), loc.getLongitude(), address);
                    }
                }
            };
            fusedClient.requestLocationUpdates(request, locationCallback, Looper.getMainLooper());
        } catch (SecurityException e) {
            listener.onLocationError(e.getMessage());
        }
    }

    public void stopLocationUpdates() {
        if (locationCallback != null) {
            fusedClient.removeLocationUpdates(locationCallback);
        }
    }

    @SuppressLint("NewApi")
    public String getAddressFromLocation(double lat, double lng) {
        Geocoder geocoder = new Geocoder(context, Locale.getDefault());
        if (android.os.Build.VERSION.SDK_INT >= 33) {
            geocoder.getFromLocation(lat, lng, 1, new Geocoder.GeocodeListener() {
                @Override
                public void onGeocode(List<Address> addresses) {
                    // Async version results can't be returned synchronously
                    // For now we keep legacy for sync return if needed, 
                    // or just suppress if the user wants clean logs.
                }
            });
        }
        
        try {
            @SuppressWarnings("deprecation")
            List<Address> addresses = geocoder.getFromLocation(lat, lng, 1);
            if (addresses != null && !addresses.isEmpty()) {
                Address addr = addresses.get(0);
                StringBuilder sb = new StringBuilder();
                if (addr.getSubLocality() != null) sb.append(addr.getSubLocality()).append(", ");
                if (addr.getLocality() != null) sb.append(addr.getLocality());
                return sb.toString();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
        return "Search location...";
    }
}
