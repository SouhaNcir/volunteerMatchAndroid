package com.example.volunteersmatch.association;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.association.dashboard.DashboardFragment;
import com.example.volunteersmatch.association.events.AssociationEventsFragment;
import com.example.volunteersmatch.association.participants.ParticipantsFragment;
import com.example.volunteersmatch.common.PlaceholderFragment;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityMainAssociationBinding;

public class MainAssociationActivity extends AppCompatActivity {

    private ActivityMainAssociationBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainAssociationBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.bottomNav.setOnItemSelectedListener(item -> {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, fragmentFor(item.getItemId()))
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            binding.bottomNav.setSelectedItemId(R.id.nav_dashboard);
        }
    }

    // Replace each placeholder with the real fragment as we build it.
    @NonNull
    private Fragment fragmentFor(int itemId) {
        if (itemId == R.id.nav_events) {
            return new AssociationEventsFragment();
        } else if (itemId == R.id.nav_participants) {
            return new ParticipantsFragment();
        } else if (itemId == R.id.nav_assoc_profile) {
            return PlaceholderFragment.newInstance(getString(R.string.title_assoc_profile), true);
        }
        return new DashboardFragment();
    }
}