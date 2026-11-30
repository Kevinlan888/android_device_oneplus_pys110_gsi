#
# Copyright (C) 2026 The LineageOS Project
# Copyright (C) 2026 RisingOS Revived
#
# SPDX-License-Identifier: Apache-2.0
#

# Generic ARM64 GSI base (system-only, compatible with stock vendor/odm/boot)
include build/make/target/board/BoardConfigGsiCommon.mk

TARGET_ARCH := arm64
TARGET_ARCH_VARIANT := armv8-2a-dotprod
TARGET_CPU_ABI := arm64-v8a
TARGET_CPU_ABI2 :=
TARGET_CPU_VARIANT := cortex-a55
TARGET_CPU_VARIANT_RUNTIME := cortex-a55

TARGET_NO_BOOTLOADER := true
TARGET_NO_KERNEL := true
TARGET_SCREEN_DENSITY := 480

# Single-image GSI (system.img contains /system, /system/product, /system/system_ext)
# Works directly with DSU Loader and fastbootd "fastboot flash system system.img"
BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_SYSTEMIMAGE_PARTITION_RESERVED_SIZE := 67108864
TARGET_COPY_OUT_PRODUCT := system/product
TARGET_COPY_OUT_SYSTEM_EXT := system/system_ext
TARGET_COPY_OUT_VENDOR := vendor
TARGET_COPY_OUT_ODM := odm

BOARD_BUILD_SYSTEM_ROOT_IMAGE := false
BOARD_USES_PRODUCTIMAGE := false
BOARD_USES_SYSTEM_EXTIMAGE := false
PRODUCT_BUILD_VENDOR_IMAGE := false
PRODUCT_BUILD_ODM_IMAGE := false
PRODUCT_BUILD_BOOT_IMAGE := false
PRODUCT_BUILD_INIT_BOOT_IMAGE := false
PRODUCT_BUILD_VENDOR_BOOT_IMAGE := false
PRODUCT_BUILD_RECOVERY_IMAGE := false
PRODUCT_BUILD_VBMETA_IMAGE := false
PRODUCT_BUILD_SUPER_PARTITION := false

# Treble / VNDK
BOARD_VNDK_VERSION := current
SELINUX_IGNORE_NEVERALLOWS := true
