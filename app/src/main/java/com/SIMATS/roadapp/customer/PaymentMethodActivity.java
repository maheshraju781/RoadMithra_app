package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.RadioButton;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class PaymentMethodActivity extends AppCompatActivity {
    private RadioButton rbOnline, rbCOD, rbScanner;
    private String selectedMethod = "online";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_payment_method);

        rbOnline = findViewById(R.id.rbOnline);
        rbScanner = findViewById(R.id.rbScanner);
        rbCOD = findViewById(R.id.rbCOD);
        TextView tvItemCount = findViewById(R.id.tvItemCount);
        TextView tvAmount = findViewById(R.id.tvAmount);
        TextView tvTotalPayable = findViewById(R.id.tvTotalPayable);

        double amount = getIntent().getDoubleExtra("amount", -1);
        int count = 1;
        
        if (amount < 0) {
            // Fallback to cart if no amount extra (spare parts flow)
            count = CartManager.getInstance().getCount();
            amount = CartManager.getInstance().getTotalAmount();
        }
        
        tvItemCount.setText(getIntent().hasExtra("service_name") ? getIntent().getStringExtra("service_name") : "Items (" + count + ")");
        tvAmount.setText("₹" + (int)amount);
        tvTotalPayable.setText("₹" + (int)(amount + (amount > 0 ? 0 : 50))); // No delivery fee for mobile services usually, or keep 50 if needed
        
        final double finalAmount = amount;

        rbOnline.setChecked(true);
        rbScanner.setChecked(false);
        rbCOD.setChecked(false);

        findViewById(R.id.cardOnline).setOnClickListener(v -> {
            rbOnline.setChecked(true);
            rbScanner.setChecked(false);
            rbCOD.setChecked(false);
            selectedMethod = "upi"; // Changed "online" to "upi" for clarity, or keep as backend expects
        });

        findViewById(R.id.cardScanner).setOnClickListener(v -> {
            rbOnline.setChecked(false);
            rbScanner.setChecked(true);
            rbCOD.setChecked(false);
            selectedMethod = "scanner";
        });

        findViewById(R.id.cardCOD).setOnClickListener(v -> {
            rbScanner.setChecked(false);
            rbOnline.setChecked(false);
            rbCOD.setChecked(true);
            selectedMethod = "cod";
        });

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnContinue).setOnClickListener(v -> {
            Intent intent = new Intent(this, PaymentConfirmationActivity.class);
            intent.putExtra("payment_method", selectedMethod);
            intent.putExtra("total_amount", finalAmount);
            intent.putExtra("booking_id", getIntent().getIntExtra("booking_id", 0));
            intent.putExtra("problem_type", getIntent().getStringExtra("problem_type"));
            intent.putExtra("latitude", getIntent().getDoubleExtra("latitude", 0));
            intent.putExtra("longitude", getIntent().getDoubleExtra("longitude", 0));
            intent.putExtra("address", getIntent().getStringExtra("address"));
            startActivity(intent);
        });
    }
}
