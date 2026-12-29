/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.playback

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.zee5.shared.COMPATIBILITY_ZEE5
import app.morphe.patches.zee5.shared.returnBoxed
import app.morphe.patches.zee5.shared.returnList
import app.morphe.patches.zee5.shared.returnTrue
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction31i
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private const val UHD_MAX_HEIGHT = 2160
private const val UNLIMITED_BITRATE = Int.MAX_VALUE

@Suppress("unused")
val enableAllCodecsPatch = bytecodePatch(
    name = "Enable HEVC & 4K",
    description = "Unlocks H.265 (HEVC) playback and lifts the 4K, resolution and bitrate caps on capable devices.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        listOf(
            Fingerprint(
                definingClass = "Lcom/zee5/usecase/playerConfig/j;",
                name = "isBlackListed4kDevice",
                parameters = listOf("Lkotlin/coroutines/Continuation;"),
                returnType = "Ljava/lang/Object;",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/usecase/playerConfig/j;",
                name = "isBlackListedHevcDevice",
                parameters = listOf("Lkotlin/coroutines/Continuation;"),
                returnType = "Ljava/lang/Object;",
            ),
        ).forEach { it.returnBoxed(false) }

        Fingerprint(
            definingClass = "Lcom/zee5/player/utils/h;",
            name = "getSupportedVideoCodecs",
            parameters = listOf("Lkotlin/coroutines/Continuation;"),
            returnType = "Ljava/lang/Object;",
        ).returnList("H264", "HEVC")

        Fingerprint(
            definingClass = "Lcom/zee5/presentation/player/core/j;",
            name = "enableDecoderFallback",
            parameters = listOf(),
            returnType = "Z",
        ).returnTrue()

        Fingerprint(
            name = "setCurrentVideoParams",
            parameters = listOf(),
            returnType = "V",
        ).liftQualityCaps()
    }
}

private fun Fingerprint.liftQualityCaps() = runCatching {
    val instructions = method.implementation?.instructions?.toList() ?: return@runCatching
    instructions.indices.reversed().forEach { index ->
        val ref = (instructions[index] as? ReferenceInstruction)?.reference as? MethodReference
            ?: return@forEach
        if (ref.name != "getMaxResolution" && ref.name != "getMaxBitrate") return@forEach
        val result = instructions.getOrNull(index + 1) ?: return@forEach
        if (result.opcode != Opcode.MOVE_RESULT) return@forEach
        val rr = (result as OneRegisterInstruction).registerA
        val value = if (ref.name == "getMaxResolution") UHD_MAX_HEIGHT else UNLIMITED_BITRATE
        method.addInstructions(index + 2, listOf(BuilderInstruction31i(Opcode.CONST, rr, value)))
    }
}
