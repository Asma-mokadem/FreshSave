package com.freshsave.app;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.freshsave.app.ui.AdviceFragment;
import com.freshsave.app.ui.AlertsFragment;
import com.freshsave.app.ui.DashboardFragment;
import com.freshsave.app.ui.FridgeFragment;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        BottomNavigationView nav = findViewById(R.id.bottomNav);
        nav.setOnItemSelectedListener(item -> {
            int id = item.getItemId();
            Fragment fragment;
            if (id == R.id.nav_dashboard) {
                fragment = new DashboardFragment();
            } else if (id == R.id.nav_fridge) {
                fragment = new FridgeFragment();
            } else if (id == R.id.nav_alerts) {
                fragment = new AlertsFragment();
            } else {
                fragment = new AdviceFragment();
            }
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_dashboard);
        }
    }
}
