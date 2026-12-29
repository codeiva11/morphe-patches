/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.sonyliv.layout.upsell

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags

private const val CT_NATIVE_DISPLAY_REPO =
    "Lcom/sonyliv/data/clevertap/CtNativeDisplayRepositoryImpl;"

internal object GetCTListRowDataFingerprint : Fingerprint(
    name = "getCTListRowData",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "Lcom/sonyliv/domain/clevertap/model/CTListRowModel;",
    parameters = listOf("Ljava/lang/String;"),
    definingClass = CT_NATIVE_DISPLAY_REPO,
)

internal object GetCTBannerRowDataFingerprint : Fingerprint(
    name = "getCTRowData",
    accessFlags = listOf(AccessFlags.PUBLIC),
    returnType = "Lcom/sonyliv/domain/clevertap/model/CTBannerCardRowModel;",
    parameters = listOf("Ljava/lang/String;"),
    definingClass = CT_NATIVE_DISPLAY_REPO,
)

internal object GetCTBannerDataV2Fingerprint : Fingerprint(
    returnType = "Lew/a;",
    parameters = listOf("Ljava/lang/String;"),
    strings = listOf("img_url_tv", "dplink"),
)

internal object PopulateCTListTrayV2Fingerprint : Fingerprint(
    returnType = "V",
    parameters = listOf("Lew/c;", "Z"),
)
