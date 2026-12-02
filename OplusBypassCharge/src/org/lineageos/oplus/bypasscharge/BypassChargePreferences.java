/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.os.BatteryManager;

final class BypassChargePreferences {
    static final int DEFAULT_THRESHOLD = 100;
    static final int MIN_THRESHOLD = 20;
    static final int MAX_THRESHOLD = 100;
    static final int THRESHOLD_STEP = 20;

    private static final String PREFERENCES_NAME = "bypass_charge";
    private static final String KEY_ENABLED = "enabled";
    private static final String KEY_ACTIVE = "active";
    private static final String KEY_THRESHOLD = "threshold";
    private static final String KEY_SETTINGS_VERSION = "settings_version";
    private static final int SETTINGS_VERSION = 2;

    private BypassChargePreferences() {
    }

    private static SharedPreferences preferences(Context context) {
        SharedPreferences preferences =
                context.getSharedPreferences(PREFERENCES_NAME, Context.MODE_PRIVATE);
        if (!preferences.contains(KEY_SETTINGS_VERSION)) {
            // One-time migration to the requested full-charge behavior. Later
            // user selections are preserved because the version key remains.
            preferences.edit()
                    .putInt(KEY_THRESHOLD, DEFAULT_THRESHOLD)
                    .putInt(KEY_SETTINGS_VERSION, SETTINGS_VERSION)
                    .apply();
        }
        return preferences;
    }

    static boolean isEnabled(Context context) {
        return preferences(context).getBoolean(KEY_ENABLED, false);
    }

    static void setEnabled(Context context, boolean enabled) {
        preferences(context).edit().putBoolean(KEY_ENABLED, enabled).apply();
        if (!enabled) {
            setActive(context, false);
        }
    }

    static boolean isActive(Context context) {
        return preferences(context).getBoolean(KEY_ACTIVE, false);
    }

    static void setActive(Context context, boolean active) {
        preferences(context).edit().putBoolean(KEY_ACTIVE, active).apply();
    }

    static void registerListener(Context context,
            SharedPreferences.OnSharedPreferenceChangeListener listener) {
        preferences(context).registerOnSharedPreferenceChangeListener(listener);
    }

    static void unregisterListener(Context context,
            SharedPreferences.OnSharedPreferenceChangeListener listener) {
        preferences(context).unregisterOnSharedPreferenceChangeListener(listener);
    }

    static int getThreshold(Context context) {
        return normalizeThreshold(preferences(context).getInt(KEY_THRESHOLD, DEFAULT_THRESHOLD));
    }

    static void setThreshold(Context context, int threshold) {
        preferences(context).edit().putInt(KEY_THRESHOLD, normalizeThreshold(threshold)).apply();
    }

    static int normalizeThreshold(int threshold) {
        int normalized = Math.round((float) threshold / THRESHOLD_STEP) * THRESHOLD_STEP;
        return Math.max(MIN_THRESHOLD, Math.min(MAX_THRESHOLD, normalized));
    }

    static int thresholdToProgress(int threshold) {
        return (normalizeThreshold(threshold) - MIN_THRESHOLD) / THRESHOLD_STEP;
    }

    static int progressToThreshold(int progress) {
        return normalizeThreshold(MIN_THRESHOLD + (progress * THRESHOLD_STEP));
    }

    static Intent batteryIntent(Context context) {
        return context.registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
    }

    static int getBatteryLevel(Context context) {
        Intent intent = batteryIntent(context);
        if (intent == null) {
            return -1;
        }
        int level = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int scale = intent.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        if (level < 0 || scale <= 0) {
            return -1;
        }
        return Math.round(level * 100f / scale);
    }

    static boolean isWiredCharging(Context context) {
        Intent intent = batteryIntent(context);
        if (intent == null) {
            return false;
        }
        int plugged = intent.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0);
        return (plugged & (BatteryManager.BATTERY_PLUGGED_AC
                | BatteryManager.BATTERY_PLUGGED_USB)) != 0;
    }
}
