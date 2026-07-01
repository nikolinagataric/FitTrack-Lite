package com.example.fittracklite.fragments;

import android.Manifest;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.fittracklite.R;
import com.example.fittracklite.utils.NotificationHelper;
import com.example.fittracklite.utils.PreferencesManager;
import com.example.fittracklite.utils.ReminderScheduler;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class SettingsFragment extends Fragment {

    private PreferencesManager preferencesManager;
    private boolean initializing;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_settings, container, false);
        preferencesManager = new PreferencesManager(requireContext());

        RadioGroup languageRadioGroup = view.findViewById(R.id.languageRadioGroup);
        RadioGroup unitsRadioGroup = view.findViewById(R.id.unitsRadioGroup);
        SwitchMaterial notificationsSwitch = view.findViewById(R.id.notificationsSwitch);
        MaterialButton sendTestReminderButton = view.findViewById(R.id.sendTestReminderButton);

        initializing = true;
        languageRadioGroup.check(PreferencesManager.LANGUAGE_SR.equals(preferencesManager.getLanguage())
                ? R.id.serbianRadioButton : R.id.englishRadioButton);
        unitsRadioGroup.check(PreferencesManager.UNIT_MI.equals(preferencesManager.getDistanceUnit())
                ? R.id.milesRadioButton : R.id.kilometersRadioButton);
        notificationsSwitch.setChecked(preferencesManager.areNotificationsEnabled());
        initializing = false;

        languageRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (initializing) {
                return;
            }
            String language = checkedId == R.id.serbianRadioButton
                    ? PreferencesManager.LANGUAGE_SR : PreferencesManager.LANGUAGE_EN;
            preferencesManager.setLanguage(language);
            Toast.makeText(requireContext(), R.string.restart_app_language, Toast.LENGTH_SHORT).show();
        });

        unitsRadioGroup.setOnCheckedChangeListener((group, checkedId) -> {
            if (initializing) {
                return;
            }
            preferencesManager.setDistanceUnit(checkedId == R.id.milesRadioButton
                    ? PreferencesManager.UNIT_MI : PreferencesManager.UNIT_KM);
            Toast.makeText(requireContext(), R.string.units_saved, Toast.LENGTH_SHORT).show();
        });

        notificationsSwitch.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (!initializing) {
                preferencesManager.setNotificationsEnabled(isChecked);
                if (isChecked) {
                    ReminderScheduler.scheduleDailyReminder(requireContext());
                    Toast.makeText(requireContext(), R.string.activity_reminders_enabled, Toast.LENGTH_SHORT).show();
                } else {
                    ReminderScheduler.cancelReminder(requireContext());
                    Toast.makeText(requireContext(), R.string.activity_reminders_disabled, Toast.LENGTH_SHORT).show();
                }
            }
        });

        sendTestReminderButton.setOnClickListener(button -> {
            if (preferencesManager.areNotificationsEnabled()) {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                        && ContextCompat.checkSelfPermission(requireContext(), Manifest.permission.POST_NOTIFICATIONS)
                        != PackageManager.PERMISSION_GRANTED) {
                    Toast.makeText(requireContext(), R.string.notification_permission_missing, Toast.LENGTH_SHORT).show();
                    return;
                }
                NotificationHelper.createNotificationChannel(requireContext());
                NotificationHelper.showActivityReminder(requireContext());
                Toast.makeText(requireContext(), R.string.test_reminder_sent, Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(requireContext(), R.string.notifications_disabled, Toast.LENGTH_SHORT).show();
            }
        });

        return view;
    }
}
