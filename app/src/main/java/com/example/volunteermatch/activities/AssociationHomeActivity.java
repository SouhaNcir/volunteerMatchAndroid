package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;

import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteermatch.R;
import com.example.volunteermatch.firebase.AssociationRepository;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.models.Association;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class AssociationHomeActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_association_home);

        // Zone containerBinome2 : réservée au contenu du binôme 2

        loadAssociationName();
        setupBottomNav();
    }

    // Affiche le nom de l'association connectée
    private void loadAssociationName() {
        String uid = new AuthManager().getCurrentUid();
        if (uid == null) return;

        TextView tvAssociationName = findViewById(R.id.tvAssociationName);

        new AssociationRepository().getProfile(uid, false,
                new AssociationRepository.LoadCallback() {
                    @Override
                    public void onLoaded(Association association) {
                        if (isFinishing() || isDestroyed()) return;
                        String name = association.getNom();
                        tvAssociationName.setText(name == null ? "" : name);
                    }

                    @Override
                    public void onError(@StringRes int messageResId) {
                        // Le nom reste vide : pas de message pour ne pas gêner l'accueil
                    }
                });
    }

    private void setupBottomNav() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_dashboard);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_events) {
                // Écran du binôme 2 : écran provisoire en attendant
                openPlaceholder(getString(R.string.nav_events));
            } else if (id == R.id.nav_participants) {
                // Écran du binôme 2 : écran provisoire en attendant
                openPlaceholder(getString(R.string.nav_participants));
            } else if (id == R.id.nav_profile_association) {
                startActivity(new Intent(this, AssociationProfileActivity.class));
            }

            // true seulement pour Dashboard : on reste ici
            return id == R.id.nav_dashboard;
        });
    }

    private void openPlaceholder(String title) {
        Intent intent = new Intent(this, PlaceholderActivity.class);
        intent.putExtra(PlaceholderActivity.EXTRA_TITLE, title);
        startActivity(intent);
    }
}