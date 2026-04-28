package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class VolunteerProfileFragment extends Fragment {

    private TextView tvName, tvEmail, tvStatus;
    private Button btnLogout;

    private FirebaseFirestore db;
    private FirebaseAuth auth;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View v = inflater.inflate(R.layout.fragment_volunteer_profile, container, false);

        tvName = v.findViewById(R.id.volProfileName);
        tvEmail = v.findViewById(R.id.volProfileEmail);
        tvStatus = v.findViewById(R.id.volProfileStatus);
        btnLogout = v.findViewById(R.id.volLogoutBtn);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        loadProfile();

        btnLogout.setOnClickListener(view -> {
            auth.signOut();
            Intent i = new Intent(getContext(), LoginActivity.class);
            i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(i);
        });

        return v;
    }

    private void loadProfile() {
        String uid = auth.getUid();
        if (uid == null) return;

        db.collection("users").document(uid).get()
                .addOnSuccessListener(doc -> {

                    if (!doc.exists()) return;

                    tvName.setText(doc.getString("name") == null
                            ? "Volunteer"
                            : doc.getString("name"));

                    tvEmail.setText(doc.getString("email") == null
                            ? "-"
                            : doc.getString("email"));

                    String status = doc.getString("status");
                    tvStatus.setText("Status: " +
                            (status == null ? "unknown" : status));
                })
                .addOnFailureListener(e ->
                        Toast.makeText(getContext(),
                                e.getMessage(),
                                Toast.LENGTH_SHORT).show()
                );
    }
}