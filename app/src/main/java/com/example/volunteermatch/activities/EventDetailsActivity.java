package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.IntentCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.models.Event;

import java.text.SimpleDateFormat;
import java.util.Locale;

public class EventDetailsActivity extends AppCompatActivity {
    // Clé de l'Intent : l'événement à afficher
    public static final String EXTRA_EVENT = "extra_event";
    private Event event;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_event_details);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.detailEvent), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        // Lire l'événement envoyé par l'écran précédent
        event = IntentCompat.getSerializableExtra(getIntent(), EXTRA_EVENT, Event.class);
        if (event == null) {
            finish();
            return;
        }

        ImageView btnBack = findViewById(R.id.btnBack);
        TextView tvViewAssociation = findViewById(R.id.tvViewAssociation);

        btnBack.setOnClickListener(v -> finish());

        // Ouvrir le profil public de l'association organisatrice
        tvViewAssociation.setOnClickListener(v -> openAssociationProfile());

        // TODO binôme 2 : btnJoinEvent (participation) ; pas de logique ici

        fillScreen();
    }

    // Remplit tous les composants avec les données de l'événement
    private void fillScreen() {
        ImageView ivEventHero = findViewById(R.id.ivEventHero);
        TextView tvEventCategory = findViewById(R.id.tvEventCategory);
        TextView tvEventTitle = findViewById(R.id.tvEventTitle);
        TextView tvEventOrganizer = findViewById(R.id.tvEventOrganizer);
        TextView tvEventDateTime = findViewById(R.id.tvEventDateTime);
        TextView tvEventLocation = findViewById(R.id.tvEventLocation);
        TextView tvEventDescription = findViewById(R.id.tvEventDescription);
        TextView tvVolunteersCount = findViewById(R.id.tvVolunteersCount);
        TextView tvPlacesInfo = findViewById(R.id.tvPlacesInfo);

        // Image
        String imageUrl = event.getImageUrl();
        if (imageUrl != null && !imageUrl.isEmpty()) {
            Glide.with(this).load(imageUrl).centerCrop().into(ivEventHero);
        }

        // Textes simples
        tvEventCategory.setText(text(event.getCategorie()));
        tvEventTitle.setText(text(event.getTitre()));
        tvEventLocation.setText(text(event.getLieu()));
        tvEventDescription.setText(text(event.getDescription()));

        // Textes composés (modèles de strings.xml)
        tvEventOrganizer.setText(getString(
                R.string.event_by_format, text(event.getAssociationNom())));

        String day = "";
        if (event.getDate() != null) {
            day = new SimpleDateFormat("EEE d MMM yyyy", Locale.ENGLISH).format(event.getDate());
        }
        tvEventDateTime.setText(getString(R.string.event_date_time_format,
                day, text(event.getHeureDebut()), text(event.getHeureFin())));

        int registered = event.getNombrePlaces() - event.getPlacesRestantes();
        tvVolunteersCount.setText(getString(R.string.event_volunteers_format,
                registered, event.getNombrePlaces()));
        tvPlacesInfo.setText(getString(R.string.event_places_hours_format,
                event.getPlacesRestantes(), event.getHeuresBenevolat()));
    }

    // Ouvre le profil public de l'association (si son identifiant est connu)
    private void openAssociationProfile() {
        String associationId = event.getAssociationId();
        if (associationId == null || associationId.isEmpty()) {
            return;
        }
        Intent intent = new Intent(this, AssociationProfileActivity.class);
        intent.putExtra(AssociationProfileActivity.EXTRA_ASSOCIATION_ID, associationId);
        startActivity(intent);
    }

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;

    }
}