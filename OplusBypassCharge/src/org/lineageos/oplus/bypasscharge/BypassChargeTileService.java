/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.drawable.Icon;
import android.service.quicksettings.Tile;
import android.service.quicksettings.TileService;
import android.widget.Toast;

public final class BypassChargeTileService extends TileService {
    private boolean receiverRegistered;

    private final SharedPreferences.OnSharedPreferenceChangeListener preferenceListener =
            (preferences, key) -> updateTile();

    private final BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            updateTile();
        }
    };

    @Override
    public void onStartListening() {
        super.onStartListening();
        if (!receiverRegistered) {
            registerReceiver(batteryReceiver,
                    new IntentFilter(Intent.ACTION_BATTERY_CHANGED),
                    Context.RECEIVER_EXPORTED);
            BypassChargePreferences.registerListener(this, preferenceListener);
            receiverRegistered = true;
        }
        updateTile();
    }

    @Override
    public void onStopListening() {
        if (receiverRegistered) {
            BypassChargePreferences.unregisterListener(this, preferenceListener);
            unregisterReceiver(batteryReceiver);
            receiverRegistered = false;
        }
        super.onStopListening();
    }

    @Override
    public void onClick() {
        super.onClick();
        if (!OplusChargerClient.isAvailable()) {
            Toast.makeText(this, R.string.status_unsupported, Toast.LENGTH_SHORT).show();
            updateTile();
            return;
        }

        if (BypassChargePreferences.isAutoFullChargeEnabled(this)) {
            BypassChargePreferences.setAutoFullChargeEnabled(this, false);
            startForegroundService(new Intent(this, BypassChargeService.class)
                    .setAction(BypassChargeService.ACTION_AUTO_DISABLE));
            updateTile();
            return;
        }

        boolean enabled = BypassChargePreferences.isEnabled(this);
        if (!enabled && !BypassChargePreferences.isWiredCharging(this)) {
            Toast.makeText(this, R.string.not_plugged, Toast.LENGTH_SHORT).show();
            updateTile();
            return;
        }

        BypassChargePreferences.setEnabled(this, !enabled);
        startForegroundService(new Intent(this, BypassChargeService.class).setAction(
                enabled ? BypassChargeService.ACTION_DISABLE
                        : BypassChargeService.ACTION_ENABLE));
        updateTile();
    }

    private void updateTile() {
        Tile tile = getQsTile();
        if (tile == null) {
            return;
        }

        boolean supported = OplusChargerClient.isAvailable();
        boolean enabled = BypassChargePreferences.isEnabled(this)
                || BypassChargePreferences.isAutoFullChargeEnabled(this);
        if (!supported) {
            tile.setState(Tile.STATE_UNAVAILABLE);
        } else {
            tile.setState(enabled ? Tile.STATE_ACTIVE : Tile.STATE_INACTIVE);
        }
        tile.setLabel(getString(R.string.tile_label));
        tile.setIcon(Icon.createWithResource(this, R.drawable.ic_bypass_charge));
        tile.updateTile();
    }
}
