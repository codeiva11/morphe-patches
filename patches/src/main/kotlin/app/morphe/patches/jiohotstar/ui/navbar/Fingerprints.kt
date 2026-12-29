/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.ui.navbar

import app.morphe.patcher.Fingerprint

internal object NavItemsAssemblerFingerprint : Fingerprint(
    definingClass = "Lan/c\$a;",
    name = "invokeSuspend",
)

internal object NavRenderFingerprint : Fingerprint(
    definingClass = "LBn/F;",
    name = "f",
)
