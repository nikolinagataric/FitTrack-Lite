package com.example.fittracklite.services;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.utils.NotificationHelper;
import com.example.fittracklite.utils.PreferencesManager;

public class ActivityReminderWorker extends Worker {

    public ActivityReminderWorker(@NonNull Context context, @NonNull WorkerParameters workerParams) {
        super(context, workerParams);
    }

    @NonNull
    @Override
    public Result doWork() {
        Context context = getApplicationContext();
        PreferencesManager preferencesManager = new PreferencesManager(context);
        if (!preferencesManager.areNotificationsEnabled()) {
            return Result.success();
        }

        FitTrackDatabaseHelper databaseHelper = new FitTrackDatabaseHelper(context);
        long now = System.currentTimeMillis();
        int activityCount = databaseHelper.getActivityCountForDay(now);
        double todayDistance = databaseHelper.getTotalDistanceForDay(now);

        if (activityCount == 0 || todayDistance <= 0) {
            NotificationHelper.createNotificationChannel(context);
            NotificationHelper.showActivityReminder(context);
        }

        return Result.success();
    }
}
