package com.example.fittracklite.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fittracklite.R;
import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.utils.FormatUtils;
import com.example.fittracklite.utils.PreferencesManager;
import com.google.android.material.progressindicator.LinearProgressIndicator;

import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class DashboardFragment extends Fragment {

    private FitTrackDatabaseHelper databaseHelper;
    private PreferencesManager preferencesManager;
    private ExecutorService executorService;
    private TextView goalTextView;
    private TextView distanceTextView;
    private TextView durationTextView;
    private TextView activityCountTextView;
    private LinearProgressIndicator goalProgress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_dashboard, container, false);
        databaseHelper = new FitTrackDatabaseHelper(requireContext());
        preferencesManager = new PreferencesManager(requireContext());
        executorService = Executors.newSingleThreadExecutor();

        goalTextView = view.findViewById(R.id.dashboardGoalTextView);
        distanceTextView = view.findViewById(R.id.dashboardDistanceTextView);
        durationTextView = view.findViewById(R.id.dashboardDurationTextView);
        activityCountTextView = view.findViewById(R.id.dashboardActivityCountTextView);
        goalProgress = view.findViewById(R.id.dashboardGoalProgress);
        loadDashboardData();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadDashboardData();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    private void loadDashboardData() {
        if (executorService == null || executorService.isShutdown()) {
            return;
        }
        executorService.execute(() -> {
            long now = System.currentTimeMillis();
            double todayDistance = databaseHelper.getTotalDistanceForDay(now);
            long todayDuration = databaseHelper.getTotalDurationForDay(now);
            int totalCount = databaseHelper.getTotalActivityCount();
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> updateDashboard(todayDistance, todayDuration, totalCount));
        });
    }

    private void updateDashboard(double todayDistanceKm, long todayDurationMinutes, int totalCount) {
        String unit = preferencesManager.getDistanceUnit();
        double goalKm = preferencesManager.getDailyDistanceGoalKm();
        goalTextView.setText(FormatUtils.formatDistance(todayDistanceKm, unit)
                + " / " + FormatUtils.formatDistance(goalKm, unit));
        distanceTextView.setText(FormatUtils.formatDistance(todayDistanceKm, unit));
        durationTextView.setText(FormatUtils.formatDurationMinutes(todayDurationMinutes));
        activityCountTextView.setText(String.valueOf(totalCount));
        goalProgress.setProgress((int) Math.min(100, (todayDistanceKm / goalKm) * 100));
    }
}
