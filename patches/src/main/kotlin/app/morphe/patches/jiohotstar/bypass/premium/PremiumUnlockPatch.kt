/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.bypass.premium

import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.jiohotstar.shared.Constants.COMPATIBILITY_JIOHOTSTAR

@Suppress("unused")
val premiumUnlockPatch = bytecodePatch(
    name = "Premium unlock",
    description = "Unlocks premium UI features, removes subscription nudges, and enables downloads.",
) {
    compatibleWith(COMPATIBILITY_JIOHOTSTAR)

    execute {
        IsSubscribedFingerprint.method.returnEarly(true)
        IsPremiumFingerprint.method.returnEarly(false)
        SubscriptionNudgeFingerprint.method.returnEarly()
    }
}
