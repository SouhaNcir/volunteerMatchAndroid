package com.example.volunteersmatch.association.events;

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
import com.example.volunteersmatch.adapters.AssociationEventAdapter;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.databinding.FragmentAssocEventsBinding;
import com.example.volunteersmatch.models.Event;
import com.example.volunteersmatch.services.EventRepository;
import com.google.android.material.dialog.MaterialAlertDialogBuilder;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.Collections;
import java.util.Date;
import java.util.List;

public class AssociationEventsFragment extends Fragment {

    private FragmentAssocEventsBinding binding;
    private AssociationEventAdapter adapter;
    private final EventRepository repo = new EventRepository();
    private ListenerRegistration registration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentAssocEventsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        adapter = new AssociationEventAdapter(new AssociationEventAdapter.Listener() {
            @Override
            public void onEdit(Event event) {
                Intent i = new Intent(requireContext(), EventFormActivity.class);
                i.putExtra(EventFormActivity.EXTRA_EVENT_ID, event.id);
                startActivity(i);
            }

            @Override
            public void onCancel(Event event) {
                confirmCancel(event);
            }
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);

        binding.fabCreate.setOnClickListener(v ->
                startActivity(new Intent(requireContext(), EventFormActivity.class)));
    }

    @Override
    public void onStart() {
        super.onStart();
        String uid = new SessionManager(requireContext()).getUserId();
        registration = repo.listenAssociationEvents(uid, new EventRepository.Callback<List<Event>>() {
            @Override
            public void onSuccess(List<Event> events) {
                if (binding == null) return;
                sort(events);
                adapter.submit(events);
                binding.txtEmpty.setVisibility(events.isEmpty() ? View.VISIBLE : View.GONE);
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

    /** Upcoming events first (soonest first), then past/cancelled (most recent first). */
    private void sort(List<Event> events) {
        final Date now = new Date();
        Collections.sort(events, (a, b) -> {
            boolean aUp = isUpcoming(a, now);
            boolean bUp = isUpcoming(b, now);
            if (aUp != bUp) return aUp ? -1 : 1;
            int c = a.startAt.compareTo(b.startAt);
            return aUp ? c : -c;
        });
    }

    private boolean isUpcoming(Event e, Date now) {
        return Constants.EVENT_ACTIVE.equals(e.status) && e.endAt.toDate().after(now);
    }

    private void confirmCancel(Event event) {
        new MaterialAlertDialogBuilder(requireContext())
                .setTitle(R.string.dialog_cancel_event_title)
                .setMessage(R.string.dialog_cancel_event_message)
                .setPositiveButton(R.string.dialog_yes_cancel_event, (d, w) ->
                        repo.cancelEvent(event.id, new EventRepository.Callback<Void>() {
                            @Override
                            public void onSuccess(Void result) {
                                if (getContext() != null) {
                                    Toast.makeText(getContext(), R.string.toast_event_cancelled, Toast.LENGTH_SHORT).show();
                                }
                            }

                            @Override
                            public void onError(String message) {
                                if (getContext() != null) {
                                    Toast.makeText(getContext(), getString(R.string.err_generic, message), Toast.LENGTH_LONG).show();
                                }
                            }
                        }))
                .setNegativeButton(R.string.dialog_keep_event, null)
                .show();
    }
}