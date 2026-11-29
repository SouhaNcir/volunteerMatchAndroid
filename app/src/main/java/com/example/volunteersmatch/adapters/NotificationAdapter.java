package com.example.volunteersmatch.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.databinding.ItemNotificationBinding;
import com.example.volunteersmatch.models.AppNotification;

import java.util.ArrayList;
import java.util.List;

public class NotificationAdapter extends RecyclerView.Adapter<NotificationAdapter.VH> {

    public interface Listener {
        void onClick(AppNotification notification);
    }

    private final List<AppNotification> items = new ArrayList<>();
    private final Listener listener;

    public NotificationAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<AppNotification> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemNotificationBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        AppNotification n = items.get(position);
        ItemNotificationBinding b = holder.binding;

        b.txtTitle.setText(n.title);
        b.txtMessage.setText(n.message);
        if (n.createdAt != null) {
            b.txtTime.setText(DateUtils.dayMonth(n.createdAt) + " · " + DateUtils.time(n.createdAt));
        } else {
            b.txtTime.setText("");
        }
        b.viewDot.setVisibility(n.read ? View.INVISIBLE : View.VISIBLE);
        b.getRoot().setAlpha(n.read ? 0.65f : 1f);
        b.getRoot().setOnClickListener(v -> listener.onClick(n));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemNotificationBinding binding;

        VH(ItemNotificationBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}