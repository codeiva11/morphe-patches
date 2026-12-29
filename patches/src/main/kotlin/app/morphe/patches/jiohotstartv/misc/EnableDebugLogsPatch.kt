/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstartv.misc

import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.returnEarly
import app.morphe.patches.jiohotstartv.shared.Constants

private const val HEADER_SPOOF_HELPER_TYPE = "Lapp/aapam/extension/hotstar/HeaderSpoofHelper;"

@Suppress("unused")
val enableDebugLogsPatch = patch(
    name = "Enable debug logs",
    description = "Enables diagnostic logs for troubleshooting Android TV patches.",
    default = false,
) {
    compatibleWith(Constants.COMPATIBILITY_HOTSTAR_TV)
    category("Android TV")
    extendWith("extensions/jiohotstar-tv.mpe")

    execute {
        val helperClass = mutableClassDefBy(HEADER_SPOOF_HELPER_TYPE)
        val method = helperClass.methods.firstOrNull {
            it.name == "isDebugLoggingEnabled" && it.parameterTypes.isEmpty()
        } ?: error("isDebugLoggingEnabled() not found in $HEADER_SPOOF_HELPER_TYPE")

        method.returnEarly(true)
    }
}
