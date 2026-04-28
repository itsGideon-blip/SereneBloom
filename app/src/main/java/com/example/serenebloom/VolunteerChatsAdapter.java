package com.example.serenebloom;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.util.List;

public class VolunteerChatsAdapter extends RecyclerView.Adapter<VolunteerChatsAdapter.VH> {

    public interface OnOpenChat {
        void onOpen(String chatId);
    }

    private final List<ChatMeta> list;
    private final OnOpenChat onOpenChat;

    public VolunteerChatsAdapter(List<ChatMeta> list, OnOpenChat onOpenChat) {
        this.list = list;
        this.onOpenChat = onOpenChat;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_chat_preview, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ChatMeta chat = list.get(position);

        holder.title.setText("Client Chat");
        holder.last.setText(
                chat.getLastMessage() == null || chat.getLastMessage().trim().isEmpty()
                        ? "Tap to open chat"
                        : chat.getLastMessage()
        );

        holder.itemView.setOnClickListener(v -> onOpenChat.onOpen(chat.getChatId()));
    }

    @Override
    public int getItemCount() {
        return list.size();
    }

    static class VH extends RecyclerView.ViewHolder {
        TextView title, last;

        VH(@NonNull View itemView) {
            super(itemView);
            title = itemView.findViewById(R.id.chatTitle);
            last = itemView.findViewById(R.id.chatLastMessage);
        }
    }
}