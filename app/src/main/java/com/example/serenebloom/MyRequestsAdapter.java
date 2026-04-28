package com.example.serenebloom;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;
import java.util.Locale;

public class MyRequestsAdapter extends RecyclerView.Adapter<MyRequestsAdapter.VH> {

    public interface OnRequestClick {
        void onClick(Request request);
    }

    private final Context context;
    private final List<Request> list;
    private final OnRequestClick listener;

    public MyRequestsAdapter(Context context, List<Request> list, OnRequestClick listener) {
        this.context = context;
        this.list = list;
        this.listener = listener;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(context).inflate(R.layout.item_my_request, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        Request request = list.get(position);

        holder.title.setText(request.getTitle() != null ? request.getTitle() : "Untitled Request");
        holder.description.setText(
                request.getDescription() != null && !request.getDescription().trim().isEmpty()
                        ? request.getDescription()
                        : "No description available."
        );

        String status = request.getStatus() != null ? request.getStatus().toUpperCase(Locale.ROOT) : "PENDING";
        holder.status.setText(status);

        if ("PENDING".equals(status)) {
            holder.status.setBackgroundResource(R.drawable.bg_status_pending);
        } else if ("ACCEPTED".equals(status) || "ASSIGNED".equals(status)) {
            holder.status.setBackgroundResource(R.drawable.bg_status_assigned);
        } else if ("CLOSED".equals(status) || "COMPLETED".equals(status)) {
            holder.status.setBackgroundResource(R.drawable.bg_status_closed);
        } else {
            holder.status.setBackgroundResource(R.drawable.bg_status_pending);
        }

        holder.itemView.setOnClickListener(v -> {
            if (listener != null) {
                listener.onClick(request);
            }
        });
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, description, status;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.itemReqTitle);
            description = itemView.findViewById(R.id.itemReqDescription);
            status = itemView.findViewById(R.id.itemReqStatus);
        }
    }
}