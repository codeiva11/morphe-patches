package app.morphe.patches.protonmail.misc.updater

import app.morphe.patcher.patch.Compatibility
import app.morphe.patches.protonmail.misc.extension.sharedExtensionPatch
import app.morphe.patches.protonmail.shared.ProtonMailActivityOnCreateFingerprint
import app.morphe.patches.shared.misc.updater.inAppUpdateCheckerPatch

@Suppress("unused")
val inAppUpdateCheckerPatch = inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint = ProtonMailActivityOnCreateFingerprint,
    extensionPatch = sharedExtensionPatch,
    name = "Enable in-app update checker",
    description = "Checks for newer Proton Mail releases on GitHub and silently pre-downloads them for instant installation.",
    default = false,
    // Proton Mail's MainActivity.onCreate has 19 registers, so p0 is v17 and
    // the 4-bit invoke-static {p0, v0} is rejected ("Invalid register: v17.
    // Must be between v0 and v15, inclusive.") — the hook landed half-applied
    // (only the const-string survived, no call site). Copy the Context into
    // the low register v1 first with move-object/16.
    useWideContextMove = true,
) {
    compatibleWith(
        Compatibility(
            packageName = "ch.protonmail.android",
            name = "Proton Mail",
            formFactor = null,
        )
    )
}
