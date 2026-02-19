package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class ShopDetailsActivity extends AppCompatActivity {

    private String shopName, ownerName, phone, address;
    private double latitude, longitude;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shop_details);

        // Get data from intent
        shopName = getIntent().getStringExtra("shop_name");
        ownerName = getIntent().getStringExtra("owner_name");
        phone = getIntent().getStringExtra("phone");
        address = getIntent().getStringExtra("address");
        latitude = getIntent().getDoubleExtra("latitude", 0);
        longitude = getIntent().getDoubleExtra("longitude", 0);

        // Bind views
        TextView tvShopName = findViewById(R.id.tvShopName);
        TextView tvOwnerName = findViewById(R.id.tvOwnerName);
        TextView tvPhone = findViewById(R.id.tvPhone);
        TextView tvAddress = findViewById(R.id.tvAddress);

        tvShopName.setText(shopName != null ? shopName : "Unknown Shop");
        tvOwnerName.setText("Owner: " + (ownerName != null ? ownerName : "Unknown")); // Simple check
        tvPhone.setText(phone != null ? phone : "No Phone");
        tvAddress.setText(address != null ? address : "No Address");

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        // Call button
        findViewById(R.id.btnCall).setOnClickListener(v -> {
            if (phone != null && !phone.isEmpty()) {
                Intent intent = new Intent(Intent.ACTION_DIAL);
                intent.setData(Uri.parse("tel:" + phone));
                startActivity(intent);
            } else {
                Toast.makeText(this, "Phone number not available", Toast.LENGTH_SHORT).show();
            }
        });

        // Navigate button
        findViewById(R.id.btnNavigate).setOnClickListener(v -> {
            if (latitude != 0 && longitude != 0) {
                Uri gmmIntentUri = Uri.parse("google.navigation:q=" + latitude + "," + longitude);
                Intent mapIntent = new Intent(Intent.ACTION_VIEW, gmmIntentUri);
                mapIntent.setPackage("com.google.android.apps.maps");
                if (mapIntent.resolveActivity(getPackageManager()) != null) {
                    startActivity(mapIntent);
                } else {
                    // Fallback if Maps app is not installed - open in browser
                     Uri browserUri = Uri.parse("https://www.google.com/maps/dir/?api=1&destination=" + latitude + "," + longitude);
                     Intent browserIntent = new Intent(Intent.ACTION_VIEW, browserUri);
                     startActivity(browserIntent);
                }
            } else {
                Toast.makeText(this, "Location not available", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
