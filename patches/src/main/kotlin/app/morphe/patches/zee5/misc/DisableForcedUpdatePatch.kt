/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.misc

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patches.zee5.shared.COMPATIBILITY_ZEE5
import app.morphe.patches.zee5.shared.returnBoxed

@Suppress("unused")
val disableForcedUpdatePatch = bytecodePatch(
    name = "Disable Forced Update",
    description = "Stops the app from blocking playback behind a hard or soft update prompt.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        listOf(
            Fingerprint(
                definingClass = "Lcom/zee5/domain/appUpdate/AppUpdateModel;",
                name = "isForce",
                parameters = listOf(),
                returnType = "Ljava/lang/Boolean;",
            ),
            Fingerprint(
                definingClass = "Lcom/zee5/domain/appUpdate/AppUpdateModel;",
                name = "isSoftUpdate",
                parameters = listOf(),
                returnType = "Ljava/lang/Boolean;",
            ),
        ).forEach { it.returnBoxed(false) }
    }
}
