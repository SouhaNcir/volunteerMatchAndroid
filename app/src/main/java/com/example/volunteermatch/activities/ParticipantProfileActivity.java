package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.ParticipantRepository;
import com.example.volunteermatch.models.Participant;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class ParticipantProfileActivity extends AppCompatActivity {

    // Clé de l'Intent : identifiant du participant à afficher (profil public)
    public static final String EXTRA_PARTICIPANT_ID = "extra_participant_id";

    private final AuthManager authManager = new AuthManager();
    private final ParticipantRepository repository = new ParticipantRepository();

    private boolean isPublicProfile;
    private String profileUid;

    private ImageView ivProfilePhoto;
    private TextView tvProfileName;
    private TextView tvProfileCity;
    private TextView tvPhone;
    private TextView tvEmail;
    private TextView tvInterests;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_participant_profile);

        // Identifiant reçu = profil d'un autre utilisateur ; sinon = mon profil
        String participantId = getIntent().getStringExtra(EXTRA_PARTICIPANT_ID);
        isPublicProfile = participantId != null && !participantId.isEmpty();
        profileUid = isPublicProfile ? participantId : authManager.getCurrentUid();

        // Mon profil sans session : retour à la connexion
        if (profileUid == null) {
            goToLogin();
            return;
        }

        ivProfilePhoto = findViewById(R.id.ivProfilePhoto);
        tvProfileName = findViewById(R.id.tvProfileName);
        tvProfileCity = findViewById(R.id.tvProfileCity);
        tvPhone = findViewById(R.id.tvPhone);
        tvEmail = findViewById(R.id.tvEmail);
        tvInterests = findViewById(R.id.tvInterests);

        View btnBack = findViewById(R.id.btnBack);
        View btnEditProfile = findViewById(R.id.btnEditProfile);
        View layoutPrivateInfo = findViewById(R.id.layoutPrivateInfo);
        View layoutLinks = findViewById(R.id.layoutLinks);
        View btnLogout = findViewById(R.id.btnLogout);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);

        if (isPublicProfile) {
            // Profil public : on cache tout ce qui est privé
            btnBack.setVisibility(View.VISIBLE);
            btnEditProfile.setVisibility(View.GONE);
            layoutPrivateInfo.setVisibility(View.GONE);   // e-mail et téléphone
            layoutLinks.setVisibility(View.GONE);
            btnLogout.setVisibility(View.GONE);
            bottomNav.setVisibility(View.GONE);

            btnBack.setOnClickListener(v -> finish());
        } else {
            setupOwnProfile(bottomNav);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        loadProfile();
    }

    // ------------------------------------------------------------
    // Chargement depuis Firestore
    // ------------------------------------------------------------
    private void loadProfile() {
        if (profileUid == null) return;

        // Le téléphone (privé) n'est lu que pour mon propre profil
        repository.getProfile(profileUid, !isPublicProfile,
                new ParticipantRepository.LoadCallback() {
                    @Override
                    public void onLoaded(Participant participant) {
                        if (isFinishing() || isDestroyed()) return;
                        fillScreen(participant);
                    }

                    @Override
                    public void onError(@StringRes int messageResId) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(ParticipantProfileActivity.this,
                                messageResId, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void fillScreen(Participant p) {
        tvProfileName.setText(text(p.getNomComplet()));
        tvProfileCity.setText(text(p.getVille()));
        tvInterests.setText(text(p.getInterets()));

        if (!isPublicProfile) {
            tvPhone.setText(text(p.getTelephone()));
            tvEmail.setText(text(authManager.getCurrentEmail()));
        }

        // Photo : affichée seulement si une URL existe (Storage reporté)
        String photoUrl = p.getPhotoUrl();
        if (photoUrl != null && !photoUrl.isEmpty()) {
            Glide.with(this).load(photoUrl).centerCrop().into(ivProfilePhoto);
        }
    }

    // ------------------------------------------------------------
    // Boutons et navigation de MON profil
    // ------------------------------------------------------------
    private void setupOwnProfile(BottomNavigationView bottomNav) {
        View btnEditProfile = findViewById(R.id.btnEditProfile);
        View rowPartners = findViewById(R.id.rowPartners);
        View rowContact = findViewById(R.id.rowContact);
        View btnLogout = findViewById(R.id.btnLogout);

        btnEditProfile.setOnClickListener(v ->
                startActivity(new Intent(this, EditParticipantProfileActivity.class)));

        rowPartners.setOnClickListener(v ->
                startActivity(new Intent(this, AssociationListActivity.class)));

        rowContact.setOnClickListener(v ->
                startActivity(new Intent(this, ContactActivity.class)));

        btnLogout.setOnClickListener(v -> {
            authManager.logout();
            goToLogin();
        });

        setupBottomNav(bottomNav);
    }

    // Ouvre la connexion et vide la pile d'écrans
    private void goToLogin() {
        Intent intent = new Intent(this, LoginActivity.class);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
    }

    private void setupBottomNav(BottomNavigationView bottomNav) {
        bottomNav.setSelectedItemId(R.id.nav_profile);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                Intent intent = new Intent(this, ParticipantHomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            } else if (id == R.id.nav_explore) {
                startActivity(new Intent(this, ExploreActivity.class));
            } else if (id == R.id.nav_my_events) {
                // Écran du binôme 2 : écran provisoire en attendant
                Intent intent = new Intent(this, PlaceholderActivity.class);
                intent.putExtra(PlaceholderActivity.EXTRA_TITLE, getString(R.string.nav_my_events));
                startActivity(intent);
            }

            // true seulement pour Profile : on reste ici
            return id == R.id.nav_profile;
        });
    }

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;
    }
}