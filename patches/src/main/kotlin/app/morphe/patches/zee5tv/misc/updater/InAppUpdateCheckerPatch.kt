package app.morphe.patches.zee5tv.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch
import app.morphe.patches.zee5tv.misc.extension.sharedExtensionPatch
import app.morphe.patches.zee5tv.shared.Zee5TvActivityOnCreateFingerprint

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = Zee5TvActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker (Android TV)",
    description = "Checks for newer ZEE5 Android TV releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    useWideContextMove = false,
    appPrefix = "zee5-tv",
) {
    compatibleWith(
        Compatibility(
            packageName = "com.graymatrix.did",
            name = "ZEE5 Android TV",
            formFactor = FormFactor.TV,
        )
    )
}
