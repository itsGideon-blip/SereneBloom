package com.example.serenebloom;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.view.WindowCompat;
import androidx.fragment.app.Fragment;

import com.google.android.material.appbar.MaterialToolbar;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class VolunteerDashboardActivity extends AppCompatActivity {

    private BottomNavigationView bottomNav;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.setDecorFitsSystemWindows(getWindow(), false);
        setContentView(R.layout.activity_volunteer_dashboard);

        MaterialToolbar toolbar = findViewById(R.id.topAppBar);
        setSupportActionBar(toolbar);

        bottomNav = findViewById(R.id.volunteerBottomNav);

        if (savedInstanceState == null) {
            loadFragment(new VolunteerRequestsFragment());
        }

        bottomNav.setOnItemSelectedListener(item -> {
            Fragment fragment = null;

            if (item.getItemId() == R.id.v_nav_requests) {
                fragment = new VolunteerRequestsFragment();
            } else if (item.getItemId() == R.id.v_nav_chats) {
                fragment = new VolunteerChatsFragment();
            } else if (item.getItemId() == R.id.v_nav_impact) {
                fragment = new MyHubFragment();
            } else if (item.getItemId() == R.id.v_nav_profile) {
                fragment = new VolunteerProfileFragment();
            } else if (item.getItemId() == R.id.analyticsFragment) {
                fragment = new AnalyticsFragment();
            }

            return loadFragment(fragment);
        });
    }

    private boolean loadFragment(Fragment fragment) {
        if (fragment == null) return false;

        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.volunteerFragmentContainer, fragment)
                .commit();

        return true;
    }
}