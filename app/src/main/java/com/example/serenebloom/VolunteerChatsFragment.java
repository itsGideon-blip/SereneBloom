package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class VolunteerChatsFragment extends Fragment {

    private RecyclerView recycler;
    private ProgressBar progress;

    private final List<ChatMeta> chats = new ArrayList<>();
    private VolunteerChatsAdapter adapter;

    private FirebaseFirestore db;
    private String uid;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_volunteer_chats, container, false);

        recycler = view.findViewById(R.id.volChatsRecycler);
        progress = view.findViewById(R.id.volChatsProgress);

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        adapter = new VolunteerChatsAdapter(chats, chatId -> {
            Intent intent = new Intent(getContext(), ChatActivity.class);
            intent.putExtra("chatId", chatId);
            startActivity(intent);
        });

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        recycler.setAdapter(adapter);

        loadMyChats();

        return view;
    }

    private void loadMyChats() {
        if (uid == null) return;

        progress.setVisibility(View.VISIBLE);

        db.collection("chats")
                .whereEqualTo("volunteerId", uid)
                .orderBy("updatedAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {

                    if (!isAdded() || getContext() == null) return;

                    progress.setVisibility(View.GONE);

                    if (e != null) {
                        Toast.makeText(getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (snapshots == null) return;

                    chats.clear();

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        ChatMeta chat = doc.toObject(ChatMeta.class);
                        if (chat != null) {
                            chat.setChatId(doc.getId());
                            chats.add(chat);
                        }
                    }

                    adapter.notifyDataSetChanged();
                });
    }
}