/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patches.jiohotstar.shared.Constants.BROKENN_STATUS_CLASS

internal object BrokennStatusLoadFingerprint : Fingerprint(
    definingClass = BROKENN_STATUS_CLASS,
    name = "load",
)

internal fun enableStatus(functionName: String) {
    BrokennStatusLoadFingerprint.method.addInstruction(
        0,
        "invoke-static {}, $BROKENN_STATUS_CLASS->$functionName()V",
    )
}
