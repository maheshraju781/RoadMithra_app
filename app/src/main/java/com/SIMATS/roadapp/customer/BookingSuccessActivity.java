package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class BookingSuccessActivity extends AppCompatActivity {
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_booking_success);

        String bookingId = getIntent().getStringExtra("booking_id");
        if (bookingId != null) {
            ((TextView) findViewById(R.id.tvBookingID)).setText("Booking ID: #" + bookingId);
        }

        findViewById(R.id.btnTrackBooking).setOnClickListener(v -> {
            Intent intent = new Intent(this, TrackingActivity.class);
            if (bookingId != null) {
                intent.putExtra("booking_id", Integer.parseInt(bookingId));
            }
            startActivity(intent);
            finish();
        });

        findViewById(R.id.btnDone).setOnClickListener(v -> {
            Intent intent = new Intent(this, CustomerDashboardActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP);
            startActivity(intent);
            finish();
        });
    }
}
