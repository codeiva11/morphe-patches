package app.morphe.patches.youtube.misc.updater

import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch
import app.morphe.patches.youtube.misc.extension.sharedExtensionPatch
import app.morphe.patches.youtube.shared.Constants.COMPATIBILITY_YOUTUBE
import app.morphe.patches.youtube.shared.YouTubeActivityOnCreateFingerprint

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = YouTubeActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer YouTube releases on GitHub and silently pre-downloads them for instant installation.",
    // YouTube's main activity onCreate has p0 = v26 (Morphe-AutoBuilds run #136
    // log: "Invalid register: v26") — the 4-bit invoke-static {p0, v0} is
    // rejected and the hook lands half-applied (const-string only, no call
    // site), while the patcher still logs "Applied". Copy the Context into
    // the low register v1 first with move-object/16.
    useWideContextMove = true,
) {
    compatibleWith(COMPATIBILITY_YOUTUBE)
}
