/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.playback.mirroring

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.jiohotstar.shared.Constants.COMPATIBILITY_JIOHOTSTAR

@Suppress("unused")
val enableScreenMirroringPatch = bytecodePatch(
    name = "Enable screen mirroring",
    description = "Allows playback while screen mirroring or HDMI is connected.",
) {
    compatibleWith(COMPATIBILITY_JIOHOTSTAR)

    execute {
        MultipleDisplayCheckFingerprint.method.addInstructions(0, "return-void")
    }
}
