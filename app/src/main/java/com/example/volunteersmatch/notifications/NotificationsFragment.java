package com.example.volunteersmatch.notifications;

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
import com.example.volunteersmatch.adapters.NotificationAdapter;
import com.example.volunteersmatch.common.SessionManager;
import com.example.volunteersmatch.databinding.FragmentNotificationsBinding;
import com.example.volunteersmatch.models.AppNotification;
import com.example.volunteersmatch.services.EventRepository;
import com.example.volunteersmatch.services.NotificationRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.ArrayList;
import java.util.List;

/** Shown in the Home tab (participant) and the Dashboard tab (association). */
public class NotificationsFragment extends Fragment {

    private static final String ARG_TITLE = "title";
    private static final String ARG_SUBTITLE = "subtitle";

    private FragmentNotificationsBinding binding;
    private NotificationAdapter adapter;
    private final NotificationRepository repo = new NotificationRepository();
    private ListenerRegistration listener;
    private final List<AppNotification> current = new ArrayList<>();

    public static NotificationsFragment newInstance(String title, String subtitle) {
        NotificationsFragment f = new NotificationsFragment();
        Bundle b = new Bundle();
        b.putString(ARG_TITLE, title);
        b.putString(ARG_SUBTITLE, subtitle);
        f.setArguments(b);
        return f;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        binding = FragmentNotificationsBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        Bundle args = requireArguments();
        binding.txtTitle.setText(args.getString(ARG_TITLE));
        binding.txtSubtitle.setText(args.getString(ARG_SUBTITLE));

        adapter = new NotificationAdapter(n -> {
            if (!n.read && n.id != null) repo.markRead(n.id);
        });
        binding.recycler.setLayoutManager(new LinearLayoutManager(requireContext()));
        binding.recycler.setAdapter(adapter);

        binding.btnMarkAll.setOnClickListener(v -> repo.markAllRead(current));
    }

    @Override
    public void onStart() {
        super.onStart();
        String uid = new SessionManager(requireContext()).getUserId();
        listener = repo.listenMine(uid, new EventRepository.Callback<List<AppNotification>>() {
            @Override
            public void onSuccess(List<AppNotification> list) {
                if (binding == null) return;
                current.clear();
                current.addAll(list);
                adapter.submit(list);
                boolean empty = list.isEmpty();
                binding.txtEmpty.setVisibility(empty ? View.VISIBLE : View.GONE);
                binding.btnMarkAll.setVisibility(empty ? View.GONE : View.VISIBLE);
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
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}