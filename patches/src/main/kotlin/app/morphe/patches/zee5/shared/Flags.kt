/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.shared

import app.morphe.patcher.Fingerprint

private const val CONTINUATION = "Lkotlin/coroutines/Continuation;"

internal fun flagFingerprint(key: String) = Fingerprint(
    name = "execute",
    parameters = listOf(CONTINUATION),
    returnType = "Ljava/lang/Object;",
    strings = listOf(key),
    custom = { _, classDef -> classDef.annotations.toString().contains("Ljava/lang/Boolean;") },
)
