package com.example.volunteermatch.activities;

import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.volunteermatch.R;

public class PlaceholderActivity extends AppCompatActivity {
    public static final String EXTRA_TITLE = "extra_title";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_placeholder);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.placeholder), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        ImageView btnBack = findViewById(R.id.btnBack);
        TextView tvPlaceholderTitle = findViewById(R.id.tvPlaceholderTitle);

        String title = getIntent().getStringExtra(EXTRA_TITLE);
        if (title != null) {
            tvPlaceholderTitle.setText(title);
        }

        btnBack.setOnClickListener(v -> finish());
    }
}