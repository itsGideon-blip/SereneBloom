package com.example.serenebloom;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.HashMap;
import java.util.Map;

public class RequestHelpFragment extends Fragment {

    private EditText etRequestTitle, etRequestDescription;
    private Button btnSubmitRequest;
    private ProgressBar progressBar;

    private FirebaseFirestore db;

    @Nullable
    @Override
    public View onCreateView(
            @NonNull LayoutInflater inflater,
            @Nullable ViewGroup container,
            @Nullable Bundle savedInstanceState
    ) {

        View view = inflater.inflate(R.layout.fragment_request_help, container, false);

        etRequestTitle = view.findViewById(R.id.etRequestTitle);
        etRequestDescription = view.findViewById(R.id.etRequestDescription);
        btnSubmitRequest = view.findViewById(R.id.btnSubmitRequest);
        progressBar = view.findViewById(R.id.progressBar);

        db = FirebaseFirestore.getInstance();

        btnSubmitRequest.setOnClickListener(v -> submitRequest());

        return view;
    }

    private void submitRequest() {

        String title = etRequestTitle.getText().toString().trim();
        String description = etRequestDescription.getText().toString().trim();

        if (TextUtils.isEmpty(title)) {
            etRequestTitle.setError("Title is required");
            etRequestTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(description)) {
            etRequestDescription.setError("Description is required");
            etRequestDescription.requestFocus();
            return;
        }

        String uid = FirebaseAuth.getInstance().getUid();

        if (uid == null) {
            Toast.makeText(getContext(), "Please log in again.", Toast.LENGTH_SHORT).show();
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnSubmitRequest.setEnabled(false);

        // Create document first so we know the requestId
        DocumentReference ref = db.collection("requests").document();
        String requestId = ref.getId();

        Map<String, Object> data = new HashMap<>();
        data.put("requestId", requestId);
        data.put("clientId", uid);
        data.put("title", title);
        data.put("description", description);
        data.put("status", "open");

        // ✅ FIXED: Use Firestore server timestamp
        data.put("createdAt", FieldValue.serverTimestamp());

        // Must match Firestore rules
        data.put("volunteerId", null);

        ref.set(data)
                .addOnSuccessListener(unused -> {

                    progressBar.setVisibility(View.GONE);
                    btnSubmitRequest.setEnabled(true);

                    Toast.makeText(getContext(),
                            "Request submitted successfully ✅",
                            Toast.LENGTH_LONG).show();

                    etRequestTitle.setText("");
                    etRequestDescription.setText("");
                })
                .addOnFailureListener(e -> {

                    progressBar.setVisibility(View.GONE);
                    btnSubmitRequest.setEnabled(true);

                    Toast.makeText(getContext(),
                            "Failed: " + e.getMessage(),
                            Toast.LENGTH_LONG).show();
                });
    }
}