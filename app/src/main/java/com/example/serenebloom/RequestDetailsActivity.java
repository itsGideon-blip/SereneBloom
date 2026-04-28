package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Locale;

public class RequestDetailsActivity extends AppCompatActivity {

    private TextView tvTitle, tvDescription, tvStatus;
    private Button btnOpenChat;

    private String requestId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_request_details);

        tvTitle = findViewById(R.id.tvTitle);
        tvDescription = findViewById(R.id.tvDescription);
        tvStatus = findViewById(R.id.tvStatus);
        btnOpenChat = findViewById(R.id.btnOpenChat);

        requestId = getIntent().getStringExtra("requestId");

        if (requestId == null || requestId.trim().isEmpty()) {
            Toast.makeText(this, "Request not found", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        loadRequest();
    }

    private void loadRequest() {
        if (FirebaseAuth.getInstance().getCurrentUser() == null) {
            Toast.makeText(this, "Please log in again", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        FirebaseFirestore.getInstance()
                .collection("requests")
                .document(requestId)
                .addSnapshotListener((doc, e) -> {

                    if (e != null) {
                        Toast.makeText(this, "Error loading request", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    if (doc != null && doc.exists()) {
                        String title = doc.getString("title");
                        String description = doc.getString("description");
                        String status = doc.getString("status");

                        if (title != null) {
                            tvTitle.setText(title);
                        }

                        if (description != null) {
                            tvDescription.setText(description);
                        }

                        String normalizedStatus = status != null
                                ? status.toUpperCase(Locale.ROOT)
                                : "PENDING";

                        tvStatus.setText(normalizedStatus);

                        if ("PENDING".equals(normalizedStatus)) {
                            tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
                        } else if ("ASSIGNED".equals(normalizedStatus) || "ACCEPTED".equals(normalizedStatus)) {
                            tvStatus.setBackgroundResource(R.drawable.bg_status_assigned);
                        } else if ("CLOSED".equals(normalizedStatus) || "COMPLETED".equals(normalizedStatus)) {
                            tvStatus.setBackgroundResource(R.drawable.bg_status_closed);
                        } else {
                            tvStatus.setBackgroundResource(R.drawable.bg_status_pending);
                        }

                        if ("ASSIGNED".equals(normalizedStatus) || "ACCEPTED".equals(normalizedStatus)) {
                            btnOpenChat.setVisibility(Button.VISIBLE);
                            btnOpenChat.setOnClickListener(v -> {
                                Intent intent = new Intent(this, ChatActivity.class);
                                intent.putExtra("chatId", requestId);
                                startActivity(intent);
                            });
                        } else {
                            btnOpenChat.setVisibility(Button.GONE);
                        }
                    }
                });
    }
}