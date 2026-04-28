package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.textfield.TextInputEditText;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.FirebaseFirestore;

public class LoginActivity extends AppCompatActivity {

    private TextInputEditText email, password;
    private Button loginBtn;
    private TextView tvGoRegister;
    private ProgressBar progressBar;

    private FirebaseAuth auth;
    private FirebaseFirestore db;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        email = findViewById(R.id.loginEmail);
        password = findViewById(R.id.loginPassword);
        loginBtn = findViewById(R.id.loginButton);
        tvGoRegister = findViewById(R.id.tvGoRegister);
        progressBar = findViewById(R.id.loginProgress);

        auth = FirebaseAuth.getInstance();
        db = FirebaseFirestore.getInstance();

        loginBtn.setOnClickListener(v -> loginUser());

        tvGoRegister.setOnClickListener(v ->
                startActivity(new Intent(LoginActivity.this, RegisterActivity.class))
        );
    }

    private void loginUser() {
        String emailText = email.getText() != null ? email.getText().toString().trim() : "";
        String passwordText = password.getText() != null ? password.getText().toString().trim() : "";

        if (TextUtils.isEmpty(emailText)) {
            email.setError("Email is required");
            email.requestFocus();
            return;
        }

        if (TextUtils.isEmpty(passwordText)) {
            password.setError("Password is required");
            password.requestFocus();
            return;
        }

        setLoading(true);

        auth.signInWithEmailAndPassword(emailText, passwordText)
                .addOnSuccessListener(authResult -> {
                    if (auth.getCurrentUser() == null) {
                        setLoading(false);
                        Toast.makeText(this, "Login failed. Try again.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    String uid = auth.getCurrentUser().getUid();

                    db.collection("users").document(uid).get()
                            .addOnSuccessListener(doc -> {
                                setLoading(false);

                                if (!doc.exists()) {
                                    Toast.makeText(this, "User profile not found.", Toast.LENGTH_SHORT).show();
                                    return;
                                }

                                String role = doc.getString("role");

                                if ("client".equals(role)) {
                                    startActivity(new Intent(LoginActivity.this, ClientDashboardActivity.class));
                                    finish();
                                } else if ("volunteer".equals(role)) {
                                    startActivity(new Intent(LoginActivity.this, VolunteerDashboardActivity.class));
                                    finish();
                                } else {
                                    Toast.makeText(this, "Unknown user role.", Toast.LENGTH_SHORT).show();
                                }
                            })
                            .addOnFailureListener(e -> {
                                setLoading(false);
                                Toast.makeText(this, "Failed to load user profile: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                            });
                })
                .addOnFailureListener(e -> {
                    setLoading(false);
                    Toast.makeText(this, e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void setLoading(boolean isLoading) {
        progressBar.setVisibility(isLoading ? View.VISIBLE : View.GONE);
        loginBtn.setEnabled(!isLoading);
        tvGoRegister.setEnabled(!isLoading);
    }
}