/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5tv.analytics

import app.morphe.patcher.extensions.InstructionExtensions.addInstruction
import app.morphe.patcher.methodCall
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.findInstructionIndicesReversedOrThrow
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.zee5tv.shared.AnalyticsTrackEventFingerprint
import app.morphe.patches.zee5tv.shared.CleverTapInitFingerprint
import app.morphe.patches.zee5tv.shared.Constants
import app.morphe.patches.zee5tv.shared.FirebaseInitFingerprint
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction10x

@Suppress("unused")
val disableAnalyticsTvPatch = patch(
    name = "Disable analytics (Android TV)",
    description = "Disables third-party analytics (CleverTap, Firebase, Mixpanel, and videoanalytics) on ZEE5 Android TV.",
    default = false,
) {
    compatibleWith(Constants.COMPATIBILITY_ZEE5_TV)

    execute {
        AnalyticsTrackEventFingerprint.method.returnEarly()
        CleverTapInitFingerprint.method.returnEarly()

        val firebaseInit = FirebaseInitFingerprint.method
        val superCallIndex = firebaseInit
            .findInstructionIndicesReversedOrThrow(methodCall(name = "<init>"))
            .last()
        firebaseInit.addInstruction(superCallIndex + 1, BuilderInstruction10x(Opcode.RETURN_VOID))
    }
}
