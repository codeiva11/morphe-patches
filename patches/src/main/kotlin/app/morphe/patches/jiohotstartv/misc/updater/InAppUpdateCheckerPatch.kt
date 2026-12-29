package app.morphe.patches.jiohotstartv.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.jiohotstartv.misc.extension.sharedExtensionPatch
import app.morphe.patches.jiohotstartv.shared.JioHotstarTvActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = JioHotstarTvActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker (Android TV)",
    description = "Checks for newer JioHotstar Android TV releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    useWideContextMove = true,
    appPrefix = "jiohotstar-tv",
) {
    compatibleWith(
        Compatibility(
            packageName = "in.startv.hotstar",
            name = "JioHotstar",
            formFactor = null,
        ),
        Compatibility(
            packageName = "in.startv.hotstar.tv.morphe",
            name = "JioHotstar",
            formFactor = null,
        ),
        Compatibility(
            packageName = "in.startv.hotstar.morphe",
            name = "JioHotstar",
            formFactor = null,
        ),
    )
}
