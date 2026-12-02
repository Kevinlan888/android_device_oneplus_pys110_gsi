/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

public final class BootReceiver extends BroadcastReceiver {
    @Override
    public void onReceive(Context context, Intent intent) {
        if (!Intent.ACTION_BOOT_COMPLETED.equals(intent.getAction())) {
            return;
        }
        // Bypass charging is intentionally a single-session feature. Never
        // restore the armed state after a reboot or OTA.
        BypassChargePreferences.setEnabled(context, false);
        OplusChargerClient.setBypass(false);
    }
}
