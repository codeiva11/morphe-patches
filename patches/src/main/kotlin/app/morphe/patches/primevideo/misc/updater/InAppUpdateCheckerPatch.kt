package app.morphe.patches.primevideo.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.primevideo.misc.extension.sharedExtensionPatch
import app.morphe.patches.primevideo.shared.PrimeVideoActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = PrimeVideoActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer Prime Video releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    // Preventive: the hook works today with the narrow invoke, but a version
    // bump can push onCreate past 16 registers and silently kill it (X-new
    // proved it: 12.46.1 fine, 12.48.1 broken, patcher still logs "Applied").
    // The wide move is safe at method entry, so use it before it breaks.
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "com.amazon.avod.thirdpartyclient",
            name = "Prime Video",
            formFactor = null,
        )
    )
}
