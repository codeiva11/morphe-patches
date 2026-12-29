/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5tv.shared

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.StringComparisonType
import app.morphe.patcher.methodCall
import app.morphe.patcher.string
import com.android.tools.smali.dexlib2.AccessFlags

private object AnalyticEventToStringFingerprint : Fingerprint(
    name = "toString",
    returnType = "Ljava/lang/String;",
    filters = listOf(
        string("AnalyticEvent(event=", StringComparisonType.STARTS_WITH),
    ),
)

private object AnalyticsInitMixpanelFingerprint : Fingerprint(
    name = "initMixpanel",
    isStatic = false,
    returnType = "V",
    parameters = listOf(),
    filters = listOf(
        methodCall(name = "initMixpanelApi"),
    ),
)

internal object AnalyticsTrackEventFingerprint : Fingerprint(
    classFingerprint = AnalyticsInitMixpanelFingerprint,
    isStatic = false,
    returnType = "V",
    parameters = { listOf(AnalyticEventToStringFingerprint.originalClassDef.type) },
)

private object CleverTapEventsClassFingerprint : Fingerprint(
    filters = listOf(
        string("CleverTapEvents"),
        string("CleverTap AccountId: "),
    ),
)

internal object CleverTapInitFingerprint : Fingerprint(
    classFingerprint = CleverTapEventsClassFingerprint,
    name = "initCleverTap",
    isStatic = false,
    returnType = "V",
    parameters = listOf(),
)

private object FirebaseEventsClassFingerprint : Fingerprint(
    filters = listOf(
        string("FirebaseEvents"),
        string("Skipping event as it's in the ignored list", StringComparisonType.STARTS_WITH),
    ),
)

internal object FirebaseInitFingerprint : Fingerprint(
    classFingerprint = FirebaseEventsClassFingerprint,
    name = "<init>",
    returnType = "V",
    custom = { method, _ ->
        method.parameterTypes.size == 4 &&
            method.parameterTypes[0].toString() == "Lcom/google/firebase/analytics/FirebaseAnalytics;"
    },
)

internal object MediaSourceFactoryFingerprint : Fingerprint(
    name = "mediaSourceFactory",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    filters = listOf(
        methodCall(name = "setLocalAdInsertionComponents"),
        methodCall(name = "setServerSideAdInsertionMediaSourceFactory"),
    ),
)

internal object CheckMarkerFingerprint : Fingerprint(
    isStatic = true,
    returnType = "V",
    filters = listOf(
        string("Zee5PlayBackCM"),
        methodCall(name = "isEndCredits"),
        string("markerFound:", StringComparisonType.STARTS_WITH),
    ),
    custom = { method, _ ->
        method.parameterTypes.size == 3 &&
            method.parameterTypes[1].toString() == "J" &&
            method.parameterTypes[2].toString() == "J"
    },
)
