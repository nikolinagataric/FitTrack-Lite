package com.example.fittracklite.fragments;

import android.graphics.Color;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.fittracklite.R;
import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.utils.FormatUtils;
import com.example.fittracklite.utils.PreferencesManager;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.charts.PieChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.data.PieData;
import com.github.mikephil.charting.data.PieDataSet;
import com.github.mikephil.charting.data.PieEntry;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class StatisticsFragment extends Fragment {

    private FitTrackDatabaseHelper databaseHelper;
    private ExecutorService executorService;
    private TextView emptyTextView;
    private LinearLayout contentLayout;
    private TextView totalActivitiesTextView;
    private TextView totalDistanceTextView;
    private TextView totalDurationTextView;
    private BarChart distanceBarChart;
    private PieChart typePieChart;
    private PreferencesManager preferencesManager;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_statistics, container, false);

        databaseHelper = new FitTrackDatabaseHelper(requireContext());
        executorService = Executors.newSingleThreadExecutor();
        preferencesManager = new PreferencesManager(requireContext());

        emptyTextView = view.findViewById(R.id.statisticsEmptyTextView);
        contentLayout = view.findViewById(R.id.statisticsContentLayout);
        totalActivitiesTextView = view.findViewById(R.id.totalActivitiesTextView);
        totalDistanceTextView = view.findViewById(R.id.totalDistanceTextView);
        totalDurationTextView = view.findViewById(R.id.totalDurationTextView);
        distanceBarChart = view.findViewById(R.id.distanceBarChart);
        typePieChart = view.findViewById(R.id.typePieChart);

        loadStatistics();
        return view;
    }

    @Override
    public void onResume() {
        super.onResume();
        loadStatistics();
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    private void loadStatistics() {
        if (executorService == null || executorService.isShutdown()) {
            return;
        }

        executorService.execute(() -> {
            int totalCount = databaseHelper.getTotalActivityCount();
            double totalDistance = databaseHelper.getTotalDistance();
            long totalDuration = databaseHelper.getTotalDurationMinutes();
            Map<String, Double> distanceByDate = databaseHelper.getTotalDistanceByDate();
            Map<String, Integer> countByType = databaseHelper.getActivityCountByType();

            if (!isAdded()) {
                return;
            }

            requireActivity().runOnUiThread(() -> {
                if (isAdded()) {
                    showStatistics(totalCount, totalDistance, totalDuration, distanceByDate, countByType);
                }
            });
        });
    }

    private void showStatistics(int totalCount, double totalDistance, long totalDuration,
                                Map<String, Double> distanceByDate,
                                Map<String, Integer> countByType) {
        boolean hasActivities = totalCount > 0;
        emptyTextView.setVisibility(hasActivities ? View.GONE : View.VISIBLE);
        contentLayout.setVisibility(hasActivities ? View.VISIBLE : View.GONE);

        if (!hasActivities) {
            return;
        }

        totalActivitiesTextView.setText(String.valueOf(totalCount));
        totalDistanceTextView.setText(FormatUtils.formatDistance(totalDistance, preferencesManager.getDistanceUnit()));
        totalDurationTextView.setText(FormatUtils.formatTotalDuration(totalDuration));
        setupDistanceChart(distanceByDate);
        setupTypeChart(countByType);
    }

    private void setupDistanceChart(Map<String, Double> distanceByDate) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int index = 0;

        for (Map.Entry<String, Double> entry : distanceByDate.entrySet()) {
            entries.add(new BarEntry(index, entry.getValue().floatValue()));
            labels.add(entry.getKey());
            index++;
        }

        BarDataSet dataSet = new BarDataSet(entries, getString(R.string.distance_per_day));
        dataSet.setColor(Color.rgb(95, 214, 164));
        dataSet.setValueTextColor(Color.rgb(31, 41, 51));
        dataSet.setValueTextSize(11f);

        BarData barData = new BarData(dataSet);
        barData.setBarWidth(0.55f);

        distanceBarChart.setData(barData);
        distanceBarChart.getDescription().setEnabled(false);
        distanceBarChart.getLegend().setEnabled(false);
        distanceBarChart.getAxisRight().setEnabled(false);
        distanceBarChart.getAxisLeft().setAxisMinimum(0f);

        XAxis xAxis = distanceBarChart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setLabelRotationAngle(-35f);

        distanceBarChart.invalidate();
    }

    private void setupTypeChart(Map<String, Integer> countByType) {
        List<PieEntry> entries = new ArrayList<>();
        for (Map.Entry<String, Integer> entry : countByType.entrySet()) {
            entries.add(new PieEntry(entry.getValue(), FormatUtils.formatActivityType(entry.getKey())));
        }

        PieDataSet dataSet = new PieDataSet(entries, getString(R.string.activities_by_type));
        dataSet.setColors(
                Color.rgb(95, 214, 164),
                Color.rgb(142, 205, 245),
                Color.rgb(59, 130, 184),
                Color.rgb(36, 150, 106),
                Color.rgb(107, 114, 128));
        dataSet.setValueTextColor(Color.WHITE);
        dataSet.setValueTextSize(12f);

        PieData pieData = new PieData(dataSet);
        typePieChart.setData(pieData);
        typePieChart.getDescription().setEnabled(false);
        typePieChart.setUsePercentValues(false);
        typePieChart.setEntryLabelColor(Color.rgb(31, 41, 51));
        typePieChart.setEntryLabelTextSize(11f);
        typePieChart.setCenterText("Activities");
        typePieChart.setHoleRadius(45f);
        typePieChart.invalidate();
    }
}
