package com.SIMATS.roadapp.customer;

import android.content.Intent;
import android.os.Bundle;
import android.widget.EditText;
import android.widget.CheckBox;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.SIMATS.roadapp.R;

public class MechanicProblemActivity extends AppCompatActivity {
    private EditText etDescription;
    private CheckBox cbUnknown;
    private String problemType = "";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_mechanic_problem);

        etDescription = findViewById(R.id.etDescription);
        cbUnknown = findViewById(R.id.cbUnknown);

        // Pre-fill if coming from common problems on dashboard
        String preProblem = getIntent().getStringExtra("problem_type");
        if (preProblem != null) {
            problemType = preProblem;
            etDescription.setText("Problem: " + preProblem);
        }

        findViewById(R.id.btnBack).setOnClickListener(v -> finish());

        findViewById(R.id.btnBreakFail).setOnClickListener(v -> selectProblem("Break Fail"));
        findViewById(R.id.btnEngine).setOnClickListener(v -> selectProblem("Engine"));
        findViewById(R.id.btnClutchDown).setOnClickListener(v -> selectProblem("Clutch Down"));

        findViewById(R.id.btnNext).setOnClickListener(v -> {
            String desc = etDescription.getText().toString().trim();
            boolean isUnknown = cbUnknown.isChecked();

            if (desc.isEmpty() && !isUnknown && problemType.isEmpty()) {
                Toast.makeText(this, "Please describe the problem or select 'I don't know'", Toast.LENGTH_SHORT).show();
                return;
            }

            Intent intent = new Intent(this, MechanicPhotoUploadActivity.class);
            intent.putExtras(getIntent().getExtras()); // Pass all previous data (shop_id, vehicle_type, etc.)
            intent.putExtra("problem_type", problemType);
            intent.putExtra("problem_description", desc);
            intent.putExtra("problem_unknown", isUnknown);
            startActivity(intent);
        });
    }

    private void selectProblem(String type) {
        problemType = type;
        Toast.makeText(this, "Selected: " + type, Toast.LENGTH_SHORT).show();
        if (etDescription.getText().toString().isEmpty()) {
            etDescription.setText(type + " issue");
        }
    }
}
