/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstartv.spoof

import app.morphe.patcher.Fingerprint

internal object CommonHeaderInterceptorFingerprint : Fingerprint(
    returnType = "Lokhttp3/Response;",
    parameters = listOf("Lokhttp3/Interceptor\$Chain;"),
    strings = listOf("X-HS-Client", "X-HS-Platform", "X-HS-App"),
)

internal object UserAgentInterceptorFingerprint : Fingerprint(
    returnType = "Lokhttp3/Response;",
    parameters = listOf("Lokhttp3/Interceptor\$Chain;"),
    strings = listOf("User-Agent", " (Android/"),
)

internal object PlayerSettingsKeyListenerFingerprint : Fingerprint(
    name = "onKey",
    returnType = "Z",
    parameters = listOf("Landroid/view/View;", "I", "Landroid/view/KeyEvent;"),
    custom = { _, classDef ->
        classDef.fields.any { it.type == "Lcom/hotstar/widget/player/g\$a;" }
    },
)

internal object DetailCtaClickFingerprint : Fingerprint(
    name = "invoke",
    returnType = "Ljava/lang/Object;",
    parameters = listOf("Ljava/lang/Object;"),
    strings = listOf("button"),
    custom = { _, classDef ->
        classDef.fields.any { it.type == "Lcom/hotstar/page/detail/DetailPageViewModel;" }
    },
)

internal object DetailCtaBindFingerprint : Fingerprint(
    returnType = "V",
    strings = listOf("bffContentCTAButton"),
)
