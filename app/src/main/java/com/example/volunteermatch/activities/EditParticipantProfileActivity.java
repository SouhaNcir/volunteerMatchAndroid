package com.example.volunteermatch.activities;

import android.os.Bundle;
import android.view.View;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.ParticipantRepository;
import com.example.volunteermatch.models.Participant;
import com.google.android.material.button.MaterialButton;

public class EditParticipantProfileActivity extends AppCompatActivity {

    private final ParticipantRepository repository = new ParticipantRepository();

    private String uid;

    private ImageView ivEditPhoto;
    private EditText etFullName;
    private EditText etPhone;
    private EditText etCity;
    private EditText etInterests;
    private MaterialButton btnSave;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_edit_participant_profile);

        uid = new AuthManager().getCurrentUid();
        if (uid == null) {
            finish();
            return;
        }

        ImageView btnBack = findViewById(R.id.btnBack);
        View btnChangePhoto = findViewById(R.id.btnChangePhoto);
        ivEditPhoto = findViewById(R.id.ivEditPhoto);
        etFullName = findViewById(R.id.etFullName);
        etPhone = findViewById(R.id.etPhone);
        etCity = findViewById(R.id.etCity);
        etInterests = findViewById(R.id.etInterests);
        btnSave = findViewById(R.id.btnSave);

        btnBack.setOnClickListener(v -> finish());

        // Storage reporté : la photo ne peut pas encore être changée
        btnChangePhoto.setOnClickListener(v ->
                Toast.makeText(this, R.string.toast_photo_later, Toast.LENGTH_SHORT).show());

        btnSave.setOnClickListener(v -> attemptSave());

        // Bouton bloqué tant que le profil n'est pas chargé
        btnSave.setEnabled(false);
        loadProfile();
    }

    // Précharge les champs avec le profil actuel
    private void loadProfile() {
        repository.getProfile(uid, true, new ParticipantRepository.LoadCallback() {
            @Override
            public void onLoaded(Participant p) {
                if (isFinishing() || isDestroyed()) return;

                etFullName.setText(text(p.getNomComplet()));
                etPhone.setText(text(p.getTelephone()));
                etCity.setText(text(p.getVille()));
                etInterests.setText(text(p.getInterets()));

                String photoUrl = p.getPhotoUrl();
                if (photoUrl != null && !photoUrl.isEmpty()) {
                    Glide.with(EditParticipantProfileActivity.this)
                            .load(photoUrl).centerCrop().into(ivEditPhoto);
                }
                btnSave.setEnabled(true);
            }

            @Override
            public void onError(@StringRes int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                Toast.makeText(EditParticipantProfileActivity.this,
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
                etFullName.getText().toString().trim(),
                etCity.getText().toString().trim(),
                etInterests.getText().toString().trim(),
                etPhone.getText().toString().trim(),
                new ParticipantRepository.SaveCallback() {
                    @Override
                    public void onSuccess() {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(EditParticipantProfileActivity.this,
                                R.string.toast_saved, Toast.LENGTH_SHORT).show();
                        finish();
                    }

                    @Override
                    public void onError(@StringRes int messageResId) {
                        if (isFinishing() || isDestroyed()) return;
                        btnSave.setEnabled(true);
                        Toast.makeText(EditParticipantProfileActivity.this,
                                messageResId, Toast.LENGTH_LONG).show();
                    }
                });
    }

    // Vérifie les champs. Renvoie true si tout est correct.
    private boolean validateForm() {
        boolean valid = true;

        if (etFullName.getText().toString().trim().isEmpty()) {
            etFullName.setError(getString(R.string.error_field_required));
            valid = false;
        }
        if (etCity.getText().toString().trim().isEmpty()) {
            etCity.setError(getString(R.string.error_field_required));
            valid = false;
        }
        // Téléphone et centres d'intérêt : facultatifs

        return valid;
    }

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;
    }
}