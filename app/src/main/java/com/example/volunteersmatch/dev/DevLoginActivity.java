package com.example.volunteersmatch.dev;

import android.content.Intent;
import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteersmatch.MainActivity;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityDevLoginBinding;
import com.google.firebase.Timestamp;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

/** TEMPORARY. Delete this package at merge. */
public class DevLoginActivity extends AppCompatActivity {

    private ActivityDevLoginBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityDevLoginBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.btnParticipantA.setOnClickListener(v ->
                login("dev_participant_1", Constants.ROLE_PARTICIPANT, "Afef Fekiri"));
        binding.btnParticipantB.setOnClickListener(v ->
                login("dev_participant_2", Constants.ROLE_PARTICIPANT, "Eya Abdelkhalek"));
        binding.btnAssociation.setOnClickListener(v ->
                login("dev_association_1", Constants.ROLE_ASSOCIATION, "Interact Golden Eagles"));
        binding.btnTestFirestore.setOnClickListener(v -> testFirestore());
    }

    private void login(String uid, String role, String name) {
        new SessionManager(this).saveDevSession(uid, role, name);
        startActivity(new Intent(this, MainActivity.class));
        finish();
    }

    private void testFirestore() {
        binding.txtTestResult.setText("Testing...");
        Map<String, Object> data = new HashMap<>();
        data.put("message", "hello from VolunteersMatch");
        data.put("createdAt", Timestamp.now());

        FirebaseFirestore.getInstance()
                .collection("dev_tests").document("ping")
                .set(data)
                .addOnSuccessListener(unused ->
                        binding.txtTestResult.setText("OK: Firestore write succeeded."))
                .addOnFailureListener(e ->
                        binding.txtTestResult.setText("ERROR: " + e.getMessage()));
    }
}