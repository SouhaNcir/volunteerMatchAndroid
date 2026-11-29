package com.example.volunteermatch.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AuthManager;
import com.google.android.material.button.MaterialButton;

public class ForgotPasswordActivity extends AppCompatActivity {

    private final AuthManager authManager = new AuthManager();

    private EditText etEmail;
    private MaterialButton btnSendReset;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_forgot_password);

        ImageView btnBack = findViewById(R.id.btnBack);
        etEmail = findViewById(R.id.etEmail);
        btnSendReset = findViewById(R.id.btnSendReset);

        btnBack.setOnClickListener(v -> finish());

        btnSendReset.setOnClickListener(v -> attemptReset());
    }

    private void attemptReset() {
        if (!validateForm()) {
            return;
        }

        String email = etEmail.getText().toString().trim();
        btnSendReset.setEnabled(false);

        authManager.sendPasswordReset(email, new AuthManager.SimpleCallback() {
            @Override
            public void onSuccess() {
                if (isFinishing() || isDestroyed()) return;
                btnSendReset.setEnabled(true);
                Toast.makeText(ForgotPasswordActivity.this,
                        R.string.toast_reset_sent, Toast.LENGTH_LONG).show();
            }

            @Override
            public void onError(@StringRes int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                btnSendReset.setEnabled(true);
                Toast.makeText(ForgotPasswordActivity.this,
                        messageResId, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Vérifie l'e-mail. Renvoie true s'il est correct.
    private boolean validateForm() {
        String email = etEmail.getText().toString().trim();

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.error_field_required));
            return false;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalid));
            return false;
        }
        return true;
    }
}