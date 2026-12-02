/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

/**
 * Static power-event receiver for auto mode.
 *
 * Android does not allow manifest registration for BATTERY_CHANGED, so the
 * foreground controller owns that receiver. POWER_CONNECTED/DISCONNECTED are
 * also handled here so a disconnect immediately turns bypass off even if the
 * controller process was just restarted or updated.
 */
public final class BypassChargeReceiver extends BroadcastReceiver {
    private static final String TAG = "OplusBypassCharge";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!BypassChargePreferences.isAutoFullChargeEnabled(context)) {
            return;
        }

        String action = intent == null ? null : intent.getAction();
        if (Intent.ACTION_POWER_DISCONNECTED.equals(action)) {
            BypassChargePreferences.setActive(context, false);
            OplusChargerClient.setBypass(false);
        }

        try {
            context.startForegroundService(new Intent(context, BypassChargeService.class)
                    .setAction(BypassChargeService.ACTION_EVALUATE));
        } catch (RuntimeException e) {
            Log.w(TAG, "Unable to restore auto bypass service", e);
        }
    }
}
