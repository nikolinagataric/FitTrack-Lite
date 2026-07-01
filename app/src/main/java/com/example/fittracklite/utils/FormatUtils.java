package com.example.fittracklite.utils;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class FormatUtils {

    private FormatUtils() {
    }

    public static String formatDateTime(long millis) {
        SimpleDateFormat formatter = new SimpleDateFormat("dd.MM.yyyy. HH:mm", Locale.getDefault());
        return formatter.format(new Date(millis));
    }

    public static String formatShortDate(long millis) {
        SimpleDateFormat formatter = new SimpleDateFormat("dd.MM.", Locale.getDefault());
        return formatter.format(new Date(millis));
    }

    public static String formatDistanceKm(double km) {
        return String.format(Locale.getDefault(), "%.2f km", km);
    }

    public static double kmToMiles(double km) {
        return km * 0.621371;
    }

    public static String formatDistance(double distanceKm, String unit) {
        if (PreferencesManager.UNIT_MI.equals(unit)) {
            return String.format(Locale.getDefault(), "%.2f mi", kmToMiles(distanceKm));
        }
        return formatDistanceKm(distanceKm);
    }

    public static String formatDistanceMeters(double meters) {
        return formatDistanceKm(meters / 1000.0);
    }

    public static String formatDurationMinutes(long minutes) {
        if (minutes == 1) {
            return "1 min";
        }
        return minutes + " min";
    }

    public static String formatTotalDuration(long minutes) {
        long hours = minutes / 60;
        long remainingMinutes = minutes % 60;
        if (hours == 0) {
            return remainingMinutes + " min";
        }
        return hours + " h " + remainingMinutes + " min";
    }

    public static String formatDurationMillis(long millis) {
        long totalSeconds = Math.max(0, millis / 1000);
        long hours = totalSeconds / 3600;
        long minutes = (totalSeconds % 3600) / 60;
        long seconds = totalSeconds % 60;
        return String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds);
    }

    public static String formatAverageSpeed(double distanceKm, long durationMinutes) {
        if (durationMinutes <= 0) {
            return "0.0 km/h";
        }
        double hours = durationMinutes / 60.0;
        double speed = distanceKm / hours;
        return String.format(Locale.getDefault(), "%.1f km/h", speed);
    }

    public static String formatAverageSpeed(double distanceKm, long durationMinutes, String unit) {
        if (durationMinutes <= 0) {
            return PreferencesManager.UNIT_MI.equals(unit) ? "0.0 mph" : "0.0 km/h";
        }
        double hours = durationMinutes / 60.0;
        return formatSpeed(distanceKm / hours, unit);
    }

    public static String formatSpeedKmh(float speedMps) {
        return String.format(Locale.getDefault(), "%.2f km/h", speedMps * 3.6f);
    }

    public static String formatSpeedKmh(double speedKmh) {
        return String.format(Locale.getDefault(), "%.2f km/h", speedKmh);
    }

    public static String formatSpeed(double speedKmh, String unit) {
        if (PreferencesManager.UNIT_MI.equals(unit)) {
            return String.format(Locale.getDefault(), "%.1f mph", kmToMiles(speedKmh));
        }
        return String.format(Locale.getDefault(), "%.1f km/h", speedKmh);
    }

    public static String formatActivityType(String type) {
        if (!"sr".equals(Locale.getDefault().getLanguage())) {
            return type;
        }
        if ("Walking".equals(type)) {
            return "Hodanje";
        } else if ("Running".equals(type)) {
            return "Trčanje";
        } else if ("Cycling".equals(type)) {
            return "Biciklizam";
        } else if ("Hiking".equals(type)) {
            return "Planinarenje";
        } else if ("Other".equals(type)) {
            return "Ostalo";
        }
        return type;
    }
}
