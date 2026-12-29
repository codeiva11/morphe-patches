package app.morphe.patches.whatsapp.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch
import app.morphe.patches.whatsapp.misc.extension.sharedExtensionPatch
import app.morphe.patches.whatsapp.shared.WhatsAppActivityOnCreateFingerprint

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = WhatsAppActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer WhatsApp releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "com.whatsapp",
            name = "WhatsApp",
            formFactor = null,
        )
    )
}
