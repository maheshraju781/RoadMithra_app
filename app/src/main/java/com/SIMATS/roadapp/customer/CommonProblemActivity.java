package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class CommonProblemActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_common_problem);

        String type = getIntent().getStringExtra("problem_type");
        TextView tvTitle = findViewById(R.id.tvTitle);
        TextView tvDesc = findViewById(R.id.tvDescription);

        switch (type) {
            case "puncture":
                tvTitle.setText("Tyre Puncture");
                tvDesc.setText("Find nearby puncture repair shops to get your tyre fixed quickly. Our network of certified mechanics can help you get back on the road fast.");
                break;
            case "petrol":
                tvTitle.setText("Out of Petrol");
                tvDesc.setText("Run out of fuel? We'll help you find the nearest petrol pump or arrange fuel delivery to your location.");
                break;
            case "battery":
                tvTitle.setText("Battery Issue");
                tvDesc.setText("Dead battery? Get help with battery jump-start, replacement, or find nearby auto-electricians who can diagnose your battery issue.");
                break;
            case "towing":
                tvTitle.setText("Towing Service");
                tvDesc.setText("Need your vehicle towed? Find nearby towing services that can safely transport your vehicle to your desired location.");
                break;
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnFindHelp).setOnClickListener(v -> {
            Intent intent = new Intent(this, NearbyShopsActivity.class);
            
            // Map problem type to shop type
            String shopType = "mechanic"; // default
            switch (type) {
                case "puncture":
                    shopType = "puncture";
                    break;
                case "petrol":
                    shopType = "fuel_station";
                    break;
                case "battery":
                    shopType = "battery_shop";
                    break;
                case "towing":
                    shopType = "towing";
                    break;
            }
            
            intent.putExtra("shop_type", shopType);
            startActivity(intent);
        });
    }
}
