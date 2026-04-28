package com.example.serenebloom;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QueryDocumentSnapshot;

public class AnalyticsFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    // Users
    private TextView tvTotalClients, tvTotalVolunteers, tvTotalUsers;

    // Requests
    private TextView tvTotalRequests, tvPendingRequests, tvAcceptedRequests;
    private TextView tvAcceptanceRate;
    private ProgressBar progressAcceptance;

    // Chats
    private TextView tvTotalChats, tvAvgResponseTime;

    // Impact
    private TextView tvImpactMessage, tvImpactScore;

    // Health pulse
    private TextView tvHealthStatus, tvHealthDesc;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_analytics, container, false);

        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Bind views
        tvTotalClients     = view.findViewById(R.id.tvTotalClients);
        tvTotalVolunteers  = view.findViewById(R.id.tvTotalVolunteers);
        tvTotalUsers       = view.findViewById(R.id.tvTotalUsers);
        tvTotalRequests    = view.findViewById(R.id.tvTotalRequests);
        tvPendingRequests  = view.findViewById(R.id.tvPendingRequests);
        tvAcceptedRequests = view.findViewById(R.id.tvAcceptedRequests);
        tvAcceptanceRate   = view.findViewById(R.id.tvAcceptanceRate);
        progressAcceptance = view.findViewById(R.id.progressAcceptance);
        tvTotalChats       = view.findViewById(R.id.tvTotalChats);
        tvAvgResponseTime  = view.findViewById(R.id.tvAvgResponseTime);
        tvImpactMessage    = view.findViewById(R.id.tvImpactMessage);
        tvImpactScore      = view.findViewById(R.id.tvImpactScore);
        tvHealthStatus     = view.findViewById(R.id.tvHealthStatus);
        tvHealthDesc       = view.findViewById(R.id.tvHealthDesc);

        loadUserStats();
        loadRequestStats();
        loadChatStats();

        return view;
    }

    // ── Users ──────────────────────────────────────────────────────────────────

    private void loadUserStats() {
        // ✅ Read only the current user's doc (allowed by rules)
        // Then count all users by querying with role field
        db.collection("users")
                .whereEqualTo("role", "client")
                .get()
                .addOnSuccessListener(clientSnap -> {
                    int clients = clientSnap.size();
                    tvTotalClients.setText(String.valueOf(clients));

                    db.collection("users")
                            .whereEqualTo("role", "volunteer")
                            .get()
                            .addOnSuccessListener(volSnap -> {
                                int volunteers = volSnap.size();
                                tvTotalVolunteers.setText(String.valueOf(volunteers));
                                tvTotalUsers.setText((clients + volunteers) + " total members");
                                updateHealthStatus(clients, volunteers);
                            })
                            .addOnFailureListener(e -> {
                                tvTotalVolunteers.setText("0");
                                Log.e("ANALYTICS", "Volunteers query failed: " + e.getMessage());
                            });
                })
                .addOnFailureListener(e -> {
                    tvTotalClients.setText("0");
                    Log.e("ANALYTICS", "Clients query failed: " + e.getMessage());
                });
    }

    // ── Requests ───────────────────────────────────────────────────────────────

    private void loadRequestStats() {
        db.collection("requests")
                .get()
                .addOnSuccessListener(snapshot -> {
                    int total = 0, pending = 0, accepted = 0, open = 0;

                    for (QueryDocumentSnapshot doc : snapshot) {
                        total++;
                        String status = doc.getString("status");
                        if (status == null) continue;
                        switch (status) {
                            case "pending":  pending++;  break;
                            case "accepted": accepted++; break;
                            case "open":     open++;     break;
                        }
                    }

                    // pending = open + pending
                    int allPending = pending + open;

                    tvTotalRequests.setText(String.valueOf(total));
                    tvPendingRequests.setText(String.valueOf(allPending));
                    tvAcceptedRequests.setText(String.valueOf(accepted));

                    // Acceptance rate
                    int rate = total > 0 ? (int) ((accepted * 100.0f) / total) : 0;
                    tvAcceptanceRate.setText(rate + "% acceptance rate");
                    progressAcceptance.setProgress(rate);

                    // Impact message
                    String impact = getImpactMessage(accepted, total);
                    tvImpactMessage.setText(impact);

                    // Impact score
                    int score = (accepted * 10) + (total * 2);
                    tvImpactScore.setText("🏆 Impact Score: " + score);
                })
                .addOnFailureListener(e ->
                        Log.e("ANALYTICS", "Requests failed: " + e.getMessage()));
    }

    // ── Chats ──────────────────────────────────────────────────────────────────

    private void loadChatStats() {
        db.collection("chats")
                .get()
                .addOnSuccessListener(snapshot -> {
                    int totalChats = snapshot.size();
                    tvTotalChats.setText(String.valueOf(totalChats));

                    long totalMinutes = 0;
                    int count = 0;

                    for (QueryDocumentSnapshot doc : snapshot) {
                        com.google.firebase.Timestamp created  = doc.getTimestamp("createdAt");
                        com.google.firebase.Timestamp accepted = doc.getTimestamp("acceptedAt");
                        if (created != null && accepted != null) {
                            long diffMs = accepted.toDate().getTime()
                                    - created.toDate().getTime();
                            if (diffMs > 0) {
                                totalMinutes += diffMs / 60000;
                                count++;
                            }
                        }
                    }

                    if (count > 0) {
                        long avg = totalMinutes / count;
                        tvAvgResponseTime.setText(avg + " min");
                    } else {
                        tvAvgResponseTime.setText("< 1 min");
                    }
                })
                .addOnFailureListener(e -> {
                    tvTotalChats.setText("0");
                    tvAvgResponseTime.setText("N/A");
                    Log.e("ANALYTICS", "Chats failed: " + e.getMessage());
                });
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void updateHealthStatus(int clients, int volunteers) {
        float ratio = volunteers > 0 ? (float) clients / volunteers : 99f;

        if (ratio <= 3) {
            tvHealthStatus.setText("🟢 Healthy");
            tvHealthStatus.setTextColor(Color.parseColor("#4CAF50"));
            tvHealthDesc.setText("Great volunteer coverage! Every client can be supported.");
        } else if (ratio <= 6) {
            tvHealthStatus.setText("🟡 Moderate");
            tvHealthStatus.setTextColor(Color.parseColor("#FF9800"));
            tvHealthDesc.setText("More volunteers needed. Spread the word!");
        } else {
            tvHealthStatus.setText("🔴 Needs Attention");
            tvHealthStatus.setTextColor(Color.parseColor("#F44336"));
            tvHealthDesc.setText("Critical shortage of volunteers. Urgent recruitment needed.");
        }
    }

    private String getImpactMessage(int accepted, int total) {
        if (total == 0) return "No requests yet. The journey begins! 🌱";
        int rate = (int) ((accepted * 100.0f) / total);
        if (rate == 100) return "🌟 Perfect! Every request has been answered. Amazing work!";
        if (rate >= 75)  return "💚 " + accepted + " out of " + total + " people found support. Keep going!";
        if (rate >= 50)  return "🌿 " + accepted + " out of " + total + " requests matched. Room to grow!";
        return "🌱 " + accepted + " out of " + total + " requests accepted. More volunteers needed!";
    }
}