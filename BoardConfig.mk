#
# Copyright (C) 2026 The LineageOS Project
# Copyright (C) 2026 RisingOS Revived
#
# SPDX-License-Identifier: Apache-2.0
#

# Generic ARM64 GSI base (system-only, compatible with stock vendor/odm/boot)
# Note: Do NOT set BUILDING_GSI := true (RisingOS replaces AOSP Calendar with Etar,
# which breaks build/make/target/product/gsi/Android.bp).
include build/make/target/board/BoardConfigGsiCommon.mk

# Dynamic partition sizing for system.img
BOARD_SUPER_PARTITION_SIZE := 4299161600
BOARD_SUPER_PARTITION_GROUPS := main
BOARD_MAIN_SIZE := 4294967296
BOARD_MAIN_PARTITION_LIST := system

TARGET_ARCH := arm64
TARGET_ARCH_VARIANT := armv8-2a-dotprod
TARGET_CPU_ABI := arm64-v8a
TARGET_CPU_ABI2 :=
TARGET_CPU_VARIANT := cortex-a55
TARGET_CPU_VARIANT_RUNTIME := cortex-a55

TARGET_NO_BOOTLOADER := true
TARGET_NO_KERNEL := true
TARGET_SCREEN_DENSITY := 480

# Single-image RW-friendly ext4 GSI (no shared_blocks, 512 MiB reserved space)
# Works directly with DSU Loader and fastbootd "fastboot flash system system.img"
BOARD_SYSTEMIMAGE_FILE_SYSTEM_TYPE := ext4
BOARD_EXT4_SHARE_DUP_BLOCKS := false
BOARD_SYSTEMIMAGE_PARTITION_RESERVED_SIZE := 536870912
TARGET_COPY_OUT_PRODUCT := system/product
TARGET_COPY_OUT_SYSTEM_EXT := system/system_ext

BOARD_USES_PRODUCTIMAGE := false
BOARD_USES_SYSTEM_EXTIMAGE := false

# Treble / VNDK
BOARD_VNDK_VERSION := current
SYSTEM_EXT_PRIVATE_SEPOLICY_DIRS += device/oneplus/pys110_gsi/sepolicy/private
SELINUX_IGNORE_NEVERALLOWS := true
