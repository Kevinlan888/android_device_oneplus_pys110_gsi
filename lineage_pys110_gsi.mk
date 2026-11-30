#
# Copyright (C) 2026 The LineageOS Project
# Copyright (C) 2026 RisingOS Revived
#
# SPDX-License-Identifier: Apache-2.0
#

# Inherit 64-bit-only GSI base & RisingOS common phone config
$(call inherit-product, $(SRC_TARGET_DIR)/product/core_64_bit_only.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/full_base_telephony.mk)
$(call inherit-product, $(SRC_TARGET_DIR)/product/treble_common_64_only.mk)

$(call inherit-product, vendor/lineage/config/common_full_phone.mk)
$(call inherit-product, device/oneplus/pys110_gsi/device.mk)

PRODUCT_NAME := lineage_pys110_gsi
PRODUCT_DEVICE := pys110_gsi
PRODUCT_MANUFACTURER := OnePlus
PRODUCT_BRAND := OnePlus
PRODUCT_MODEL := PYS110

PRODUCT_GMS_CLIENTID_BASE := android-oneplus

# RisingOS Revived Flags
RISING_MAINTAINER := "Maintainer"
RISING_CHIPSET := "MediaTek Dimensity 7360 (MT6878)"
TARGET_ENABLE_BLUR := true
TARGET_SUPPORTS_QUICK_TAP := true
WITH_GMS := false

# Keep ro.debuggable=1 on userdebug & allow mismatched prebuilt uses-library
PRODUCT_BROKEN_VERIFY_USES_LIBRARIES := true
PRODUCT_NOT_DEBUGGABLE_IN_USERDEBUG :=
