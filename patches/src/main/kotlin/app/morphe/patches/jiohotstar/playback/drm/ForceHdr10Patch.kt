/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.playback.drm

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.jiohotstar.shared.Constants.COMPATIBILITY_JIOHOTSTAR

@Suppress("unused")
val forceHdr10Patch = bytecodePatch(
    name = "Force HDR10",
    description = "Enables HDR10 and HDR10+ playback on compatible devices.",
) {
    compatibleWith(COMPATIBILITY_JIOHOTSTAR)

    execute {
        IsDolbyVisionSupportedFingerprint.method.addInstructions(
            0,
            """
                const/4 v0, 0x1
                return v0
            """.trimIndent(),
        )
    }
}
