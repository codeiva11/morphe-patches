/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstartv.misc

import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.jiohotstartv.shared.Constants

@Suppress("unused")
val hideLiveBrandBadgeTvPatch = patch(
    name = "Hide live brand badge (Android TV)",
    description = "Hides the JioHotstar and LIVE logo overlay during live matches on Android TV.",
    default = false,
) {
    compatibleWith(Constants.COMPATIBILITY_HOTSTAR_TV)
    category("Android TV")
    extendWith("extensions/jiohotstar-tv.mpe")

    execute {
        val settingsClass = mutableClassDefBy(AAPAM_SETTINGS_CLASS)
        val flagMethod = settingsClass.methods.firstOrNull {
            it.name == "isHideLiveBrandBadgePatchEnabled" && it.parameterTypes.isEmpty()
        } ?: error("isHideLiveBrandBadgePatchEnabled() not found in $AAPAM_SETTINGS_CLASS")
        flagMethod.returnEarly(true)

        hookPlayerConcurrencyUiView()
    }
}
