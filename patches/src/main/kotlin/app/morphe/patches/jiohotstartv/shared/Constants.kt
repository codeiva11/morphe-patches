/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstartv.shared

import app.morphe.patcher.patch.ApkFileType
import app.morphe.patcher.patch.AppTarget
import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor

object Constants {
    val COMPATIBILITY_HOTSTAR_TV = Compatibility(
        packageName = "in.startv.hotstar",
        name = "JioHotstar Android TV",
        description = "JioHotstar (Android TV)",
        apkFileType = ApkFileType.APKM_REQUIRED,
        formFactor = FormFactor.TV,
        appIconColor = 0x09162B,
        targets = listOf(
            AppTarget(
                version = "26.11.23.1",
                minSdk = 21,
            ),
            AppTarget(
                version = "26.12.07.0",
                minSdk = 21,
            ),
        ),
    )
}
