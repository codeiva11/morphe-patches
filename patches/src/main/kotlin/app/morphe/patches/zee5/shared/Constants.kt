/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

val COMPATIBILITY_ZEE5 = Compatibility(
    name = "ZEE5",
    packageName = "com.graymatrix.did",
    apkFileType = ApkFileType.APK,
    appIconColor = 0x8230C6,
    formFactor = FormFactor.MOBILE,
    targets = listOf(
        AppTarget(version = "39.64.5"),
    ),
)
