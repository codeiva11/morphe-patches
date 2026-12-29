package app.morphe.patches.chatgpt.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.chatgpt.misc.extension.sharedExtensionPatch
import app.morphe.patches.chatgpt.shared.ChatGptActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = ChatGptActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer ChatGPT releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "com.openai.chatgpt",
            name = "ChatGPT",
            formFactor = null,
        )
    )
}
