package com.example.volunteermatch.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.app.DatePickerDialog;
import android.content.Intent;
import android.graphics.Color;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;

import com.example.volunteermatch.firebase.AuthManager;
import com.example.volunteermatch.firebase.EventRepository;
import com.example.volunteermatch.firebase.ParticipantRepository;
import com.example.volunteermatch.models.Participant;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteermatch.R;
import com.example.volunteermatch.adapters.EventAdapter;
import com.example.volunteermatch.models.Event;
import com.google.android.material.bottomnavigation.BottomNavigationView;
import com.google.android.material.bottomsheet.BottomSheetBehavior;
import com.google.android.material.bottomsheet.BottomSheetDialog;
import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.example.volunteermatch.R;


public class ExploreActivity extends AppCompatActivity {
    private final List<Event> allEvents = new ArrayList<>();
    private boolean eventsLoaded = false;
    private EventAdapter adapter;

    private EditText etSearch;
    private RecyclerView rvEvents;
    private View layoutEmpty;

    private TextView chipAll;
    private TextView[] topChips;

    // État des filtres (modifié par la recherche, les puces et le panneau)
    private String selectedCategory = null;   // null = toutes les catégories
    private Date filterDate = null;
    private String filterLocation = "";
    private String filterAssociation = "";

    // État temporaire du panneau (appliqué seulement avec le bouton Apply)
    private String dialogCategory = null;
    private Date dialogDate = null;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_explore);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.explore), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        loadSubtitle();
        etSearch = findViewById(R.id.etSearch);
        rvEvents = findViewById(R.id.rvEvents);
        layoutEmpty = findViewById(R.id.layoutEmpty);

        setupList();
        setupSearch();
        setupChips();
        setupFilterButton();
        setupBottomNav();

        updateTopChips();
        loadEvents();
    }

    // ------------------------------------------------------------
    // Liste
    // ------------------------------------------------------------
    private void setupList() {
        adapter = new EventAdapter(EventAdapter.TYPE_EXPLORE, this::openEventDetails);
        rvEvents.setAdapter(adapter);
    }

    private void openEventDetails(Event event) {
        Intent intent = new Intent(this, EventDetailsActivity.class);
        intent.putExtra(EventDetailsActivity.EXTRA_EVENT, event);
        startActivity(intent);
    }

    // ------------------------------------------------------------
    // Recherche en direct
    // ------------------------------------------------------------
    private void setupSearch() {
        etSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) { }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                applyFilters();
            }

            @Override
            public void afterTextChanged(Editable s) { }
        });

        // Touche "recherche" du clavier : on referme simplement le clavier
        etSearch.setOnEditorActionListener((v, actionId, event) -> {
            if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                InputMethodManager imm =
                        (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
                imm.hideSoftInputFromWindow(etSearch.getWindowToken(), 0);
                etSearch.clearFocus();
                return true;
            }
            return false;
        });
    }

    // ------------------------------------------------------------
    // Puces de catégories du haut
    // ------------------------------------------------------------
    private void setupChips() {
        chipAll = findViewById(R.id.chipAll);
        TextView chipEnvironment = findViewById(R.id.chipEnvironment);
        TextView chipEducation = findViewById(R.id.chipEducation);
        TextView chipHealth = findViewById(R.id.chipHealth);
        TextView chipCommunity = findViewById(R.id.chipCommunity);

        topChips = new TextView[]{chipAll, chipEnvironment, chipEducation, chipHealth, chipCommunity};

        for (TextView chip : topChips) {
            chip.setOnClickListener(v -> {
                boolean alreadySelected = chip.isSelected();
                if (chip == chipAll || alreadySelected) {
                    selectedCategory = null;
                } else {
                    selectedCategory = chip.getText().toString();
                }
                updateTopChips();
                applyFilters();
            });
        }
    }

    // Met en bleu la puce qui correspond à la catégorie choisie
    private void updateTopChips() {
        for (TextView chip : topChips) {
            boolean selected;
            if (chip == chipAll) {
                selected = (selectedCategory == null);
            } else {
                selected = selectedCategory != null
                        && selectedCategory.equalsIgnoreCase(chip.getText().toString());
            }
            chip.setSelected(selected);
        }
    }

    // ------------------------------------------------------------
    // Application de TOUS les filtres
    // ------------------------------------------------------------
    private void applyFilters() {
        String query = etSearch.getText().toString().trim().toLowerCase(Locale.ROOT);
        String location = filterLocation.trim().toLowerCase(Locale.ROOT);
        String association = filterAssociation.trim().toLowerCase(Locale.ROOT);

        List<Event> result = new ArrayList<>();

        for (Event e : allEvents) {
            // Recherche : titre ou catégorie
            if (!query.isEmpty()
                    && !contains(e.getTitre(), query)
                    && !contains(e.getCategorie(), query)) {
                continue;
            }
            // Catégorie
            if (selectedCategory != null && !selectedCategory.equalsIgnoreCase(e.getCategorie())) {
                continue;
            }
            // Lieu
            if (!location.isEmpty() && !contains(e.getLieu(), location)) {
                continue;
            }
            // Association
            if (!association.isEmpty() && !contains(e.getAssociationNom(), association)) {
                continue;
            }
            // Date
            if (filterDate != null && !isSameDay(filterDate, e.getDate())) {
                continue;
            }
            result.add(e);
        }

        adapter.setEvents(result);

        // Le message "aucun résultat" n'apparaît qu'une fois les événements chargés
        boolean empty = eventsLoaded && result.isEmpty();
        layoutEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvEvents.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // true si "value" contient "queryLower" (sans tenir compte des majuscules)
    private static boolean contains(String value, String queryLower) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(queryLower);
    }

    // true si les deux dates tombent le même jour
    private static boolean isSameDay(Date a, Date b) {
        if (a == null || b == null) return false;
        Calendar ca = Calendar.getInstance();
        Calendar cb = Calendar.getInstance();
        ca.setTime(a);
        cb.setTime(b);
        return ca.get(Calendar.YEAR) == cb.get(Calendar.YEAR)
                && ca.get(Calendar.DAY_OF_YEAR) == cb.get(Calendar.DAY_OF_YEAR);
    }

    // ------------------------------------------------------------
    // Panneau de filtres
    // ------------------------------------------------------------
    private void setupFilterButton() {
        View btnFilter = findViewById(R.id.btnFilter);
        btnFilter.setOnClickListener(v -> showFiltersDialog());
    }

    private void showFiltersDialog() {
        BottomSheetDialog dialog = new BottomSheetDialog(this);
        View view = LayoutInflater.from(this).inflate(R.layout.dialog_filters, null);
        dialog.setContentView(view);

        // Fond transparent : on voit les coins arrondis de notre propre fond
        ((View) view.getParent()).setBackgroundColor(Color.TRANSPARENT);
        // Panneau ouvert en grand dès l'affichage
        dialog.getBehavior().setSkipCollapsed(true);
        dialog.getBehavior().setState(BottomSheetBehavior.STATE_EXPANDED);

        TextView tvFilterDate = view.findViewById(R.id.tvFilterDate);
        EditText etFilterLocation = view.findViewById(R.id.etFilterLocation);
        EditText etFilterAssociation = view.findViewById(R.id.etFilterAssociation);
        MaterialButton btnReset = view.findViewById(R.id.btnResetFilters);
        MaterialButton btnApply = view.findViewById(R.id.btnApplyFilters);

        TextView[] chips = {
                view.findViewById(R.id.chipFilterEnvironment),
                view.findViewById(R.id.chipFilterEducation),
                view.findViewById(R.id.chipFilterHealth),
                view.findViewById(R.id.chipFilterCommunity)
        };

        // Préremplir avec les filtres actuellement appliqués
        dialogDate = filterDate;
        dialogCategory = selectedCategory;
        etFilterLocation.setText(filterLocation);
        etFilterAssociation.setText(filterAssociation);
        showDate(tvFilterDate);
        updateDialogChips(chips);

        // Choix de la date
        tvFilterDate.setOnClickListener(v -> {
            Calendar cal = Calendar.getInstance();
            if (dialogDate != null) {
                cal.setTime(dialogDate);
            }
            new DatePickerDialog(this, (picker, year, month, day) -> {
                Calendar chosen = Calendar.getInstance();
                chosen.set(year, month, day, 0, 0, 0);
                dialogDate = chosen.getTime();
                showDate(tvFilterDate);
            }, cal.get(Calendar.YEAR), cal.get(Calendar.MONTH),
                    cal.get(Calendar.DAY_OF_MONTH)).show();
        });

        // Choix de la catégorie (retoucher la puce l'annule)
        for (TextView chip : chips) {
            chip.setOnClickListener(v -> {
                String name = chip.getText().toString();
                if (name.equalsIgnoreCase(dialogCategory)) {
                    dialogCategory = null;
                } else {
                    dialogCategory = name;
                }
                updateDialogChips(chips);
            });
        }

        // Reset : on efface tous les filtres
        btnReset.setOnClickListener(v -> {
            filterDate = null;
            filterLocation = "";
            filterAssociation = "";
            selectedCategory = null;
            updateTopChips();
            applyFilters();
            dialog.dismiss();
        });

        // Apply : on enregistre les choix du panneau
        btnApply.setOnClickListener(v -> {
            filterDate = dialogDate;
            filterLocation = etFilterLocation.getText().toString().trim();
            filterAssociation = etFilterAssociation.getText().toString().trim();
            selectedCategory = dialogCategory;
            updateTopChips();
            applyFilters();
            dialog.dismiss();
        });

        dialog.show();
    }

    // Affiche la date choisie (champ vide = le texte d'aide s'affiche)
    private void showDate(TextView tvFilterDate) {
        if (dialogDate == null) {
            tvFilterDate.setText("");
        } else {
            tvFilterDate.setText(
                    new SimpleDateFormat("d MMM yyyy", Locale.ENGLISH).format(dialogDate));
        }
    }

    // Met en bleu la puce choisie dans le panneau
    private void updateDialogChips(TextView[] chips) {
        for (TextView chip : chips) {
            chip.setSelected(dialogCategory != null
                    && dialogCategory.equalsIgnoreCase(chip.getText().toString()));
        }
    }

    // ------------------------------------------------------------
    // Barre de navigation du bas
    // ------------------------------------------------------------
    private void setupBottomNav() {
        BottomNavigationView bottomNav = findViewById(R.id.bottomNav);
        bottomNav.setSelectedItemId(R.id.nav_explore);

        bottomNav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();

            if (id == R.id.nav_home) {
                // Revenir à l'accueil déjà ouvert, sans en empiler un nouveau
                Intent intent = new Intent(this, ParticipantHomeActivity.class);
                intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
                startActivity(intent);
            } else if (id == R.id.nav_my_events) {
                // Écran du binôme 2 : écran provisoire en attendant
                Intent intent = new Intent(this, PlaceholderActivity.class);
                intent.putExtra(PlaceholderActivity.EXTRA_TITLE, getString(R.string.nav_my_events));
                startActivity(intent);
            } else if (id == R.id.nav_profile) {
                startActivity(new Intent(this, ParticipantProfileActivity.class));
            }

            // true seulement pour Explore : on reste ici
            return id == R.id.nav_explore;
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
                applyFilters();
            }

            @Override
            public void onError(int messageResId) {
                if (isFinishing() || isDestroyed()) return;
                eventsLoaded = true;
                applyFilters();
                Toast.makeText(ExploreActivity.this, messageResId, Toast.LENGTH_LONG).show();
            }
        });
    }

    // "Opportunities around <ville>" avec la ville du participant connecté
    private void loadSubtitle() {
        String uid = new AuthManager().getCurrentUid();
        if (uid == null) return;

        TextView tvLocationSubtitle = findViewById(R.id.tvLocationSubtitle);

        new ParticipantRepository().getProfile(uid, false,
                new ParticipantRepository.LoadCallback() {
                    @Override
                    public void onLoaded(Participant participant) {
                        if (isFinishing() || isDestroyed()) return;
                        String city = participant.getVille();
                        if (city != null && !city.trim().isEmpty()) {
                            tvLocationSubtitle.setText(
                                    getString(R.string.explore_subtitle_format, city.trim()));
                        }
                    }

                    @Override
                    public void onError(int messageResId) {
                        // Le sous-titre reste vide
                    }
                });
    }

}