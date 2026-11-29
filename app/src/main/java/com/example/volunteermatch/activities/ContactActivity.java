package com.example.volunteermatch.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteermatch.R;
import com.google.android.material.button.MaterialButton;

public class ContactActivity extends AppCompatActivity {
    private EditText etLastName;
    private EditText etFirstName;
    private EditText etEmail;
    private EditText etMessage;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_contact);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.contact), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        ImageView btnBack = findViewById(R.id.btnBack);
        etLastName = findViewById(R.id.etLastName);
        etFirstName = findViewById(R.id.etFirstName);
        etEmail = findViewById(R.id.etEmail);
        etMessage = findViewById(R.id.etMessage);
        MaterialButton btnSend = findViewById(R.id.btnSend);

        btnBack.setOnClickListener(v -> finish());

        btnSend.setOnClickListener(v -> {
            if (validateForm()) {
                // TODO Firebase : enregistrer un ContactMessage dans "contact_messages" ;
                // dans le succès : afficher la confirmation puis appeler clearForm()
                Toast.makeText(this, R.string.toast_form_valid, Toast.LENGTH_SHORT).show();
                clearForm();
            }
        });
    }

    // Vérifie les champs. Renvoie true si tout est correct.
    private boolean validateForm() {
        boolean valid = true;

        String lastName = etLastName.getText().toString().trim();
        String firstName = etFirstName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String message = etMessage.getText().toString().trim();

        if (lastName.isEmpty()) {
            etLastName.setError(getString(R.string.error_field_required));
            valid = false;
        }
        if (firstName.isEmpty()) {
            etFirstName.setError(getString(R.string.error_field_required));
            valid = false;
        }

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.error_field_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalid));
            valid = false;
        }

        if (message.isEmpty()) {
            etMessage.setError(getString(R.string.error_field_required));
            valid = false;
        }

        return valid;
    }

    // Vide le formulaire après un envoi réussi
    private void clearForm() {
        etLastName.setText("");
        etFirstName.setText("");
        etEmail.setText("");
        etMessage.setText("");
        etLastName.requestFocus();
    }
}