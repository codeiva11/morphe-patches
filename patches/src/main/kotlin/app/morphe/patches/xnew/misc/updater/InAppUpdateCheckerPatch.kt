package app.morphe.patches.xnew.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.xnew.misc.extension.sharedExtensionPatch
import app.morphe.patches.xnew.shared.XActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = XActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer X releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    // X's main activity onCreate has p0 = v18 in v12.48.1 (Morphe-AutoBuilds run
    // #136 log: "Invalid register: v18") — the 12.46.1 build was fine, so the
    // version bump itself broke the hook: the 4-bit invoke-static {p0, v0} is
    // rejected and the hook lands half-applied while the patcher still logs
    // "Applied". Copy the Context into the low register v1 first.
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "com.twitter.android",
            name = "X",
            formFactor = null,
        )
    )
}
