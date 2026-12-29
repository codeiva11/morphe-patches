package app.morphe.patches.zee5.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch
import app.morphe.patches.zee5.misc.extension.sharedExtensionPatch
import app.morphe.patches.zee5.shared.Zee5ActivityOnCreateFingerprint

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = Zee5ActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer ZEE5 releases on GitHub and silently pre-downloads them for instant installation.",
    default = true,
    // com.zee5.MainActivity.onCreate has >16 registers (p0=v19 in 39.64.5).
    useWideContextMove = true,
    appPrefix = "zee5",
) {
    compatibleWith(
        Compatibility(
            packageName = "com.graymatrix.did",
            name = "ZEE5",
            formFactor = FormFactor.MOBILE,
        )
    )
}
