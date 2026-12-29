/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5tv.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

object Constants {
    private val TARGET_5_83_2 = AppTarget(
        version = "5.83.2",
        minSdk = 23,
    )

    private val TARGET_5_92_4 = AppTarget(
        version = "5.92.4",
        minSdk = 23,
    )

    private fun zee5TvCompatibility(targets: List<AppTarget>) = Compatibility(
        packageName = "com.graymatrix.did",
        name = "ZEE5 Android TV",
        description = "ZEE5: Movies, TV Shows, Series (Android TV)",
        apkFileType = ApkFileType.APKM_REQUIRED,
        formFactor = FormFactor.TV,
        appIconColor = 0x1c1c28,
        targets = targets,
    )

    val COMPATIBILITY_ZEE5_TV = zee5TvCompatibility(
        targets = listOf(TARGET_5_83_2, TARGET_5_92_4),
    )

    val COMPATIBILITY_ZEE5_TV_5_9X = zee5TvCompatibility(
        targets = listOf(TARGET_5_92_4),
    )
}
