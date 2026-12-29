package app.morphe.patches.primevideotv.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.primevideotv.misc.extension.sharedExtensionPatch
import app.morphe.patches.primevideotv.shared.PrimeVideoTvActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = PrimeVideoTvActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer Prime Video Android TV releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    useWideContextMove = true,
    appPrefix = "prime-video-tv",
) {
    compatibleWith(
        Compatibility(
            packageName = "com.amazon.amazonvideo.livingroom",
            name = "Prime Video Android TV",
            formFactor = null,
        ),
        Compatibility(
            packageName = "com.amazon.amazonvideo.livingroom.mod",
            name = "Prime Video Android TV",
            formFactor = null,
        ),
    )
}
