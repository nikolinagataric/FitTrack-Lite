package com.example.fittracklite.activities;

import android.os.Bundle;
import android.graphics.Color;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.fragment.app.Fragment;

import com.example.fittracklite.R;
import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.models.FitnessActivity;
import com.example.fittracklite.models.RoutePoint;
import com.example.fittracklite.utils.FormatUtils;
import com.example.fittracklite.utils.PreferencesManager;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.LatLngBounds;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class ActivityDetailsActivity extends AppCompatActivity implements OnMapReadyCallback {

    public static final String EXTRA_ACTIVITY_ID = "activity_id";

    private FitTrackDatabaseHelper databaseHelper;
    private ExecutorService executorService;
    private View detailsCard;
    private TextView errorTextView;
    private TextView typeTextView;
    private TextView dateTextView;
    private TextView sourceTextView;
    private TextView durationTextView;
    private TextView distanceTextView;
    private TextView speedTextView;
    private TextView descriptionTextView;
    private TextView routePointsTextView;
    private TextView mapNoteTextView;
    private View routeMapCard;
    private TextView mapStatusTextView;
    private List<RoutePoint> loadedRoutePoints;
    private GoogleMap googleMap;
    private PreferencesManager preferencesManager;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_details);

        databaseHelper = new FitTrackDatabaseHelper(this);
        executorService = Executors.newSingleThreadExecutor();
        preferencesManager = new PreferencesManager(this);

        detailsCard = findViewById(R.id.detailsCard);
        errorTextView = findViewById(R.id.detailsErrorTextView);
        typeTextView = findViewById(R.id.detailsTypeTextView);
        dateTextView = findViewById(R.id.detailsDateTextView);
        sourceTextView = findViewById(R.id.detailsSourceTextView);
        durationTextView = findViewById(R.id.detailsDurationTextView);
        distanceTextView = findViewById(R.id.detailsDistanceTextView);
        speedTextView = findViewById(R.id.detailsSpeedTextView);
        descriptionTextView = findViewById(R.id.detailsDescriptionTextView);
        routePointsTextView = findViewById(R.id.detailsRoutePointsTextView);
        mapNoteTextView = findViewById(R.id.detailsMapNoteTextView);
        routeMapCard = findViewById(R.id.routeMapCard);
        mapStatusTextView = findViewById(R.id.mapStatusTextView);

        long activityId = getIntent().getLongExtra(EXTRA_ACTIVITY_ID, -1);
        if (activityId == -1) {
            showErrorAndFinish(getString(R.string.activity_id_missing));
            return;
        }

        loadActivity(activityId);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    private void loadActivity(long activityId) {
        executorService.execute(() -> {
            FitnessActivity activity = databaseHelper.getActivityById(activityId);
            List<RoutePoint> routePoints = activity != null && activity.isTrackedWithGps()
                    ? databaseHelper.getRoutePointsForActivity(activityId)
                    : null;
            runOnUiThread(() -> {
                if (activity == null) {
                    showErrorAndFinish(getString(R.string.activity_not_found));
                } else {
                    showActivity(activity, routePoints);
                }
            });
        });
    }

    private void showActivity(FitnessActivity activity, List<RoutePoint> routePoints) {
        detailsCard.setVisibility(View.VISIBLE);
        errorTextView.setVisibility(View.GONE);

        typeTextView.setText(FormatUtils.formatActivityType(activity.getType()));
        dateTextView.setText(FormatUtils.formatDateTime(activity.getDateTimeMillis()));
        sourceTextView.setText(activity.isTrackedWithGps() ? getString(R.string.tracked_with_gps) : getString(R.string.manual_entry));
        durationTextView.setText(getString(R.string.duration) + ": " + FormatUtils.formatDurationMinutes(activity.getDurationMinutes()));
        String unit = preferencesManager.getDistanceUnit();
        distanceTextView.setText(getString(R.string.distance) + ": " + FormatUtils.formatDistance(activity.getDistanceKm(), unit));
        speedTextView.setText(getString(R.string.average_speed) + ": "
                + FormatUtils.formatAverageSpeed(activity.getDistanceKm(), activity.getDurationMinutes(), unit));

        String description = activity.getDescription();
        if (description == null || description.trim().isEmpty()) {
            descriptionTextView.setText(R.string.no_description_added);
        } else {
            descriptionTextView.setText(description);
        }

        if (activity.isTrackedWithGps()) {
            int pointCount = routePoints == null ? 0 : routePoints.size();
            routePointsTextView.setVisibility(View.VISIBLE);
            mapNoteTextView.setVisibility(View.VISIBLE);
            routePointsTextView.setText(getString(R.string.saved_gps_points, pointCount));
            setupRouteMap(routePoints);
        } else {
            routePointsTextView.setVisibility(View.GONE);
            mapNoteTextView.setVisibility(View.VISIBLE);
            mapNoteTextView.setText(R.string.no_gps_route);
            routeMapCard.setVisibility(View.GONE);
        }
    }

    private void setupRouteMap(List<RoutePoint> routePoints) {
        routeMapCard.setVisibility(View.VISIBLE);
        loadedRoutePoints = routePoints;
        mapStatusTextView.setText(R.string.map_requires_key);

        if (routePoints == null || routePoints.size() < 2) {
            mapStatusTextView.setText(R.string.not_enough_gps_points);
            return;
        }

        Fragment fragment = getSupportFragmentManager().findFragmentById(R.id.mapFragmentContainer);
        if (fragment instanceof SupportMapFragment) {
            try {
                ((SupportMapFragment) fragment).getMapAsync(this);
            } catch (RuntimeException exception) {
                mapStatusTextView.setText(R.string.map_load_error);
            }
        } else {
            mapStatusTextView.setText(R.string.map_not_loaded);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap map) {
        googleMap = map;
        drawRouteOnMap();
    }

    private void drawRouteOnMap() {
        if (googleMap == null || loadedRoutePoints == null || loadedRoutePoints.size() < 2) {
            return;
        }

        try {
            googleMap.clear();
            PolylineOptions polylineOptions = new PolylineOptions()
                    .color(Color.rgb(36, 150, 106))
                    .width(8f);
            LatLngBounds.Builder boundsBuilder = new LatLngBounds.Builder();

            for (RoutePoint point : loadedRoutePoints) {
                LatLng latLng = new LatLng(point.getLatitude(), point.getLongitude());
                polylineOptions.add(latLng);
                boundsBuilder.include(latLng);
            }

            RoutePoint first = loadedRoutePoints.get(0);
            RoutePoint last = loadedRoutePoints.get(loadedRoutePoints.size() - 1);
            LatLng start = new LatLng(first.getLatitude(), first.getLongitude());
            LatLng finish = new LatLng(last.getLatitude(), last.getLongitude());

            googleMap.addPolyline(polylineOptions);
            googleMap.addMarker(new MarkerOptions()
                    .position(start)
                    .title("Start")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_GREEN)));
            googleMap.addMarker(new MarkerOptions()
                    .position(finish)
                    .title("Finish")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_RED)));
            googleMap.moveCamera(CameraUpdateFactory.newLatLngBounds(boundsBuilder.build(), 80));
            mapStatusTextView.setText(R.string.route_map);
        } catch (RuntimeException exception) {
            mapStatusTextView.setText(R.string.map_draw_error);
        }
    }

    private void showErrorAndFinish(String message) {
        detailsCard.setVisibility(View.GONE);
        errorTextView.setVisibility(View.VISIBLE);
        errorTextView.setText(message);
        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }
}
