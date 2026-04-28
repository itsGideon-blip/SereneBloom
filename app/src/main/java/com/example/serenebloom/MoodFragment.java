package com.example.serenebloom;

import android.graphics.Color;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.formatter.ValueFormatter;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.Query;
import com.google.firebase.firestore.QueryDocumentSnapshot;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class MoodFragment extends Fragment {

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private TextView tvTodayMood, tvTodayMoodTime;
    private LinearLayout journalEntriesContainer;
    private EditText etJournal;
    private BarChart moodBarChart;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_mood, container, false);

        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        tvTodayMood             = view.findViewById(R.id.tvTodayMood);
        tvTodayMoodTime         = view.findViewById(R.id.tvTodayMoodTime);
        moodBarChart            = view.findViewById(R.id.moodBarChart);
        journalEntriesContainer = view.findViewById(R.id.journalEntriesContainer);
        etJournal               = view.findViewById(R.id.etJournal);

        view.findViewById(R.id.btnCalm).setOnClickListener(v -> saveMood("calm"));
        view.findViewById(R.id.btnOkay).setOnClickListener(v -> saveMood("okay"));
        view.findViewById(R.id.btnStressed).setOnClickListener(v -> saveMood("stressed"));
        view.findViewById(R.id.btnAnxious).setOnClickListener(v -> saveMood("anxious"));

        view.findViewById(R.id.btnSaveJournal).setOnClickListener(v -> saveJournal());

        loadTodayMood();
        loadWeekMoods();
        loadJournalEntries();

        return view;
    }

    // ── Save Mood ──────────────────────────────────────────────────────────────

    private void saveMood(String mood) {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(getContext(), "Please log in first", Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        Map<String, Object> moodEntry = new HashMap<>();
        moodEntry.put("userId", userId);
        moodEntry.put("mood", mood);
        moodEntry.put("timestamp", new Date());

        db.collection("moods")
                .add(moodEntry)
                .addOnSuccessListener(doc -> {
                    Log.d("MOOD_DEBUG", "Mood saved successfully: " + mood);
                    Toast.makeText(getContext(),
                            "Mood logged " + moodEmoji(mood), Toast.LENGTH_SHORT).show();
                    updateTodayMoodUI(mood, new Date());
                    loadWeekMoods();
                })
                .addOnFailureListener(e -> {
                    Log.e("MOOD_DEBUG", "Failed to save mood: " + e.getMessage());
                    Toast.makeText(getContext(),
                            "Failed: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
    }

    // ── Update Today Mood UI ───────────────────────────────────────────────────

    private void updateTodayMoodUI(String mood, Date time) {
        if (tvTodayMood == null) return;
        tvTodayMood.setText(moodEmoji(mood) + " " + capitalize(mood));
        if (time != null) {
            SimpleDateFormat sdf = new SimpleDateFormat("hh:mm a", Locale.getDefault());
            tvTodayMoodTime.setText("Logged at " + sdf.format(time));
        }
    }

    // ── Today's Mood ───────────────────────────────────────────────────────────

    private void loadTodayMood() {
        if (auth.getCurrentUser() == null) return;
        String userId = auth.getCurrentUser().getUid();

        db.collection("moods")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    Calendar cal = Calendar.getInstance();
                    cal.set(Calendar.HOUR_OF_DAY, 0);
                    cal.set(Calendar.MINUTE, 0);
                    cal.set(Calendar.SECOND, 0);
                    cal.set(Calendar.MILLISECOND, 0);
                    Date startOfDay = cal.getTime();

                    String todayMood = null;
                    Date todayTime   = null;

                    for (QueryDocumentSnapshot doc : snapshot) {
                        Date ts = doc.getDate("timestamp");
                        if (ts != null && ts.after(startOfDay)) {
                            if (todayTime == null || ts.after(todayTime)) {
                                todayMood = doc.getString("mood");
                                todayTime = ts;
                            }
                        }
                    }

                    if (todayMood != null) {
                        updateTodayMoodUI(todayMood, todayTime);
                    } else {
                        tvTodayMood.setText("No mood logged yet today");
                        tvTodayMoodTime.setText("");
                    }
                })
                .addOnFailureListener(e ->
                        Log.e("MOOD_DEBUG", "loadTodayMood failed: " + e.getMessage()));
    }

    // ── 7-Day Bar Chart ────────────────────────────────────────────────────────

    private void loadWeekMoods() {
        if (auth.getCurrentUser() == null) return;
        String userId = auth.getCurrentUser().getUid();

        db.collection("moods")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    Log.d("MOOD_DEBUG", "Week moods docs: " + snapshot.size());

                    Calendar sevenAgo = Calendar.getInstance();
                    sevenAgo.add(Calendar.DAY_OF_YEAR, -6);
                    sevenAgo.set(Calendar.HOUR_OF_DAY, 0);
                    sevenAgo.set(Calendar.MINUTE, 0);
                    sevenAgo.set(Calendar.SECOND, 0);
                    Date sevenDaysAgo = sevenAgo.getTime();

                    SimpleDateFormat dayFmt = new SimpleDateFormat("EEE", Locale.getDefault());
                    Map<String, String> dayMoodMap = new HashMap<>();

                    for (QueryDocumentSnapshot doc : snapshot) {
                        String mood = doc.getString("mood");
                        Date ts     = doc.getDate("timestamp");
                        if (ts != null && mood != null && ts.after(sevenDaysAgo)) {
                            dayMoodMap.put(dayFmt.format(ts), mood);
                        }
                    }

                    List<BarEntry> entries   = new ArrayList<>();
                    List<Integer> barColors  = new ArrayList<>();
                    final String[] dayLabels = new String[7];

                    Calendar dayCal = Calendar.getInstance();
                    dayCal.add(Calendar.DAY_OF_YEAR, -6);

                    for (int i = 0; i < 7; i++) {
                        String dayLabel = dayFmt.format(dayCal.getTime());
                        String mood     = dayMoodMap.get(dayLabel);
                        dayLabels[i]    = dayLabel;
                        entries.add(new BarEntry(i, moodValue(mood)));
                        barColors.add(moodColor(mood));
                        dayCal.add(Calendar.DAY_OF_YEAR, 1);
                    }

                    BarDataSet dataSet = new BarDataSet(entries, "");
                    dataSet.setColors(barColors);
                    dataSet.setDrawValues(false);

                    BarData barData = new BarData(dataSet);
                    barData.setBarWidth(0.6f);

                    XAxis xAxis = moodBarChart.getXAxis();
                    xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
                    xAxis.setDrawGridLines(false);
                    xAxis.setGranularity(1f);
                    xAxis.setTextColor(Color.parseColor("#AAAAAA"));
                    xAxis.setTextSize(11f);
                    xAxis.setValueFormatter(new ValueFormatter() {
                        @Override
                        public String getFormattedValue(float value) {
                            int idx = (int) value;
                            if (idx >= 0 && idx < 7) return dayLabels[idx];
                            return "";
                        }
                    });

                    YAxis leftAxis = moodBarChart.getAxisLeft();
                    leftAxis.setAxisMinimum(0f);
                    leftAxis.setAxisMaximum(4.5f);
                    leftAxis.setGranularity(1f);
                    leftAxis.setTextColor(Color.parseColor("#AAAAAA"));
                    leftAxis.setTextSize(11f);
                    leftAxis.setValueFormatter(new ValueFormatter() {
                        @Override
                        public String getFormattedValue(float value) {
                            switch ((int) value) {
                                case 1: return "Anxious";
                                case 2: return "Stressed";
                                case 3: return "Okay";
                                case 4: return "Calm";
                                default: return "";
                            }
                        }
                    });

                    moodBarChart.getAxisRight().setEnabled(false);
                    moodBarChart.getLegend().setEnabled(false);
                    moodBarChart.getDescription().setEnabled(false);
                    moodBarChart.setBackgroundColor(Color.TRANSPARENT);
                    moodBarChart.setData(barData);
                    moodBarChart.setFitBars(true);
                    moodBarChart.invalidate();
                })
                .addOnFailureListener(e ->
                        Log.e("MOOD_DEBUG", "loadWeekMoods failed: " + e.getMessage()));
    }

    // ── Journal ────────────────────────────────────────────────────────────────

    private void saveJournal() {
        if (auth.getCurrentUser() == null) {
            Toast.makeText(getContext(), "Please log in first", Toast.LENGTH_SHORT).show();
            return;
        }
        String text = etJournal.getText().toString().trim();
        if (text.isEmpty()) {
            Toast.makeText(getContext(), "Please write something first 🌿",
                    Toast.LENGTH_SHORT).show();
            return;
        }

        String userId = auth.getCurrentUser().getUid();
        Map<String, Object> entry = new HashMap<>();
        entry.put("userId", userId);
        entry.put("text", text);
        entry.put("timestamp", new Date());

        db.collection("journals")
                .add(entry)
                .addOnSuccessListener(doc -> {
                    Log.d("MOOD_DEBUG", "Journal saved successfully");
                    Toast.makeText(getContext(), "Entry saved 🌱", Toast.LENGTH_SHORT).show();
                    etJournal.setText("");
                    loadJournalEntries();
                })
                .addOnFailureListener(e -> {
                    Log.e("MOOD_DEBUG", "Journal save failed: " + e.getMessage());
                    Toast.makeText(getContext(), "Failed to save. Try again.",
                            Toast.LENGTH_SHORT).show();
                });
    }

    private void loadJournalEntries() {
        if (auth.getCurrentUser() == null) return;
        String userId = auth.getCurrentUser().getUid();

        db.collection("journals")
                .whereEqualTo("userId", userId)
                .get()
                .addOnSuccessListener(snapshot -> {
                    journalEntriesContainer.removeAllViews();

                    if (snapshot.isEmpty()) {
                        TextView empty = new TextView(getContext());
                        empty.setText("No entries yet. Start writing 🌿");
                        empty.setTextColor(Color.parseColor("#AAAAAA"));
                        empty.setTextSize(13f);
                        journalEntriesContainer.addView(empty);
                        return;
                    }

                    List<QueryDocumentSnapshot> docs = new ArrayList<>();
                    for (QueryDocumentSnapshot doc : snapshot) {
                        docs.add(doc);
                    }
                    docs.sort((a, b) -> {
                        Date da  = a.getDate("timestamp");
                        Date db2 = b.getDate("timestamp");
                        if (da == null || db2 == null) return 0;
                        return db2.compareTo(da);
                    });

                    if (docs.size() > 5) docs = docs.subList(0, 5);

                    SimpleDateFormat sdf =
                            new SimpleDateFormat("MMM d, hh:mm a", Locale.getDefault());

                    for (QueryDocumentSnapshot doc : docs) {
                        String text = doc.getString("text");
                        Date   ts   = doc.getDate("timestamp");

                        LinearLayout entry = new LinearLayout(getContext());
                        entry.setOrientation(LinearLayout.VERTICAL);
                        LinearLayout.LayoutParams entryParams =
                                new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT,
                                        LinearLayout.LayoutParams.WRAP_CONTENT);
                        entryParams.setMargins(0, 0, 0, 16);
                        entry.setLayoutParams(entryParams);

                        TextView dateView = new TextView(getContext());
                        dateView.setText(ts != null ? sdf.format(ts) : "");
                        dateView.setTextColor(Color.parseColor("#4CAF50"));
                        dateView.setTextSize(11f);

                        TextView textView = new TextView(getContext());
                        textView.setText(text);
                        textView.setTextColor(Color.WHITE);
                        textView.setTextSize(13f);
                        textView.setPadding(0, 4, 0, 0);

                        View divider = new View(getContext());
                        LinearLayout.LayoutParams divParams =
                                new LinearLayout.LayoutParams(
                                        LinearLayout.LayoutParams.MATCH_PARENT, 1);
                        divParams.setMargins(0, 12, 0, 0);
                        divider.setLayoutParams(divParams);
                        divider.setBackgroundColor(Color.parseColor("#2A2A2A"));

                        entry.addView(dateView);
                        entry.addView(textView);
                        entry.addView(divider);
                        journalEntriesContainer.addView(entry);
                    }
                })
                .addOnFailureListener(e ->
                        Log.e("MOOD_DEBUG", "loadJournalEntries failed: " + e.getMessage()));
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private String moodEmoji(String mood) {
        if (mood == null) return "😶";
        switch (mood) {
            case "calm":     return "🌿";
            case "okay":     return "🙂";
            case "stressed": return "😮";
            case "anxious":  return "💛";
            default:         return "😶";
        }
    }

    private String capitalize(String s) {
        if (s == null || s.isEmpty()) return "";
        return s.substring(0, 1).toUpperCase() + s.substring(1);
    }

    private int moodValue(String mood) {
        if (mood == null) return 0;
        switch (mood) {
            case "calm":     return 4;
            case "okay":     return 3;
            case "stressed": return 2;
            case "anxious":  return 1;
            default:         return 0;
        }
    }

    private int moodColor(String mood) {
        if (mood == null) return Color.parseColor("#2A2A2A");
        switch (mood) {
            case "calm":     return Color.parseColor("#4CAF50");
            case "okay":     return Color.parseColor("#81C784");
            case "stressed": return Color.parseColor("#FF9800");
            case "anxious":  return Color.parseColor("#F44336");
            default:         return Color.parseColor("#2A2A2A");
        }
    }
}