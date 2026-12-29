/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.watchpage.tabs

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.string

internal object AdaptiveTabConverterFingerprint : Fingerprint(
    returnType = "Lcom/hotstar/bff/models/widget/BffAdaptiveTabContainerWidget;",
    parameters = listOf("Lcom/hotstar/ui/model/widget/AdaptiveTabContainerWidget;"),
)

internal object PillConverterFingerprint : Fingerprint(
    returnType = "Lcom/hotstar/bff/models/widget/BffIllustrationPillWidget;",
    parameters = listOf("L"),
    filters = listOf(
        string("getIllustration(...)"),
        string("getActions(...)"),
    ),
)

internal object SubNavParserFingerprint : Fingerprint(
    filters = listOf(
        string("getSubMenuItemsList(...)"),
        string("getIllustrationPill(...)"),
    ),
)
