/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.analytics

import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.zee5.shared.COMPATIBILITY_ZEE5
import app.morphe.patches.zee5.shared.silence

@Suppress("unused")
val disableAnalyticsPatch = bytecodePatch(
    name = "Disable Analytics",
    description = "Removes all analytics and tracking SDKs including Firebase, CleverTap, AppsFlyer, Mixpanel, comScore and Lotame.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        analyticsFingerprints.forEach { it.silence() }
    }
}
