package com.example.volunteersmatch.notifications;

import android.content.Context;
import android.content.Intent;
import android.view.View;

import com.example.volunteersmatch.databinding.ViewNotifBellBinding;
import com.example.volunteersmatch.models.AppNotification;
import com.example.volunteersmatch.services.EventRepository;
import com.example.volunteersmatch.services.NotificationRepository;
import com.google.firebase.firestore.ListenerRegistration;

import java.util.List;

/**
 * Reusable bell: put <include layout="@layout/view_notif_bell"/> in any header,
 * then call start() in onStart() and stop() in onStop().
 */
public class NotificationBell {

    private final ViewNotifBellBinding binding;
    private final String userId;
    private final NotificationRepository repo = new NotificationRepository();
    private ListenerRegistration listener;

    public NotificationBell(Context context, ViewNotifBellBinding binding, String userId) {
        this.binding = binding;
        this.userId = userId;
        binding.btnBell.setOnClickListener(v ->
                context.startActivity(new Intent(context, NotificationsActivity.class)));
    }

    public void start() {
        if (listener != null || userId == null) return;
        listener = repo.listenMine(userId, new EventRepository.Callback<List<AppNotification>>() {
            @Override
            public void onSuccess(List<AppNotification> list) {
                int unread = 0;
                for (AppNotification n : list) {
                    if (!n.read) unread++;
                }
                if (unread == 0) {
                    binding.txtBadge.setVisibility(View.GONE);
                } else {
                    binding.txtBadge.setVisibility(View.VISIBLE);
                    binding.txtBadge.setText(unread > 9 ? "9+" : String.valueOf(unread));
                }
            }

            @Override
            public void onError(String message) {}
        });
    }

    public void stop() {
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }
}