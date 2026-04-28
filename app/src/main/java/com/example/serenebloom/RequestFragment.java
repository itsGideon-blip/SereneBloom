package com.example.serenebloom;

import android.os.Bundle;
import android.text.TextUtils;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

import java.util.Date;
import java.util.HashMap;
import java.util.Map;

public class RequestFragment extends Fragment {

    private TextInputEditText etTitle, etDescription;
    private Button btnSubmit;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_request, container, false);

        etTitle = view.findViewById(R.id.etRequestTitle);
        etDescription = view.findViewById(R.id.etRequestDescription);
        btnSubmit = view.findViewById(R.id.btnSubmitRequest);

        btnSubmit.setOnClickListener(v -> submitRequest());

        return view;
    }

    private void submitRequest() {
        String title = etTitle.getText() != null ? etTitle.getText().toString().trim() : "";
        String description = etDescription.getText() != null ? etDescription.getText().toString().trim() : "";
        String clientId = FirebaseAuth.getInstance().getUid();

        if (TextUtils.isEmpty(title)) {
            etTitle.setError("Request title is required");
            etTitle.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(description)) {
            etDescription.setError("Description is required");
            etDescription.requestFocus();
            return;
        }

        if (clientId == null) {
            Toast.makeText(getContext(), "You must be logged in.", Toast.LENGTH_SHORT).show();
            return;
        }

        btnSubmit.setEnabled(false);

        FirebaseFirestore db = FirebaseFirestore.getInstance();
        String requestId = db.collection("requests").document().getId();

        Map<String, Object> request = new HashMap<>();
        request.put("requestId", requestId);
        request.put("clientId", clientId);
        request.put("title", title);
        request.put("description", description);
        request.put("status", "PENDING");
        request.put("volunteerId", "");
        request.put("createdAt", new Date());

        db.collection("requests")
                .document(requestId)
                .set(request)
                .addOnSuccessListener(unused -> {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(getContext(), "Request submitted successfully 🌿", Toast.LENGTH_LONG).show();
                    etTitle.setText("");
                    etDescription.setText("");
                })
                .addOnFailureListener(e -> {
                    btnSubmit.setEnabled(true);
                    Toast.makeText(getContext(), "Failed: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }
}