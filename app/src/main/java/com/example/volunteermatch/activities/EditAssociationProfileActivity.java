package com.example.volunteermatch.activities;

import android.os.Bundle;
import android.util.Patterns;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AssociationRepository;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.models.Association;
import com.google.android.material.button.MaterialButton;

public class EditAssociationProfileActivity extends AppCompatActivity {

    private final AssociationRepository repository = new AssociationRepository();

    private String uid;

    private ImageView ivEditLogo;
    private EditText etName;
    private EditText etSlogan;
    private EditText etDescription;
    private EditText etDomains;
    private EditText etCity;
    private EditText etContactEmail;
    private EditText etPhone;
    private EditText etWebsite;
    private MaterialButton btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_association_profile);

        uid = new AuthManager().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        ImageView btnBack = findViewById(R.id.btnBack);
        View btnChangeLogo = findViewById(R.id.btnChangeLogo);
        ivEditLogo = findViewById(R.id.ivEditLogo);
        etName = findViewById(R.id.etName);
        etSlogan = findViewById(R.id.etSlogan);
        etDescription = findViewById(R.id.etDescription);
        etDomains = findViewById(R.id.etDomains);
        etCity = findViewById(R.id.etCity);
        etContactEmail = findViewById(R.id.etContactEmail);
        etPhone = findViewById(R.id.etPhone);
        etWebsite = findViewById(R.id.etWebsite);
        btnSave = findViewById(R.id.btnSave);

        btnBack.setOnClickListener(v -> finish());

        // Storage reporté : le logo ne peut pas encore être changé
        btnChangeLogo.setOnClickListener(v ->
                Toast.makeText(this, R.string.toast_photo_later, Toast.LENGTH_SHORT).show());

        btnSave.setOnClickListener(v -> attemptSave());

        // Bouton bloqué tant que le profil n'est pas chargé
        btnSave.setEnabled(false);
        loadProfile();
    }

    // Précharge les champs avec le profil actuel
    private void loadProfile() {
        repository.getProfile(uid, true, new AssociationRepository.LoadCallback() {
            @Override
            public void onLoaded(Association a) {
                if (isFinishing() || isDestroyed()) return;

                etName.setText(text(a.getNom()));
                etSlogan.setText(text(a.getSlogan()));
                etDescription.setText(text(a.getDescription()));
                etDomains.setText(text(a.getDomainesAction()));
                etCity.setText(text(a.getVille()));
                etContactEmail.setText(text(a.getEmailContact()));
                etPhone.setText(text(a.getTelephone()));
                etWebsite.setText(text(a.getSiteWeb()));

                String logoUrl = a.getLogoUrl();
                if (logoUrl != null && !logoUrl.isEmpty()) {
                    Glide.with(EditAssociationProfileActivity.this)
                            .load(logoUrl).centerCrop().into(ivEditLogo);
                }
                btnSave.setEnabled(true);
            }

            @Override
            public void onError(@StringRes int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(EditAssociationProfileActivity.this,
                        messageResId, Toast.LENGTH_LONG).show();
            }
        });
    }

    // Valide puis enregistre
    private void attemptSave() {
        if (!validateForm()) {
            return;
        }

        btnSave.setEnabled(false);

        repository.updateProfile(uid,
                etName.getText().toString().trim(),
                etSlogan.getText().toString().trim(),
                etDescription.getText().toString().trim(),
                etDomains.getText().toString().trim(),
                etCity.getText().toString().trim(),
                etWebsite.getText().toString().trim(),
                etContactEmail.getText().toString().trim(),
                etPhone.getText().toString().trim(),
                new AssociationRepository.SaveCallback() {
                    @Override
                    public void onSuccess() {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(EditAssociationProfileActivity.this,
                                R.string.toast_saved, Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(@StringRes int messageResId) {
                        if (isFinishing() || isDestroyed()) return;
                        btnSave.setEnabled(true);
                        Toast.makeText(EditAssociationProfileActivity.this,
                                messageResId, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Vérifie les champs. Renvoie true si tout est correct.
    private boolean validateForm() {
        boolean valid = true;

        if (etName.getText().toString().trim().isEmpty()) {
            etName.setError(getString(R.string.error_field_required));
            valid = false;
        }
        if (etCity.getText().toString().trim().isEmpty()) {
            etCity.setError(getString(R.string.error_field_required));
            valid = false;
        }

        // E-mail de contact : facultatif, mais valide s'il est rempli
        String email = etContactEmail.getText().toString().trim();
        if (!email.isEmpty() && !Patterns.EMAIL_ADDRESS.matcher(email).matches()) {
            etContactEmail.setError(getString(R.string.error_email_invalid));
            valid = false;
        }

        // Slogan, description, domaines, téléphone, site web : facultatifs

        return valid;
    }

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;
    }
}