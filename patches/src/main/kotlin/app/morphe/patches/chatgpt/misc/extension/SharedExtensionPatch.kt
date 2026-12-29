package app.morphe.patches.chatgpt.misc.extension

import app.morphe.patches.all.misc.extension.activityOnCreateExtensionHook
import app.morphe.patches.all.misc.extension.sharedExtensionPatch
import app.morphe.patches.chatgpt.shared.CHATGPT_MAIN_ACTIVITY_CLASS_TYPE

/**
 * Extends ChatGPT with the shared extension, so that the in-app update checker
 * (GitHubReleaseChecker) is available and receives the application context
 * at the start of the main activity's onCreate.
 */
val sharedExtensionPatch = sharedExtensionPatch(
    activityOnCreateExtensionHook(CHATGPT_MAIN_ACTIVITY_CLASS_TYPE, true)
)
