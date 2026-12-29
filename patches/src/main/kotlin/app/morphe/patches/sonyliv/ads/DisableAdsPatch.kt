/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.ads

import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.sonyliv.shared.AdEligibilityFingerprint
import app.morphe.patches.sonyliv.shared.AdTagUrlBuilderFingerprint
import app.morphe.patches.sonyliv.shared.Constants

@Suppress("unused")
val disableAdsPatch = patch(
    name = "Disable video ads",
    description = "Disables client-side Google IMA video ads in the SonyLIV player.",
) {
    compatibleWith(Constants.COMPATIBILITY_SONYLIV)

    execute {
        AdEligibilityFingerprint.method.returnEarly(false)
        AdTagUrlBuilderFingerprint.method.returnEarly("")
    }
}
