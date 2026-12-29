/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.bypass.integrity

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.getInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.jiohotstar.shared.Constants.COMPATIBILITY_JIOHOTSTAR
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

@Suppress("unused")
val signatureBypassPatch = bytecodePatch(
    name = "Bypass signature check",
    description = "Bypasses app signature verification to allow API access.",
) {
    compatibleWith(COMPATIBILITY_JIOHOTSTAR)

    execute {
        val method = SignatureCheckFingerprint.method
        val matches = SignatureCheckFingerprint.instructionMatches

        val encodeIndex = matches[1].index
        val moveResultIndex = encodeIndex + 1
        val reg = method.getInstruction<OneRegisterInstruction>(moveResultIndex).registerA

        method.addInstructions(
            moveResultIndex + 1,
            """
                const-string v$reg, "GnwgdTsKCP54v02ZSST5iA"
            """.trimIndent(),
        )
    }
}
