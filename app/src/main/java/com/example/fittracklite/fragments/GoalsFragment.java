package com.example.fittracklite.fragments;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fittracklite.R;
import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.utils.FormatUtils;
import com.example.fittracklite.utils.PreferencesManager;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.TextInputEditText;

import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class GoalsFragment extends Fragment {

    private PreferencesManager preferencesManager;
    private FitTrackDatabaseHelper databaseHelper;
    private ExecutorService executorService;
    private TextInputEditText goalDistanceEditText;
    private TextInputEditText goalDurationEditText;
    private TextView distanceProgressTextView;
    private TextView durationProgressTextView;
    private TextView currentGoalTextView;
    private LinearProgressIndicator distanceGoalProgress;
    private LinearProgressIndicator durationGoalProgress;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_goals, container, false);
        preferencesManager = new PreferencesManager(requireContext());
        databaseHelper = new FitTrackDatabaseHelper(requireContext());
        executorService = Executors.newSingleThreadExecutor();

        goalDistanceEditText = view.findViewById(R.id.goalDistanceEditText);
        goalDurationEditText = view.findViewById(R.id.goalDurationEditText);
        distanceProgressTextView = view.findViewById(R.id.distanceProgressTextView);
        durationProgressTextView = view.findViewById(R.id.durationProgressTextView);
        currentGoalTextView = view.findViewById(R.id.currentGoalTextView);
        distanceGoalProgress = view.findViewById(R.id.distanceGoalProgress);
        durationGoalProgress = view.findViewById(R.id.durationGoalProgress);
        MaterialButton saveGoalsButton = view.findViewById(R.id.saveGoalsButton);

        loadSavedGoals();
        saveGoalsButton.setOnClickListener(button -> saveGoals());
        loadProgress();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadSavedGoals();
        loadProgress();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    private void loadSavedGoals() {
        goalDistanceEditText.setText(String.format(Locale.getDefault(), "%.2f",
                preferencesManager.getDailyDistanceGoalKm()));
        goalDurationEditText.setText(String.valueOf(preferencesManager.getDailyDurationGoalMinutes()));
    }

    private void saveGoals() {
        try {
            double distanceGoal = Double.parseDouble(getText(goalDistanceEditText).replace(',', '.'));
            long durationGoal = Long.parseLong(getText(goalDurationEditText));
            if (distanceGoal <= 0 || durationGoal <= 0) {
                Toast.makeText(requireContext(), R.string.goals_must_be_positive, Toast.LENGTH_SHORT).show();
                return;
            }

            preferencesManager.setDailyDistanceGoalKm(distanceGoal);
            preferencesManager.setDailyDurationGoalMinutes(durationGoal);
            Toast.makeText(requireContext(), R.string.goals_saved, Toast.LENGTH_SHORT).show();
            loadProgress();
        } catch (NumberFormatException exception) {
            Toast.makeText(requireContext(), R.string.valid_goal_values, Toast.LENGTH_SHORT).show();
        }
    }

    private void loadProgress() {
        if (executorService == null || executorService.isShutdown()) {
            return;
        }

        executorService.execute(() -> {
            long now = System.currentTimeMillis();
            double todayDistance = databaseHelper.getTotalDistanceForDay(now);
            long todayDuration = databaseHelper.getTotalDurationForDay(now);
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> updateProgress(todayDistance, todayDuration));
        });
    }

    private void updateProgress(double todayDistanceKm, long todayDurationMinutes) {
        double distanceGoalKm = preferencesManager.getDailyDistanceGoalKm();
        long durationGoalMinutes = preferencesManager.getDailyDurationGoalMinutes();
        String unit = preferencesManager.getDistanceUnit();

        currentGoalTextView.setText(getString(R.string.current_goal_summary,
                FormatUtils.formatDistance(distanceGoalKm, unit),
                durationGoalMinutes));
        distanceProgressTextView.setText(FormatUtils.formatDistance(todayDistanceKm, unit)
                + " / " + FormatUtils.formatDistance(distanceGoalKm, unit));
        durationProgressTextView.setText(todayDurationMinutes + " / " + durationGoalMinutes + " min");

        distanceGoalProgress.setProgress((int) Math.min(100, (todayDistanceKm / distanceGoalKm) * 100));
        durationGoalProgress.setProgress((int) Math.min(100, (todayDurationMinutes * 100.0) / durationGoalMinutes));
    }

    private String getText(TextInputEditText editText) {
        return editText.getText() == null ? "" : editText.getText().toString().trim();
    }
}
