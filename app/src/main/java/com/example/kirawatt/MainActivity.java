package com.example.kirawatt;

import android.content.Intent;
import android.content.res.ColorStateList;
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

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.DecimalFormat;

public class MainActivity extends AppCompatActivity {

    private Spinner monthSpinner;
    private EditText unitsInput;
    private SeekBar rebateSeekBar;
    private TextView rebateLabel;
    private TextView messageText;
    private TextView totalChargesText;
    private TextView finalCostText;
    private Button saveBillButton;
    private BillDatabaseHelper databaseHelper;

    private boolean calculationReady = false;
    private boolean estimateDisplayed = false;

    private String pendingMonth;
    private int pendingUnits;
    private int pendingRebate;
    private double pendingTotalCharges;
    private double pendingFinalCost;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);
        setTitle("KiraWatt - Calculate");

        monthSpinner = findViewById(R.id.monthSpinner);
        unitsInput = findViewById(R.id.unitsInput);
        rebateSeekBar = findViewById(R.id.rebateSeekBar);
        rebateLabel = findViewById(R.id.rebateLabel);
        messageText = findViewById(R.id.messageText);
        totalChargesText = findViewById(R.id.totalChargesText);
        finalCostText = findViewById(R.id.finalCostText);
        saveBillButton = findViewById(R.id.saveBillButton);
        databaseHelper = new BillDatabaseHelper(this);

        setupMonthSpinner();
        setupBottomNavigation();

        saveBillButton.setEnabled(false);
        updateSaveButtonStyle(false);

        monthSpinner.setOnItemSelectedListener(
                new AdapterView.OnItemSelectedListener() {
                    private boolean firstSelection = true;

                    @Override
                    public void onItemSelected(
                            AdapterView<?> parent,
                            View view,
                            int position,
                            long id) {
                        if (firstSelection) {
                            firstSelection = false;
                        } else {
                            invalidateEstimate();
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
                invalidateEstimate();
            }
        });

        rebateSeekBar.setOnSeekBarChangeListener(
                new SeekBar.OnSeekBarChangeListener() {
                    @Override
                    public void onProgressChanged(
                            SeekBar seekBar, int progress, boolean fromUser) {
                        rebateLabel.setText("Rebate: " + progress + "%");

                        if (fromUser) {
                            invalidateEstimate();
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

        Button calculateButton = findViewById(R.id.calculateButton);
        calculateButton.setOnClickListener(view -> calculateBill());

        saveBillButton.setOnClickListener(view -> saveBill());
    }

    @Override
    protected void onResume() {
        super.onResume();

        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigationView);

        bottomNavigation.setSelectedItemId(R.id.nav_calculate);
    }

    private void setupMonthSpinner() {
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
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigationView);

        bottomNavigation.setSelectedItemId(R.id.nav_calculate);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_calculate) {
                return true;
            } else if (itemId == R.id.nav_saved_bills) {
                openTab(SavedBillsActivity.class);
                return true;
            } else if (itemId == R.id.nav_about) {
                openTab(AboutActivity.class);
                return true;
            }

            return false;
        });
    }

    private void openTab(Class<?> destination) {
        Intent intent = new Intent(this, destination);
        intent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP
                        | Intent.FLAG_ACTIVITY_SINGLE_TOP
        );
        startActivity(intent);
    }

    private void calculateBill() {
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
                "Estimated cost: RM "
                        + moneyFormat.format(pendingFinalCost)
        );

        calculationReady = true;
        estimateDisplayed = true;
        saveBillButton.setEnabled(true);
        saveBillButton.setText("Save bill");
        updateSaveButtonStyle(true);

        messageText.setText(
                "Review the estimate above, then tap Save bill."
        );
    }

    private void saveBill() {
        if (!calculationReady) {
            messageText.setText("Calculate the bill before saving it.");
            return;
        }

        long savedBillId = databaseHelper.insertBill(
                pendingMonth,
                pendingUnits,
                pendingRebate,
                pendingTotalCharges,
                pendingFinalCost
        );

        if (savedBillId == -1) {
            messageText.setText(
                    "The bill could not be saved. Please try again."
            );
            return;
        }

        calculationReady = false;
        saveBillButton.setEnabled(false);
        saveBillButton.setText("Bill saved");
        updateSaveButtonStyle(false);
        messageText.setText("Bill for " + pendingMonth + " saved.");
    }

    private void invalidateEstimate() {
        if (!estimateDisplayed) {
            return;
        }

        calculationReady = false;
        estimateDisplayed = false;
        saveBillButton.setEnabled(false);
        saveBillButton.setText("Save bill (calculate first)");
        updateSaveButtonStyle(false);

        totalChargesText.setText("Total charges: RM 0.00");
        finalCostText.setText("Estimated cost: RM 0.00");
        messageText.setText(
                "Inputs changed. Calculate again before saving."
        );
    }

    private void updateSaveButtonStyle(boolean enabled) {
        int color = enabled
                ? Color.parseColor("#174A45")
                : Color.parseColor("#AABDB6");

        saveBillButton.setBackgroundTintList(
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
}