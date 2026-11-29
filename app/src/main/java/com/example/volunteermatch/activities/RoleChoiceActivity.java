package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.example.volunteermatch.R;
import com.example.volunteermatch.models.User;

public class RoleChoiceActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_role_choice);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.role_choice), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        ImageView btnBack = findViewById(R.id.btnBack);
        View cardVolunteer = findViewById(R.id.cardVolunteer);
        View cardAssociation = findViewById(R.id.cardAssociation);
        TextView tvLogin = findViewById(R.id.tvLogin);

        btnBack.setOnClickListener(v -> finish());

        cardVolunteer.setOnClickListener(v -> openRegister(User.ROLE_PARTICIPANT));
        cardAssociation.setOnClickListener(v -> openRegister(User.ROLE_ASSOCIATION));

        tvLogin.setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));
    }

    // Ouvre l'inscription en transmettant le rôle choisi
    private void openRegister(String role) {
        Intent intent = new Intent(this, RegisterActivity.class);
        intent.putExtra(RegisterActivity.EXTRA_ROLE, role);
        startActivity(intent);
    }
}
