package app.morphe.patches.primevideotv.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.primevideotv.shared.PRIME_VIDEO_TV_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends Prime Video Android TV with the shared extension so GitHubReleaseChecker
 * receives the main activity context on startup.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(PRIME_VIDEO_TV_MAIN_ACTIVITY_CLASS_TYPE, true)
)
