package com.freshsave.app;

import android.os.Bundle;

import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.freshsave.app.ui.FridgeFragment;
import com.freshsave.app.ui.PlaceholderFragment;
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
                fragment = PlaceholderFragment.newInstance("Tableau de bord : prevu en sous-etape 8.3");
            } else if (id == R.id.nav_fridge) {
                fragment = new FridgeFragment();
            } else if (id == R.id.nav_alerts) {
                fragment = PlaceholderFragment.newInstance("Mes alertes : prevu en sous-etape 8.4");
            } else {
                fragment = PlaceholderFragment.newInstance("Conseils : prevu en sous-etape 8.4");
            }
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragmentContainer, fragment)
                    .commit();
            return true;
        });

        if (savedInstanceState == null) {
            nav.setSelectedItemId(R.id.nav_fridge);
        }
    }
}
