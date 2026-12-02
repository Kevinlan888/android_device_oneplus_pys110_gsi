# OPlus bypass charging for PYS110

This is a small open control layer for the stock OPlus charger HAL shipped in
the PYS110 ODM image. ColorOS exposes the same feature as **旁路供电** /
**Bypass charging** in its `com.oplus.battery` app.

## Why this does not import `Battery.apk`

The stock `Battery.apk` is tightly coupled to ColorOS framework and service
APIs (`android.os.OplusBatteryManager`, OPlus feature/resource libraries and
preinstalled permission names). Importing the APK alone causes `SystemConfig`
to ignore its charger Java library and leaves the activity dependent on a
large, non-AOSP framework surface.

The actual hardware path is already present in the ODM partition:

- `vendor.oplus.hardware.charger.ICharger/default` AIDL HAL
- `getChgConfig(24, "", 2)` reads bypass status
- `setChgConfig(25, "1+switch=1", 2)` enables bypass
- `setChgConfig(25, "1+switch=0", 2)` returns to normal charging

These values match the stock `BypassChargeController` and
`vendor.oplus.hardware.charger-V11-java.jar` transaction layout. This app talks
to that binder service directly, so it does not need the ColorOS battery stack.

## Behavior

- QS tile and a simple settings activity
- Manual mode with selectable activation thresholds:
  20 / 40 / 60 / 80 percent
- Independent **Auto bypass at 100%** mode. It persists across charging
  sessions, restores its foreground controller after reboot, and starts bypass
  automatically when a wired charge reaches 100% without arming the manual
  switch
- Both modes require a wired charger and an interactive screen
- Bypass turns off on screen-off, charger removal, low battery, or user disable
- Auto mode stays armed after charger removal and waits for the next charge;
  manual mode is single-session
- A static receiver handles charger connect/disconnect and package-update events,
  so disconnect disables bypass immediately and the auto controller is restored
  after updates even when the foreground process was just restarted
- Power and boot receivers only start the foreground controller and update its
  notification; they never launch an Activity or bring the app UI to the front
- Refreshes the HAL command every three minutes while active, matching the
  stock watchdog behavior
- Leaves cell balancing and thermal protection to the vendor charger firmware

The app is platform-signed and installed as a `platform_app` so the stock
vendor SELinux policy used by the current GSI allows it to discover and call
`hal_charger_service`.

For a later full-ROM build with a rebuilt vendor image, the OPlus vendor
sepolicy must also be imported (or equivalent `platform_app` ->
`hal_charger_service`/`hal_charger_oplus` rules and the charger vendor service
context must be added), because that policy does not currently live in the
local `device/oneplus/pys110` repo.

## Test after flashing

```sh
adb shell dumpsys package org.lineageos.oplus.bypasscharge | head
adb shell cmd statusbar add-tile org.lineageos.oplus.bypasscharge/.BypassChargeTileService
adb logcat -s OplusBypassCharge
```

Add the **旁路供电** tile from the Quick Settings edit screen if it is not shown
automatically.
