package com.example.volunteermatch.activities;

import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AssociationRepository;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.models.Association;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class AssociationProfileActivity extends AppCompatActivity {

    // Clé de l'Intent : identifiant de l'association à afficher (profil public)
    public static final String EXTRA_ASSOCIATION_ID = "extra_association_id";

    private final AuthManager authManager = new AuthManager();
    private final AssociationRepository repository = new AssociationRepository();

    private boolean isPublicProfile;
    private String profileUid;
    private String currentWebsite = "";

    private ImageView ivAssociationLogo;
    private TextView tvAssociationName;
    private TextView tvAssociationSlogan;
    private TextView tvAssociationCity;
    private TextView tvAssociationDescription;
    private TextView tvDomains;
    private TextView tvAssociationEmail;
    private TextView tvAssociationPhone;
    private TextView tvAssociationWebsite;
    private TextView tvMemberSince;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_association_profile);

        // Identifiant reçu = profil d'une autre association ; sinon = mon profil
        String associationId = getIntent().getStringExtra(EXTRA_ASSOCIATION_ID);
        isPublicProfile = associationId != null && !associationId.isEmpty();
        profileUid = isPublicProfile ? associationId : authManager.getCurrentUid();

        // Mon profil sans session : retour à la connexion
        if (profileUid == null) {
            goToLogin();
            return;
        }

        ivAssociationLogo = findViewById(R.id.ivAssociationLogo);
        tvAssociationName = findViewById(R.id.tvAssociationName);
        tvAssociationSlogan = findViewById(R.id.tvAssociationSlogan);
        tvAssociationCity = findViewById(R.id.tvAssociationCity);
        tvAssociationDescription = findViewById(R.id.tvAssociationDescription);
        tvDomains = findViewById(R.id.tvDomains);
        tvAssociationEmail = findViewById(R.id.tvAssociationEmail);
        tvAssociationPhone = findViewById(R.id.tvAssociationPhone);
        tvAssociationWebsite = findViewById(R.id.tvAssociationWebsite);
        tvMemberSince = findViewById(R.id.tvMemberSince);

        View btnBack = findViewById(R.id.btnBack);
        View btnEditAssociation = findViewById(R.id.btnEditAssociation);
        View layoutPrivateContact = findViewById(R.id.layoutPrivateContact);
        View layoutLinks = findViewById(R.id.layoutLinks);
        View btnLogout = findViewById(R.id.btnLogout);
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);

        // Le site web est cliquable
        tvAssociationWebsite.setOnClickListener(v -> openWebsite());

        if (isPublicProfile) {
            // Profil public : on cache tout ce qui est privé
            btnBack.setVisibility(View.VISIBLE);
            btnEditAssociation.setVisibility(View.GONE);
            layoutPrivateContact.setVisibility(View.GONE);   // e-mail et téléphone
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

        // L'e-mail de contact et le téléphone (privés) ne sont lus que pour mon profil
        repository.getProfile(profileUid, !isPublicProfile,
                new AssociationRepository.LoadCallback() {
                    @Override
                    public void onLoaded(Association association) {
                        if (isFinishing() || isDestroyed()) return;
                        fillScreen(association);
                    }

                    @Override
                    public void onError(@StringRes int messageResId) {
                        if (isFinishing() || isDestroyed()) return;
                        Toast.makeText(AssociationProfileActivity.this,
                                messageResId, Toast.LENGTH_LONG).show();
                    }
                });
    }

    private void fillScreen(Association a) {
        tvAssociationName.setText(text(a.getNom()));
        tvAssociationSlogan.setText(text(a.getSlogan()));
        tvAssociationCity.setText(text(a.getVille()));
        tvAssociationDescription.setText(text(a.getDescription()));
        tvDomains.setText(text(a.getDomainesAction()));

        // Site web : masqué s'il est vide
        currentWebsite = text(a.getSiteWeb());
        tvAssociationWebsite.setText(currentWebsite);
        tvAssociationWebsite.setVisibility(currentWebsite.isEmpty() ? View.GONE : View.VISIBLE);

        // Membre depuis
        if (a.getCreatedAt() != null) {
            String month = new SimpleDateFormat("MMMM yyyy", Locale.ENGLISH)
                    .format(a.getCreatedAt());
            tvMemberSince.setText(getString(R.string.member_since_format, month));
        }

        // Informations privées : seulement sur mon profil
        if (!isPublicProfile) {
            tvAssociationEmail.setText(text(a.getEmailContact()));
            tvAssociationPhone.setText(text(a.getTelephone()));
        }

        // Logo : affiché seulement si une URL existe (Storage reporté)
        String logoUrl = a.getLogoUrl();
        if (logoUrl != null && !logoUrl.isEmpty()) {
            Glide.with(this).load(logoUrl).centerCrop().into(ivAssociationLogo);
        }
    }

    // Ouvre le site web de l'association dans le navigateur
    private void openWebsite() {
        if (currentWebsite.isEmpty()) return;
        String url = currentWebsite.startsWith("http") ? currentWebsite : "https://" + currentWebsite;
        try {
            startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse(url)));
        } catch (ActivityNotFoundException ignored) {
            // Aucun navigateur disponible : on ne fait rien
        }
    }

    // ------------------------------------------------------------
    // Boutons et navigation de MON profil
    // ------------------------------------------------------------
    private void setupOwnProfile(BottomNavigationView bottomNav) {
        View btnEditAssociation = findViewById(R.id.btnEditAssociation);
        View rowPartners = findViewById(R.id.rowPartners);
        View rowContact = findViewById(R.id.rowContact);
        View btnLogout = findViewById(R.id.btnLogout);

        btnEditAssociation.setOnClickListener(v ->
                startActivity(new Intent(this, EditAssociationProfileActivity.class)));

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
        bottomNav.setSelectedItemId(R.id.nav_profile_association);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_dashboard) {
                Intent intent = new Intent(this, AssociationHomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            } else if (id == R.id.nav_events) {
                // Écran du binôme 2 : écran provisoire en attendant
                openPlaceholder(getString(R.string.nav_events));
            } else if (id == R.id.nav_participants) {
                // Écran du binôme 2 : écran provisoire en attendant
                openPlaceholder(getString(R.string.nav_participants));
            }

            // true seulement pour Profile : on reste ici
            return id == R.id.nav_profile_association;
        });
    }

    private void openPlaceholder(String title) {
        Intent intent = new Intent(this, PlaceholderActivity.class);
        intent.putExtra(PlaceholderActivity.EXTRA_TITLE, title);
        startActivity(intent);
    }

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;
    }
}