package com.example.volunteersmatch.adapters;

import android.content.Context;
import android.content.res.ColorStateList;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.recyclerview.widget.RecyclerView;

import com.example.volunteersmatch.R;
import com.example.volunteersmatch.common.Constants;
import com.example.volunteersmatch.common.DateUtils;
import com.example.volunteersmatch.common.EventUi;
import com.example.volunteersmatch.databinding.ItemMyEventBinding;
import com.example.volunteersmatch.models.Registration;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import com.example.volunteersmatch.services.ReviewRepository;

import java.util.HashSet;
import java.util.Set;

public class MyEventAdapter extends RecyclerView.Adapter<MyEventAdapter.VH> {

    public interface Listener {
        void onOpen(Registration r);
        void onCancel(Registration r);
        void onViewOthers();
        void onCertificate(Registration r);
        void onReview(Registration r);
    }

    private final List<Registration> items = new ArrayList<>();
    private boolean past = false;
    private Set<String> reviewedKeys = new HashSet<>();

    public void setReviewedKeys(Set<String> keys) {
        this.reviewedKeys = keys;
        notifyDataSetChanged();
    }
    private final Listener listener;

    public MyEventAdapter(Listener listener) {
        this.listener = listener;
    }

    public void submit(List<Registration> list, boolean past) {
        items.clear();
        items.addAll(list);
        this.past = past;
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        return new VH(ItemMyEventBinding.inflate(LayoutInflater.from(parent.getContext()), parent, false));
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Registration r = items.get(position);
        ItemMyEventBinding b = holder.binding;
        Context ctx = b.getRoot().getContext();

        b.txtThumb.setText("✨");
        b.txtTitle.setText(r.eventTitle);
        b.txtMeta.setText(r.associationName + " · " + DateUtils.dayMonth(r.eventStartAt)
                + " · " + DateUtils.time(r.eventStartAt));
        b.getRoot().setOnClickListener(v -> listener.onOpen(r));

        // reset action
        b.txtAction.setVisibility(View.GONE);
        b.txtAction.setOnClickListener(null);
        b.txtCertificate.setVisibility(View.GONE);
        b.txtCertificate.setOnClickListener(null);
        b.txtReview.setVisibility(View.GONE);
        b.txtReview.setOnClickListener(null);

        String s = r.status;

        if (past) {
            if (Boolean.TRUE.equals(r.present)) {
                badge(ctx, b.txtStatus, R.string.badge_completed, R.color.vm_lime, R.color.vm_ink);
                b.txtAction.setVisibility(View.VISIBLE);
                b.txtAction.setText(ctx.getString(R.string.hours_earned, EventUi.formatHours(r.validatedHours)));
                b.txtAction.setTextColor(ContextCompat.getColor(ctx, R.color.vm_blue));
                b.txtCertificate.setVisibility(View.VISIBLE);
                b.txtCertificate.setOnClickListener(v -> listener.onCertificate(r));
                boolean reviewed = reviewedKeys.contains(
                        ReviewRepository.reviewId(r.eventId, r.participantId, r.associationId));
                b.txtReview.setVisibility(View.VISIBLE);
                b.txtReview.setText(reviewed ? R.string.edit_review : R.string.rate_association);
                b.txtReview.setOnClickListener(v -> listener.onReview(r));
            } else if (Boolean.FALSE.equals(r.present)) {
                badge(ctx, b.txtStatus, R.string.badge_absent, R.color.vm_gray_bg, R.color.vm_gray_text);
            } else if (Constants.REG_CONFIRMED.equals(s)) {
                badge(ctx, b.txtStatus, R.string.badge_awaiting, R.color.vm_gray_bg, R.color.vm_gray_text);
            } else {
                badge(ctx, b.txtStatus, statusLabel(s), R.color.vm_gray_bg, R.color.vm_gray_text);
            }
            return;
        }

        // Upcoming
        if (Constants.REG_CONFIRMED.equals(s)) {
            badge(ctx, b.txtStatus, R.string.badge_confirmed, R.color.vm_lime, R.color.vm_ink);
        } else if (Constants.REG_WAITLIST.equals(s)) {
            badge(ctx, b.txtStatus, R.string.badge_waitlist, R.color.vm_yellow, R.color.vm_ink);
        } else if (Constants.REG_REFUSED.equals(s)) {
            badge(ctx, b.txtStatus, R.string.badge_rejected, R.color.vm_pink, R.color.vm_white);
        } else {
            badge(ctx, b.txtStatus, R.string.badge_pending, R.color.vm_blue, R.color.vm_white);
        }

        if (Constants.REG_REFUSED.equals(s)) {
            b.txtAction.setVisibility(View.VISIBLE);
            b.txtAction.setText(R.string.action_view_other);
            b.txtAction.setTextColor(ContextCompat.getColor(ctx, R.color.vm_blue));
            b.txtAction.setOnClickListener(v -> listener.onViewOthers());
        } else if (r.eventStartAt.toDate().after(new Date())) {
            b.txtAction.setVisibility(View.VISIBLE);
            b.txtAction.setText(R.string.action_cancel_participation);
            b.txtAction.setTextColor(ContextCompat.getColor(ctx, R.color.vm_pink));
            b.txtAction.setOnClickListener(v -> listener.onCancel(r));
        }
    }

    @StringRes
    private int statusLabel(String s) {
        if (Constants.REG_CONFIRMED.equals(s)) return R.string.badge_confirmed;
        if (Constants.REG_WAITLIST.equals(s)) return R.string.badge_waitlist;
        if (Constants.REG_REFUSED.equals(s)) return R.string.badge_rejected;
        return R.string.badge_pending;
    }

    private void badge(Context ctx, TextView tv, @StringRes int text, @ColorRes int bg, @ColorRes int fg) {
        tv.setText(text);
        tv.setBackgroundTintList(ColorStateList.valueOf(ContextCompat.getColor(ctx, bg)));
        tv.setTextColor(ContextCompat.getColor(ctx, fg));
    }

    @Override
    public int getItemCount() {
        return items.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        final ItemMyEventBinding binding;

        VH(ItemMyEventBinding binding) {
            super(binding.getRoot());
            this.binding = binding;
        }
    }
}