/*
 * SPDX-License-Identifier: Apache-2.0
 */

package org.lineageos.oplus.bypasscharge;

import android.os.IBinder;
import android.os.Parcel;
import android.os.RemoteException;
import android.os.ServiceManager;
import android.util.Log;

/**
 * Minimal client for the OPlus charger AIDL HAL shipped in the PYS110 ODM image.
 *
 * The platform java library for this HAL is not part of RisingOS, but the
 * generated binder interface only needs the stable service name, interface
 * descriptor and two transaction ids. Using those directly keeps this app
 * self-contained and avoids importing the complete ColorOS battery stack.
 */
final class OplusChargerClient {
    private static final String TAG = "OplusBypassCharge";

    private static final String SERVICE_NAME =
            "vendor.oplus.hardware.charger.ICharger/default";
    private static final String DESCRIPTOR =
            "vendor.oplus.hardware.charger.ICharger";

    private static final int TRANSACTION_SET_CHG_CONFIG = 127;
    private static final int TRANSACTION_GET_CHG_CONFIG = 128;

    private static final int FLAG_GET_CHG_BYPASS_STATUS = 24;
    private static final int FLAG_SET_CHG_BYPASS = 25;
    private static final int CALLER_SYSTEM = 2;

    private static final String BYPASS_ON = "1+switch=1";
    private static final String BYPASS_OFF = "1+switch=0";

    static final int ERROR = Integer.MIN_VALUE;

    private OplusChargerClient() {
    }

    private static IBinder getBinder() {
        IBinder binder = ServiceManager.getService(SERVICE_NAME);
        if (binder == null) {
            Log.w(TAG, "OPlus charger HAL service is not registered");
            return null;
        }
        return binder;
    }

    static boolean isAvailable() {
        IBinder binder = getBinder();
        return binder != null && binder.pingBinder();
    }

    static int setBypass(boolean enabled) {
        IBinder binder = getBinder();
        if (binder == null) {
            return ERROR;
        }

        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeInt(FLAG_SET_CHG_BYPASS);
            data.writeString(enabled ? BYPASS_ON : BYPASS_OFF);
            data.writeInt(CALLER_SYSTEM);
            if (!binder.transact(TRANSACTION_SET_CHG_CONFIG, data, reply, 0)) {
                Log.w(TAG, "setChgConfig transaction was not handled");
                return ERROR;
            }
            reply.readException();
            int result = reply.readInt();
            Log.i(TAG, "setChgConfig bypass=" + enabled + " result=" + result);
            return result;
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "Unable to update bypass charging", e);
            return ERROR;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }

    static String getBypassStatus() {
        IBinder binder = getBinder();
        if (binder == null) {
            return null;
        }

        Parcel data = Parcel.obtain();
        Parcel reply = Parcel.obtain();
        try {
            data.writeInterfaceToken(DESCRIPTOR);
            data.writeInt(FLAG_GET_CHG_BYPASS_STATUS);
            data.writeString("");
            data.writeInt(CALLER_SYSTEM);
            if (!binder.transact(TRANSACTION_GET_CHG_CONFIG, data, reply, 0)) {
                return null;
            }
            reply.readException();
            String result = reply.readString();
            Log.i(TAG, "getChgConfig bypass status=" + result);
            return result;
        } catch (RemoteException | RuntimeException e) {
            Log.e(TAG, "Unable to read bypass charging status", e);
            return null;
        } finally {
            reply.recycle();
            data.recycle();
        }
    }
}
