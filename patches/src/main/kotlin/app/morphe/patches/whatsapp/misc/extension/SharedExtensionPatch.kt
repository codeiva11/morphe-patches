package app.morphe.patches.whatsapp.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.whatsapp.shared.WHATSAPP_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends WhatsApp with the shared extension, so that the in-app update checker
 * (GitHubReleaseChecker) is available and receives the application context
 * at the start of the main activity's onCreate.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(WHATSAPP_MAIN_ACTIVITY_CLASS_TYPE, true)
)
