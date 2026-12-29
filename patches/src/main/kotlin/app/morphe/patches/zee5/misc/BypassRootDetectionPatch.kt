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
import app.morphe.patches.zee5.shared.returnFalse

@Suppress("unused")
val bypassRootDetectionPatch = bytecodePatch(
    name = "Bypass Root Detection",
    description = "Makes the app treat a rooted device as a normal one.",
) {
    compatibleWith(COMPATIBILITY_ZEE5)

    execute {
        Fingerprint(
            definingClass = "Lcom/zee5/framework/storage/information/a;",
            name = "isDeviceRooted",
            parameters = listOf(),
            returnType = "Z",
        ).returnFalse()
    }
}
