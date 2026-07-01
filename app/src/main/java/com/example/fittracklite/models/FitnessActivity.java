package com.example.fittracklite.models;

import com.example.fittracklite.utils.FormatUtils;

public class FitnessActivity {

    private long id;
    private String type;
    private long durationMinutes;
    private double distanceKm;
    private long dateTimeMillis;
    private String description;
    private boolean trackedWithGps;

    public FitnessActivity() {
    }

    public FitnessActivity(String type, long durationMinutes, double distanceKm,
                           long dateTimeMillis, String description) {
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.distanceKm = distanceKm;
        this.dateTimeMillis = dateTimeMillis;
        this.description = description;
        this.trackedWithGps = false;
    }

    public FitnessActivity(String type, long durationMinutes, double distanceKm,
                           long dateTimeMillis, String description, boolean trackedWithGps) {
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.distanceKm = distanceKm;
        this.dateTimeMillis = dateTimeMillis;
        this.description = description;
        this.trackedWithGps = trackedWithGps;
    }

    public FitnessActivity(long id, String type, long durationMinutes, double distanceKm,
                           long dateTimeMillis, String description) {
        this.id = id;
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.distanceKm = distanceKm;
        this.dateTimeMillis = dateTimeMillis;
        this.description = description;
        this.trackedWithGps = false;
    }

    public FitnessActivity(long id, String type, long durationMinutes, double distanceKm,
                           long dateTimeMillis, String description, boolean trackedWithGps) {
        this.id = id;
        this.type = type;
        this.durationMinutes = durationMinutes;
        this.distanceKm = distanceKm;
        this.dateTimeMillis = dateTimeMillis;
        this.description = description;
        this.trackedWithGps = trackedWithGps;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = type;
    }

    public long getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(long durationMinutes) {
        this.durationMinutes = durationMinutes;
    }

    public double getDistanceKm() {
        return distanceKm;
    }

    public void setDistanceKm(double distanceKm) {
        this.distanceKm = distanceKm;
    }

    public long getDateTimeMillis() {
        return dateTimeMillis;
    }

    public void setDateTimeMillis(long dateTimeMillis) {
        this.dateTimeMillis = dateTimeMillis;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public boolean isTrackedWithGps() {
        return trackedWithGps;
    }

    public void setTrackedWithGps(boolean trackedWithGps) {
        this.trackedWithGps = trackedWithGps;
    }

    public String getFormattedDuration() {
        return FormatUtils.formatDurationMinutes(durationMinutes);
    }
}
