package app.morphe.patches.jiohotstar.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patcher.patch.FormFactor
import app.morphe.patches.jiohotstar.misc.extension.sharedExtensionPatch
import app.morphe.patches.jiohotstar.shared.JioHotstarActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = JioHotstarActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer JioHotstar releases on GitHub and silently pre-downloads them for instant installation.",
    default = true,
    useWideContextMove = true,
    appPrefix = "jiohotstar",
) {
    compatibleWith(
        Compatibility(
            packageName = "in.startv.hotstar",
            name = "JioHotstar",
            formFactor = FormFactor.MOBILE,
        ),
        Compatibility(
            packageName = "in.startv.hotstar.morphe",
            name = "JioHotstar",
            formFactor = FormFactor.MOBILE,
        ),
    )
}
