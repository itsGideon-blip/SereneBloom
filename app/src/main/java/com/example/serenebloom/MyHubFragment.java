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

import com.google.android.material.button.MaterialButton;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MyHubFragment extends Fragment {

    private FirebaseFirestore db;
    private String uid;

    // Header
    private TextView tvHubGreeting;

    // Badges
    private TextView badgeFirstStep, badgeHelper, badgeChampion;
    private TextView badgeListener, badgeDedicated, badgeLegend;
    private TextView tvBadgeFirstStepStatus, tvBadgeHelperStatus, tvBadgeChampionStatus;
    private TextView tvBadgeListenerStatus, tvBadgeDedicatedStatus, tvBadgeLegendStatus;

    // Progress
    private TextView tvAcceptedCount, tvClosedCount, tvImpactPoints;
    private TextView tvNextBadge, tvMotivationalQuote;
    private ProgressBar progressNextBadge;

    // Schedule
    private MaterialButton btnMon, btnTue, btnWed, btnThu, btnFri, btnSat, btnSun;
    private MaterialButton btnSaveSchedule;
    private TextView tvScheduleSaved;

    private final List<String> selectedDays = new ArrayList<>();
    private final String[] DAY_KEYS = {"Mon", "Tue", "Wed", "Thu", "Fri", "Sat", "Sun"};

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_my_hub, container, false);

        db  = FirebaseFirestore.getInstance();
        uid = FirebaseAuth.getInstance().getUid();

        // Bind views
        tvHubGreeting       = v.findViewById(R.id.tvHubGreeting);
        badgeFirstStep      = v.findViewById(R.id.badgeFirstStep);
        badgeHelper         = v.findViewById(R.id.badgeHelper);
        badgeChampion       = v.findViewById(R.id.badgeChampion);
        badgeListener       = v.findViewById(R.id.badgeListener);
        badgeDedicated      = v.findViewById(R.id.badgeDedicated);
        badgeLegend         = v.findViewById(R.id.badgeLegend);
        tvBadgeFirstStepStatus  = v.findViewById(R.id.tvBadgeFirstStepStatus);
        tvBadgeHelperStatus     = v.findViewById(R.id.tvBadgeHelperStatus);
        tvBadgeChampionStatus   = v.findViewById(R.id.tvBadgeChampionStatus);
        tvBadgeListenerStatus   = v.findViewById(R.id.tvBadgeListenerStatus);
        tvBadgeDedicatedStatus  = v.findViewById(R.id.tvBadgeDedicatedStatus);
        tvBadgeLegendStatus     = v.findViewById(R.id.tvBadgeLegendStatus);
        tvAcceptedCount     = v.findViewById(R.id.tvAcceptedCount);
        tvClosedCount       = v.findViewById(R.id.tvClosedCount);
        tvImpactPoints      = v.findViewById(R.id.tvImpactPoints);
        tvNextBadge         = v.findViewById(R.id.tvNextBadge);
        progressNextBadge   = v.findViewById(R.id.progressNextBadge);
        tvMotivationalQuote = v.findViewById(R.id.tvMotivationalQuote);
        tvScheduleSaved     = v.findViewById(R.id.tvScheduleSaved);

        // Schedule buttons
        btnMon = v.findViewById(R.id.btnMon);
        btnTue = v.findViewById(R.id.btnTue);
        btnWed = v.findViewById(R.id.btnWed);
        btnThu = v.findViewById(R.id.btnThu);
        btnFri = v.findViewById(R.id.btnFri);
        btnSat = v.findViewById(R.id.btnSat);
        btnSun = v.findViewById(R.id.btnSun);
        btnSaveSchedule = v.findViewById(R.id.btnSaveSchedule);

        setupDayToggle(btnMon, "Mon");
        setupDayToggle(btnTue, "Tue");
        setupDayToggle(btnWed, "Wed");
        setupDayToggle(btnThu, "Thu");
        setupDayToggle(btnFri, "Fri");
        setupDayToggle(btnSat, "Sat");
        setupDayToggle(btnSun, "Sun");

        btnSaveSchedule.setOnClickListener(v2 -> saveSchedule());

        // Load data
        loadVolunteerName();
        loadStats();
        loadSavedSchedule();

        return v;
    }

    // ── Load volunteer name ────────────────────────────────────────────────────

    private void loadVolunteerName() {
        if (uid == null) return;
        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    String name = doc.getString("name");
                    if (name != null && !name.isEmpty()) {
                        tvHubGreeting.setText("Welcome back, " + name + " 🌿");
                    }
                });
    }

    // ── Load stats & update badges ─────────────────────────────────────────────

    private void loadStats() {
        if (uid == null) return;

        db.collection("requests")
                .whereEqualTo("volunteerId", uid)
                .whereEqualTo("status", "accepted")
                .get()
                .addOnSuccessListener(acceptedSnap -> {
                    int accepted = acceptedSnap.size();

                    db.collection("requests")
                            .whereEqualTo("volunteerId", uid)
                            .whereEqualTo("status", "closed")
                            .get()
                            .addOnSuccessListener(closedSnap -> {
                                int closed = closedSnap.size();
                                int points = (accepted * 10) + (closed * 20);

                                tvAcceptedCount.setText(String.valueOf(accepted));
                                tvClosedCount.setText(String.valueOf(closed));
                                tvImpactPoints.setText(String.valueOf(points));

                                updateBadges(accepted, closed);
                                updateNextBadgeProgress(accepted, closed);
                                tvMotivationalQuote.setText(pickQuote(accepted, closed));
                            })
                            .addOnFailureListener(e ->
                                    Log.e("HUB", "Closed query failed: " + e.getMessage()));
                })
                .addOnFailureListener(e ->
                        Log.e("HUB", "Accepted query failed: " + e.getMessage()));
    }

    // ── Badge logic ────────────────────────────────────────────────────────────

    private void updateBadges(int accepted, int closed) {
        // First Step — accept 1
        unlockBadge(badgeFirstStep, tvBadgeFirstStepStatus,
                accepted >= 1, "✅ Unlocked!", "Accept 1 request");

        // Helper — accept 3
        unlockBadge(badgeHelper, tvBadgeHelperStatus,
                accepted >= 3, "✅ Unlocked!", "Accept 3 requests");

        // Champion — accept 10
        unlockBadge(badgeChampion, tvBadgeChampionStatus,
                accepted >= 10, "✅ Unlocked!", "Accept 10 requests");

        // Listener — close 1
        unlockBadge(badgeListener, tvBadgeListenerStatus,
                closed >= 1, "✅ Unlocked!", "Close 1 session");

        // Dedicated — close 5
        unlockBadge(badgeDedicated, tvBadgeDedicatedStatus,
                closed >= 5, "✅ Unlocked!", "Close 5 sessions");

        // Legend — close 20
        unlockBadge(badgeLegend, tvBadgeLegendStatus,
                closed >= 20, "✅ Unlocked!", "Close 20 sessions");
    }

    private void unlockBadge(TextView badge, TextView statusText,
                             boolean unlocked, String unlockedMsg, String lockedMsg) {
        if (unlocked) {
            badge.setAlpha(1.0f);
            statusText.setText(unlockedMsg);
            statusText.setTextColor(Color.parseColor("#4CAF50"));
        } else {
            badge.setAlpha(0.3f);
            statusText.setText(lockedMsg);
            statusText.setTextColor(Color.parseColor("#888888"));
        }
    }

    private void updateNextBadgeProgress(int accepted, int closed) {
        if (accepted < 1) {
            tvNextBadge.setText("Next: 🌱 First Step (" + accepted + "/1 accepts)");
            progressNextBadge.setProgress((int) (accepted * 100.0f / 1));
        } else if (accepted < 3) {
            tvNextBadge.setText("Next: 🤝 Helper (" + accepted + "/3 accepts)");
            progressNextBadge.setProgress((int) (accepted * 100.0f / 3));
        } else if (closed < 1) {
            tvNextBadge.setText("Next: 👂 Listener (" + closed + "/1 sessions closed)");
            progressNextBadge.setProgress(0);
        } else if (accepted < 10) {
            tvNextBadge.setText("Next: 🏆 Champion (" + accepted + "/10 accepts)");
            progressNextBadge.setProgress((int) (accepted * 100.0f / 10));
        } else if (closed < 5) {
            tvNextBadge.setText("Next: 💪 Dedicated (" + closed + "/5 sessions closed)");
            progressNextBadge.setProgress((int) (closed * 100.0f / 5));
        } else if (closed < 20) {
            tvNextBadge.setText("Next: ⭐ Legend (" + closed + "/20 sessions closed)");
            progressNextBadge.setProgress((int) (closed * 100.0f / 20));
        } else {
            tvNextBadge.setText("🎉 All badges unlocked! You're a Legend!");
            progressNextBadge.setProgress(100);
        }
    }

    // ── Schedule ───────────────────────────────────────────────────────────────

    private void setupDayToggle(MaterialButton btn, String day) {
        btn.setOnClickListener(v -> {
            if (selectedDays.contains(day)) {
                selectedDays.remove(day);
                btn.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.parseColor("#2A2A2A")));
            } else {
                selectedDays.add(day);
                btn.setBackgroundTintList(
                        android.content.res.ColorStateList.valueOf(
                                Color.parseColor("#4CAF50")));
            }
        });
    }

    private void saveSchedule() {
        if (uid == null) return;

        Map<String, Object> data = new HashMap<>();
        data.put("availability", selectedDays);

        db.collection("users").document(uid)
                .update(data)
                .addOnSuccessListener(unused -> {
                    tvScheduleSaved.setText("✅ Availability saved!");
                })
                .addOnFailureListener(e -> {
                    tvScheduleSaved.setText("❌ Failed to save. Try again.");
                    Log.e("HUB", "Schedule save failed: " + e.getMessage());
                });
    }

    private void loadSavedSchedule() {
        if (uid == null) return;

        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {
                    List<String> saved = (List<String>) doc.get("availability");
                    if (saved == null) return;

                    selectedDays.addAll(saved);

                    MaterialButton[] buttons = {btnMon, btnTue, btnWed, btnThu, btnFri, btnSat, btnSun};
                    for (int i = 0; i < DAY_KEYS.length; i++) {
                        if (saved.contains(DAY_KEYS[i])) {
                            buttons[i].setBackgroundTintList(
                                    android.content.res.ColorStateList.valueOf(
                                            Color.parseColor("#4CAF50")));
                        }
                    }
                });
    }

    // ── Quote ──────────────────────────────────────────────────────────────────

    private String pickQuote(int accepted, int closed) {
        if (accepted + closed == 0)
            return "🌿 Your first conversation can change someone's day.";
        if (closed >= 20)
            return "⭐ You're a legend. Your impact is immeasurable.";
        if (closed >= 5)
            return "💚 Consistency is compassion. You're doing powerful work.";
        if (accepted >= 3)
            return "✨ You're becoming someone's safe space. Keep going.";
        return "🌱 Small support. Big impact.";
    }
}