package com.example.kirawatt;

import android.graphics.Color;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;

public class AboutActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_about);
        setTitle("KiraWatt - About");

        Button backButton = findViewById(R.id.backButton);
        backButton.setOnClickListener(view -> finish());

        TextView appUrlText = findViewById(R.id.appUrlText);
        appUrlText.setLinkTextColor(Color.BLACK);
    }
}