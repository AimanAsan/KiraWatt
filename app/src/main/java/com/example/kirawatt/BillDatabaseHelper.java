package com.example.kirawatt;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

public class BillDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "kirawatt.db";
    private static final int DATABASE_VERSION = 1;

    public static final String TABLE_BILLS = "bills";
    public static final String COLUMN_ID = "_id";
    public static final String COLUMN_MONTH = "month";
    public static final String COLUMN_UNITS = "units";
    public static final String COLUMN_REBATE = "rebate";
    public static final String COLUMN_TOTAL = "total_charges";
    public static final String COLUMN_FINAL_COST = "final_cost";

    public BillDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createTable = "CREATE TABLE " + TABLE_BILLS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_MONTH + " TEXT NOT NULL, "
                + COLUMN_UNITS + " INTEGER NOT NULL, "
                + COLUMN_REBATE + " INTEGER NOT NULL, "
                + COLUMN_TOTAL + " REAL NOT NULL, "
                + COLUMN_FINAL_COST + " REAL NOT NULL"
                + ")";

        db.execSQL(createTable);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        // Keep saved bills if the database version changes.
    }

    public long insertBill(
            String month,
            int units,
            int rebate,
            double totalCharges,
            double finalCost
    ) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_MONTH, month);
        values.put(COLUMN_UNITS, units);
        values.put(COLUMN_REBATE, rebate);
        values.put(COLUMN_TOTAL, totalCharges);
        values.put(COLUMN_FINAL_COST, finalCost);

        return db.insert(TABLE_BILLS, null, values);
    }

    public Cursor getAllBills() {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_BILLS,
                null,
                null,
                null,
                null,
                null,
                COLUMN_ID + " DESC"
        );
    }

    public Cursor getBillById(long billId) {
        SQLiteDatabase db = getReadableDatabase();

        return db.query(
                TABLE_BILLS,
                null,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(billId)},
                null,
                null,
                null
        );
    }

    public int updateBill(
            long billId,
            String month,
            int units,
            int rebate,
            double totalCharges,
            double finalCost
    ) {
        SQLiteDatabase db = getWritableDatabase();
        ContentValues values = new ContentValues();

        values.put(COLUMN_MONTH, month);
        values.put(COLUMN_UNITS, units);
        values.put(COLUMN_REBATE, rebate);
        values.put(COLUMN_TOTAL, totalCharges);
        values.put(COLUMN_FINAL_COST, finalCost);

        return db.update(
                TABLE_BILLS,
                values,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(billId)}
        );
    }

    public int deleteBill(long billId) {
        SQLiteDatabase db = getWritableDatabase();

        return db.delete(
                TABLE_BILLS,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(billId)}
        );
    }
}