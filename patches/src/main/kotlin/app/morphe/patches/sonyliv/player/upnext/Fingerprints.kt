/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.player.upnext

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

private const val NEXT_EPISODE_UI_CLASS =
    "Lcom/sonyliv/mediaplayer/player/playerrevamp/SLNextEpisodeUI;"

internal object UpdateNextEpisodeVisibilityFingerprint : Fingerprint(
    name = "updateNextEpisodeAndWatchCreditsUIVisibility",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.FINAL),
    returnType = "V",
    parameters = listOf("Z"),
    definingClass = NEXT_EPISODE_UI_CLASS,
)

internal object StartClockwiseTimerFingerprint : Fingerprint(
    returnType = "V",
    strings = listOf("Start Clock wise Timer Progress"),
)
