package com.example.serenebloom;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.google.android.material.button.MaterialButton;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class VolunteerRequestsAdapter extends RecyclerView.Adapter<VolunteerRequestsAdapter.VH> {

    public interface OnAcceptClick {
        void onAccept(HelpRequest req);
    }

    private final List<HelpRequest> list;
    private final OnAcceptClick listener;

    public VolunteerRequestsAdapter(List<HelpRequest> list, OnAcceptClick listener) {
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_volunteer_request, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        HelpRequest request = list.get(position);

        String title = request.getTitle();
        String status = request.getStatus();
        String description = request.getDescription();

        // Title
        holder.tvTitle.setText(
                title == null || title.trim().isEmpty()
                        ? "Support Request 🌿"
                        : title
        );

        // Status display
        holder.tvMood.setText("Status: " + (status == null ? "open" : status));

        // Description
        holder.tvMessage.setText(
                description == null || description.trim().isEmpty()
                        ? "No description provided."
                        : description
        );

        // Date
        long createdAtMillis = request.getCreatedAtMillis();
        if (createdAtMillis > 0) {
            String formattedDate = new SimpleDateFormat("dd MMM yyyy, HH:mm", Locale.getDefault())
                    .format(new Date(createdAtMillis));
        }

        // ✅ CORRECT BUTTON LOGIC
        if ("open".equals(status)) {

            holder.btnAccept.setEnabled(true);
            holder.btnAccept.setText("Accept & Start Chat 💬");

            holder.btnAccept.setOnClickListener(v -> {
                if (listener != null) {
                    listener.onAccept(request);
                }
            });

        } else if ("accepted".equals(status)) {

            holder.btnAccept.setEnabled(false);
            holder.btnAccept.setText("Already Taken");

            holder.btnAccept.setOnClickListener(null);

        } else {

            holder.btnAccept.setEnabled(false);
            holder.btnAccept.setText("Unavailable");

            holder.btnAccept.setOnClickListener(null);
        }
    }

    @Override
    public int getItemCount() {
        return list == null ? 0 : list.size();
    }

    static class VH extends RecyclerView.ViewHolder {

        TextView tvTitle, tvMood, tvMessage;
        MaterialButton btnAccept;

        VH(@NonNull View itemView) {
            super(itemView);
            tvTitle = itemView.findViewById(R.id.reqTitle);
            tvMood = itemView.findViewById(R.id.reqMood);
            tvMessage = itemView.findViewById(R.id.reqMessage);
            btnAccept = itemView.findViewById(R.id.btnAccept);
        }
    }
}