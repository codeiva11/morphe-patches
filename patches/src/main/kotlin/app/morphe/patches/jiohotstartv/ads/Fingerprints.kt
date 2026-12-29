/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstartv.ads

import app.morphe.patcher.Fingerprint
import com.android.tools.smali.dexlib2.AccessFlags
import com.android.tools.smali.dexlib2.iface.instruction.ReferenceInstruction
import com.android.tools.smali.dexlib2.iface.reference.FieldReference

internal object AdMetadataConstructorFingerprint : Fingerprint(
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.CONSTRUCTOR),
    strings = listOf("ssaiTag", "perPodPositions"),
)

internal object WatchLiveAdsInitDataFingerprint : Fingerprint(
    definingClass = "Lcom/hotstar/ads/watch/WatchLiveAdsViewModel;",
    returnType = "V",
    strings = listOf("WatchLiveAdsViewModel", "Hs-Id"),
)

internal object WatchLiveAdsInitSgaiFingerprint : Fingerprint(
    definingClass = "Lcom/hotstar/ads/watch/WatchLiveAdsViewModel;",
    returnType = "V",
    strings = listOf("stream_ads_insertion:sgai", "SGAI_Prefetcher"),
)

internal object DisplayAdComposableFingerprint : Fingerprint(
    returnType = "V",
    accessFlags = listOf(AccessFlags.PUBLIC, AccessFlags.STATIC, AccessFlags.FINAL),
    strings = listOf("DisplayAd"),
)

internal object SgaiPrefetcherGetAdFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    strings = listOf("SGAI_Prefetcher", "getAd: "),
)

internal object LiveAdsManagerProcessFingerprint : Fingerprint(
    returnType = "Ljava/lang/Object;",
    strings = listOf("LiveAdsManager", "Removed stale ad at %d"),
)

internal object AdCuePointsConverterFingerprint : Fingerprint(
    strings = listOf("getCuePointsList(...)"),
)

internal object PauseAdStateChangeFingerprint : Fingerprint(
    definingClass = "Lcom/hotstar/page/watch/player/PauseAdManager;",
    returnType = "V",
    parameters = listOf("Z"),
    custom = { method, _ ->
        method.implementation?.instructions?.any { insn ->
            val ref = (insn as? ReferenceInstruction)?.reference as? FieldReference
            ref?.definingClass == "Lcom/hotstar/page/watch/player/binge/BingeState;"
        } == true
    },
)
