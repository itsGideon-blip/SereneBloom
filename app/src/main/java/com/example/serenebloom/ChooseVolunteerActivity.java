package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class ChooseVolunteerActivity extends AppCompatActivity {

    private String requestId;
    private RecyclerView recycler;

    private final List<VolunteerProfile> volunteers = new ArrayList<>();
    private VolunteerAdapter adapter;

    private FirebaseFirestore db;
    private String clientId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_choose_volunteer);

        requestId = getIntent().getStringExtra("requestId");
        clientId = FirebaseAuth.getInstance().getUid();
        db = FirebaseFirestore.getInstance();

        recycler = findViewById(R.id.recyclerVolunteers);
        recycler.setLayoutManager(new LinearLayoutManager(this));

        adapter = new VolunteerAdapter(volunteers, this::chooseVolunteer);
        recycler.setAdapter(adapter);

        loadVolunteers();
    }

    private void loadVolunteers() {
        db.collection("volunteer_profiles")
                .whereEqualTo("availability", true)
                .orderBy("rating", Query.Direction.DESCENDING) // may require index
                .get()
                .addOnSuccessListener(snap -> {
                    volunteers.clear();
                    snap.getDocuments().forEach(doc -> {
                        VolunteerProfile p = doc.toObject(VolunteerProfile.class);
                        if (p != null) {
                            p.volunteerId = doc.getId(); // doc id
                            volunteers.add(p);
                        }
                    });
                    adapter.notifyDataSetChanged();
                })
                .addOnFailureListener(e ->
                        Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show()
                );
    }

    private void chooseVolunteer(VolunteerProfile volunteer) {
        if (requestId == null || clientId == null) return;

        DocumentReference reqRef = db.collection("requests").document(requestId);
        DocumentReference chatRef = db.collection("chats").document(requestId); // chatId = requestId

        Map<String, Object> reqUpdate = new HashMap<>();
        reqUpdate.put("chosenVolunteerId", volunteer.volunteerId);
        reqUpdate.put("status", "assigned");

        Map<String, Object> chatData = new HashMap<>();
        chatData.put("requestId", requestId);
        chatData.put("clientId", clientId);
        chatData.put("volunteerId", volunteer.volunteerId);
        chatData.put("status", "active");
        chatData.put("createdAt", System.currentTimeMillis());
        chatData.put("updatedAt", System.currentTimeMillis());
        chatData.put("lastMessage", "Chat started");

        db.runBatch(batch -> {
            batch.update(reqRef, reqUpdate);
            batch.set(chatRef, chatData);
        }).addOnSuccessListener(unused -> {
            Toast.makeText(this, "Volunteer selected ✅", Toast.LENGTH_SHORT).show();

            Intent i = new Intent(this, ChatActivity.class);
            i.putExtra("chatId", requestId);
            startActivity(i);
            finish();
        }).addOnFailureListener(e ->
                Toast.makeText(this, e.getMessage(), Toast.LENGTH_LONG).show()
        );
    }

    // ---------------------------
    // INNER MODEL (so it compiles)
    // ---------------------------
    public static class VolunteerProfile {
        public String volunteerId;   // doc id
        public String name;
        public String bio;
        public String specialties;
        public String languages;
        public boolean availability;
        public double rating;

        public VolunteerProfile() {}
    }

    // ---------------------------
    // INNER ADAPTER (so it compiles)
    // ---------------------------
    public static class VolunteerAdapter extends RecyclerView.Adapter<VolunteerAdapter.VH> {

        public interface OnPickVolunteer {
            void onPick(VolunteerProfile v);
        }

        private final List<VolunteerProfile> list;
        private final OnPickVolunteer listener;

        public VolunteerAdapter(List<VolunteerProfile> list, OnPickVolunteer listener) {
            this.list = list;
            this.listener = listener;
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

            h.name.setText(p.name == null ? "Volunteer" : p.name);
            h.bio.setText(p.bio == null ? "" : p.bio);

            String meta =
                    (p.specialties == null ? "" : ("• " + p.specialties + "  "))
                            + (p.languages == null ? "" : ("• " + p.languages + "  "))
                            + ("• Rating: " + String.format(Locale.getDefault(), "%.1f", p.rating));

            h.meta.setText(meta.trim());

            h.itemView.setOnClickListener(v -> listener.onPick(p));
        }

        @Override
        public int getItemCount() {
            return list.size();
        }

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
}