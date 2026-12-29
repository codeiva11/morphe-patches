/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.shared

import app.morphe.patcher.Fingerprint

internal object AdEligibilityFingerprint : Fingerprint(
    returnType = "Z",
    parameters = listOf("Lcom/sonyliv/network/model/core/AssetMetadata;"),
    strings = listOf("gdpr_country", "Free"),
)

internal object AdTagUrlBuilderFingerprint : Fingerprint(
    returnType = "Ljava/lang/String;",
    strings = listOf("Exception while fetching ad Tag URL"),
)

internal object CleverTapQueueFlushFingerprint : Fingerprint(
    returnType = "V",
    strings = listOf("Starting queue flush to CleverTap servers"),
)

internal object CleverTapSendQueueFingerprint : Fingerprint(
    returnType = "Z",
    strings = listOf("CleverTap Id not finalized, unable to send queue"),
)

internal object AppsFlyerTrackParamsFingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Ljava/util/HashMap;"),
    strings = listOf("LoggedInMedium", "SubscribedPackSKU"),
)
