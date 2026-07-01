package com.example.fittracklite.models;

public class RoutePoint {

    private long id;
    private long activityId;
    private double latitude;
    private double longitude;
    private long timestampMillis;
    private float speedMps;

    public RoutePoint() {
    }

    public RoutePoint(double latitude, double longitude, long timestampMillis, float speedMps) {
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestampMillis = timestampMillis;
        this.speedMps = speedMps;
    }

    public RoutePoint(long id, long activityId, double latitude, double longitude,
                      long timestampMillis, float speedMps) {
        this.id = id;
        this.activityId = activityId;
        this.latitude = latitude;
        this.longitude = longitude;
        this.timestampMillis = timestampMillis;
        this.speedMps = speedMps;
    }

    public long getId() {
        return id;
    }

    public void setId(long id) {
        this.id = id;
    }

    public long getActivityId() {
        return activityId;
    }

    public void setActivityId(long activityId) {
        this.activityId = activityId;
    }

    public double getLatitude() {
        return latitude;
    }

    public void setLatitude(double latitude) {
        this.latitude = latitude;
    }

    public double getLongitude() {
        return longitude;
    }

    public void setLongitude(double longitude) {
        this.longitude = longitude;
    }

    public long getTimestampMillis() {
        return timestampMillis;
    }

    public void setTimestampMillis(long timestampMillis) {
        this.timestampMillis = timestampMillis;
    }

    public float getSpeedMps() {
        return speedMps;
    }

    public void setSpeedMps(float speedMps) {
        this.speedMps = speedMps;
    }
}
