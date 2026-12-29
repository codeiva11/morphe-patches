/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.playback

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.zee5.shared.COMPATIBILITY_ZEE5
import app.morphe.patches.zee5.shared.returnFalse
import app.morphe.patches.zee5.shared.returnNull
import app.morphe.patches.zee5.shared.returnVoid

@Suppress("unused")
val extendFreePreviewPatch = bytecodePatch(
    name = "Extend Free Preview",
    description = "Disables the free preview countdown timer and bypasses the preview-ended paywall.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        listOf(
            Fingerprint(
                definingClass = "Lcom/zee5/player/ui/VideoPlayerViewModel;",
                name = "access\$startXMinFreeCounter",
                returnType = "Ljava/lang/Object;",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/player/ui/VideoPlayerViewModel;",
                name = "access\$startXMinFreeCounterForLive",
                returnType = "Ljava/lang/Object;",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/player/ui/VideoPlayerViewModel;",
                name = "access\$handleFreeWatchEnd",
                returnType = "Ljava/lang/Object;",
            ),
        ).forEach { it.returnNull() }

        listOf(
            Fingerprint(
                definingClass = "Lcom/zee5/player/controls/composables/o4;",
                name = "XMinFreeEndedHeaderUi",
                returnType = "V",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/player/controls/composables/o4;",
                name = "XMinFreeEndedLoginNudge",
                returnType = "V",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/player/controls/composables/p4;",
                name = "XMinFreeEndedSubscribeNudge",
                returnType = "V",
            ),
        ).forEach { it.returnVoid() }

        Fingerprint(
            definingClass = "Lcom/zee5/player/controls/ControlsState;",
            name = "isXMinsFreeWatchEnded",
            parameters = listOf(),
            returnType = "Z",
        ).returnFalse()
    }
}
