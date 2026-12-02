/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.app.Service;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.pm.ServiceInfo;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.PowerManager;
import android.util.Log;

public final class BypassChargeService extends Service {
    private static final String TAG = "OplusBypassCharge";

    static final String ACTION_ENABLE =
            "org.lineageos.oplus.bypasscharge.action.ENABLE";
    static final String ACTION_DISABLE =
            "org.lineageos.oplus.bypasscharge.action.DISABLE";
    static final String ACTION_EVALUATE =
            "org.lineageos.oplus.bypasscharge.action.EVALUATE";
    static final String ACTION_AUTO_ENABLE =
            "org.lineageos.oplus.bypasscharge.action.AUTO_ENABLE";
    static final String ACTION_AUTO_DISABLE =
            "org.lineageos.oplus.bypasscharge.action.AUTO_DISABLE";

    private static final String CHANNEL_ID = "bypass_charge";
    private static final int NOTIFICATION_ID = 1001;
    private static final long WATCHDOG_INTERVAL_MS = 3 * 60 * 1000L;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean foregroundStarted = false;

    private final Runnable watchdog = new Runnable() {
        @Override
        public void run() {
            if (!hasActiveMode()) {
                return;
            }
            evaluate(true);
        }
    };

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent == null ? null : intent.getAction();
            if (Intent.ACTION_POWER_DISCONNECTED.equals(action)
                    || (Intent.ACTION_BATTERY_CHANGED.equals(action)
                    && !BypassChargePreferences.isWiredCharging(context))) {
                if (BypassChargePreferences.isAutoFullChargeEnabled(context)) {
                    applyBypass(false, true);
                    updateNotification(false);
                } else {
                    disableAndStop();
                }
                return;
            }
            if (Intent.ACTION_SCREEN_OFF.equals(action)) {
                applyBypass(false, true);
                updateNotification(false);
                return;
            }
            evaluate(false);
        }
    };

    @Override
    public void onCreate() {
        super.onCreate();
        createNotificationChannel();
        IntentFilter filter = new IntentFilter();
        filter.addAction(Intent.ACTION_BATTERY_CHANGED);
        filter.addAction(Intent.ACTION_POWER_CONNECTED);
        filter.addAction(Intent.ACTION_POWER_DISCONNECTED);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        registerReceiver(batteryReceiver, filter, Context.RECEIVER_EXPORTED);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        String action = intent == null ? null : intent.getAction();

        if (ACTION_DISABLE.equals(action)) {
            ensureForeground(false);
            BypassChargePreferences.setEnabled(this, false);
            BypassChargePreferences.setAutoFullChargeEnabled(this, false);
            applyBypass(false, true);
            stopController();
            return START_NOT_STICKY;
        }

        if (ACTION_AUTO_ENABLE.equals(action)) {
            BypassChargePreferences.setEnabled(this, false);
            BypassChargePreferences.setAutoFullChargeEnabled(this, true);
            ensureForeground(BypassChargePreferences.isActive(this));
            evaluate(true);
            return START_STICKY;
        }

        if (ACTION_AUTO_DISABLE.equals(action)) {
            ensureForeground(false);
            BypassChargePreferences.setAutoFullChargeEnabled(this, false);
            if (BypassChargePreferences.isEnabled(this)) {
                evaluate(true);
            } else {
                applyBypass(false, true);
                stopController();
            }
            return START_NOT_STICKY;
        }

        if (ACTION_ENABLE.equals(action)) {
            BypassChargePreferences.setAutoFullChargeEnabled(this, false);
            BypassChargePreferences.setEnabled(this, true);
            ensureForeground(BypassChargePreferences.isActive(this));
            evaluate(true);
            return START_STICKY;
        }

        if (!hasActiveMode()) {
            ensureForeground(false);
            applyBypass(false, true);
            stopController();
            return START_NOT_STICKY;
        }

        ensureForeground(BypassChargePreferences.isActive(this));
        evaluate(true);
        return START_STICKY;
    }

    @Override
    public void onDestroy() {
        handler.removeCallbacks(watchdog);
        try {
            unregisterReceiver(batteryReceiver);
        } catch (IllegalArgumentException ignored) {
            // Receiver was already unregistered.
        }
        super.onDestroy();
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    private boolean hasActiveMode() {
        return BypassChargePreferences.isEnabled(this)
                || BypassChargePreferences.isAutoFullChargeEnabled(this);
    }

    private void ensureForeground(boolean active) {
        if (foregroundStarted) {
            updateNotification(active);
            return;
        }
        startForeground(NOTIFICATION_ID, buildNotification(active),
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE);
        foregroundStarted = true;
    }

    private void stopController() {
        handler.removeCallbacks(watchdog);
        BypassChargePreferences.setActive(this, false);
        if (foregroundStarted) {
            stopForeground(STOP_FOREGROUND_REMOVE);
            foregroundStarted = false;
        }
        stopSelf();
    }

    private void disableAndStop() {
        BypassChargePreferences.setEnabled(this, false);
        applyBypass(false, true);
        stopController();
    }

    private void evaluate(boolean force) {
        boolean autoFullCharge = BypassChargePreferences.isAutoFullChargeEnabled(this);
        boolean manualEnabled = BypassChargePreferences.isEnabled(this);
        if (!autoFullCharge && !manualEnabled) {
            stopController();
            return;
        }

        boolean wiredCharging = BypassChargePreferences.isWiredCharging(this);
        if (!autoFullCharge && !wiredCharging) {
            disableAndStop();
            return;
        }

        int level = BypassChargePreferences.getBatteryLevel(this);
        PowerManager powerManager = getSystemService(PowerManager.class);
        boolean screenOn = powerManager != null && powerManager.isInteractive();

        boolean shouldApply;
        if (autoFullCharge) {
            shouldApply = wiredCharging && level >= 100 && screenOn;
        } else {
            int threshold = BypassChargePreferences.getThreshold(this);
            shouldApply = level >= threshold && screenOn;
        }

        boolean success = applyBypass(shouldApply, force);
        updateNotification(success && shouldApply);
        BypassChargePreferences.setActive(this, success && shouldApply);

        handler.removeCallbacks(watchdog);
        if (shouldApply) {
            handler.postDelayed(watchdog, WATCHDOG_INTERVAL_MS);
        }
    }

    private boolean applyBypass(boolean enabled, boolean force) {
        if (!force && BypassChargePreferences.isActive(this) == enabled) {
            return true;
        }
        int result = OplusChargerClient.setBypass(enabled);
        boolean success = result >= 0;
        if (!success) {
            Log.e(TAG, "Charger HAL rejected bypass state=" + enabled + " result=" + result);
        }
        BypassChargePreferences.setActive(this, success && enabled);
        return success;
    }

    private void createNotificationChannel() {
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager == null) {
            return;
        }
        NotificationChannel channel = new NotificationChannel(
                CHANNEL_ID,
                getString(R.string.notification_channel),
                NotificationManager.IMPORTANCE_LOW);
        channel.setDescription(getString(R.string.summary));
        channel.setShowBadge(false);
        manager.createNotificationChannel(channel);
    }

    private Notification buildNotification(boolean active) {
        boolean autoFullCharge = BypassChargePreferences.isAutoFullChargeEnabled(this);
        int threshold = BypassChargePreferences.getThreshold(this);

        String title;
        String text;
        if (autoFullCharge) {
            title = getString(active
                    ? R.string.notification_auto_active_title
                    : R.string.notification_auto_armed_title);
            text = getString(active
                    ? R.string.notification_auto_active_text
                    : R.string.notification_auto_armed_text);
        } else {
            title = getString(active
                    ? R.string.notification_active_title
                    : R.string.notification_armed_title);
            text = getString(active
                    ? R.string.notification_active_text
                    : R.string.notification_armed_text, threshold);
        }

        Intent activityIntent = new Intent(this, BypassChargeActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TOP);
        PendingIntent contentIntent = PendingIntent.getActivity(this, 0, activityIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        Intent disableIntent = new Intent(this, BypassChargeService.class)
                .setAction(ACTION_DISABLE);
        PendingIntent disablePendingIntent = PendingIntent.getService(this, 1, disableIntent,
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE);

        return new Notification.Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.ic_bypass_charge)
                .setContentTitle(title)
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setCategory(Notification.CATEGORY_SERVICE)
                .setVisibility(Notification.VISIBILITY_PUBLIC)
                .addAction(new Notification.Action.Builder(
                        R.drawable.ic_bypass_charge,
                        getString(R.string.notification_turn_off),
                        disablePendingIntent).build())
                .build();
    }

    private void updateNotification(boolean active) {
        if (!foregroundStarted) {
            return;
        }
        NotificationManager manager = getSystemService(NotificationManager.class);
        if (manager != null) {
            manager.notify(NOTIFICATION_ID, buildNotification(active));
        }
    }
}
