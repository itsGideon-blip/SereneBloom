package com.example.serenebloom;

import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ChatMessageAdapter extends RecyclerView.Adapter<ChatMessageAdapter.VH> {

    private final List<ChatMessage> list;
    private final String myUid;

    public ChatMessageAdapter(List<ChatMessage> list, String myUid) {
        this.list = list;
        this.myUid = myUid;
    }

    @NonNull
    @Override
    public VH onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_message, parent, false);
        return new VH(view);
    }

    @Override
    public void onBindViewHolder(@NonNull VH holder, int position) {
        ChatMessage message = list.get(position);

        // ✅ SAFE TEXT
        String text = message.getText() != null ? message.getText() : "";
        holder.msgText.setText(text);

        // ✅ SAFE TIME (FIXED — NO CRASH)
        long timeMillis = message.getCreatedAtMillis();
        holder.msgTime.setText(formatTime(timeMillis));

        // ✅ DETERMINE SENDER
        boolean mine = myUid != null && myUid.equals(message.getSenderId());

        FrameLayout.LayoutParams params =
                (FrameLayout.LayoutParams) holder.msgBubble.getLayoutParams();

        if (mine) {
            params.gravity = Gravity.END;
            holder.msgBubble.setLayoutParams(params);
            holder.msgBubble.setBackgroundResource(R.drawable.bg_message_sent);
        } else {
            params.gravity = Gravity.START;
            holder.msgBubble.setLayoutParams(params);
            holder.msgBubble.setBackgroundResource(R.drawable.bg_message_received);
        }
    }

    @Override
    public int getItemCount() {
        return list == null ? 0 : list.size();
    }

    // ✅ SAFE TIME FORMATTER
    private String formatTime(long timestamp) {
        if (timestamp <= 0) {
            return ""; // no crash if null/0
        }
        SimpleDateFormat sdf = new SimpleDateFormat("HH:mm", Locale.getDefault());
        return sdf.format(new Date(timestamp));
    }

    static class VH extends RecyclerView.ViewHolder {

        View msgBubble;
        TextView msgText, msgTime;

        VH(@NonNull View itemView) {
            super(itemView);
            msgBubble = itemView.findViewById(R.id.msgBubble);
            msgText = itemView.findViewById(R.id.msgText);
            msgTime = itemView.findViewById(R.id.msgTime);
        }
    }
}