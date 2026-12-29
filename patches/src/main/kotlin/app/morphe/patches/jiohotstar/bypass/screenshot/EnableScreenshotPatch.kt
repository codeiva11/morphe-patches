/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.bypass.screenshot

import app.morphe.patcher.extensions.InstructionExtensions.instructionsOrNull
import app.morphe.patcher.extensions.InstructionExtensions.removeInstruction
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.util.proxy.mutableTypes.MutableMethod
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.jiohotstar.shared.Constants.COMPATIBILITY_JIOHOTSTAR
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

private fun MutableMethod.disableSurfaceSecure(): Boolean {
    val instructions = instructionsOrNull?.toList() ?: return false

    val targetIndex = instructions.indexOfFirst { instruction ->
        instruction is ReferenceInstruction &&
            (instruction.reference as? MethodReference)?.let { reference ->
                reference.name == "setSecure" &&
                    reference.definingClass == "Landroid/view/SurfaceView;"
            } == true
    }
    if (targetIndex < 0) return false

    removeInstruction(targetIndex)
    return true
}

@Suppress("unused")
val enableScreenshotPatch = bytecodePatch(
    name = "Enable screenshots",
    description = "Allows screenshots and screen recording, including during playback. " +
        "Will not work on DRM-protected content (Widevine L1).",
) {
    compatibleWith(COMPATIBILITY_JIOHOTSTAR)

    execute {
        runCatching {
            ComposeFlagSecureFingerprint.method.returnEarly()
        }

        runCatching {
            UseSecureViewFingerprint.method.returnEarly(false)
        }

        SurfaceSetSecureFingerprint.matchAllOrNull()?.forEach { candidate ->
            runCatching { candidate.method.disableSurfaceSecure() }
        }
    }
}
