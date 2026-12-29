package app.morphe.patches.camera.misc.updater

import app.morphe.patcher.patch.Compatibility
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
    // CameraActivity.onCreate register count is not verified from a build yet
    // (no updater patch in bundle 2.3.0), so the narrow invoke could silently
    // fail the same way (X-new: 12.46.1 fine, 12.48.1 broken at v18, patcher
    // still logs "Applied"). The wide move is safe at method entry.
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "com.google.android.GoogleCamera",
            name = "Pixel Camera",
            formFactor = null,
        )
    )
}
