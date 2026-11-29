package com.example.volunteermatch.activities;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.adapters.EventAdapter;
import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.EventRepository;
import com.example.volunteermatch.firebase.ParticipantRepository;
import com.example.volunteermatch.models.Event;
import com.example.volunteermatch.models.Participant;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Locale;

public class ParticipantHomeActivity extends AppCompatActivity {

    // Nombre maximum de lignes par liste
    private static final int MAX_ROWS = 5;

    private final List<Event> allEvents = new ArrayList<>();
    private boolean eventsLoaded = false;

    // Profil de l'utilisateur (sert à choisir les événements proposés)
    private String userCity = "";
    private String userInterests = "";

    private EventAdapter featuredAdapter;
    private EventAdapter nearYouAdapter;
    private EventAdapter pickedAdapter;

    private View sectionNearYou;
    private View tvPickedTitle;
    private RecyclerView rvFeatured;
    private RecyclerView rvNearYou;
    private RecyclerView rvPicked;

    private TextView[] chips;
    private String selectedCategory = null; // null = aucune catégorie choisie

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_participant_home);

        setupRecyclerViews();
        setupChips();
        setupClicks();
        setupBottomNav();

        loadProfile();
        loadEvents();
    }

    // ------------------------------------------------------------
    // Profil : salut, photo, ville et centres d'intérêt
    // ------------------------------------------------------------
    private void loadProfile() {
        String uid = new AuthManager().getCurrentUid();
        if (uid == null) return;

        TextView tvGreeting = findViewById(R.id.tvGreeting);
        ImageView ivAvatar = findViewById(R.id.ivAvatar);

        new ParticipantRepository().getProfile(uid, false,
                new ParticipantRepository.LoadCallback() {
                    @Override
                    public void onLoaded(Participant participant) {
                        if (isFinishing() || isDestroyed()) return;

                        String fullName = participant.getNomComplet();
                        if (fullName != null && !fullName.trim().isEmpty()) {
                            // Premier mot du nom complet
                            String firstName = fullName.trim().split("\\s+")[0];
                            tvGreeting.setText(getString(R.string.home_greeting_format, firstName));
                        }

                        String photoUrl = participant.getPhotoUrl();
                        if (photoUrl != null && !photoUrl.isEmpty()) {
                            Glide.with(ParticipantHomeActivity.this)
                                    .load(photoUrl).centerCrop().into(ivAvatar);
                        }

                        userCity = participant.getVille() == null ? "" : participant.getVille().trim();
                        userInterests = participant.getInterets() == null
                                ? "" : participant.getInterets().trim();
                        applyFilter();
                    }

                    @Override
                    public void onError(int messageResId) {
                        // Le salut reste vide : pas de message pour ne pas gêner l'accueil
                    }
                });
    }

    // ------------------------------------------------------------
    // Événements : lecture dans Firestore
    // ------------------------------------------------------------
    private void loadEvents() {
        new EventRepository().getUpcomingEvents(new EventRepository.EventsCallback() {
            @Override
            public void onLoaded(List<Event> events) {
                if (isFinishing() || isDestroyed()) return;
                allEvents.clear();
                allEvents.addAll(events);
                eventsLoaded = true;
                applyFilter();
            }

            @Override
            public void onError(int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                eventsLoaded = true;
                applyFilter();
                Toast.makeText(ParticipantHomeActivity.this, messageResId, Toast.LENGTH_LONG).show();
            }
        });
    }

    // ------------------------------------------------------------
    // RecyclerView : un Adapter par liste
    // ------------------------------------------------------------
    private void setupRecyclerViews() {
        sectionNearYou = findViewById(R.id.sectionNearYou);
        tvPickedTitle = findViewById(R.id.tvPickedTitle);
        rvFeatured = findViewById(R.id.rvFeatured);
        rvNearYou = findViewById(R.id.rvNearYou);
        rvPicked = findViewById(R.id.rvPicked);

        featuredAdapter = new EventAdapter(EventAdapter.TYPE_CARD, this::openEventDetails);
        nearYouAdapter = new EventAdapter(EventAdapter.TYPE_ROW, this::openEventDetails);
        pickedAdapter = new EventAdapter(EventAdapter.TYPE_ROW, this::openEventDetails);

        rvFeatured.setAdapter(featuredAdapter);
        rvNearYou.setAdapter(nearYouAdapter);
        rvPicked.setAdapter(pickedAdapter);
    }

    // ------------------------------------------------------------
    // Puces de catégories
    // ------------------------------------------------------------
    private void setupChips() {
        TextView chipEnvironment = findViewById(R.id.chipEnvironment);
        TextView chipEducation = findViewById(R.id.chipEducation);
        TextView chipHealth = findViewById(R.id.chipHealth);
        TextView chipCommunity = findViewById(R.id.chipCommunity);

        chips = new TextView[]{chipEnvironment, chipEducation, chipHealth, chipCommunity};

        for (TextView chip : chips) {
            chip.setOnClickListener(v -> onChipClicked(chip));
        }
    }

    // Sélectionne la puce touchée (ou annule le filtre si elle l'était déjà)
    private void onChipClicked(TextView clicked) {
        boolean wasSelected = clicked.isSelected();

        for (TextView chip : chips) {
            chip.setSelected(false);
        }

        if (wasSelected) {
            selectedCategory = null;
        } else {
            clicked.setSelected(true);
            selectedCategory = clicked.getText().toString();
        }
        applyFilter();
    }

    // ------------------------------------------------------------
    // Répartition des événements dans les trois listes
    // ------------------------------------------------------------
    private void applyFilter() {
        // Rien à afficher tant que les événements ne sont pas arrivés
        if (!eventsLoaded) return;

        // 1) Filtre par catégorie (puces)
        List<Event> remaining = new ArrayList<>();
        for (Event e : allEvents) {
            if (selectedCategory == null || selectedCategory.equalsIgnoreCase(e.getCategorie())) {
                remaining.add(e);
            }
        }

        // 2) Grande carte : le prochain événement
        List<Event> featured = new ArrayList<>();
        if (!remaining.isEmpty()) {
            featured.add(remaining.remove(0));
        }

        // 3) Near you : le lieu contient la ville de l'utilisateur
        List<Event> nearYou = new ArrayList<>();
        if (!userCity.isEmpty()) {
            Iterator<Event> it = remaining.iterator();
            while (it.hasNext() && nearYou.size() < MAX_ROWS) {
                Event e = it.next();
                if (contains(e.getLieu(), userCity)) {
                    nearYou.add(e);
                    it.remove();
                }
            }
        }

        // 4) Picked for you : catégorie ou titre correspondant aux centres d'intérêt
        //    (sans centres d'intérêt : les événements restants)
        List<Event> picked = new ArrayList<>();
        if (userInterests.isEmpty()) {
            for (Event e : remaining) {
                if (picked.size() < MAX_ROWS) picked.add(e);
            }
        } else {
            String[] interests = userInterests.split("[,;]");
            for (Event e : remaining) {
                if (picked.size() >= MAX_ROWS) break;
                for (String interest : interests) {
                    String token = interest.trim();
                    if (!token.isEmpty()
                            && (contains(e.getCategorie(), token) || contains(e.getTitre(), token))) {
                        picked.add(e);
                        break;
                    }
                }
            }
        }

        // 5) Affichage ; une liste vide est masquée avec son titre
        featuredAdapter.setEvents(featured);
        nearYouAdapter.setEvents(nearYou);
        pickedAdapter.setEvents(picked);

        rvFeatured.setVisibility(featured.isEmpty() ? View.GONE : View.VISIBLE);
        sectionNearYou.setVisibility(nearYou.isEmpty() ? View.GONE : View.VISIBLE);
        rvNearYou.setVisibility(nearYou.isEmpty() ? View.GONE : View.VISIBLE);
        tvPickedTitle.setVisibility(picked.isEmpty() ? View.GONE : View.VISIBLE);
        rvPicked.setVisibility(picked.isEmpty() ? View.GONE : View.VISIBLE);
    }

    // true si "value" contient "query" (sans tenir compte des majuscules)
    private static boolean contains(String value, String query) {
        return value != null
                && value.toLowerCase(Locale.ROOT).contains(query.toLowerCase(Locale.ROOT));
    }

    // ------------------------------------------------------------
    // Clics : recherche et "See all" ouvrent Explore
    // ------------------------------------------------------------
    private void setupClicks() {
        View searchBar = findViewById(R.id.searchBar);
        TextView tvSeeAll = findViewById(R.id.tvSeeAll);

        searchBar.setOnClickListener(v -> openExplore());
        tvSeeAll.setOnClickListener(v -> openExplore());
    }

    private void openExplore() {
        startActivity(new Intent(this, ExploreActivity.class));
    }

    // Ouvre le détail en envoyant l'événement dans l'Intent
    private void openEventDetails(Event event) {
        Intent intent = new Intent(this, EventDetailsActivity.class);
        intent.putExtra(EventDetailsActivity.EXTRA_EVENT, event);
        startActivity(intent);
    }

    // ------------------------------------------------------------
    // Barre de navigation du bas
    // ------------------------------------------------------------
    private void setupBottomNav() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_home);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_explore) {
                startActivity(new Intent(this, ExploreActivity.class));
            } else if (id == R.id.nav_my_events) {
                // Écran du binôme 2 : écran provisoire en attendant
                Intent intent = new Intent(this, PlaceholderActivity.class);
                intent.putExtra(PlaceholderActivity.EXTRA_TITLE, getString(R.string.nav_my_events));
                startActivity(intent);
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ParticipantProfileActivity.class));
            }

            // true seulement pour Home : on reste ici, les autres ouvrent un autre écran
            return id == R.id.nav_home;
        });
    }
}