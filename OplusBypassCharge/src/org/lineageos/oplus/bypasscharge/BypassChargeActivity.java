/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.app.Activity;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Insets;
import android.os.Bundle;
import android.view.View;
import android.view.Window;
import android.view.WindowInsets;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

public final class BypassChargeActivity extends Activity {
    private Switch enableSwitch;
    private Switch autoFullChargeSwitch;
    private SeekBar thresholdSeekBar;
    private TextView thresholdText;
    private TextView statusText;
    private boolean updatingUi;
    private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener =
            (preferences, key) -> updateStatus();

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateStatus();
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        setContentView(R.layout.activity_bypass_charge);

        View root = findViewById(R.id.root);
        root.setOnApplyWindowInsetsListener((view, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsets.Type.systemBars());
            Insets cutout = windowInsets.getInsets(WindowInsets.Type.displayCutout());
            int left = Math.max(bars.left, cutout.left);
            int top = Math.max(bars.top, cutout.top);
            int right = Math.max(bars.right, cutout.right);
            int bottom = Math.max(bars.bottom, cutout.bottom);
            int extra = dp(8);
            view.setPadding(left, top + extra, right, bottom + extra);
            return windowInsets;
        });
        root.requestApplyInsets();

        enableSwitch = findViewById(R.id.switch_bypass);
        autoFullChargeSwitch = findViewById(R.id.switch_auto_full_charge);
        thresholdSeekBar = findViewById(R.id.seek_threshold);
        thresholdText = findViewById(R.id.text_threshold);
        statusText = findViewById(R.id.text_status);

        boolean supported = OplusChargerClient.isAvailable();
        boolean autoEnabled = BypassChargePreferences.isAutoFullChargeEnabled(this);
        if (autoEnabled) {
            BypassChargePreferences.setEnabled(this, false);
        } else if (BypassChargePreferences.isEnabled(this)
                && !BypassChargePreferences.isWiredCharging(this)) {
            BypassChargePreferences.setEnabled(this, false);
        }

        enableSwitch.setChecked(BypassChargePreferences.isEnabled(this));
        enableSwitch.setEnabled(supported && !autoEnabled);
        enableSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (updatingUi) {
                return;
            }
            if (BypassChargePreferences.isAutoFullChargeEnabled(this)) {
                updateStatus();
                return;
            }
            if (checked && !BypassChargePreferences.isWiredCharging(this)) {
                Toast.makeText(this, R.string.not_plugged, Toast.LENGTH_SHORT).show();
                updatingUi = true;
                enableSwitch.setChecked(false);
                updatingUi = false;
                updateStatus();
                return;
            }
            BypassChargePreferences.setEnabled(this, checked);
            startForAction(checked
                    ? BypassChargeService.ACTION_ENABLE
                    : BypassChargeService.ACTION_DISABLE);
            updateStatus();
        });

        autoFullChargeSwitch.setChecked(autoEnabled);
        autoFullChargeSwitch.setEnabled(supported);
        autoFullChargeSwitch.setOnCheckedChangeListener((button, checked) -> {
            if (updatingUi) {
                return;
            }
            BypassChargePreferences.setAutoFullChargeEnabled(this, checked);
            if (checked) {
                BypassChargePreferences.setEnabled(this, false);
                updatingUi = true;
                enableSwitch.setChecked(false);
                updatingUi = false;
                startForAction(BypassChargeService.ACTION_AUTO_ENABLE);
            } else {
                startForAction(BypassChargeService.ACTION_AUTO_DISABLE);
            }
            updateStatus();
        });

        thresholdSeekBar.setMax(3);
        thresholdSeekBar.setProgress(
                BypassChargePreferences.thresholdToProgress(
                        BypassChargePreferences.getThreshold(this)));
        updateThresholdText();
        thresholdSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                if (!fromUser) {
                    return;
                }
                BypassChargePreferences.setThreshold(
                        BypassChargeActivity.this,
                        BypassChargePreferences.progressToThreshold(progress));
                updateThresholdText();
            }

            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {
                if (BypassChargePreferences.isEnabled(BypassChargeActivity.this)) {
                    startForAction(BypassChargeService.ACTION_EVALUATE);
                }
                updateStatus();
            }
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        registerReceiver(batteryReceiver,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        BypassChargePreferences.registerListener(this, preferenceListener);
        if (BypassChargePreferences.isAutoFullChargeEnabled(this)
                || (BypassChargePreferences.isEnabled(this)
                && BypassChargePreferences.isWiredCharging(this))) {
            startForAction(BypassChargeService.ACTION_EVALUATE);
        }
        updateStatus();
    }

    @Override
    protected void onPause() {
        BypassChargePreferences.unregisterListener(this, preferenceListener);
        unregisterReceiver(batteryReceiver);
        super.onPause();
    }

    private void updateThresholdText() {
        thresholdText.setText(getString(R.string.threshold_value,
                BypassChargePreferences.getThreshold(this)));
    }

    private void updateStatus() {
        boolean supported = OplusChargerClient.isAvailable();
        boolean autoEnabled = BypassChargePreferences.isAutoFullChargeEnabled(this);
        boolean manualEnabled = BypassChargePreferences.isEnabled(this);
        boolean plugged = BypassChargePreferences.isWiredCharging(this);
        int level = BypassChargePreferences.getBatteryLevel(this);
        int threshold = BypassChargePreferences.getThreshold(this);

        updatingUi = true;
        autoFullChargeSwitch.setChecked(autoEnabled);
        enableSwitch.setChecked(manualEnabled);
        updatingUi = false;

        autoFullChargeSwitch.setEnabled(supported);
        enableSwitch.setEnabled(supported && !autoEnabled);
        thresholdSeekBar.setEnabled(supported && !autoEnabled);

        if (!supported) {
            statusText.setText(R.string.status_unsupported);
        } else if (autoEnabled) {
            statusText.setText(BypassChargePreferences.isActive(this)
                    ? R.string.status_auto_active
                    : R.string.status_auto_waiting);
        } else if (!plugged) {
            statusText.setText(R.string.status_not_charging);
        } else if (BypassChargePreferences.isActive(this)) {
            statusText.setText(getString(R.string.status_active, threshold));
        } else if (manualEnabled) {
            statusText.setText(getString(R.string.status_waiting, threshold));
        } else {
            statusText.setText(getString(R.string.status_charging, Math.max(level, 0)));
        }
    }

    private int dp(int value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    private void startForAction(String action) {
        Intent intent = new Intent(this, BypassChargeService.class).setAction(action);
        startForegroundService(intent);
    }
}
