package com.example.volunteersmatch.adapters;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.databinding.ItemEventCardBinding;
import com.example.volunteersmatch.models.Event;

import java.util.ArrayList;
import java.util.List;

/** Event card used by Explore (and later Home). */
public class EventCardAdapter extends RecyclerView.Adapter<EventCardAdapter.VH> {

    public interface Listener {
        void onClick(Event event);
    }

    private final List<Event> items = new ArrayList<>();
    private final Listener listener;

    public EventCardAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Event> list) {
        items.clear();
        items.addAll(list);
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemEventCardBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Event e = items.get(position);
        ItemEventCardBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        b.txtThumb.setText(EventUi.emoji(e.category));
        b.txtThumb.getBackground().mutate().setTint(EventUi.color(e.category));
        b.txtTitle.setText(e.title);
        b.txtAssociation.setText(e.associationName);
        if (e.startAt != null && e.endAt != null) {
            b.txtDatetime.setText(DateUtils.shortDate(e.startAt) + " · " + DateUtils.timeRange(e.startAt, e.endAt));
        }
        b.txtPlace.setText(e.location);
        b.txtCategory.setText(e.category);

        if (e.spotsLeft() == 0) {
            b.txtSpots.setText(R.string.event_full);
            b.txtSpots.setTextColor(ContextCompat.getColor(ctx, R.color.vm_pink));
        } else {
            b.txtSpots.setText(ctx.getResources().getQuantityString(R.plurals.spots_left, e.spotsLeft(), e.spotsLeft()));
            b.txtSpots.setTextColor(ContextCompat.getColor(ctx, R.color.vm_ink));
        }

        b.getRoot().setOnClickListener(v -> listener.onClick(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemEventCardBinding binding;

        VH(ItemEventCardBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}