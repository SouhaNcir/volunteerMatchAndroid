package com.example.volunteermatch.activities;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteermatch.R;
import com.example.volunteermatch.adapters.AssociationAdapter;
import com.example.volunteermatch.models.Association;

import java.util.ArrayList;
import java.util.List;

public class AssociationListActivity extends AppCompatActivity {
    private AssociationAdapter adapter;
    private RecyclerView rvAssociations;
    private TextView tvEmpty;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_association_list);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.listAssoc), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
        ImageView btnBack = findViewById(R.id.btnBack);
        rvAssociations = findViewById(R.id.rvAssociations);
        tvEmpty = findViewById(R.id.tvEmpty);

        btnBack.setOnClickListener(v -> finish());

        adapter = new AssociationAdapter(this::openAssociationProfile);
        rvAssociations.setAdapter(adapter);

        showAssociations(loadTestAssociations());   // TEST : à remplacer par Firestore
    }

    // Affiche la liste, ou le message si elle est vide
    private void showAssociations(List<Association> associations) {
        adapter.setAssociations(associations);

        boolean empty = associations.isEmpty();
        tvEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
        rvAssociations.setVisibility(empty ? View.GONE : View.VISIBLE);
    }

    // Ouvre le profil public en envoyant l'identifiant de l'association
    private void openAssociationProfile(Association association) {
        Intent intent = new Intent(this, AssociationProfileActivity.class);
        intent.putExtra(AssociationProfileActivity.EXTRA_ASSOCIATION_ID, association.getUid());
        startActivity(intent);
    }

    // ------------------------------------------------------------
    // TEST : associations de test, à supprimer avec Firestore
    // ------------------------------------------------------------
    private List<Association> loadTestAssociations() {
        List<Association> list = new ArrayList<>();
        for (int i = 1; i <= 3; i++) {
            Association a = new Association("test_association_" + i, "Test association " + i, "Test city");
            a.setDescription("Test description");
            a.setDomainesAction(getString(R.string.chip_environment));
            list.add(a);
        }
        return list;
    }
}