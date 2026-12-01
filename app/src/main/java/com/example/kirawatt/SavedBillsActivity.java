package com.example.kirawatt;

import android.content.Intent;
import android.database.Cursor;
import android.graphics.Color;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ListView;
import android.widget.SimpleCursorAdapter;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import java.text.DecimalFormat;

public class SavedBillsActivity extends AppCompatActivity {

    private BillDatabaseHelper databaseHelper;
    private ListView billList;
    private TextView emptyState;
    private SimpleCursorAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_saved_bills);
        setTitle("KiraWatt - Saved bills");

        databaseHelper = new BillDatabaseHelper(this);
        billList = findViewById(R.id.billList);
        emptyState = findViewById(R.id.emptyState);

        Button backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(view -> finish());

        billList.setOnItemClickListener((parent, view, position, id) -> {
            Intent intent = new Intent(
                    SavedBillsActivity.this,
                    BillDetailsActivity.class
            );
            intent.putExtra(BillDetailsActivity.EXTRA_BILL_ID, id);
            startActivity(intent);
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadBills();
    }

    private void loadBills() {
        Cursor cursor = databaseHelper.getAllBills();
        boolean hasBills = cursor.getCount() > 0;

        emptyState.setVisibility(hasBills ? View.GONE : View.VISIBLE);
        billList.setVisibility(hasBills ? View.VISIBLE : View.GONE);

        if (adapter == null) {
            String[] columns = {
                    BillDatabaseHelper.COLUMN_MONTH,
                    BillDatabaseHelper.COLUMN_FINAL_COST
            };

            int[] views = {
                    android.R.id.text1,
                    android.R.id.text2
            };

            adapter = new SimpleCursorAdapter(
                    this,
                    android.R.layout.simple_list_item_2,
                    cursor,
                    columns,
                    views,
                    0
            );

            adapter.setViewBinder((view, rowCursor, columnIndex) -> {
                if (!(view instanceof TextView)) {
                    return false;
                }

                String columnName = rowCursor.getColumnName(columnIndex);
                TextView textView = (TextView) view;
                textView.setTextColor(Color.BLACK);

                if (BillDatabaseHelper.COLUMN_MONTH.equals(columnName)) {
                    textView.setTextSize(18);
                    textView.setTypeface(null, android.graphics.Typeface.BOLD);
                    return false;
                }

                if (BillDatabaseHelper.COLUMN_FINAL_COST.equals(columnName)) {
                    double cost = rowCursor.getDouble(columnIndex);
                    DecimalFormat moneyFormat =
                            new DecimalFormat("#,##0.###");

                    textView.setText(
                            "Final cost: RM " + moneyFormat.format(cost)
                    );
                    textView.setTextSize(15);
                    return true;
                }

                return false;
            });

            billList.setAdapter(adapter);
        } else {
            adapter.changeCursor(cursor);
        }
    }
}