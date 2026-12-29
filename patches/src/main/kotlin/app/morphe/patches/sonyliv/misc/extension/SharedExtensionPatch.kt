package app.morphe.patches.sonyliv.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.sonyliv.shared.SONYLIV_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends SonyLIV with the shared extension, so that the in-app update checker
 * (GitHubReleaseChecker) is available and receives the application context
 * at the start of the home activity's onCreate.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(SONYLIV_MAIN_ACTIVITY_CLASS_TYPE, true)
)
