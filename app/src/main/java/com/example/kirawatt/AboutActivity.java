package com.example.kirawatt;

import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.bottomnavigation.BottomNavigationView;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        setTitle("KiraWatt - About");

        setupBottomNavigation();

        TextView appUrlText = findViewById(R.id.appUrlText);
        appUrlText.setLinkTextColor(Color.BLACK);
    }

    @Override
    protected void onResume() {
        super.onResume();

        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigationView);

        bottomNavigation.setSelectedItemId(R.id.nav_about);
    }

    private void setupBottomNavigation() {
        BottomNavigationView bottomNavigation =
                findViewById(R.id.bottomNavigationView);

        bottomNavigation.setSelectedItemId(R.id.nav_about);

        bottomNavigation.setOnItemSelectedListener(item -> {
            int itemId = item.getItemId();

            if (itemId == R.id.nav_about) {
                return true;
            } else if (itemId == R.id.nav_calculate) {
                openTab(MainActivity.class);
                return true;
            } else if (itemId == R.id.nav_saved_bills) {
                openTab(SavedBillsActivity.class);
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
}