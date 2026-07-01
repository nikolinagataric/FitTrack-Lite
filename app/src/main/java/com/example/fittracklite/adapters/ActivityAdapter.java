package com.example.fittracklite.adapters;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.recyclerview.widget.RecyclerView;

import com.example.fittracklite.R;
import com.example.fittracklite.models.FitnessActivity;
import com.example.fittracklite.utils.FormatUtils;
import com.example.fittracklite.utils.PreferencesManager;

import java.util.ArrayList;
import java.util.List;

public class ActivityAdapter extends RecyclerView.Adapter<ActivityAdapter.ActivityViewHolder> {

    public interface OnActivityClickListener {
        void onActivityClick(FitnessActivity activity);
    }

    private final List<FitnessActivity> activities = new ArrayList<>();
    private final OnActivityClickListener listener;
    private String distanceUnit = PreferencesManager.UNIT_KM;

    public ActivityAdapter(OnActivityClickListener listener) {
        this.listener = listener;
    }

    @NonNull
    @Override
    public ActivityViewHolder onCreateViewHolder(@NonNull ViewGroup parent, int viewType) {
        View view = LayoutInflater.from(parent.getContext())
                .inflate(R.layout.item_activity, parent, false);
        return new ActivityViewHolder(view);
    }

    @Override
    public void onBindViewHolder(@NonNull ActivityViewHolder holder, int position) {
        FitnessActivity activity = activities.get(position);
        holder.typeTextView.setText(FormatUtils.formatActivityType(activity.getType()));
        holder.dateTextView.setText(FormatUtils.formatDateTime(activity.getDateTimeMillis()));
        holder.durationTextView.setText(FormatUtils.formatDurationMinutes(activity.getDurationMinutes()));
        holder.distanceTextView.setText(FormatUtils.formatDistance(activity.getDistanceKm(), distanceUnit));
        holder.sourceTextView.setText(activity.isTrackedWithGps()
                ? holder.itemView.getContext().getString(R.string.gps_tracked)
                : holder.itemView.getContext().getString(R.string.manual_entry));

        String description = activity.getDescription();
        if (description == null || description.trim().isEmpty()) {
            holder.descriptionTextView.setVisibility(View.GONE);
        } else {
            holder.descriptionTextView.setVisibility(View.VISIBLE);
            holder.descriptionTextView.setText(description);
        }

        holder.itemView.setOnClickListener(view -> listener.onActivityClick(activity));
    }

    @Override
    public int getItemCount() {
        return activities.size();
    }

    public void setActivities(List<FitnessActivity> newActivities) {
        activities.clear();
        activities.addAll(newActivities);
        notifyDataSetChanged();
    }

    public void setDistanceUnit(String distanceUnit) {
        this.distanceUnit = distanceUnit;
        notifyDataSetChanged();
    }

    static class ActivityViewHolder extends RecyclerView.ViewHolder {
        TextView typeTextView;
        TextView dateTextView;
        TextView sourceTextView;
        TextView durationTextView;
        TextView distanceTextView;
        TextView descriptionTextView;

        ActivityViewHolder(@NonNull View itemView) {
            super(itemView);
            typeTextView = itemView.findViewById(R.id.activityTypeTextView);
            dateTextView = itemView.findViewById(R.id.activityDateTextView);
            sourceTextView = itemView.findViewById(R.id.activitySourceTextView);
            durationTextView = itemView.findViewById(R.id.activityDurationTextView);
            distanceTextView = itemView.findViewById(R.id.activityDistanceTextView);
            descriptionTextView = itemView.findViewById(R.id.activityDescriptionTextView);
        }
    }
}
