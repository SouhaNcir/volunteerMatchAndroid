package com.example.volunteersmatch.participant;

import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.PlaceholderFragment;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityMainParticipantBinding;
import com.example.volunteersmatch.participant.explore.ExploreFragment;
import com.example.volunteersmatch.participant.home.HomeFragment;
import com.example.volunteersmatch.participant.myevents.MyEventsFragment;
import com.example.volunteersmatch.services.NotificationRepository;

public class MainParticipantActivity extends AppCompatActivity {

    public static final String EXTRA_OPEN_MY_EVENTS = "open_my_events";

    private ActivityMainParticipantBinding binding;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityMainParticipantBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.bottomNav.setOnItemSelectedListener(item -> {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, fragmentFor(item.getItemId()))
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            boolean openMyEvents = getIntent().getBooleanExtra(EXTRA_OPEN_MY_EVENTS, false);
            binding.bottomNav.setSelectedItemId(openMyEvents ? R.id.nav_my_events : R.id.nav_home);
        }

        // Day-before reminders are generated when the app opens.
        new NotificationRepository().checkReminders(new SessionManager(this).getUserId());
    }

    public void openExplore() {
        binding.bottomNav.setSelectedItemId(R.id.nav_explore);
    }

    // Replace each placeholder with the real fragment as we build it.
    @NonNull
    private Fragment fragmentFor(int itemId) {
        if (itemId == R.id.nav_explore) {
            return new ExploreFragment();
        } else if (itemId == R.id.nav_my_events) {
            return new MyEventsFragment();
        } else if (itemId == R.id.nav_profile) {
            return PlaceholderFragment.newInstance(getString(R.string.title_profile), true);
        }
        return new HomeFragment();
    }
}