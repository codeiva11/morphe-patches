/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.player.skip

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.p0Register
import app.morphe.patches.sonyliv.shared.Constants.COMPATIBILITY_SONYLIV
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction22c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableFieldReference
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

@Suppress("unused")
val skipIntroAutomaticallyPatch = patch(
    name = "Auto skip intro and recap",
    description = "Automatically skips the intro, recap and song segments as soon as the 'Skip' button appears.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SONYLIV)

    execute {
        val method = SetSkipIntroVisibilityFingerprint.method
        val classDef = SetSkipIntroVisibilityFingerprint.classDef
        val buttonField = classDef.fields.first { it.type == "Landroid/widget/Button;" }
        val p0 = method.p0Register
        val p1 = p0 + 1
        val originalLabel = method.implementation!!.newLabelForIndex(0)

        method.addInstructions(
            0,
            listOf(
                BuilderInstruction21t(Opcode.IF_EQZ, p1, originalLabel),
                BuilderInstruction22c(
                    Opcode.IGET_OBJECT,
                    0,
                    p0,
                    ImmutableFieldReference(classDef.type, buttonField.name, "Landroid/widget/Button;"),
                ),
                BuilderInstruction21t(Opcode.IF_EQZ, 0, originalLabel),
                BuilderInstruction35c(
                    Opcode.INVOKE_VIRTUAL,
                    2,
                    p0,
                    0,
                    0,
                    0,
                    0,
                    ImmutableMethodReference(
                        classDef.type,
                        "onClick",
                        listOf("Landroid/view/View;"),
                        "V",
                    ),
                ),
                BuilderInstruction10x(Opcode.RETURN_VOID),
            ),
        )
    }
}
