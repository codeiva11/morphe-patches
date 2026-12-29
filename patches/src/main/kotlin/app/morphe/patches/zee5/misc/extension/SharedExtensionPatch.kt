package app.morphe.patches.zee5.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.zee5.shared.ZEE5_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends ZEE5 Mobile with the shared extension so GitHubReleaseChecker receives
 * the live main activity context on startup.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(ZEE5_MAIN_ACTIVITY_CLASS_TYPE, true)
)
