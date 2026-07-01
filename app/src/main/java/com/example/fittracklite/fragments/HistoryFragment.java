package com.example.fittracklite.fragments;

import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracklite.R;
import com.example.fittracklite.activities.ActivityDetailsActivity;
import com.example.fittracklite.adapters.ActivityAdapter;
import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.models.FitnessActivity;
import com.example.fittracklite.utils.PreferencesManager;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class HistoryFragment extends Fragment {

    private static final String[] FILTER_TYPES = {"All", "Walking", "Running", "Cycling", "Hiking", "Other"};

    private ActivityAdapter activityAdapter;
    private FitTrackDatabaseHelper databaseHelper;
    private ExecutorService executorService;
    private TextInputEditText searchEditText;
    private Spinner historyTypeSpinner;
    private TextView emptyTextView;
    private PreferencesManager preferencesManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_history, container, false);

        databaseHelper = new FitTrackDatabaseHelper(requireContext());
        executorService = Executors.newSingleThreadExecutor();
        preferencesManager = new PreferencesManager(requireContext());

        searchEditText = view.findViewById(R.id.searchEditText);
        historyTypeSpinner = view.findViewById(R.id.historyTypeSpinner);
        emptyTextView = view.findViewById(R.id.historyEmptyTextView);
        RecyclerView recyclerView = view.findViewById(R.id.historyRecyclerView);

        activityAdapter = new ActivityAdapter(activity -> {
            Intent intent = new Intent(requireContext(), ActivityDetailsActivity.class);
            intent.putExtra(ActivityDetailsActivity.EXTRA_ACTIVITY_ID, activity.getId());
            startActivity(intent);
        });
        activityAdapter.setDistanceUnit(preferencesManager.getDistanceUnit());

        recyclerView.setLayoutManager(new LinearLayoutManager(requireContext()));
        recyclerView.setAdapter(activityAdapter);

        setupTypeSpinner();
        setupSearch();
        loadActivities();

        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        if (activityAdapter != null && preferencesManager != null) {
            activityAdapter.setDistanceUnit(preferencesManager.getDistanceUnit());
        }
        loadActivities();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    private void setupTypeSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                getFilterLabels());
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        historyTypeSpinner.setAdapter(adapter);
        historyTypeSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                loadActivities();
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                loadActivities();
            }
        });
    }

    private void setupSearch() {
        searchEditText.addTextChangedListener(new TextWatcher() {
            @Override
            public void beforeTextChanged(CharSequence s, int start, int count, int after) {
            }

            @Override
            public void onTextChanged(CharSequence s, int start, int before, int count) {
                loadActivities();
            }

            @Override
            public void afterTextChanged(Editable s) {
            }
        });
    }

    private String[] getFilterLabels() {
        return new String[]{
                getString(R.string.all),
                getString(R.string.walking),
                getString(R.string.running),
                getString(R.string.cycling),
                getString(R.string.hiking),
                getString(R.string.other)
        };
    }

    private void loadActivities() {
        if (executorService == null || executorService.isShutdown()) {
            return;
        }

        String query = searchEditText == null || searchEditText.getText() == null
                ? ""
                : searchEditText.getText().toString().trim();
        String selectedType = historyTypeSpinner == null || historyTypeSpinner.getSelectedItem() == null
                ? "All"
                : FILTER_TYPES[historyTypeSpinner.getSelectedItemPosition()];

        executorService.execute(() -> {
            List<FitnessActivity> activities;
            if (query.isEmpty()) {
                activities = databaseHelper.filterActivities(selectedType, null, null);
            } else {
                activities = databaseHelper.searchActivities(mapSearchQuery(query));
                activities = filterBySelectedType(activities, selectedType);
            }

            if (!isAdded()) {
                return;
            }

            List<FitnessActivity> finalActivities = activities;
            boolean hasCriteria = !query.isEmpty() || !"All".equals(selectedType);
            requireActivity().runOnUiThread(() -> {
                if (isAdded()) {
                    showActivities(finalActivities, hasCriteria);
                }
            });
        });
    }

    private List<FitnessActivity> filterBySelectedType(List<FitnessActivity> activities, String selectedType) {
        if ("All".equals(selectedType)) {
            return activities;
        }

        List<FitnessActivity> filtered = new ArrayList<>();
        for (FitnessActivity activity : activities) {
            if (selectedType.equals(activity.getType())) {
                filtered.add(activity);
            }
        }
        return filtered;
    }

    private String mapSearchQuery(String query) {
        String lowerQuery = query.toLowerCase();
        if (lowerQuery.contains("hod")) {
            return "Walking";
        } else if (lowerQuery.contains("trč") || lowerQuery.contains("trc")) {
            return "Running";
        } else if (lowerQuery.contains("bic")) {
            return "Cycling";
        } else if (lowerQuery.contains("plan")) {
            return "Hiking";
        } else if (lowerQuery.contains("ostal")) {
            return "Other";
        }
        return query;
    }

    private void showActivities(List<FitnessActivity> activities, boolean hasCriteria) {
        activityAdapter.setActivities(activities);
        emptyTextView.setText(hasCriteria ? R.string.history_no_results : R.string.history_empty);
        emptyTextView.setVisibility(activities.isEmpty() ? View.VISIBLE : View.GONE);
    }
}
