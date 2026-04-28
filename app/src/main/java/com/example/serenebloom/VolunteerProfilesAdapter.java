package com.example.serenebloom;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class VolunteerProfilesAdapter extends RecyclerView.Adapter<VolunteerProfilesAdapter.VH> {

    public interface OnPick {
        void onPick(VolunteerProfile profile);
    }

    private final List<VolunteerProfile> list;
    private final OnPick onPick;

    public VolunteerProfilesAdapter(List<VolunteerProfile> list, OnPick onPick) {
        this.list = list;
        this.onPick = onPick;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View v = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_volunteer_profile, parent, false);
        return new VH(v);
    }

    @Override
    public void onBindViewHolder(@NonNull VH h, int pos) {
        VolunteerProfile p = list.get(pos);

        h.name.setText(p.getName() == null ? "Volunteer" : p.getName());
        h.bio.setText(p.getBio() == null ? "" : p.getBio());

        String meta =
                "Specialties: " + (p.getSpecialties() == null ? "-" : p.getSpecialties())
                        + "\n⭐ " + String.format(Locale.getDefault(), "%.1f", p.getRating());

        h.meta.setText(meta);

        h.itemView.setOnClickListener(v -> onPick.onPick(p));
    }

    @Override
    public int getItemCount() { return list.size(); }

    static class VH extends RecyclerView.ViewHolder {
        TextView name, bio, meta;

        VH(@NonNull View itemView) {
            super(itemView);
            name = itemView.findViewById(R.id.tvVolName);
            bio = itemView.findViewById(R.id.tvVolBio);
            meta = itemView.findViewById(R.id.tvVolMeta);
        }
    }
}