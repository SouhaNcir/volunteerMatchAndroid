package com.example.volunteersmatch.notifications;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.UiUtils;
import com.example.volunteersmatch.databinding.ActivityNotificationsBinding;

public class NotificationsActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        ActivityNotificationsBinding binding = ActivityNotificationsBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());
        UiUtils.applyInsets(binding.getRoot());

        binding.btnBack.setOnClickListener(v -> finish());

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, NotificationsFragment.newInstance(
                            getString(R.string.title_notifications),
                            getString(R.string.subtitle_notifications)))
                    .commit();
        }
    }
}