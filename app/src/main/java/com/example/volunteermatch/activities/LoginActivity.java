package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.UserRepository;
import com.example.volunteermatch.models.User;
import com.google.android.material.button.MaterialButton;

public class LoginActivity extends AppCompatActivity {

    private final AuthManager authManager = new AuthManager();
    private final UserRepository userRepository = new UserRepository();

    private EditText etEmail;
    private EditText etPassword;
    private MaterialButton btnLogin;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        ImageView btnBack = findViewById(R.id.btnBack);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        TextView tvForgotPassword = findViewById(R.id.tvForgotPassword);
        btnLogin = findViewById(R.id.btnLogin);
        TextView tvGetStarted = findViewById(R.id.tvGetStarted);

        btnBack.setOnClickListener(v -> finish());

        tvForgotPassword.setOnClickListener(v ->
                startActivity(new Intent(this, ForgotPasswordActivity.class)));

        tvGetStarted.setOnClickListener(v ->
                startActivity(new Intent(this, RoleChoiceActivity.class)));

        btnLogin.setOnClickListener(v -> attemptLogin());
    }

    // ------------------------------------------------------------
    // Connexion : Authentication -> lecture du rôle -> accueil
    // ------------------------------------------------------------
    private void attemptLogin() {
        if (!validateForm()) {
            return;
        }

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        setLoading(true);

        authManager.login(email, password, new AuthManager.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                // Lire le rôle pour savoir quel accueil ouvrir
                userRepository.getRole(uid, new UserRepository.RoleCallback() {
                    @Override
                    public void onRole(@Nullable String role) {
                        if (isFinishing() || isDestroyed()) return;
                        openHome(role);
                    }

                    @Override
                    public void onError(@StringRes int messageResId) {
                        authManager.logout();
                        if (isFinishing() || isDestroyed()) return;
                        fail(messageResId);
                    }
                });
            }

            @Override
            public void onError(@StringRes int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                fail(messageResId);
            }
        });
    }

    // Ouvre l'accueil selon le rôle et vide la pile d'écrans
    private void openHome(@Nullable String role) {
        Class<?> home;
        if (User.ROLE_PARTICIPANT.equals(role)) {
            home = ParticipantHomeActivity.class;
        } else if (User.ROLE_ASSOCIATION.equals(role)) {
            home = AssociationHomeActivity.class;
        } else {
            // Compte sans profil valide
            authManager.logout();
            fail(R.string.error_no_profile);
            return;
        }

        Intent intent = new Intent(this, home);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void fail(@StringRes int messageResId) {
        setLoading(false);
        Toast.makeText(this, messageResId, Toast.LENGTH_LONG).show();
    }

    // Désactive le bouton pendant l'opération (évite un double clic)
    private void setLoading(boolean loading) {
        btnLogin.setEnabled(!loading);
    }

    // Vérifie les champs. Renvoie true si tout est correct.
    private boolean validateForm() {
        boolean valid = true;

        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();

        if (email.isEmpty()) {
            etEmail.setError(getString(R.string.error_field_required));
            valid = false;
        } else if (!Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etEmail.setError(getString(R.string.error_email_invalid));
            valid = false;
        }

        if (password.isEmpty()) {
            etPassword.setError(getString(R.string.error_field_required));
            valid = false;
        }

        return valid;
    }
}