package app.morphe.patches.jiohotstartv.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.jiohotstartv.shared.JIOHOTSTAR_TV_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends JioHotstar Android TV with the shared extension so GitHubReleaseChecker
 * receives the main activity context on startup.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(JIOHOTSTAR_TV_MAIN_ACTIVITY_CLASS_TYPE, true)
)
