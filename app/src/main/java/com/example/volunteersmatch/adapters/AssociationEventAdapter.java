package com.example.volunteersmatch.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.databinding.ItemAssocEventBinding;
import com.example.volunteersmatch.models.Event;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class AssociationEventAdapter extends RecyclerView.Adapter<AssociationEventAdapter.VH> {

    public interface Listener {
        void onEdit(Event event);
        void onCancel(Event event);
    }

    private final List<Event> items = new ArrayList<>();
    private final Listener listener;

    public AssociationEventAdapter(Listener listener) {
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
        return new VH(ItemAssocEventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Event e = items.get(position);
        ItemAssocEventBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        b.txtThumb.setText(EventUi.emoji(e.category));
        b.txtThumb.getBackground().mutate().setTint(EventUi.color(e.category));
        b.txtTitle.setText(e.title);

        if (e.startAt != null && e.endAt != null) {
            b.txtDatetime.setText(DateUtils.dayMonth(e.startAt) + " · " + DateUtils.timeRange(e.startAt, e.endAt));
        }
        String spots = ctx.getResources().getQuantityString(R.plurals.spots_left, e.spotsLeft(), e.spotsLeft());
        b.txtPlace.setText(e.location + " · " + spots);
        b.txtRegistered.setText(ctx.getString(R.string.registered_format, e.confirmedCount, e.places));

        boolean cancelled = Constants.EVENT_CANCELLED.equals(e.status);
        boolean completed = !cancelled && e.endAt != null && e.endAt.toDate().before(new Date());

        if (cancelled) {
            b.txtStatus.setVisibility(View.VISIBLE);
            b.txtStatus.setText(R.string.status_cancelled);
            b.txtStatus.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.vm_pink)));
            b.txtStatus.setTextColor(ContextCompat.getColor(ctx, R.color.vm_white));
        } else if (completed) {
            b.txtStatus.setVisibility(View.VISIBLE);
            b.txtStatus.setText(R.string.status_completed);
            b.txtStatus.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, R.color.vm_lime)));
            b.txtStatus.setTextColor(ContextCompat.getColor(ctx, R.color.vm_ink));
        } else {
            b.txtStatus.setVisibility(View.GONE);
        }

        int actionsVisibility = (cancelled || completed) ? View.GONE : View.VISIBLE;
        b.btnEdit.setVisibility(actionsVisibility);
        b.btnCancel.setVisibility(actionsVisibility);
        b.btnEdit.setOnClickListener(v -> listener.onEdit(e));
        b.btnCancel.setOnClickListener(v -> listener.onCancel(e));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemAssocEventBinding binding;

        VH(ItemAssocEventBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}