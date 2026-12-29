/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

object Constants {
    val COMPATIBILITY_SONYLIV = Compatibility(
        packageName = "com.sonyliv",
        name = "SonyLIV Android TV",
        description = "SonyLIV: Entertainment & Sports (Android TV)",
        apkFileType = ApkFileType.APKM_REQUIRED,
        formFactor = FormFactor.TV,
        appIconColor = 0x000000,
        targets = listOf(
            AppTarget(
                version = "6.23.1",
                minSdk = 24,
            ),
            AppTarget(
                version = "6.29.13",
                minSdk = 24,
            ),
        ),
    )
}
