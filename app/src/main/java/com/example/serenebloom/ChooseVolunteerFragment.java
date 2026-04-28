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
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChooseVolunteerFragment extends Fragment {

    private RecyclerView recycler;
    private ProgressBar progress;

    private final List<VolunteerProfile> volunteers = new ArrayList<>();
    private VolunteerProfilesAdapter adapter;

    private FirebaseFirestore db;
    private String requestId;
    private String clientId;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View v = inflater.inflate(R.layout.fragment_choose_volunteer, container, false);

        recycler = v.findViewById(R.id.volunteerRecycler);
        progress = v.findViewById(R.id.volunteerProgress);

        db = FirebaseFirestore.getInstance();
        clientId = FirebaseAuth.getInstance().getUid();

        if (getActivity() != null) {
            requestId = getActivity().getIntent().getStringExtra("requestId");
        }

        adapter = new VolunteerProfilesAdapter(volunteers, this::assignAndStartChat);
        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        recycler.setAdapter(adapter);

        loadAvailableVolunteers();
        return v;
    }

    private void loadAvailableVolunteers() {
        progress.setVisibility(View.VISIBLE);

        db.collection("volunteer_profiles")
                .whereEqualTo("availability", true)
                .orderBy("rating", Query.Direction.DESCENDING)
                .addSnapshotListener((snap, e) -> {
                    if (e != null || snap == null) {
                        progress.setVisibility(View.GONE);
                        return;
                    }

                    volunteers.clear();
                    snap.getDocuments().forEach(doc -> {
                        VolunteerProfile p = doc.toObject(VolunteerProfile.class);
                        if (p != null) volunteers.add(p);
                    });

                    adapter.notifyDataSetChanged();
                    progress.setVisibility(View.GONE);
                });
    }

    private void assignAndStartChat(VolunteerProfile vol) {
        if (clientId == null || requestId == null || vol == null) return;

        progress.setVisibility(View.VISIBLE);

        String volunteerId = vol.getVolunteerId();
        String chatId = requestId; // keep your existing pattern

        // 1) update request -> assigned + chosen volunteer
        Map<String, Object> reqUpdate = new HashMap<>();
        reqUpdate.put("status", "assigned");
        reqUpdate.put("chosenVolunteerId", volunteerId);

        // 2) create chat meta
        Map<String, Object> chatMeta = new HashMap<>();
        chatMeta.put("requestId", requestId);
        chatMeta.put("clientId", clientId);
        chatMeta.put("volunteerId", volunteerId);
        chatMeta.put("status", "active");
        chatMeta.put("createdAt", System.currentTimeMillis());
        chatMeta.put("updatedAt", System.currentTimeMillis());
        chatMeta.put("lastMessage", "");

        db.runBatch(batch -> {
                    batch.update(db.collection("requests").document(requestId), reqUpdate);
                    batch.set(db.collection("chats").document(chatId), chatMeta);
                })
                .addOnSuccessListener(unused -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(getContext(), "Chat started ✅", Toast.LENGTH_SHORT).show();

                    Intent i = new Intent(getContext(), ChatActivity.class);
                    i.putExtra("chatId", chatId);
                    startActivity(i);

                    if (getActivity() != null) getActivity().finish();
                })
                .addOnFailureListener(e -> {
                    progress.setVisibility(View.GONE);
                    Toast.makeText(getContext(), e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }
}