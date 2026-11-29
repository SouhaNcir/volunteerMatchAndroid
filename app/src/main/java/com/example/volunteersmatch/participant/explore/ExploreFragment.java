package com.example.volunteersmatch.participant.explore;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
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
import com.example.volunteersmatch.databinding.FragmentExploreBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.participant.details.EventDetailActivity;
import com.example.volunteersmatch.services.EventRepository;
import com.google.android.material.chip.Chip;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ExploreFragment extends Fragment {

    private FragmentExploreBinding binding;
    private EventCardAdapter adapter;
    private final EventRepository repo = new EventRepository();
    private ListenerRegistration registration;

    private final List<Event> allEvents = new ArrayList<>();
    private String category = "";
    private String query = "";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentExploreBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        adapter = new EventCardAdapter(event -> {
            Intent i = new Intent(requireContext(), EventDetailActivity.class);
            i.putExtra(EventDetailActivity.EXTRA_EVENT_ID, event.id);
            startActivity(i);
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);

        binding.inputSearch.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {}

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {}

            @Override
            public void afterTextChanged(Editable s) {
                query = s.toString();
                applyFilter();
            }
        });

        binding.chipGroup.setOnCheckedStateChangeListener((group, checkedIds) -> {
            if (checkedIds.isEmpty()) {
                category = "";
            } else {
                Chip chip = group.findViewById(checkedIds.get(0));
                category = chip.getTag() == null ? "" : chip.getTag().toString();
            }
            applyFilter();
        });
    }

    @Override
    public void onStart() {
        super.onStart();
        registration = repo.listenActiveEvents(new EventRepository.Callback<List<Event>>() {
            @Override
            public void onSuccess(List<Event> events) {
                if (binding == null) return;
                Date now = new Date();
                allEvents.clear();
                for (Event e : events) {
                    if (e.endAt != null && e.endAt.toDate().after(now)) {
                        allEvents.add(e);
                    }
                }
                Collections.sort(allEvents, (a, b) -> a.startAt.compareTo(b.startAt));
                applyFilter();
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

    private void applyFilter() {
        if (binding == null) return;
        String q = query.trim().toLowerCase(Locale.ENGLISH);
        List<Event> out = new ArrayList<>();
        for (Event e : allEvents) {
            if (!category.isEmpty() && !category.equals(e.category)) continue;
            if (!q.isEmpty() && !matches(e, q)) continue;
            out.add(e);
        }
        adapter.submit(out);
        binding.txtEmpty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
    }

    private boolean matches(Event e, String q) {
        return contains(e.title, q) || contains(e.associationName, q)
                || contains(e.location, q) || contains(e.category, q)
                || contains(e.description, q);
    }

    private boolean contains(String value, String q) {
        return value != null && value.toLowerCase(Locale.ENGLISH).contains(q);
    }
}