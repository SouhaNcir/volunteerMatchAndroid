package com.example.volunteersmatch.common;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.databinding.FragmentPlaceholderBinding;
import com.example.volunteersmatch.dev.DevLoginActivity;
import com.example.volunteersmatch.reviews.ReviewsActivity;

public class PlaceholderFragment extends Fragment {
    private static final String ARG_TITLE = "title";
    private static final String ARG_LOGOUT = "logout";

    private FragmentPlaceholderBinding binding;

    public static PlaceholderFragment newInstance(String title, boolean showLogout) {
        PlaceholderFragment f = new PlaceholderFragment();
        Bundle b = new Bundle();
        b.putString(ARG_TITLE, title);
        b.putBoolean(ARG_LOGOUT, showLogout);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentPlaceholderBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        SessionManager session = new SessionManager(requireContext());

        binding.txtTitle.setText(args.getString(ARG_TITLE));
        binding.txtInfo.setText(getString(R.string.placeholder_signed_in,
                session.getUserName(), session.getRole()));

        boolean profileScreen = args.getBoolean(ARG_LOGOUT);
        binding.btnLogoutDev.setVisibility(profileScreen ? View.VISIBLE : View.GONE);
        binding.btnMyReviews.setVisibility(profileScreen ? View.VISIBLE : View.GONE);

        binding.btnMyReviews.setOnClickListener(v -> {
            Intent i = new Intent(requireContext(), ReviewsActivity.class);
            i.putExtra(ReviewsActivity.EXTRA_TARGET_ID, session.getUserId());
            i.putExtra(ReviewsActivity.EXTRA_TARGET_NAME, session.getUserName());
            startActivity(i);
        });

        binding.btnLogoutDev.setOnClickListener(v -> {
            session.clear();
            Intent i = new Intent(requireContext(), DevLoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}