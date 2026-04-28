package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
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
import com.google.firebase.firestore.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class VolunteerRequestsFragment extends Fragment {

    private RecyclerView recycler;
    private ProgressBar progress;

    private final List<HelpRequest> requests = new ArrayList<>();
    private VolunteerRequestsAdapter adapter;

    private FirebaseFirestore db;
    private String uid;

    private ListenerRegistration listener; // ✅ FIX memory leak

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_volunteer_requests, container, false);

        recycler = view.findViewById(R.id.volRequestsRecycler);
        progress = view.findViewById(R.id.volRequestsProgress);

        db = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        adapter = new VolunteerRequestsAdapter(requests, this::acceptRequest);

        recycler.setLayoutManager(new LinearLayoutManager(getContext()));
        recycler.setAdapter(adapter);

        listenOpenRequests();

        return view;
    }

    private void listenOpenRequests() {
        if (!isAdded() || getContext() == null) return;

        progress.setVisibility(View.VISIBLE);

        listener = db.collection("requests")
                .whereEqualTo("status", "open") // ✅ FIXED
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {

                    if (!isAdded() || getContext() == null) return;

                    progress.setVisibility(View.GONE);

                    if (e != null) {
                        Log.e("VolunteerRequests", "Listen failed", e);
                        Toast.makeText(getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }

                    if (snapshots == null || snapshots.isEmpty()) {
                        requests.clear();
                        adapter.notifyDataSetChanged();
                        Log.d("VolunteerRequests", "No open requests found");
                        return;
                    }

                    requests.clear();

                    for (DocumentSnapshot doc : snapshots.getDocuments()) {
                        try {
                            HelpRequest request = doc.toObject(HelpRequest.class);
                            if (request != null) {
                                request.setId(doc.getId());
                                requests.add(request);
                            }
                        } catch (Exception ex) {
                            Log.e("VolunteerRequests", "Parse error: " + doc.getId(), ex);
                        }
                    }

                    Log.d("VolunteerRequests", "Loaded " + requests.size() + " requests");
                    adapter.notifyDataSetChanged();
                });
    }

    private void acceptRequest(HelpRequest request) {
        if (!isAdded() || getContext() == null) return;
        if (uid == null || request == null || request.getId() == null) return;

        progress.setVisibility(View.VISIBLE);

        String requestId = request.getId();
        String chatId = requestId;

        DocumentReference requestRef = db.collection("requests").document(requestId);

        db.runTransaction(transaction -> {
            DocumentSnapshot snapshot = transaction.get(requestRef);

            String status = snapshot.getString("status");
            String clientId = snapshot.getString("clientId");

            // ✅ FIXED (must match DB)
            if (!"open".equals(status)) {
                throw new RuntimeException("Request already taken");
            }

            Map<String, Object> update = new HashMap<>();
            update.put("status", "accepted");
            update.put("volunteerId", uid);
            update.put("acceptedAt", FieldValue.serverTimestamp()); // ✅ FIXED

            transaction.update(requestRef, update);

            return clientId;

        }).addOnSuccessListener(clientId -> {

            if (!isAdded() || getContext() == null) return;

            DocumentReference chatRef = db.collection("chats").document(chatId);

            Map<String, Object> chat = new HashMap<>();
            chat.put("requestId", requestId);
            chat.put("clientId", clientId);
            chat.put("volunteerId", uid);
            chat.put("status", "active");
            chat.put("createdAt", FieldValue.serverTimestamp()); // ✅ FIXED
            chat.put("updatedAt", FieldValue.serverTimestamp()); // ✅ FIXED
            chat.put("lastMessage", "Chat started");

            chatRef.set(chat)
                    .addOnSuccessListener(unused -> {
                        if (!isAdded() || getContext() == null) return;

                        progress.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Request accepted ✅", Toast.LENGTH_SHORT).show();

                        Intent intent = new Intent(getContext(), ChatActivity.class);
                        intent.putExtra("chatId", chatId);
                        startActivity(intent);
                    })
                    .addOnFailureListener(err -> {
                        if (!isAdded() || getContext() == null) return;

                        progress.setVisibility(View.GONE);
                        Toast.makeText(getContext(), "Chat error: " + err.getMessage(), Toast.LENGTH_LONG).show();
                    });

        }).addOnFailureListener(err -> {
            if (!isAdded() || getContext() == null) return;

            progress.setVisibility(View.GONE);
            Toast.makeText(getContext(), "Accept failed: " + err.getMessage(), Toast.LENGTH_LONG).show();
        });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();

        // ✅ CLEANUP listener (VERY IMPORTANT)
        if (listener != null) {
            listener.remove();
            listener = null;
        }
    }
}