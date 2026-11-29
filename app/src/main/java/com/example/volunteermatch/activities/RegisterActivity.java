package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.util.Patterns;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.UserRepository;
import com.example.volunteermatch.models.User;
import com.google.android.material.button.MaterialButton;

public class RegisterActivity extends AppCompatActivity {

    private static final String TAG = "RegisterActivity";

    // Clé de l'Intent : le rôle choisi (participant ou association)
    public static final String EXTRA_ROLE = "extra_role";

    private static final int MIN_PASSWORD_LENGTH = 6;

    private final AuthManager authManager = new AuthManager();
    private final UserRepository userRepository = new UserRepository();

    private String role;

    private EditText etName;
    private EditText etEmail;
    private EditText etPassword;
    private EditText etCity;
    private MaterialButton btnCreateAccount;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_register);

        // Lire le rôle envoyé par RoleChoiceActivity
        role = getIntent().getStringExtra(EXTRA_ROLE);
        if (role == null) {
            role = User.ROLE_PARTICIPANT;
        }

        ImageView btnBack = findViewById(R.id.btnBack);
        TextView tvSubtitle = findViewById(R.id.tvSubtitle);
        TextView tvNameLabel = findViewById(R.id.tvNameLabel);
        etName = findViewById(R.id.etName);
        etEmail = findViewById(R.id.etEmail);
        etPassword = findViewById(R.id.etPassword);
        etCity = findViewById(R.id.etCity);
        TextView tvAccountType = findViewById(R.id.tvAccountType);
        btnCreateAccount = findViewById(R.id.btnCreateAccount);
        TextView tvLogin = findViewById(R.id.tvLogin);

        // Adapter l'écran au rôle
        if (User.ROLE_ASSOCIATION.equals(role)) {
            tvSubtitle.setText(R.string.register_subtitle_association);
            tvNameLabel.setText(R.string.label_association_name);
            etName.setHint(R.string.hint_association_name);
            etEmail.setHint(R.string.hint_email_association);
            tvAccountType.setText(R.string.account_type_association);
        }

        btnBack.setOnClickListener(v -> finish());

        tvLogin.setOnClickListener(v ->
                startActivity(new Intent(this, LoginActivity.class)));

        btnCreateAccount.setOnClickListener(v -> attemptRegister());
    }

    // ------------------------------------------------------------
    // Inscription : compte -> profil Firestore -> accueil
    // ------------------------------------------------------------
    private void attemptRegister() {
        if (!validateForm()) {
            return;
        }

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String city = etCity.getText().toString().trim();

        setLoading(true);

        Log.d(TAG, "Starting registration for email=" + email + ", role=" + role);

        // Si l'utilisateur est déjà authentifié avec le même e-mail (ex: reprise après échec Firestore), enregistrer directement
        if (authManager.isLoggedIn() && email.equalsIgnoreCase(authManager.getCurrentEmail())) {
            String uid = authManager.getCurrentUid();
            Log.d(TAG, "User already authenticated with uid=" + uid + ", proceeding to save profile");
            saveProfileAndRedirect(uid, email, name, city);
            return;
        }

        // 1) Créer le compte dans Firebase Authentication
        authManager.register(email, password, new AuthManager.AuthCallback() {
            @Override
            public void onSuccess(String uid) {
                Log.d(TAG, "Auth account created successfully with uid=" + uid);
                // 2) Enregistrer le rôle et le profil dans Firestore
                saveProfileAndRedirect(uid, email, name, city);
            }

            @Override
            public void onError(@StringRes int messageResId) {
                Log.e(TAG, "Auth registration failed: " + getString(messageResId));
                if (isFinishing() || isDestroyed()) return;
                fail(messageResId);
            }
        });
    }

    private void saveProfileAndRedirect(String uid, String email, String name, String city) {
        UserRepository.Callback profileCallback = new UserRepository.Callback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Firestore profile created successfully for uid=" + uid);
                if (isFinishing() || isDestroyed()) return;
                openHome();
            }

            @Override
            public void onError(@StringRes int messageResId) {
                Log.e(TAG, "Firestore profile creation failed for uid=" + uid + ": " + getString(messageResId));
                // Supprimer le compte Auth temporaire pour éviter un orphelin
                authManager.deleteCurrentAccount();
                if (isFinishing() || isDestroyed()) return;
                fail(messageResId);
            }
        };

        if (User.ROLE_ASSOCIATION.equals(role)) {
            userRepository.createAssociation(uid, email, name, city, profileCallback);
        } else {
            userRepository.createParticipant(uid, email, name, city, profileCallback);
        }
    }

    // Ouvre l'accueil du rôle et vide la pile d'écrans
    private void openHome() {
        Class<?> home = User.ROLE_ASSOCIATION.equals(role)
                ? AssociationHomeActivity.class
                : ParticipantHomeActivity.class;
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
        btnCreateAccount.setEnabled(!loading);
    }

    // Vérifie les champs. Renvoie true si tout est correct.
    private boolean validateForm() {
        boolean valid = true;

        String name = etName.getText().toString().trim();
        String email = etEmail.getText().toString().trim();
        String password = etPassword.getText().toString();
        String city = etCity.getText().toString().trim();

        if (name.isEmpty()) {
            etName.setError(getString(R.string.error_field_required));
            valid = false;
        }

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
        } else if (password.length() < MIN_PASSWORD_LENGTH) {
            etPassword.setError(getString(R.string.error_password_short));
            valid = false;
        }

        if (city.isEmpty()) {
            etCity.setError(getString(R.string.error_field_required));
            valid = false;
        }

        return valid;
    }
}
