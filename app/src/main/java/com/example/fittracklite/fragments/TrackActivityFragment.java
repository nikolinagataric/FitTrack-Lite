package com.example.fittracklite.fragments;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.fittracklite.R;
import com.example.fittracklite.database.FitTrackDatabaseHelper;
import com.example.fittracklite.models.FitnessActivity;
import com.example.fittracklite.models.RoutePoint;
import com.example.fittracklite.utils.FormatUtils;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.location.Priority;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.Polyline;
import com.google.android.gms.maps.model.PolylineOptions;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;

import java.util.ArrayList;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TrackActivityFragment extends Fragment implements OnMapReadyCallback {

    private static final int LOCATION_PERMISSION_REQUEST_CODE = 1001;
    private static final String[] ACTIVITY_TYPES = {"Walking", "Running", "Cycling", "Hiking", "Other"};

    private Spinner gpsActivityTypeSpinner;
    private Spinner activityTypeSpinner;
    private TextView gpsDurationTextView;
    private TextView gpsDistanceTextView;
    private TextView gpsCurrentSpeedTextView;
    private TextView gpsAverageSpeedTextView;
    private TextInputEditText durationEditText;
    private TextInputEditText distanceEditText;
    private TextInputEditText descriptionEditText;
    private MaterialButton startTrackingButton;
    private MaterialButton stopTrackingButton;
    private MaterialButton resetTrackingButton;
    private View gpsSuccessCard;
    private View manualSuccessCard;
    private FitTrackDatabaseHelper databaseHelper;
    private ExecutorService executorService;
    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;
    private Handler timerHandler;
    private Runnable timerRunnable;
    private boolean isTracking;
    private long trackingStartTimeMillis;
    private Location lastLocation;
    private double totalDistanceMeters;
    private final ArrayList<RoutePoint> currentRoutePoints = new ArrayList<>();
    private GoogleMap liveGoogleMap;
    private Polyline livePolyline;
    private Marker currentLocationMarker;
    private boolean cameraMovedToRoute;
    private final ArrayList<LatLng> liveRouteLatLngs = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_track_activity, container, false);

        databaseHelper = new FitTrackDatabaseHelper(requireContext());
        executorService = Executors.newSingleThreadExecutor();
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireActivity());
        timerHandler = new Handler(Looper.getMainLooper());

        bindViews(view);
        setupSpinners();
        setupLocationCallback();
        setupLiveMap();
        setupClicks();
        resetTrackingUi();

        return view;
    }

    @Override
    public void onDestroyView() {
        stopLocationUpdates();
        stopTimer();
        super.onDestroyView();
        if (executorService != null) {
            executorService.shutdown();
        }
    }

    private void bindViews(View view) {
        gpsActivityTypeSpinner = view.findViewById(R.id.gpsActivityTypeSpinner);
        activityTypeSpinner = view.findViewById(R.id.activityTypeSpinner);
        gpsDurationTextView = view.findViewById(R.id.gpsDurationTextView);
        gpsDistanceTextView = view.findViewById(R.id.gpsDistanceTextView);
        gpsCurrentSpeedTextView = view.findViewById(R.id.gpsCurrentSpeedTextView);
        gpsAverageSpeedTextView = view.findViewById(R.id.gpsAverageSpeedTextView);
        durationEditText = view.findViewById(R.id.durationEditText);
        distanceEditText = view.findViewById(R.id.distanceEditText);
        descriptionEditText = view.findViewById(R.id.descriptionEditText);
        startTrackingButton = view.findViewById(R.id.startTrackingButton);
        stopTrackingButton = view.findViewById(R.id.stopTrackingButton);
        resetTrackingButton = view.findViewById(R.id.resetTrackingButton);
        gpsSuccessCard = view.findViewById(R.id.gpsSuccessCard);
        manualSuccessCard = view.findViewById(R.id.manualSuccessCard);
        MaterialButton saveActivityButton = view.findViewById(R.id.saveActivityButton);
        saveActivityButton.setOnClickListener(button -> saveManualActivity());
    }

    private void setupSpinners() {
        ArrayAdapter<String> gpsAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                getActivityTypeLabels());
        gpsAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        gpsActivityTypeSpinner.setAdapter(gpsAdapter);

        ArrayAdapter<String> manualAdapter = new ArrayAdapter<>(
                requireContext(),
                android.R.layout.simple_spinner_item,
                getActivityTypeLabels());
        manualAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        activityTypeSpinner.setAdapter(manualAdapter);
    }

    private void setupClicks() {
        startTrackingButton.setOnClickListener(button -> startTrackingWithPermissionCheck());
        stopTrackingButton.setOnClickListener(button -> stopTrackingAndSave());
        resetTrackingButton.setOnClickListener(button -> {
            if (isTracking) {
                showToast("Zaustavite praćenje prije poništavanja.");
            } else {
                resetTrackingState();
                resetTrackingUi();
                clearLiveMap();
                gpsSuccessCard.setVisibility(View.GONE);
                manualSuccessCard.setVisibility(View.GONE);
            }
        });
    }

    private String[] getActivityTypeLabels() {
        return new String[]{
                getString(R.string.walking),
                getString(R.string.running),
                getString(R.string.cycling),
                getString(R.string.hiking),
                getString(R.string.other)
        };
    }

    private void setupLiveMap() {
        SupportMapFragment mapFragment = SupportMapFragment.newInstance();
        getChildFragmentManager()
                .beginTransaction()
                .replace(R.id.liveMapFragmentContainer, mapFragment)
                .commit();
        mapFragment.getMapAsync(this);
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        liveGoogleMap = googleMap;
        liveGoogleMap.getUiSettings().setZoomControlsEnabled(true);
        enableMyLocationLayerIfAllowed();
    }

    private void setupLocationCallback() {
        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(@NonNull LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    handleLocationUpdate(location);
                }
            }
        };
    }

    private void startTrackingWithPermissionCheck() {
        if (hasLocationPermission()) {
            startTracking();
        } else {
            requestPermissions(
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION},
                    LOCATION_PERMISSION_REQUEST_CODE);
        }
    }

    private boolean hasLocationPermission() {
        return ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_FINE_LOCATION)
                == PackageManager.PERMISSION_GRANTED
                || ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.ACCESS_COARSE_LOCATION)
                == PackageManager.PERMISSION_GRANTED;
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == LOCATION_PERMISSION_REQUEST_CODE) {
            boolean granted = false;
            for (int result : grantResults) {
                if (result == PackageManager.PERMISSION_GRANTED) {
                    granted = true;
                    break;
                }
            }

            if (granted) {
                enableMyLocationLayerIfAllowed();
                startTracking();
            } else {
                showToast("Potrebna je dozvola za lokaciju.");
            }
        }
    }

    @SuppressLint("MissingPermission")
    private void enableMyLocationLayerIfAllowed() {
        if (liveGoogleMap == null || !hasLocationPermission()) {
            return;
        }

        try {
            liveGoogleMap.setMyLocationEnabled(true);
        } catch (RuntimeException exception) {
            // Mapa ne smije srušiti praćenje ako Google Maps ili permisije nisu spremne.
        }
    }

    @SuppressLint("MissingPermission")
    private void startTracking() {
        if (isTracking) {
            return;
        }

        resetTrackingState();
        clearLiveMap();
        gpsSuccessCard.setVisibility(View.GONE);
        isTracking = true;
        trackingStartTimeMillis = System.currentTimeMillis();
        gpsActivityTypeSpinner.setEnabled(false);
        startTrackingButton.setEnabled(false);
        stopTrackingButton.setEnabled(true);
        resetTrackingButton.setEnabled(false);

        startTimer();

        LocationRequest locationRequest = new LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 2000L)
                .setMinUpdateDistanceMeters(3f)
                .build();
        fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
        showToast("GPS praćenje je pokrenuto.");
    }

    private void stopTrackingAndSave() {
        if (!isTracking) {
            return;
        }

        isTracking = false;
        stopTimer();
        stopLocationUpdates();

        long durationMillis = System.currentTimeMillis() - trackingStartTimeMillis;
        long durationMinutes = Math.max(1, (durationMillis + 59999) / 60000);
        double distanceKm = totalDistanceMeters / 1000.0;

        FitnessActivity activity = new FitnessActivity(
                ACTIVITY_TYPES[gpsActivityTypeSpinner.getSelectedItemPosition()],
                durationMinutes,
                distanceKm,
                trackingStartTimeMillis,
                "GPS praćeno",
                true);
        ArrayList<RoutePoint> routePointsToSave = new ArrayList<>(currentRoutePoints);

        executorService.execute(() -> {
            long newId = databaseHelper.insertTrackedActivity(activity, routePointsToSave);
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (newId > 0) {
                    showToast("GPS aktivnost je sačuvana.");
                    gpsSuccessCard.setVisibility(View.VISIBLE);
                    resetTrackingState();
                    resetTrackingUi();
                } else {
                    showToast("GPS aktivnost nije sačuvana.");
                    updateTrackingButtons(false);
                }
            });
        });
    }

    private void startTimer() {
        timerRunnable = new Runnable() {
            @Override
            public void run() {
                if (isTracking) {
                    updateDurationAndAverageSpeed();
                    timerHandler.postDelayed(this, 1000);
                }
            }
        };
        timerHandler.post(timerRunnable);
    }

    private void stopTimer() {
        if (timerHandler != null && timerRunnable != null) {
            timerHandler.removeCallbacks(timerRunnable);
        }
    }

    private void stopLocationUpdates() {
        if (fusedLocationClient != null && locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }
    }

    private void handleLocationUpdate(Location location) {
        if (!isTracking || location == null) {
            return;
        }

        float speedMps = location.hasSpeed() ? location.getSpeed() : 0f;

        if (lastLocation != null) {
            float distance = lastLocation.distanceTo(location);
            if (distance > 0) {
                totalDistanceMeters += distance;
            }

            if (!location.hasSpeed()) {
                long timeDiffMillis = location.getTime() - lastLocation.getTime();
                if (timeDiffMillis > 0) {
                    speedMps = distance / (timeDiffMillis / 1000f);
                }
            }
        }

        lastLocation = location;
        currentRoutePoints.add(new RoutePoint(
                location.getLatitude(),
                location.getLongitude(),
                location.getTime() > 0 ? location.getTime() : System.currentTimeMillis(),
                speedMps));
        updateLiveMap(location);
        updateLocationUi(speedMps);
    }

    private void updateLiveMap(Location location) {
        if (liveGoogleMap == null) {
            return;
        }

        LatLng currentLatLng = new LatLng(location.getLatitude(), location.getLongitude());
        liveRouteLatLngs.add(currentLatLng);

        // Svaka nova GPS lokacija dodaje se u listu LatLng tačaka, a polyline se osvježava uživo.
        if (liveRouteLatLngs.size() >= 2) {
            if (livePolyline == null) {
                livePolyline = liveGoogleMap.addPolyline(new PolylineOptions()
                        .color(Color.rgb(36, 150, 106))
                        .width(8f)
                        .addAll(liveRouteLatLngs));
            } else {
                livePolyline.setPoints(liveRouteLatLngs);
            }
        }

        if (currentLocationMarker == null) {
            currentLocationMarker = liveGoogleMap.addMarker(new MarkerOptions()
                    .position(currentLatLng)
                    .title("Current location")
                    .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_AZURE)));
        } else {
            currentLocationMarker.setPosition(currentLatLng);
        }

        if (!cameraMovedToRoute) {
            liveGoogleMap.moveCamera(CameraUpdateFactory.newLatLngZoom(currentLatLng, 17f));
            cameraMovedToRoute = true;
        } else {
            liveGoogleMap.animateCamera(CameraUpdateFactory.newLatLng(currentLatLng));
        }
    }

    private void clearLiveMap() {
        liveRouteLatLngs.clear();
        livePolyline = null;
        currentLocationMarker = null;
        cameraMovedToRoute = false;

        if (liveGoogleMap != null) {
            try {
                liveGoogleMap.clear();
                enableMyLocationLayerIfAllowed();
            } catch (RuntimeException exception) {
                // Ako API key nije podešen ili mapa nije spremna, ostatak GPS praćenja nastavlja normalno.
            }
        }
    }

    private void updateLocationUi(float currentSpeedMps) {
        gpsDistanceTextView.setText(FormatUtils.formatDistanceMeters(totalDistanceMeters));
        gpsCurrentSpeedTextView.setText(getString(R.string.current_speed) + ": "
                + FormatUtils.formatSpeedKmh(currentSpeedMps));
        updateDurationAndAverageSpeed();
    }

    private void updateDurationAndAverageSpeed() {
        long elapsedMillis = isTracking ? System.currentTimeMillis() - trackingStartTimeMillis : 0;
        gpsDurationTextView.setText(FormatUtils.formatDurationMillis(elapsedMillis));

        double elapsedHours = elapsedMillis / 3600000.0;
        double averageSpeedKmh = elapsedHours > 0 ? (totalDistanceMeters / 1000.0) / elapsedHours : 0;
        gpsAverageSpeedTextView.setText(getString(R.string.average_speed) + ": "
                + FormatUtils.formatSpeedKmh(averageSpeedKmh));
    }

    private void resetTrackingState() {
        isTracking = false;
        trackingStartTimeMillis = 0;
        lastLocation = null;
        totalDistanceMeters = 0;
        currentRoutePoints.clear();
    }

    private void resetTrackingUi() {
        gpsDurationTextView.setText("00:00:00");
        gpsDistanceTextView.setText("0.00 km");
        gpsCurrentSpeedTextView.setText(getString(R.string.current_speed) + ": 0.00 km/h");
        gpsAverageSpeedTextView.setText(getString(R.string.average_speed) + ": 0.00 km/h");
        updateTrackingButtons(false);
    }

    private void updateTrackingButtons(boolean tracking) {
        gpsActivityTypeSpinner.setEnabled(!tracking);
        startTrackingButton.setEnabled(!tracking);
        stopTrackingButton.setEnabled(tracking);
        resetTrackingButton.setEnabled(!tracking);
    }

    private void saveManualActivity() {
        manualSuccessCard.setVisibility(View.GONE);
        String type = ACTIVITY_TYPES[activityTypeSpinner.getSelectedItemPosition()];
        String durationText = getInputText(durationEditText);
        String distanceText = getInputText(distanceEditText).replace(',', '.');
        String description = getInputText(descriptionEditText);

        if (type.trim().isEmpty()) {
            showToast("Izaberite tip aktivnosti.");
            return;
        }

        long durationMinutes;
        double distanceKm;

        try {
            durationMinutes = Long.parseLong(durationText);
        } catch (NumberFormatException exception) {
            showToast("Unesite ispravno trajanje.");
            return;
        }

        try {
            distanceKm = Double.parseDouble(distanceText);
        } catch (NumberFormatException exception) {
            showToast("Unesite ispravnu udaljenost.");
            return;
        }

        if (durationMinutes <= 0) {
            showToast("Trajanje mora biti veće od nule.");
            return;
        }

        if (distanceKm <= 0) {
            showToast("Udaljenost mora biti veća od nule.");
            return;
        }

        FitnessActivity activity = new FitnessActivity(
                type,
                durationMinutes,
                distanceKm,
                System.currentTimeMillis(),
                description,
                false);

        executorService.execute(() -> {
            long newId = databaseHelper.insertActivity(activity);
            if (!isAdded()) {
                return;
            }
            requireActivity().runOnUiThread(() -> {
                if (newId > 0) {
                    showToast("Aktivnost je sačuvana.");
                    manualSuccessCard.setVisibility(View.VISIBLE);
                    clearManualInputs();
                } else {
                    showToast("Aktivnost nije sačuvana.");
                }
            });
        });
    }

    private String getInputText(TextInputEditText editText) {
        if (editText.getText() == null) {
            return "";
        }
        return editText.getText().toString().trim();
    }

    private void clearManualInputs() {
        activityTypeSpinner.setSelection(0);
        durationEditText.setText("");
        distanceEditText.setText("");
        descriptionEditText.setText("");
    }

    private void showToast(String message) {
        Toast.makeText(requireContext(), message, Toast.LENGTH_SHORT).show();
    }
}
