package app.morphe.patches.shared.misc.updater

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.BytecodePatchBuilder
import app.morphe.patcher.patch.Patch
import app.morphe.patcher.patch.bytecodePatch
import app.morphe.patcher.patch.patch
import app.morphe.patcher.patch.resourcePatch
import app.morphe.patcher.patch.resourceXml
import app.morphe.patcher.patch.stringOption

internal fun inAppUpdateCheckerResourcePatch() = resourcePatch {
    execute {
        val manifestFile = get("AndroidManifest.xml")
        val manifestContent = manifestFile.readText()
        var updated = manifestContent
        val permTag = "<uses-permission android:name=\"android.permission.REQUEST_INSTALL_PACKAGES\"/>"
        if (!updated.contains(permTag)) {
            updated = updated.replace("<application", "$permTag\n    <application")
        }
        // Background silent downloads (JobScheduler, survives reboot):
        // the persisted periodic job needs RECEIVE_BOOT_COMPLETED, and the
        // UpdateCheckJobService must be declared in the manifest, or the
        // system refuses to run the job. Both are added idempotently.
        val bootPermTag = "<uses-permission android:name=\"android.permission.RECEIVE_BOOT_COMPLETED\"/>"
        if (!updated.contains(bootPermTag)) {
            updated = updated.replace("<application", "$bootPermTag\n    <application")
        }
        // Overlay popup over the home screen / any app (UpdateOverlayPopup):
        // the popup needs "Display over other apps", i.e. SYSTEM_ALERT_WINDOW.
        // Declaring it only lists the permission; the user still grants it
        // once in Settings (the onCreate hook prompts for it). Without the
        // grant the popup can only appear when the app is opened.
        val overlayPermTag = "<uses-permission android:name=\"android.permission.SYSTEM_ALERT_WINDOW\"/>"
        if (!updated.contains(overlayPermTag)) {
            updated = updated.replace("<application", "$overlayPermTag\n    <application")
        }
        val serviceTag = "<service android:name=\"app.morphe.extension.shared.updater.UpdateCheckJobService\" android:permission=\"android.permission.BIND_JOB_SERVICE\" android:exported=\"false\" />"
        if (!updated.contains("UpdateCheckJobService")) {
            updated = updated.replace("</application>", "        $serviceTag\n    </application>")
        }
        if (updated != manifestContent) {
            manifestFile.writeText(updated)
        }
    }
}

private fun inAppUpdateCheckerManifestPatch(appPrefix: String? = null) = patch {
    finalize {
        // Register MorpheUpdateFileProvider and optional APP_PREFIX metadata after
        // Clone app / MicroG finalize so the authority always matches the final
        // runtime package name.
        resourceXml("AndroidManifest.xml").use { manifest ->
            val pkg = manifest.root.attribute("package") ?: return@use
            val application = manifest.elements("application").firstOrNull() ?: return@use
            val providerName = "app.morphe.extension.shared.updater.MorpheUpdateFileProvider"
            val authority = "$pkg.morphe.updater.provider"
            val existing = manifest.elements("provider").firstOrNull {
                it.attribute("android:name") == providerName
            }
            if (existing != null) {
                existing.setAttribute("android:authorities", authority)
            } else {
                application.appendChild("provider") {
                    setAttribute("android:name", providerName)
                    setAttribute("android:authorities", authority)
                    setAttribute("android:exported", "false")
                    setAttribute("android:grantUriPermissions", "true")
                }
            }
            if (!appPrefix.isNullOrBlank()) {
                val metaName = "app.morphe.updater.APP_PREFIX"
                val existingMeta = manifest.elements("meta-data").firstOrNull {
                    it.attribute("android:name") == metaName
                }
                if (existingMeta != null) {
                    existingMeta.setAttribute("android:value", appPrefix)
                } else {
                    application.appendChild("meta-data") {
                        setAttribute("android:name", metaName)
                        setAttribute("android:value", appPrefix)
                    }
                }
            }
        }
    }
}

fun inAppUpdateCheckerPatch(
    mainActivityOnCreateFingerprint: Fingerprint,
    extensionPatch: Patch,
    name: String = "Enable in-app update checker",
    description: String = "Checks for newer releases on GitHub and silently pre-downloads them for instant installation.",
    default: Boolean = true,
    // Set to true when the target onCreate has more than 16 registers, so p0
    // is v16 or higher and the 4-bit invoke-static {p0, v0} form cannot
    // reference it: the patcher rejects it with "Invalid register: v17.
    // Must be between v0 and v15, inclusive." and the hook lands
    // half-applied (only the const-string survives, no call site).
    // With this flag the Context is first copied into v1 with the 16-bit
    // move-object/16, and the invoke uses only low registers ({v1, v0}).
    // v1 is a scratch local at method entry, the same pattern the existing
    // const-string v0 already relies on. Default false keeps the other
    // apps' injected bytecode unchanged.
    useWideContextMove: Boolean = false,
    appPrefix: String? = null,
    block: BytecodePatchBuilder.() -> Unit = {},
) = bytecodePatch(
    name = name,
    description = description,
    default = default,
) {
    block()

    dependsOn(inAppUpdateCheckerResourcePatch())
    dependsOn(inAppUpdateCheckerManifestPatch(appPrefix))
    dependsOn(extensionPatch)

    val releaseApiUrl = stringOption(
        key = "releaseApiUrl",
        default = "https://api.github.com/repos/codeiva11/Morphe-AutoBuilds/releases/tags/latest",
        title = "GitHub Release API URL",
        description = "Endpoint to check for the latest patched APK release.",
        required = true,
    )

    execute {
        val targetUrl = releaseApiUrl.value ?: releaseApiUrl.default ?: "https://api.github.com/repos/codeiva11/Morphe-AutoBuilds/releases/tags/latest"
        // The 4-bit invoke-static form only supports registers v0-v15. When
        // the target method has >16 registers, p0 itself is >= v16 (Proton
        // Mail: p0 is v17) and the invoke is rejected, so copy the Context
        // into the low scratch register v1 first with move-object/16.
        val checkUpdateInstructions = if (useWideContextMove) {
            """
                const-string v0, "$targetUrl"
                move-object/16 v1, p0
                invoke-static {v1, v0}, Lapp/morphe/extension/shared/updater/GitHubReleaseChecker;->checkUpdateOnStartup(Landroid/content/Context;Ljava/lang/String;)V
            """.trimIndent()
        } else {
            """
                const-string v0, "$targetUrl"
                invoke-static {p0, v0}, Lapp/morphe/extension/shared/updater/GitHubReleaseChecker;->checkUpdateOnStartup(Landroid/content/Context;Ljava/lang/String;)V
            """.trimIndent()
        }
        mainActivityOnCreateFingerprint.method.addInstructions(
            0,
            checkUpdateInstructions,
        )
    }
}
