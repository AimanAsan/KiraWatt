package com.example.kirawatt;

import android.content.res.ColorStateList;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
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
    private Button saveChangesButton;

    private long billId;
    private boolean estimateReadyToSave = false;
    private boolean firstMonthSelection = true;

    private String pendingMonth;
    private int pendingUnits;
    private int pendingRebate;
    private double pendingTotalCharges;
    private double pendingFinalCost;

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
        saveChangesButton = findViewById(R.id.saveChangesButton);

        setupMonthSpinner();

        billId = getIntent().getLongExtra(EXTRA_BILL_ID, -1);

        if (billId == -1) {
            finish();
            return;
        }

        loadBill();
        setupInputListeners();
        setupButtons();
        setSaveButtonEnabled(false);
    }

    private void setupMonthSpinner() {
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
            messageText.setText(
                    "Change a detail, recalculate, then save your changes."
            );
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

    private void setupInputListeners() {
        monthSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        if (firstMonthSelection) {
                            firstMonthSelection = false;
                        } else {
                            markEstimateOutOfDate();
                        }
                    }

                    @Override
                    public void onNothingSelected(AdapterView<?> parent) {
                    }
                }
        );

        unitsInput.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(
                    CharSequence text, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(
                    CharSequence text, int start, int before, int count) {
            }

            @Override
            public void afterTextChanged(Editable text) {
                unitsInput.setError(null);
                markEstimateOutOfDate();
            }
        });

        rebateSeekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar, int progress, boolean fromUser) {
                        rebateLabel.setText("Rebate: " + progress + "%");

                        if (fromUser) {
                            markEstimateOutOfDate();
                        }
                    }

                    @Override
                    public void onStartTrackingTouch(SeekBar seekBar) {
                    }

                    @Override
                    public void onStopTrackingTouch(SeekBar seekBar) {
                    }
                }
        );
    }

    private void setupButtons() {
        Button backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(view -> finish());

        Button recalculateButton = findViewById(R.id.recalculateButton);
        recalculateButton.setOnClickListener(view -> recalculateEstimate());

        saveChangesButton.setOnClickListener(view -> saveChanges());

        Button deleteButton = findViewById(R.id.deleteButton);
        deleteButton.setOnClickListener(view -> confirmDelete());
    }

    private void markEstimateOutOfDate() {
        if (estimateReadyToSave) {
            estimateReadyToSave = false;
            setSaveButtonEnabled(false);

            totalChargesText.setText(
                    "Total charges: Recalculate estimate"
            );
            finalCostText.setText(
                    "Final cost: Recalculate estimate"
            );
            messageText.setText(
                    "Details changed. Recalculate before saving."
            );
        }
    }

    private void recalculateEstimate() {
        String unitsText = unitsInput.getText().toString().trim();

        if (unitsText.isEmpty()) {
            unitsInput.setError("Please enter electricity usage.");
            messageText.setText("Enter a value from 1 to 1,000 kWh.");
            estimateReadyToSave = false;
            setSaveButtonEnabled(false);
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
            estimateReadyToSave = false;
            setSaveButtonEnabled(false);
            return;
        }

        if (units < 1 || units > 1000) {
            unitsInput.setError("Usage must be from 1 to 1,000 kWh.");
            messageText.setText("Please correct the electricity usage.");
            estimateReadyToSave = false;
            setSaveButtonEnabled(false);
            return;
        }

        pendingMonth = monthSpinner.getSelectedItem().toString();
        pendingUnits = units;
        pendingRebate = rebateSeekBar.getProgress();
        pendingTotalCharges = calculateCharges(units);
        pendingFinalCost = pendingTotalCharges
                * (1 - pendingRebate / 100.0);

        DecimalFormat moneyFormat = new DecimalFormat("#,##0.###");
        totalChargesText.setText(
                "Total charges: RM "
                        + moneyFormat.format(pendingTotalCharges)
        );
        finalCostText.setText(
                "Final cost: RM "
                        + moneyFormat.format(pendingFinalCost)
        );

        estimateReadyToSave = true;
        setSaveButtonEnabled(true);
        messageText.setText(
                "Review the updated estimate, then save your changes."
        );
    }

    private void saveChanges() {
        if (!estimateReadyToSave) {
            messageText.setText(
                    "Recalculate the estimate before saving changes."
            );
            return;
        }

        int rowsUpdated = databaseHelper.updateBill(
                billId,
                pendingMonth,
                pendingUnits,
                pendingRebate,
                pendingTotalCharges,
                pendingFinalCost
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

    private void setSaveButtonEnabled(boolean enabled) {
        saveChangesButton.setEnabled(enabled);

        int color = enabled
                ? Color.parseColor("#174A45")
                : Color.parseColor("#AABDB6");

        saveChangesButton.setBackgroundTintList(
                ColorStateList.valueOf(color)
        );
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