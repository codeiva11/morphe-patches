package app.morphe.patches.camera.misc.updater

import app.morphe.patches.camera.misc.extension.sharedExtensionPatch
import app.morphe.patches.camera.shared.CameraActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = CameraActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer Pixel Camera releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
)
