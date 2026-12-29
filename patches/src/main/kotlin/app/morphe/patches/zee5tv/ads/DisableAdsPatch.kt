/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5tv.ads

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.patch.patch
import app.morphe.patches.zee5tv.shared.Constants
import app.morphe.patches.zee5tv.shared.MediaSourceFactoryFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x

@Suppress("unused")
val disableAdsTvPatch = patch(
    name = "Disable ads (Android TV)",
    description = "Removes Google IMA ad insertion (client-side and server-side DAI) from the ZEE5 Android TV player.",
    default = false,
) {
    compatibleWith(Constants.COMPATIBILITY_ZEE5_TV)

    execute {
        val method = MediaSourceFactoryFingerprint.method
        val index = MediaSourceFactoryFingerprint.instructionMatches.first().index
        method.addInstruction(index, BuilderInstruction11x(Opcode.RETURN_OBJECT, 0))
    }
}
