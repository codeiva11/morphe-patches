/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5tv.player

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.extensions.InstructionExtensions.instructions
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.smali.ExternalLabel
import app.morphe.patches.zee5tv.shared.CheckMarkerFingerprint
import app.morphe.patches.zee5tv.shared.Constants
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction21t
import com.android.tools.smali.dexlib2.iface.instruction.formats.Instruction23x

private const val UP_NEXT_WINDOW_MS = 10_000L

@Suppress("unused")
val fixNextEpisodeTimingPatch = patch(
    name = "Fix Next Episode timing",
    description = "Delays the Up Next / Next Episode overlay so it only appears during the last 10 seconds of an episode.",
    default = false,
) {
    compatibleWith(Constants.COMPATIBILITY_ZEE5_TV_5_9X)

    execute {
        val method = CheckMarkerFingerprint.method
        val insns = method.instructions

        val isEndCreditsIdx = CheckMarkerFingerprint.instructionMatches[1].index

        val ifEqzIdx = (isEndCreditsIdx + 1 until insns.size).firstOrNull {
            insns[it].opcode == Opcode.IF_EQZ
        } ?: error("Could not locate if-eqz after isEndCredits()")

        val endTimeCheckIdx = (isEndCreditsIdx - 1 downTo 0).firstOrNull {
            insns[it].opcode == Opcode.IF_GTZ
        } ?: error("Could not locate endTime if-gtz before isEndCredits()")

        val endCmp = insns[endTimeCheckIdx - 1]
        check(endCmp.opcode == Opcode.CMP_LONG && endCmp is Instruction23x) {
            "Expected cmp-long before endTime if-gtz, found ${endCmp.opcode}"
        }

        val startCmpIdx = (endTimeCheckIdx - 2 downTo 0).firstOrNull {
            insns[it].opcode == Opcode.CMP_LONG
        } ?: error("Could not locate startTime cmp-long before isEndCredits()")
        val startCmp = insns[startCmpIdx] as Instruction23x

        val cmpBoolReg = endCmp.registerA
        val posReg = endCmp.registerB
        val durReg = posReg + 2
        val remPairReg = endCmp.registerC
        val limitPairReg = startCmp.registerB

        val continueTarget = checkNotNull(
            (insns[endTimeCheckIdx] as BuilderInstruction21t).target.location.instruction,
        ) {
            "Could not resolve loop continue instruction target"
        }

        method.addInstructions(
            ifEqzIdx + 1,
            """
                sub-long v$remPairReg, v$durReg, v$posReg
                const-wide/16 v$limitPairReg, 0x${UP_NEXT_WINDOW_MS.toString(16)}
                cmp-long v$cmpBoolReg, v$remPairReg, v$limitPairReg
                if-gtz v$cmpBoolReg, :skip_end_credits
            """.trimIndent(),
            ExternalLabel("skip_end_credits", continueTarget),
        )
    }
}
