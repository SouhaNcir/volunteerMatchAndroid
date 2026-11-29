package com.example.volunteersmatch.participant.home;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.adapters.EventCardAdapter;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.databinding.FragmentHomeBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.notifications.NotificationBell;
import com.example.volunteersmatch.participant.details.EventDetailActivity;
import com.example.volunteersmatch.services.EventRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** TEMPORARY Home: greeting + notification bell + next events. Replaced by team 1's Home at merge. */
public class HomeFragment extends Fragment {

    private FragmentHomeBinding binding;
    private EventCardAdapter adapter;
    private NotificationBell bell;
    private final EventRepository repo = new EventRepository();
    private ListenerRegistration registration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentHomeBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        SessionManager session = new SessionManager(requireContext());
        String name = session.getUserName() == null ? "" : session.getUserName().trim();
        String first = name.isEmpty() ? "friend" : name.split(" ")[0];
        binding.txtGreeting.setText(getString(R.string.home_greeting, first));

        bell = new NotificationBell(requireContext(), binding.bell, session.getUserId());

        adapter = new EventCardAdapter(event -> {
            Intent i = new Intent(requireContext(), EventDetailActivity.class);
            i.putExtra(EventDetailActivity.EXTRA_EVENT_ID, event.id);
            startActivity(i);
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);
    }

    @Override
    public void onStart() {
        super.onStart();
        bell.start();
        registration = repo.listenActiveEvents(new EventRepository.Callback<List<Event>>() {
            @Override
            public void onSuccess(List<Event> events) {
                if (binding == null) return;
                Date now = new Date();
                List<Event> upcoming = new ArrayList<>();
                for (Event e : events) {
                    if (e.endAt != null && e.endAt.toDate().after(now)) upcoming.add(e);
                }
                Collections.sort(upcoming, (a, b) -> a.startAt.compareTo(b.startAt));
                if (upcoming.size() > 5) upcoming = new ArrayList<>(upcoming.subList(0, 5));
                adapter.submit(upcoming);
                binding.txtEmpty.setVisibility(upcoming.isEmpty() ? View.VISIBLE : View.GONE);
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