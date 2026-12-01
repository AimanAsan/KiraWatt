package com.example.kirawatt;

import android.database.Cursor;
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
import android.widget.Toast;

import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;

public class BillDetailsActivity extends AppCompatActivity {

    public static final String EXTRA_BILL_ID = "bill_id";

    private BillDatabaseHelper databaseHelper;
    private Spinner monthSpinner;
    private EditText unitsInput;
    private SeekBar rebateSeekBar;
    private TextView rebateLabel;
    private TextView totalChargesText;
    private TextView finalCostText;
    private TextView messageText;
    private long billId;

    private final String[] months = {
            "January", "February", "March", "April",
            "May", "June", "July", "August",
            "September", "October", "November", "December"
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_bill_details);
        setTitle("KiraWatt - Bill details");

        databaseHelper = new BillDatabaseHelper(this);
        monthSpinner = findViewById(R.id.monthSpinner);
        unitsInput = findViewById(R.id.unitsInput);
        rebateSeekBar = findViewById(R.id.rebateSeekBar);
        rebateLabel = findViewById(R.id.rebateLabel);
        totalChargesText = findViewById(R.id.totalChargesText);
        finalCostText = findViewById(R.id.finalCostText);
        messageText = findViewById(R.id.messageText);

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

        Button backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(view -> finish());

        Button saveChangesButton = findViewById(R.id.saveChangesButton);
        saveChangesButton.setOnClickListener(view -> saveChanges());

        Button deleteButton = findViewById(R.id.deleteButton);
        deleteButton.setOnClickListener(view -> confirmDelete());

        billId = getIntent().getLongExtra(EXTRA_BILL_ID, -1);

        if (billId == -1) {
            finish();
            return;
        }

        loadBill();
    }

    private void loadBill() {
        Cursor cursor = databaseHelper.getBillById(billId);
        boolean found = cursor.moveToFirst();

        if (found) {
            String month = cursor.getString(
                    cursor.getColumnIndexOrThrow(
                            BillDatabaseHelper.COLUMN_MONTH
                    )
            );
            int units = cursor.getInt(
                    cursor.getColumnIndexOrThrow(
                            BillDatabaseHelper.COLUMN_UNITS
                    )
            );
            int rebate = cursor.getInt(
                    cursor.getColumnIndexOrThrow(
                            BillDatabaseHelper.COLUMN_REBATE
                    )
            );
            double total = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(
                            BillDatabaseHelper.COLUMN_TOTAL
                    )
            );
            double finalCost = cursor.getDouble(
                    cursor.getColumnIndexOrThrow(
                            BillDatabaseHelper.COLUMN_FINAL_COST
                    )
            );

            ArrayAdapter<String> adapter =
                    (ArrayAdapter<String>) monthSpinner.getAdapter();
            monthSpinner.setSelection(adapter.getPosition(month));

            unitsInput.setText(String.valueOf(units));
            rebateSeekBar.setProgress(rebate);

            DecimalFormat moneyFormat = new DecimalFormat("#,##0.###");
            totalChargesText.setText(
                    "Total charges: RM " + moneyFormat.format(total)
            );
            finalCostText.setText(
                    "Final cost: RM " + moneyFormat.format(finalCost)
            );
            messageText.setText("Change the details, then save your changes.");
        }

        cursor.close();

        if (!found) {
            Toast.makeText(
                    this,
                    "This bill could not be found.",
                    Toast.LENGTH_SHORT
            ).show();
            finish();
        }
    }

    private void saveChanges() {
        String unitsText = unitsInput.getText().toString().trim();

        if (unitsText.isEmpty()) {
            unitsInput.setError("Please enter electricity usage.");
            return;
        }

        int units;

        try {
            units = Integer.parseInt(unitsText);
        } catch (NumberFormatException e) {
            unitsInput.setError("Enter a whole number.");
            return;
        }

        if (units < 1 || units > 1000) {
            unitsInput.setError("Usage must be from 1 to 1,000 kWh.");
            return;
        }

        double total = calculateCharges(units);
        int rebate = rebateSeekBar.getProgress();
        double finalCost = total * (1 - rebate / 100.0);
        String month = monthSpinner.getSelectedItem().toString();

        int rowsUpdated = databaseHelper.updateBill(
                billId,
                month,
                units,
                rebate,
                total,
                finalCost
        );

        if (rowsUpdated > 0) {
            Toast.makeText(this, "Bill updated.", Toast.LENGTH_SHORT).show();
            finish();
        } else {
            messageText.setText(
                    "The bill could not be updated. Please try again."
            );
        }
    }

    private double calculateCharges(int units) {
        if (units <= 200) {
            return units * 0.218;
        } else if (units <= 300) {
            return (200 * 0.218) + ((units - 200) * 0.334);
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

    private void confirmDelete() {
        new AlertDialog.Builder(this)
                .setTitle("Delete this bill?")
                .setMessage(
                        "This saved estimate will be permanently removed."
                )
                .setNegativeButton("Cancel", null)
                .setPositiveButton("Delete", (dialog, which) -> {
                    databaseHelper.deleteBill(billId);
                    Toast.makeText(
                            this,
                            "Bill deleted.",
                            Toast.LENGTH_SHORT
                    ).show();
                    finish();
                })
                .show();
    }
}