package com.example.fittracklite.database;

import android.content.ContentValues;
import android.content.Context;
import android.database.Cursor;
import android.database.sqlite.SQLiteDatabase;
import android.database.sqlite.SQLiteOpenHelper;

import com.example.fittracklite.models.FitnessActivity;
import com.example.fittracklite.models.RoutePoint;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FitTrackDatabaseHelper extends SQLiteOpenHelper {

    private static final String DATABASE_NAME = "fittrack_lite.db";
    private static final int DATABASE_VERSION = 2;

    public static final String TABLE_ACTIVITIES = "activities";
    public static final String TABLE_ROUTE_POINTS = "route_points";
    private static final String COLUMN_ID = "id";
    private static final String COLUMN_TYPE = "type";
    private static final String COLUMN_DURATION_MINUTES = "duration_minutes";
    private static final String COLUMN_DISTANCE_KM = "distance_km";
    private static final String COLUMN_DATE_TIME_MILLIS = "date_time_millis";
    private static final String COLUMN_DESCRIPTION = "description";
    private static final String COLUMN_TRACKED_WITH_GPS = "tracked_with_gps";
    private static final String COLUMN_ACTIVITY_ID = "activity_id";
    private static final String COLUMN_LATITUDE = "latitude";
    private static final String COLUMN_LONGITUDE = "longitude";
    private static final String COLUMN_TIMESTAMP_MILLIS = "timestamp_millis";
    private static final String COLUMN_SPEED_MPS = "speed_mps";

    public FitTrackDatabaseHelper(Context context) {
        super(context, DATABASE_NAME, null, DATABASE_VERSION);
    }

    @Override
    public void onConfigure(SQLiteDatabase db) {
        super.onConfigure(db);
        db.setForeignKeyConstraintsEnabled(true);
    }

    @Override
    public void onCreate(SQLiteDatabase db) {
        String createActivitiesTable = "CREATE TABLE " + TABLE_ACTIVITIES + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_TYPE + " TEXT NOT NULL, "
                + COLUMN_DURATION_MINUTES + " INTEGER NOT NULL, "
                + COLUMN_DISTANCE_KM + " REAL NOT NULL, "
                + COLUMN_DATE_TIME_MILLIS + " INTEGER NOT NULL, "
                + COLUMN_DESCRIPTION + " TEXT, "
                + COLUMN_TRACKED_WITH_GPS + " INTEGER NOT NULL DEFAULT 0"
                + ")";
        db.execSQL(createActivitiesTable);
        createRoutePointsTable(db);
    }

    @Override
    public void onUpgrade(SQLiteDatabase db, int oldVersion, int newVersion) {
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE " + TABLE_ACTIVITIES
                    + " ADD COLUMN " + COLUMN_TRACKED_WITH_GPS + " INTEGER NOT NULL DEFAULT 0");
            createRoutePointsTable(db);
        }
    }

    public long insertActivity(FitnessActivity activity) {
        SQLiteDatabase db = getWritableDatabase();
        return db.insert(TABLE_ACTIVITIES, null, createActivityValues(activity));
    }

    private ContentValues createActivityValues(FitnessActivity activity) {
        ContentValues values = new ContentValues();
        values.put(COLUMN_TYPE, activity.getType());
        values.put(COLUMN_DURATION_MINUTES, activity.getDurationMinutes());
        values.put(COLUMN_DISTANCE_KM, activity.getDistanceKm());
        values.put(COLUMN_DATE_TIME_MILLIS, activity.getDateTimeMillis());
        values.put(COLUMN_DESCRIPTION, activity.getDescription());
        values.put(COLUMN_TRACKED_WITH_GPS, activity.isTrackedWithGps() ? 1 : 0);
        return values;
    }

    public long insertTrackedActivity(FitnessActivity activity, List<RoutePoint> routePoints) {
        SQLiteDatabase db = getWritableDatabase();
        long activityId = -1;

        db.beginTransaction();
        try {
            activity.setTrackedWithGps(true);
            activityId = db.insert(TABLE_ACTIVITIES, null, createActivityValues(activity));
            if (activityId == -1) {
                return -1;
            }

            for (RoutePoint point : routePoints) {
                ContentValues values = new ContentValues();
                values.put(COLUMN_ACTIVITY_ID, activityId);
                values.put(COLUMN_LATITUDE, point.getLatitude());
                values.put(COLUMN_LONGITUDE, point.getLongitude());
                values.put(COLUMN_TIMESTAMP_MILLIS, point.getTimestampMillis());
                values.put(COLUMN_SPEED_MPS, point.getSpeedMps());
                db.insert(TABLE_ROUTE_POINTS, null, values);
            }

            db.setTransactionSuccessful();
        } finally {
            db.endTransaction();
        }

        return activityId;
    }

    public List<FitnessActivity> getAllActivities() {
        SQLiteDatabase db = getReadableDatabase();
        List<FitnessActivity> activities = new ArrayList<>();

        try (Cursor cursor = db.query(
                TABLE_ACTIVITIES,
                null,
                null,
                null,
                null,
                null,
                COLUMN_DATE_TIME_MILLIS + " DESC")) {
            while (cursor.moveToNext()) {
                activities.add(readActivity(cursor));
            }
        }

        return activities;
    }

    public FitnessActivity getActivityById(long id) {
        SQLiteDatabase db = getReadableDatabase();

        try (Cursor cursor = db.query(
                TABLE_ACTIVITIES,
                null,
                COLUMN_ID + " = ?",
                new String[]{String.valueOf(id)},
                null,
                null,
                null)) {
            if (cursor.moveToFirst()) {
                return readActivity(cursor);
            }
        }

        return null;
    }

    public List<FitnessActivity> searchActivities(String query) {
        SQLiteDatabase db = getReadableDatabase();
        List<FitnessActivity> activities = new ArrayList<>();
        String searchText = "%" + query + "%";

        try (Cursor cursor = db.query(
                TABLE_ACTIVITIES,
                null,
                COLUMN_TYPE + " LIKE ? OR " + COLUMN_DESCRIPTION + " LIKE ?",
                new String[]{searchText, searchText},
                null,
                null,
                COLUMN_DATE_TIME_MILLIS + " DESC")) {
            while (cursor.moveToNext()) {
                activities.add(readActivity(cursor));
            }
        }

        return activities;
    }

    public List<FitnessActivity> filterActivities(String type, Long fromDateMillis, Long toDateMillis) {
        SQLiteDatabase db = getReadableDatabase();
        List<FitnessActivity> activities = new ArrayList<>();
        List<String> conditions = new ArrayList<>();
        List<String> args = new ArrayList<>();

        if (type != null && !"All".equals(type)) {
            conditions.add(COLUMN_TYPE + " = ?");
            args.add(type);
        }
        if (fromDateMillis != null) {
            conditions.add(COLUMN_DATE_TIME_MILLIS + " >= ?");
            args.add(String.valueOf(fromDateMillis));
        }
        if (toDateMillis != null) {
            conditions.add(COLUMN_DATE_TIME_MILLIS + " <= ?");
            args.add(String.valueOf(toDateMillis));
        }

        String selection = conditions.isEmpty() ? null : joinConditions(conditions);
        String[] selectionArgs = args.isEmpty() ? null : args.toArray(new String[0]);

        try (Cursor cursor = db.query(
                TABLE_ACTIVITIES,
                null,
                selection,
                selectionArgs,
                null,
                null,
                COLUMN_DATE_TIME_MILLIS + " DESC")) {
            while (cursor.moveToNext()) {
                activities.add(readActivity(cursor));
            }
        }

        return activities;
    }

    public int deleteActivity(long id) {
        SQLiteDatabase db = getWritableDatabase();
        db.delete(TABLE_ROUTE_POINTS, COLUMN_ACTIVITY_ID + " = ?", new String[]{String.valueOf(id)});
        return db.delete(TABLE_ACTIVITIES, COLUMN_ID + " = ?", new String[]{String.valueOf(id)});
    }

    public List<RoutePoint> getRoutePointsForActivity(long activityId) {
        SQLiteDatabase db = getReadableDatabase();
        List<RoutePoint> routePoints = new ArrayList<>();

        try (Cursor cursor = db.query(
                TABLE_ROUTE_POINTS,
                null,
                COLUMN_ACTIVITY_ID + " = ?",
                new String[]{String.valueOf(activityId)},
                null,
                null,
                COLUMN_TIMESTAMP_MILLIS + " ASC")) {
            while (cursor.moveToNext()) {
                routePoints.add(readRoutePoint(cursor));
            }
        }

        return routePoints;
    }

    public Map<String, Double> getTotalDistanceByDate() {
        SQLiteDatabase db = getReadableDatabase();
        Map<String, Double> result = new LinkedHashMap<>();
        String sql = "SELECT strftime('%Y-%m-%d', " + COLUMN_DATE_TIME_MILLIS
                + " / 1000, 'unixepoch', 'localtime') AS activity_day, "
                + "SUM(" + COLUMN_DISTANCE_KM + ") AS total_distance "
                + "FROM " + TABLE_ACTIVITIES + " "
                + "GROUP BY activity_day "
                + "ORDER BY activity_day ASC";

        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.put(cursor.getString(0), cursor.getDouble(1));
            }
        }

        return result;
    }

    public Map<String, Integer> getActivityCountByType() {
        SQLiteDatabase db = getReadableDatabase();
        Map<String, Integer> result = new LinkedHashMap<>();
        String sql = "SELECT " + COLUMN_TYPE + ", COUNT(*) "
                + "FROM " + TABLE_ACTIVITIES + " "
                + "GROUP BY " + COLUMN_TYPE + " "
                + "ORDER BY " + COLUMN_TYPE + " ASC";

        try (Cursor cursor = db.rawQuery(sql, null)) {
            while (cursor.moveToNext()) {
                result.put(cursor.getString(0), cursor.getInt(1));
            }
        }

        return result;
    }

    public double getTotalDistance() {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT SUM(" + COLUMN_DISTANCE_KM + ") FROM " + TABLE_ACTIVITIES;

        try (Cursor cursor = db.rawQuery(sql, null)) {
            if (cursor.moveToFirst()) {
                return cursor.isNull(0) ? 0 : cursor.getDouble(0);
            }
        }

        return 0;
    }

    public long getTotalDurationMinutes() {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT SUM(" + COLUMN_DURATION_MINUTES + ") FROM " + TABLE_ACTIVITIES;

        try (Cursor cursor = db.rawQuery(sql, null)) {
            if (cursor.moveToFirst()) {
                return cursor.isNull(0) ? 0 : cursor.getLong(0);
            }
        }

        return 0;
    }

    public int getTotalActivityCount() {
        SQLiteDatabase db = getReadableDatabase();
        String sql = "SELECT COUNT(*) FROM " + TABLE_ACTIVITIES;

        try (Cursor cursor = db.rawQuery(sql, null)) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }

        return 0;
    }

    public double getTotalDistanceForDay(long dayMillis) {
        SQLiteDatabase db = getReadableDatabase();
        String day = getSqliteDay(dayMillis);
        String sql = "SELECT SUM(" + COLUMN_DISTANCE_KM + ") FROM " + TABLE_ACTIVITIES
                + " WHERE strftime('%Y-%m-%d', " + COLUMN_DATE_TIME_MILLIS
                + " / 1000, 'unixepoch', 'localtime') = ?";

        try (Cursor cursor = db.rawQuery(sql, new String[]{day})) {
            if (cursor.moveToFirst()) {
                return cursor.isNull(0) ? 0 : cursor.getDouble(0);
            }
        }

        return 0;
    }

    public long getTotalDurationForDay(long dayMillis) {
        SQLiteDatabase db = getReadableDatabase();
        String day = getSqliteDay(dayMillis);
        String sql = "SELECT SUM(" + COLUMN_DURATION_MINUTES + ") FROM " + TABLE_ACTIVITIES
                + " WHERE strftime('%Y-%m-%d', " + COLUMN_DATE_TIME_MILLIS
                + " / 1000, 'unixepoch', 'localtime') = ?";

        try (Cursor cursor = db.rawQuery(sql, new String[]{day})) {
            if (cursor.moveToFirst()) {
                return cursor.isNull(0) ? 0 : cursor.getLong(0);
            }
        }

        return 0;
    }

    public int getActivityCountForDay(long dayMillis) {
        SQLiteDatabase db = getReadableDatabase();
        java.util.Calendar calendar = java.util.Calendar.getInstance();
        calendar.setTimeInMillis(dayMillis);
        calendar.set(java.util.Calendar.HOUR_OF_DAY, 0);
        calendar.set(java.util.Calendar.MINUTE, 0);
        calendar.set(java.util.Calendar.SECOND, 0);
        calendar.set(java.util.Calendar.MILLISECOND, 0);
        long startOfDay = calendar.getTimeInMillis();

        calendar.set(java.util.Calendar.HOUR_OF_DAY, 23);
        calendar.set(java.util.Calendar.MINUTE, 59);
        calendar.set(java.util.Calendar.SECOND, 59);
        calendar.set(java.util.Calendar.MILLISECOND, 999);
        long endOfDay = calendar.getTimeInMillis();

        String sql = "SELECT COUNT(*) FROM " + TABLE_ACTIVITIES
                + " WHERE " + COLUMN_DATE_TIME_MILLIS + " BETWEEN ? AND ?";

        try (Cursor cursor = db.rawQuery(sql, new String[]{
                String.valueOf(startOfDay),
                String.valueOf(endOfDay)})) {
            if (cursor.moveToFirst()) {
                return cursor.getInt(0);
            }
        }

        return 0;
    }

    private String getSqliteDay(long millis) {
        java.text.SimpleDateFormat formatter = new java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US);
        return formatter.format(new java.util.Date(millis));
    }

    private String joinConditions(List<String> conditions) {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < conditions.size(); i++) {
            if (i > 0) {
                builder.append(" AND ");
            }
            builder.append(conditions.get(i));
        }
        return builder.toString();
    }

    private FitnessActivity readActivity(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        String type = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_TYPE));
        long durationMinutes = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DURATION_MINUTES));
        double distanceKm = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_DISTANCE_KM));
        long dateTimeMillis = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_DATE_TIME_MILLIS));
        String description = cursor.getString(cursor.getColumnIndexOrThrow(COLUMN_DESCRIPTION));
        boolean trackedWithGps = cursor.getInt(cursor.getColumnIndexOrThrow(COLUMN_TRACKED_WITH_GPS)) == 1;
        return new FitnessActivity(id, type, durationMinutes, distanceKm, dateTimeMillis, description, trackedWithGps);
    }

    private void createRoutePointsTable(SQLiteDatabase db) {
        String createRoutePointsTable = "CREATE TABLE IF NOT EXISTS " + TABLE_ROUTE_POINTS + " ("
                + COLUMN_ID + " INTEGER PRIMARY KEY AUTOINCREMENT, "
                + COLUMN_ACTIVITY_ID + " INTEGER NOT NULL, "
                + COLUMN_LATITUDE + " REAL NOT NULL, "
                + COLUMN_LONGITUDE + " REAL NOT NULL, "
                + COLUMN_TIMESTAMP_MILLIS + " INTEGER NOT NULL, "
                + COLUMN_SPEED_MPS + " REAL, "
                + "FOREIGN KEY(" + COLUMN_ACTIVITY_ID + ") REFERENCES "
                + TABLE_ACTIVITIES + "(" + COLUMN_ID + ") ON DELETE CASCADE"
                + ")";
        db.execSQL(createRoutePointsTable);
    }

    private RoutePoint readRoutePoint(Cursor cursor) {
        long id = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ID));
        long activityId = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_ACTIVITY_ID));
        double latitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_LATITUDE));
        double longitude = cursor.getDouble(cursor.getColumnIndexOrThrow(COLUMN_LONGITUDE));
        long timestampMillis = cursor.getLong(cursor.getColumnIndexOrThrow(COLUMN_TIMESTAMP_MILLIS));
        float speedMps = cursor.getFloat(cursor.getColumnIndexOrThrow(COLUMN_SPEED_MPS));
        return new RoutePoint(id, activityId, latitude, longitude, timestampMillis, speedMps);
    }
}
