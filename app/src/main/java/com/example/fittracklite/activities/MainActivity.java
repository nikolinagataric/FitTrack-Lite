package com.example.fittracklite.activities;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;
import androidx.appcompat.app.AppCompatActivity;
import androidx.appcompat.app.AppCompatDelegate;
import androidx.fragment.app.Fragment;
import androidx.core.os.LocaleListCompat;

import com.example.fittracklite.R;
import com.example.fittracklite.fragments.DashboardFragment;
import com.example.fittracklite.fragments.GoalsFragment;
import com.example.fittracklite.fragments.HistoryFragment;
import com.example.fittracklite.fragments.SettingsFragment;
import com.example.fittracklite.fragments.StatisticsFragment;
import com.example.fittracklite.fragments.TrackActivityFragment;
import com.example.fittracklite.utils.NotificationHelper;
import com.example.fittracklite.utils.PreferencesManager;
import com.example.fittracklite.utils.ReminderScheduler;
import com.google.android.material.bottomnavigation.BottomNavigationView;

public class MainActivity extends AppCompatActivity {

    private static final int NOTIFICATION_PERMISSION_REQUEST_CODE = 3001;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        PreferencesManager preferencesManager = new PreferencesManager(this);
        AppCompatDelegate.setApplicationLocales(
                LocaleListCompat.forLanguageTags(preferencesManager.getLanguage()));
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        NotificationHelper.createNotificationChannel(this);
        requestNotificationPermissionIfNeeded(preferencesManager);
        ReminderScheduler.rescheduleBasedOnSettings(this);

        BottomNavigationView bottomNavigationView = findViewById(R.id.bottomNavigationView);

        bottomNavigationView.setOnItemSelectedListener(item -> {
            Fragment selectedFragment;

            int itemId = item.getItemId();
            if (itemId == R.id.navigation_track) {
                selectedFragment = new TrackActivityFragment();
            } else if (itemId == R.id.navigation_history) {
                selectedFragment = new HistoryFragment();
            } else if (itemId == R.id.navigation_statistics) {
                selectedFragment = new StatisticsFragment();
            } else if (itemId == R.id.navigation_goals) {
                selectedFragment = new GoalsFragment();
            } else if (itemId == R.id.navigation_settings) {
                selectedFragment = new SettingsFragment();
            } else {
                selectedFragment = new DashboardFragment();
            }

            openFragment(selectedFragment);
            return true;
        });

        if (savedInstanceState == null) {
            bottomNavigationView.setSelectedItemId(R.id.navigation_dashboard);
        }
    }

    private void openFragment(Fragment fragment) {
        getSupportFragmentManager()
                .beginTransaction()
                .replace(R.id.fragmentContainer, fragment)
                .commit();
    }

    private void requestNotificationPermissionIfNeeded(PreferencesManager preferencesManager) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && preferencesManager.areNotificationsEnabled()
                && ContextCompat.checkSelfPermission(this, Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(
                    this,
                    new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    NOTIFICATION_PERMISSION_REQUEST_CODE);
        }
    }
}
