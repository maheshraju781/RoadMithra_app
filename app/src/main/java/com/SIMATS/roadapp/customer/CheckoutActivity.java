package com.SIMATS.roadapp.customer;
import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class CheckoutActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_generic_list);
        ((android.widget.TextView) findViewById(R.id.tvTitle)).setText("Checkout");
        findViewById(R.id.btnBack).setOnClickListener(v -> finish());
    }
}
