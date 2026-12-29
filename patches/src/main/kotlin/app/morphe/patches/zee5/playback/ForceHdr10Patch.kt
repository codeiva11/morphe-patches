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
import app.morphe.patches.zee5.shared.returnBoxed
import app.morphe.patches.zee5.shared.returnList

@Suppress("unused")
val forceHdr10Patch = bytecodePatch(
    name = "Force HDR10",
    description = "Enables HDR10, HDR10+ and Dolby Vision playback on compatible devices.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        listOf(
            Fingerprint(
                definingClass = "Lcom/zee5/usecase/playerConfig/j;",
                name = "isBlackListedDolbyDevice",
                parameters = listOf("Lkotlin/coroutines/Continuation;"),
                returnType = "Ljava/lang/Object;",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/usecase/playerConfig/j;",
                name = "isBlackListedDolbyVisionDevice",
                parameters = listOf("Lkotlin/coroutines/Continuation;"),
                returnType = "Ljava/lang/Object;",
            ),
        ).forEach { it.returnBoxed(false) }

        Fingerprint(
            definingClass = "Lcom/zee5/player/utils/h;",
            name = "getDynamicRanges",
            parameters = listOf("Lkotlin/coroutines/Continuation;"),
            returnType = "Ljava/lang/Object;",
        ).returnList("SDR", "HDR", "HLG", "HDR10+", "DolbyVision")
    }
}
