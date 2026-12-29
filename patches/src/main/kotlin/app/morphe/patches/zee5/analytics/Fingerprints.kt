/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from vippium/brokenn-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.zee5.analytics

import app.morphe.patcher.Fingerprint

private const val CONTINUATION = "Lkotlin/coroutines/Continuation;"

private fun suspendCall(name: String, vararg parameters: String) = Fingerprint(
    definingClass = "Lcom/zee5/domain/analytics/AnalyticsTracker;",
    name = name,
    parameters = parameters.toList(),
    returnType = "Ljava/lang/Object;",
)

private fun call(name: String, vararg parameters: String) = Fingerprint(
    definingClass = "Lcom/zee5/framework/analytics/trackers/d;",
    name = name,
    parameters = parameters.toList(),
    returnType = "V",
)

internal val analyticsFingerprints = listOf(
    suspendCall("acceptEvent", "Lcom/zee5/domain/entities/analytics/a;", CONTINUATION),
    suspendCall("acceptProperty", "Lcom/zee5/domain/analytics/g;", CONTINUATION),
    suspendCall("trackEvent", "Ljava/lang/String;", "Ljava/util/Map;", CONTINUATION),
    suspendCall("logUserProfileEvent", "Ljava/util/Map;", CONTINUATION),
    call("reportStopPlayback"),
    call("trackAudioTrackChanged", "Lcom/zee/videoanalytics/models/c;"),
    call("trackBandwidth", "J"),
    call("trackBufferingEnded"),
    call("trackBufferingStarted"),
    call("trackCustomEvent", "Ljava/lang/String;", "Ljava/util/Map;"),
    call("trackDroppedFrames", "I"),
    call("trackError", "Ljava/lang/String;", "Ljava/lang/String;"),
    call("trackFirstFrameRendered", "J"),
    call("trackPaused"),
    call("trackPlaybackEnded"),
    call("trackPlaybackEnded", "Ljava/lang/String;"),
    call("trackPlaybackRequested", "Lcom/zee/videoanalytics/models/d;"),
    call("trackPlaybackStage", "Lcom/zee/videoanalytics/models/f;", "J"),
    call("trackPlayerMilestones", "Ljava/lang/String;"),
    call("trackPlaying"),
    call("trackSeekEnded", "JJ"),
    call("trackSeekStarted", "JJ"),
    call("trackUserWaitEnded", "Ljava/lang/String;"),
    call("trackUserWaitStarted", "Ljava/lang/String;"),
    call("trackVideoSizeChanged", "II"),
    call("trackVideoTrackChanged", "Lcom/zee/videoanalytics/models/h;"),
    call("trackAdBreakEnded"),
    call("trackAdBreakStarted", "Ljava/lang/String;"),
    call("trackAdBufferingEnded"),
    call("trackAdBufferingStarted"),
    call("trackAdClicked", "Ljava/lang/String;"),
    call("trackAdCompleted"),
    call("trackAdEnded"),
    call("trackAdError", "Ljava/lang/String;", "Ljava/lang/String;"),
    call("trackAdFirstFrameRendered"),
    call("trackAdLoaded", "Lcom/zee/videoanalytics/models/a;", "Ljava/util/Map;"),
    call("trackAdPaused"),
    call("trackAdProgress", "J"),
    call("trackAdQuartile", "I"),
    call("trackAdResumed"),
    call("trackAdSkipped"),
    call("trackAdStarted", "Lcom/zee/videoanalytics/models/a;"),
    call("onVideoTrackChanged", "Lcom/zee/videoanalytics/models/h;"),
    call("reportPlaybackEvent", "Ljava/lang/String;", "Ljava/util/Map;"),
)
