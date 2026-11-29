package com.example.volunteersmatch.association.dashboard;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.association.events.EventFormActivity;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.databinding.FragmentDashboardBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.notifications.NotificationBell;
import com.example.volunteersmatch.services.EventRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Date;
import java.util.List;

public class DashboardFragment extends Fragment {

    private FragmentDashboardBinding binding;
    private NotificationBell bell;
    private final EventRepository repo = new EventRepository();
    private ListenerRegistration registration;
    private String uid;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentDashboardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        uid = new SessionManager(requireContext()).getUserId();
        bell = new NotificationBell(requireContext(), binding.bell, uid);
        binding.btnCreate.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EventFormActivity.class)));
    }

    @Override
    public void onStart() {
        super.onStart();
        bell.start();
        registration = repo.listenAssociationEvents(uid, new EventRepository.Callback<List<Event>>() {
            @Override
            public void onSuccess(List<Event> events) {
                if (binding == null) return;
                Date now = new Date();
                int published = 0, registered = 0, completed = 0;
                for (Event e : events) {
                    if (Constants.EVENT_CANCELLED.equals(e.status)) continue;
                    published++;
                    registered += e.confirmedCount;
                    if (e.endAt != null && e.endAt.toDate().before(now)) completed++;
                }
                binding.txtPublished.setText(String.valueOf(published));
                binding.txtRegistered.setText(String.valueOf(registered));
                binding.txtCompleted.setText(String.valueOf(completed));
            }

            @Override
            public void onError(String message) {
                if (getContext() != null) {
                    Toast.makeText(getContext(), getString(R.string.err_generic, message), Toast.LENGTH_LONG).show();
                }
            }
        });
    }

    @Override
    public void onStop() {
        super.onStop();
        bell.stop();
        if (registration != null) {
            registration.remove();
            registration = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}