package com.example.volunteersmatch.association.participants;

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
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.databinding.FragmentParticipantsBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.services.EventRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Date;
import java.util.List;

/** Lists the association's events; tapping one opens its volunteers. */
public class ParticipantsFragment extends Fragment {

    private FragmentParticipantsBinding binding;
    private EventCardAdapter adapter;
    private final EventRepository repo = new EventRepository();
    private ListenerRegistration registration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentParticipantsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        adapter = new EventCardAdapter(event -> {
            Intent i = new Intent(requireContext(), EventParticipantsActivity.class);
            i.putExtra(EventParticipantsActivity.EXTRA_EVENT_ID, event.id);
            startActivity(i);
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);
    }

    @Override
    public void onStart() {
        super.onStart();
        String uid = new SessionManager(requireContext()).getUserId();
        registration = repo.listenAssociationEvents(uid, new EventRepository.Callback<List<Event>>() {
            @Override
            public void onSuccess(List<Event> events) {
                if (binding == null) return;
                final Date now = new Date();
                List<Event> out = new ArrayList<>();
                for (Event e : events) {
                    if (Constants.EVENT_ACTIVE.equals(e.status)) out.add(e);
                }
                // Upcoming first (soonest first), then ended (most recent first)
                Collections.sort(out, (a, b) -> {
                    boolean aUp = a.endAt.toDate().after(now);
                    boolean bUp = b.endAt.toDate().after(now);
                    if (aUp != bUp) return aUp ? -1 : 1;
                    int c = a.startAt.compareTo(b.startAt);
                    return aUp ? c : -c;
                });
                adapter.submit(out);
                binding.txtEmpty.setVisibility(out.isEmpty() ? View.VISIBLE : View.GONE);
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
}