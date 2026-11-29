package com.example.volunteermatch.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.bumptech.glide.Glide;
import com.example.volunteermatch.R;
import com.example.volunteermatch.models.Association;

import java.util.ArrayList;
import java.util.List;

public class AssociationAdapter
        extends RecyclerView.Adapter<AssociationAdapter.AssociationViewHolder> {

    // Interface : permet à l'Activity de réagir à un clic
    public interface OnAssociationClickListener {
        void onAssociationClick(Association association);
    }

    private final OnAssociationClickListener listener;
    private final List<Association> associations = new ArrayList<>();

    public AssociationAdapter(OnAssociationClickListener listener) {
        this.listener = listener;
    }

    // Remplace la liste affichée et rafraîchit l'écran
    public void setAssociations(List<Association> newAssociations) {
        associations.clear();
        if (newAssociations != null) {
            associations.addAll(newAssociations);
        }
        notifyDataSetChanged();
    }

    @NonNull
    @Override
    public AssociationViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_association, parent, false);
        return new AssociationViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull AssociationViewHolder holder, int position) {
        Association association = associations.get(position);
        holder.bind(association);
        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onAssociationClick(association);
            }
        });
    }

    @Override
    public int getItemCount() {
        return associations.size();
    }

    // Texte vide si la valeur est absente
    private static String text(String value) {
        return value == null ? "" : value;
    }

    // ======================= VIEWHOLDER =======================

    static class AssociationViewHolder extends RecyclerView.ViewHolder {
        private final ImageView ivAssociationLogo;
        private final TextView tvAssociationName, tvAssociationShortDesc, tvAssociationDomain;

        AssociationViewHolder(@NonNull View itemView) {
            super(itemView);
            ivAssociationLogo = itemView.findViewById(R.id.ivAssociationLogo);
            tvAssociationName = itemView.findViewById(R.id.tvAssociationName);
            tvAssociationShortDesc = itemView.findViewById(R.id.tvAssociationShortDesc);
            tvAssociationDomain = itemView.findViewById(R.id.tvAssociationDomain);
        }

        void bind(Association a) {
            String logoUrl = a.getLogoUrl();
            if (logoUrl == null || logoUrl.isEmpty()) {
                Glide.with(ivAssociationLogo).clear(ivAssociationLogo);
                ivAssociationLogo.setImageDrawable(null);
            } else {
                Glide.with(ivAssociationLogo).load(logoUrl).centerCrop().into(ivAssociationLogo);
            }
            tvAssociationName.setText(text(a.getNom()));
            tvAssociationShortDesc.setText(text(a.getDescription()));
            tvAssociationDomain.setText(text(a.getDomainesAction()));
        }
    }
}