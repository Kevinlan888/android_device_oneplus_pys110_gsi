#
# Copyright (C) 2026 The LineageOS Project
# Copyright (C) 2026 RisingOS Revived
#
# SPDX-License-Identifier: Apache-2.0
#

# GSI / Android 16 on stock Android 14 (VNDK 34) vendor compatibility
PRODUCT_SHIPPING_API_LEVEL := 34
PRODUCT_EXTRA_VNDK_VERSIONS := 31 32 33 34
PRODUCT_ENABLE_UFFD_GC := true

# System-only GSI image flags
PRODUCT_USE_DYNAMIC_PARTITIONS := true
PRODUCT_BUILD_SYSTEM_IMAGE := true
PRODUCT_BUILD_VENDOR_IMAGE := false
PRODUCT_BUILD_ODM_IMAGE := false
PRODUCT_BUILD_BOOT_IMAGE := false
PRODUCT_BUILD_INIT_BOOT_IMAGE := false
PRODUCT_BUILD_VENDOR_BOOT_IMAGE := false
PRODUCT_BUILD_RECOVERY_IMAGE := false
PRODUCT_BUILD_VBMETA_IMAGE := false
PRODUCT_BUILD_SUPER_PARTITION := false

# Display density
PRODUCT_AAPT_CONFIG := normal
PRODUCT_AAPT_PREF_CONFIG := xxhdpi

# GSI required init & skip_mount.cfg (skips mounting stock /product & /system_ext over symlinks)
PRODUCT_PACKAGES += \
    gsi_skip_mount.cfg \
    init.gsi.rc \
    init.vndk-nodef.rc

# PYS110 System-installed RRO Overlays (in /system/overlay, never shadowed by stock /product)
PRODUCT_PACKAGES += \
    OnePlusPys110GsiFrameworksOverlay \
    OnePlusPys110GsiSettingsOverlay \
    OnePlusPys110GsiSystemUIOverlay

# OPlus charger HAL bypass-charging control (QS tile + policy)
PRODUCT_PACKAGES += \
    OplusBypassCharge

# ColorOS declares fingerprint support in my_product, which a GSI does not read.
PRODUCT_COPY_FILES += \
    frameworks/native/data/etc/android.hardware.fingerprint.xml:$(TARGET_COPY_OUT_PRODUCT)/etc/permissions/android.hardware.fingerprint.xml

# MediaTek IMS (VoLTE / VoNR / VoWiFi)
$(call inherit-product-if-exists, vendor/mediatek/ims/ims.mk)

PRODUCT_COPY_FILES += \
    device/oneplus/pys110/configs/permissions/privapp-permissions-mtkims.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/permissions/privapp-permissions-mtkims.xml \
    device/oneplus/pys110/configs/sysconfig/com.mediatek.ims.config.xml:$(TARGET_COPY_OUT_SYSTEM)/etc/sysconfig/com.mediatek.ims.config.xml

# Pace ccci_mdinit during MD1 bootup to prevent MRS/USIME NULL memcpy MPU_NOT_ALLOW race
PRODUCT_COPY_FILES += \
    device/oneplus/pys110_gsi/init.pys110_modem.rc:$(TARGET_COPY_OUT_SYSTEM)/etc/init/init.pys110_modem.rc \
    device/oneplus/pys110_gsi/scripts/pys110_modem_pace.sh:$(TARGET_COPY_OUT_SYSTEM_EXT)/bin/pys110_modem_pace.sh

# System properties for PYS110 GSI (cutout/DPI/IMS/Bluetooth)
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += \
    ro.sf.lcd_density=480 \
    ro.surface_flinger.has_wide_color_display=false \
    persist.dbg.ims_volte_enable=1 \
    persist.dbg.volte_avail_ovr=1 \
    persist.dbg.vt_avail_ovr=1 \
    persist.dbg.wfc_avail_ovr=1 \
    persist.vendor.ims_support=1 \
    persist.vendor.volte_support=1 \
    persist.vendor.mtk_wfc_support=1 \
    persist.vendor.mtk_dynamic_ims_switch=1 \
    persist.bluetooth.dualconnection.supported=true \
    persist.vendor.bluetooth.3rd.lhdcv5.support=true \
    persist.vendor.bluetooth.3rd.lhdcv3.support=true

# Force ADB on first boot for userdebug (essential for fresh DSU / wiped userdata testing)
ifneq ($(TARGET_BUILD_VARIANT),user)
PRODUCT_SYSTEM_DEFAULT_PROPERTIES += \
    persist.sys.usb.config=adb \
    ro.adb.secure=0
PRODUCT_COPY_FILES += \
    device/oneplus/pys110_gsi/init.pys110_debug_adb.rc:$(TARGET_COPY_OUT_SYSTEM)/etc/init/init.pys110_debug_adb.rc \
    device/oneplus/pys110_gsi/adb_keys:$(TARGET_COPY_OUT_SYSTEM)/etc/security/adb_keys
endif

PRODUCT_SOONG_NAMESPACES += \
    device/oneplus/pys110_gsi
