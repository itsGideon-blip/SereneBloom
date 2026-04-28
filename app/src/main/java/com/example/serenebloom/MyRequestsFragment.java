package com.example.serenebloom;

import android.content.Intent;
import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;

import java.util.ArrayList;
import java.util.List;

public class MyRequestsFragment extends Fragment {

    private RecyclerView recyclerView;
    private TextView tvEmpty;
    private MyRequestsAdapter adapter;
    private final List<Request> requestList = new ArrayList<>();
    private ListenerRegistration listenerRegistration;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater,
                             @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_my_requests, container, false);

        recyclerView = view.findViewById(R.id.recyclerMyRequests);
        tvEmpty = view.findViewById(R.id.tvEmptyState);

        recyclerView.setLayoutManager(new LinearLayoutManager(getContext()));

        adapter = new MyRequestsAdapter(getContext(), requestList, request -> {
            Intent intent = new Intent(getContext(), RequestDetailsActivity.class);
            intent.putExtra("requestId", request.getId());
            startActivity(intent);
        });

        recyclerView.setAdapter(adapter);
        loadRequests();
        return view;
    }

    private void loadRequests() {
        String clientId = FirebaseAuth.getInstance().getUid();

        if (clientId == null) {
            tvEmpty.setVisibility(View.VISIBLE);
            recyclerView.setVisibility(View.GONE);
            return;
        }

        listenerRegistration = FirebaseFirestore.getInstance()
                .collection("requests")
                .whereEqualTo("clientId", clientId)
                .orderBy("createdAt", Query.Direction.DESCENDING)
                .addSnapshotListener((snapshots, e) -> {

                    if (!isAdded() || getContext() == null) return;

                    if (e != null) {
                        Log.e("MyRequestsFragment", "Listen failed", e);
                        Toast.makeText(getContext(), "Error: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        return;
                    }

                    requestList.clear();

                    if (snapshots != null && !snapshots.isEmpty()) {
                        for (DocumentSnapshot doc : snapshots.getDocuments()) {
                            try {
                                Request r = doc.toObject(Request.class);
                                if (r != null) {
                                    r.setId(doc.getId());
                                    requestList.add(r);
                                }
                            } catch (Exception ex) {
                                Log.e("MyRequestsFragment", "Error parsing doc: " + doc.getId(), ex);
                            }
                        }

                        tvEmpty.setVisibility(View.GONE);
                        recyclerView.setVisibility(View.VISIBLE);
                    } else {
                        tvEmpty.setVisibility(View.VISIBLE);
                        recyclerView.setVisibility(View.GONE);
                    }

                    adapter.notifyDataSetChanged();
                });
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listenerRegistration != null) {
            listenerRegistration.remove();
        }
    }
}