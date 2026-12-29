package app.morphe.patches.zee5tv.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.zee5tv.shared.ZEE5_TV_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends ZEE5 Android TV with the shared extension so GitHubReleaseChecker receives
 * the live home activity context on startup.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(ZEE5_TV_MAIN_ACTIVITY_CLASS_TYPE, true)
)
