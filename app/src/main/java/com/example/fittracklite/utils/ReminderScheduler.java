package com.example.fittracklite.utils;

import android.content.Context;

import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.fittracklite.services.ActivityReminderWorker;

import java.util.concurrent.TimeUnit;

public class ReminderScheduler {

    private static final String WORK_NAME = "daily_activity_reminder";

    private ReminderScheduler() {
    }

    public static void scheduleDailyReminder(Context context) {
        // Za odbranu koristimo minimum WorkManager intervala. U realnoj aplikaciji bi ovo bilo jednom dnevno.
        PeriodicWorkRequest request = new PeriodicWorkRequest.Builder(
                ActivityReminderWorker.class,
                15,
                TimeUnit.MINUTES)
                .build();

        WorkManager.getInstance(context).enqueueUniquePeriodicWork(
                WORK_NAME,
                ExistingPeriodicWorkPolicy.UPDATE,
                request);
    }

    public static void cancelReminder(Context context) {
        WorkManager.getInstance(context).cancelUniqueWork(WORK_NAME);
    }

    public static void rescheduleBasedOnSettings(Context context) {
        PreferencesManager preferencesManager = new PreferencesManager(context);
        if (preferencesManager.areNotificationsEnabled()) {
            scheduleDailyReminder(context);
        } else {
            cancelReminder(context);
        }
    }
}
