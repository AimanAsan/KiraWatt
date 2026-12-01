package com.example.kirawatt;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.SeekBar;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;

public class MainActivity extends AppCompatActivity {

    private Spinner monthSpinner;
    private EditText unitsInput;
    private SeekBar rebateSeekBar;
    private TextView rebateLabel;
    private TextView messageText;
    private TextView totalChargesText;
    private TextView finalCostText;
    private BillDatabaseHelper databaseHelper;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("KiraWatt");

        monthSpinner = findViewById(R.id.monthSpinner);
        unitsInput = findViewById(R.id.unitsInput);
        rebateSeekBar = findViewById(R.id.rebateSeekBar);
        rebateLabel = findViewById(R.id.rebateLabel);
        messageText = findViewById(R.id.messageText);
        totalChargesText = findViewById(R.id.totalChargesText);
        finalCostText = findViewById(R.id.finalCostText);
        databaseHelper = new BillDatabaseHelper(this);

        String[] months = {
                "January", "February", "March", "April",
                "May", "June", "July", "August",
                "September", "October", "November", "December"
        };

        ArrayAdapter<String> monthAdapter = new ArrayAdapter<String>(
                this,
                android.R.layout.simple_spinner_item,
                months
        ) {
            @Override
            public View getView(
                    int position, View convertView, ViewGroup parent) {
                View row = super.getView(position, convertView, parent);
                ((TextView) row).setTextColor(Color.BLACK);
                return row;
            }

            @Override
            public View getDropDownView(
                    int position, View convertView, ViewGroup parent) {
                View row = super.getDropDownView(
                        position, convertView, parent
                );
                ((TextView) row).setTextColor(Color.BLACK);
                row.setBackgroundColor(Color.WHITE);
                return row;
            }
        };

        monthAdapter.setDropDownViewResource(
                android.R.layout.simple_spinner_dropdown_item
        );
        monthSpinner.setAdapter(monthAdapter);

        rebateSeekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar, int progress, boolean fromUser) {
                        rebateLabel.setText("Rebate: " + progress + "%");
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                    }
                }
        );

        Button calculateButton = findViewById(R.id.calculateButton);
        calculateButton.setText("Calculate and save bill");
        calculateButton.setOnClickListener(view -> calculateAndSaveBill());

        Button savedBillsButton = findViewById(R.id.savedBillsButton);
        savedBillsButton.setOnClickListener(view ->
                startActivity(new Intent(
                        MainActivity.this,
                        SavedBillsActivity.class
                ))
        );

        Button aboutButton = findViewById(R.id.aboutButton);
        aboutButton.setOnClickListener(view ->
                startActivity(new Intent(
                        MainActivity.this,
                        AboutActivity.class
                ))
        );
    }

    private void calculateAndSaveBill() {
        String unitsText = unitsInput.getText().toString().trim();

        if (unitsText.isEmpty()) {
            unitsInput.setError("Please enter your electricity usage.");
            messageText.setText("Enter a value from 1 to 1,000 kWh.");
            return;
        }

        int units;

        try {
            units = Integer.parseInt(unitsText);
        } catch (NumberFormatException e) {
            unitsInput.setError("Enter a whole number.");
            messageText.setText(
                    "Usage must be a whole number from 1 to 1,000."
            );
            return;
        }

        if (units < 1 || units > 1000) {
            unitsInput.setError("Usage must be from 1 to 1,000 kWh.");
            messageText.setText("Please correct the electricity usage.");
            return;
        }

        double totalCharges = calculateCharges(units);
        int rebatePercent = rebateSeekBar.getProgress();
        double finalCost = totalCharges * (1 - rebatePercent / 100.0);
        String month = monthSpinner.getSelectedItem().toString();

        DecimalFormat moneyFormat = new DecimalFormat("#,##0.###");

        totalChargesText.setText(
                "Total charges: RM " + moneyFormat.format(totalCharges)
        );
        finalCostText.setText(
                "Estimated cost: RM " + moneyFormat.format(finalCost)
        );

        long savedBillId = databaseHelper.insertBill(
                month,
                units,
                rebatePercent,
                totalCharges,
                finalCost
        );

        if (savedBillId == -1) {
            messageText.setText(
                    "Estimate calculated, but it could not be saved."
            );
        } else {
            messageText.setText(
                    "Estimate for " + month + " calculated and saved."
            );
        }
    }

    private double calculateCharges(int units) {
        if (units <= 200) {
            return units * 0.218;
        } else if (units <= 300) {
            return (200 * 0.218)
                    + ((units - 200) * 0.334);
        } else if (units <= 600) {
            return (200 * 0.218)
                    + (100 * 0.334)
                    + ((units - 300) * 0.516);
        } else {
            return (200 * 0.218)
                    + (100 * 0.334)
                    + (300 * 0.516)
                    + ((units - 600) * 0.546);
        }
    }
}