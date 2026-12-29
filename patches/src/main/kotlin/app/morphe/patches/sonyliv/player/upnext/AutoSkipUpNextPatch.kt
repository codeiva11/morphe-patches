/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.player.upnext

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

private const val NEXT_EPISODE_UI_CLASS =
    "Lcom/sonyliv/mediaplayer/player/playerrevamp/SLNextEpisodeUI;"
private const val BINDING_CLASS =
    "Lcom/sonyliv/databinding/LogixTvPlaybackNextEpisodeBinding;"

@Suppress("unused")
val autoSkipUpNextPatch = patch(
    name = "Auto-skip Up Next",
    description = "Plays the next episode immediately when the \"Up Next\" card appears.",
    default = true,
) {
    compatibleWith(COMPATIBILITY_SONYLIV)

    execute {
        UpdateNextEpisodeVisibilityFingerprint.methodOrNull?.let { method ->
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
                        ImmutableFieldReference(NEXT_EPISODE_UI_CLASS, "nextEpisodeBinding", BINDING_CLASS),
                    ),
                    BuilderInstruction21t(Opcode.IF_EQZ, 0, originalLabel),
                    BuilderInstruction22c(
                        Opcode.IGET_OBJECT,
                        1,
                        0,
                        ImmutableFieldReference(BINDING_CLASS, "nextEpisodeBtn", "Landroid/widget/LinearLayout;"),
                    ),
                    BuilderInstruction22c(
                        Opcode.IGET_OBJECT,
                        2,
                        p0,
                        ImmutableFieldReference(NEXT_EPISODE_UI_CLASS, "clickListener", "Landroid/view/View\$OnClickListener;"),
                    ),
                    BuilderInstruction35c(
                        Opcode.INVOKE_INTERFACE,
                        2,
                        2,
                        1,
                        0,
                        0,
                        0,
                        ImmutableMethodReference(
                            "Landroid/view/View\$OnClickListener;",
                            "onClick",
                            listOf("Landroid/view/View;"),
                            "V",
                        ),
                    ),
                    BuilderInstruction10x(Opcode.RETURN_VOID),
                ),
            )
        }

        StartClockwiseTimerFingerprint.methodOrNull?.let { method ->
            val classDef = StartClockwiseTimerFingerprint.classDef
            val timerField = classDef.fields.first { it.type.startsWith("La10/") || it.type.contains("Timer") }
            val p0 = method.p0Register
            val originalLabel = method.implementation!!.newLabelForIndex(0)

            method.addInstructions(
                0,
                listOf(
                    BuilderInstruction22c(
                        Opcode.IGET_OBJECT,
                        0,
                        p0,
                        ImmutableFieldReference(classDef.type, timerField.name, timerField.type),
                    ),
                    BuilderInstruction21t(Opcode.IF_EQZ, 0, originalLabel),
                    BuilderInstruction35c(
                        Opcode.INVOKE_VIRTUAL,
                        1,
                        0,
                        0,
                        0,
                        0,
                        0,
                        ImmutableMethodReference(
                            "Landroid/os/CountDownTimer;",
                            "onFinish",
                            emptyList(),
                            "V",
                        ),
                    ),
                    BuilderInstruction10x(Opcode.RETURN_VOID),
                ),
            )
        }
    }
}
