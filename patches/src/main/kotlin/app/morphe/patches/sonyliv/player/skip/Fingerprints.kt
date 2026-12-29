/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.player.skip

import app.morphe.patcher.Fingerprint

internal object SetSkipIntroVisibilityFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Z", "Ljava/lang/String;", "Ljava/lang/Boolean;"),
    strings = listOf("Skip Intro", "Skip Song"),
)
