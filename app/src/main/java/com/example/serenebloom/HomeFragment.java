package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.card.MaterialCardView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class HomeFragment extends Fragment {

    private TextView tvClock, tvGreeting, tvTip, tvCopingMessage;
    private MaterialCardView copingCard;
    private MaterialButton btnCopingVideo, btnCopingRequest;

    private View moodCalm, moodOkay, moodStressed, moodAnxious;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private Runnable clockRunnable;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    private static final String VIDEO_1_URL   = "https://www.youtube.com/watch?v=inpok4MKVLM";
    private static final String VIDEO_1_TITLE = "2-5 Minute Breathing Reset";
    private static final String VIDEO_2_URL   = "https://www.youtube.com/watch?v=ZToicYcHIOU";
    private static final String VIDEO_2_TITLE = "Calm Anxiety - Guided Reset";

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_home, container, false);

        // Firebase
        db   = FirebaseFirestore.getInstance();
        auth = FirebaseAuth.getInstance();

        // Views
        tvClock          = view.findViewById(R.id.tvClock);
        tvGreeting       = view.findViewById(R.id.tvGreeting);
        tvTip            = view.findViewById(R.id.tvTip);
        copingCard       = view.findViewById(R.id.copingCard);
        tvCopingMessage  = view.findViewById(R.id.tvCopingMessage);
        btnCopingVideo   = view.findViewById(R.id.btnCopingVideo);
        btnCopingRequest = view.findViewById(R.id.btnCopingRequest);

        // Mood buttons
        moodCalm    = view.findViewById(R.id.moodCalm);
        moodOkay    = view.findViewById(R.id.moodOkay);
        moodStressed = view.findViewById(R.id.moodStressed);
        moodAnxious = view.findViewById(R.id.moodAnxious);

        setGreeting();
        setDailyTip();
        startClock();

        // Videos
        view.findViewById(R.id.cardVideo1).setOnClickListener(v ->
                openVideo(VIDEO_1_URL, VIDEO_1_TITLE));
        view.findViewById(R.id.cardVideo2).setOnClickListener(v ->
                openVideo(VIDEO_2_URL, VIDEO_2_TITLE));

        // Mood clicks
        moodCalm.setOnClickListener(v    -> selectMood("calm"));
        moodOkay.setOnClickListener(v    -> selectMood("okay"));
        moodStressed.setOnClickListener(v -> selectMood("stressed"));
        moodAnxious.setOnClickListener(v -> selectMood("anxious"));

        return view;
    }

    // ── Mood Selection ─────────────────────────────────────────────────────────

    private void selectMood(String mood) {
        saveMoodToFirestore(mood);
        highlightMood(mood);
        showCopingCard(mood);
    }

    private void highlightMood(String mood) {
        // Reset all to default
        int defaultBg = R.drawable.bg_card;
        int selectedBg = R.drawable.bg_button_primary;

        moodCalm.setBackgroundResource(defaultBg);
        moodOkay.setBackgroundResource(defaultBg);
        moodStressed.setBackgroundResource(defaultBg);
        moodAnxious.setBackgroundResource(defaultBg);

        // Highlight selected
        switch (mood) {
            case "calm":     moodCalm.setBackgroundResource(selectedBg);     break;
            case "okay":     moodOkay.setBackgroundResource(selectedBg);     break;
            case "stressed": moodStressed.setBackgroundResource(selectedBg); break;
            case "anxious":  moodAnxious.setBackgroundResource(selectedBg);  break;
        }
    }

    private void showCopingCard(String mood) {
        // Hide all action buttons first
        btnCopingVideo.setVisibility(View.GONE);
        btnCopingRequest.setVisibility(View.GONE);

        switch (mood) {
            case "calm":
                tvCopingMessage.setText(
                        "You're doing great 🌿\n\nKeep this energy. " +
                                "Take a moment to appreciate how far you've come.");
                break;

            case "okay":
                tvCopingMessage.setText(
                        "You're doing your best 🙂\n\n" +
                                "A quick 2-minute breathing reset can lift your mood further.");
                btnCopingVideo.setVisibility(View.VISIBLE);
                btnCopingVideo.setOnClickListener(v ->
                        openVideo(VIDEO_1_URL, VIDEO_1_TITLE));
                break;

            case "stressed":
                tvCopingMessage.setText(
                        "Let's breathe together 😮\u200d💨\n\n" +
                                "Try 4 seconds in, hold 4, breathe out 6. " +
                                "This video will guide you through it.");
                btnCopingVideo.setVisibility(View.VISIBLE);
                btnCopingVideo.setOnClickListener(v ->
                        openVideo(VIDEO_2_URL, VIDEO_2_TITLE));
                break;

            case "anxious":
                tvCopingMessage.setText(
                        "You're not alone 💛\n\n" +
                                "It takes courage to acknowledge how you feel. " +
                                "A volunteer counselor is ready to listen.");
                btnCopingRequest.setVisibility(View.VISIBLE);
                btnCopingRequest.setOnClickListener(v -> {
                    // Navigate to Request Help tab
                    if (getActivity() != null) {
                        ((ClientDashboardActivity) getActivity())
                                .navigateTo(R.id.requestHelpFragment);
                    }
                });
                break;
        }

        // Animate card in
        copingCard.setVisibility(View.VISIBLE);
        copingCard.setAlpha(0f);
        copingCard.animate().alpha(1f).setDuration(300).start();
    }

    // ── Firestore ──────────────────────────────────────────────────────────────

    private void saveMoodToFirestore(String mood) {
        if (auth.getCurrentUser() == null) return;

        String userId = auth.getCurrentUser().getUid();

        Map<String, Object> moodData = new HashMap<>();
        moodData.put("mood", mood);
        moodData.put("userId", userId);
        moodData.put("timestamp", new Date());

        db.collection("moods")
                .add(moodData)
                .addOnSuccessListener(doc -> { })
                .addOnFailureListener(e -> { });
    }

    // ── Video Player ───────────────────────────────────────────────────────────

    private void openVideo(String url, String title) {
        Intent intent = new Intent(getContext(), VideoPlayerActivity.class);
        intent.putExtra(VideoPlayerActivity.EXTRA_URL, url);
        intent.putExtra(VideoPlayerActivity.EXTRA_TITLE, title);
        startActivity(intent);
    }

    // ── Greeting ───────────────────────────────────────────────────────────────

    private void setGreeting() {
        int hour = Integer.parseInt(
                new SimpleDateFormat("HH", Locale.getDefault()).format(new Date()));
        String greet;
        if (hour < 12)       greet = "Good morning 🌿";
        else if (hour < 17)  greet = "Good afternoon 🌤";
        else                 greet = "Good evening 🌙";
        tvGreeting.setText(greet);
    }

    // ── Daily Tip ──────────────────────────────────────────────────────────────

    private void setDailyTip() {
        String[] tips = {
                "Tiny steps count. Take one slow breath in... and out.",
                "Drink some water. Your mind needs your body cared for.",
                "If it feels heavy, write it down - then release it.",
                "You don't need to solve everything today. Just start.",
                "When anxious: 4 seconds in, hold 4, out 6. Repeat 3x."
        };
        tvTip.setText(tips[new Random().nextInt(tips.length)]);
    }

    // ── Clock ──────────────────────────────────────────────────────────────────

    private void startClock() {
        clockRunnable = new Runnable() {
            @Override
            public void run() {
                SimpleDateFormat sdf = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());
                tvClock.setText(sdf.format(new Date()));
                handler.postDelayed(this, 1000);
            }
        };
        handler.post(clockRunnable);
    }

    // ── Helpers ────────────────────────────────────────────────────────────────

    private void toast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }

    // ── Lifecycle ──────────────────────────────────────────────────────────────

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (clockRunnable != null) {
            handler.removeCallbacks(clockRunnable);
        }
    }
}