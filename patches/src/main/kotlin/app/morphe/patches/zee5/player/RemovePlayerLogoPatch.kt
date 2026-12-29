/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.player

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.zee5.shared.COMPATIBILITY_ZEE5
import app.morphe.patches.zee5.shared.returnNull

private val languageLogoFingerprint = Fingerprint(
    definingClass = "Lcom/zee5/player/controls/ControlsState;",
    name = "getLanguageLogoUrl",
    parameters = listOf(),
    returnType = "Ljava/lang/String;",
)

@Suppress("unused")
val removePlayerLogoPatch = bytecodePatch(
    name = "Remove Player Logo",
    description = "Hides the ZEE5 logo shown over the player.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        languageLogoFingerprint.returnNull()
    }
}
