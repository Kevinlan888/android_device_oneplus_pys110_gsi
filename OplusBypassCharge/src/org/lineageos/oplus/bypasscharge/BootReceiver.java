/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.util.Log;

public final class BootReceiver extends BroadcastReceiver {
    private static final String TAG = "OplusBypassCharge";

    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        // Manual arming is intentionally single-session. Auto full-charge
        // mode is persistent and restores its foreground controller at boot.
        BypassChargePreferences.setEnabled(context, false);
        OplusChargerClient.setBypass(false);
        if (BypassChargePreferences.isAutoFullChargeEnabled(context)) {
            Intent service = new Intent(context, BypassChargeService.class)
                    .setAction(BypassChargeService.ACTION_EVALUATE);
            try {
                context.startForegroundService(service);
            } catch (RuntimeException e) {
                Log.w(TAG, "Unable to restore auto bypass service at boot", e);
            }
        }
    }
}
