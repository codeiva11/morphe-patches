package app.morphe.patches.jiohotstar.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.jiohotstar.shared.JIOHOTSTAR_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends JioHotstar with the shared extension, so that the in-app update checker
 * (GitHubReleaseChecker) is available and receives the application context
 * at the start of the main activity's onCreate.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(JIOHOTSTAR_MAIN_ACTIVITY_CLASS_TYPE, true)
)
