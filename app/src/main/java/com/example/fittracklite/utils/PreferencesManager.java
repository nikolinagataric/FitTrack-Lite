package com.example.fittracklite.utils;

import android.content.Context;
import android.content.SharedPreferences;

public class PreferencesManager {

    public static final String LANGUAGE_EN = "en";
    public static final String LANGUAGE_SR = "sr";
    public static final String UNIT_KM = "km";
    public static final String UNIT_MI = "mi";

    private static final String PREFS_NAME = "fittrack_lite_preferences";
    private static final String KEY_SELECTED_LANGUAGE = "selected_language";
    private static final String KEY_DISTANCE_UNIT = "distance_unit";
    private static final String KEY_NOTIFICATIONS_ENABLED = "notifications_enabled";
    private static final String KEY_DAILY_DISTANCE_GOAL_KM = "daily_distance_goal_km";
    private static final String KEY_DAILY_DURATION_GOAL_MINUTES = "daily_duration_goal_minutes";

    private final SharedPreferences preferences;

    public PreferencesManager(Context context) {
        preferences = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    public String getLanguage() {
        return preferences.getString(KEY_SELECTED_LANGUAGE, LANGUAGE_SR);
    }

    public void setLanguage(String language) {
        preferences.edit().putString(KEY_SELECTED_LANGUAGE, language).apply();
    }

    public String getDistanceUnit() {
        return preferences.getString(KEY_DISTANCE_UNIT, UNIT_KM);
    }

    public void setDistanceUnit(String unit) {
        preferences.edit().putString(KEY_DISTANCE_UNIT, unit).apply();
    }

    public boolean areNotificationsEnabled() {
        return preferences.getBoolean(KEY_NOTIFICATIONS_ENABLED, true);
    }

    public void setNotificationsEnabled(boolean enabled) {
        preferences.edit().putBoolean(KEY_NOTIFICATIONS_ENABLED, enabled).apply();
    }

    public double getDailyDistanceGoalKm() {
        return preferences.getFloat(KEY_DAILY_DISTANCE_GOAL_KM, 5.0f);
    }

    public void setDailyDistanceGoalKm(double km) {
        preferences.edit().putFloat(KEY_DAILY_DISTANCE_GOAL_KM, (float) km).apply();
    }

    public long getDailyDurationGoalMinutes() {
        return preferences.getLong(KEY_DAILY_DURATION_GOAL_MINUTES, 30);
    }

    public void setDailyDurationGoalMinutes(long minutes) {
        preferences.edit().putLong(KEY_DAILY_DURATION_GOAL_MINUTES, minutes).apply();
    }
}
