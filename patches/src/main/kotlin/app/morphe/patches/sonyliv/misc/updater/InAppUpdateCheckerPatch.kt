package app.morphe.patches.sonyliv.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch
import app.morphe.patches.sonyliv.misc.extension.sharedExtensionPatch
import app.morphe.patches.sonyliv.shared.SonyLivActivityOnCreateFingerprint

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = SonyLivActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer SonyLIV releases on GitHub and silently pre-downloads them for instant installation.",
    default = true,
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "com.sonyliv",
            name = "SonyLIV",
            formFactor = FormFactor.TV,
        )
    )
}
