package app.morphe.patches.sonyliv.shared

import app.morphe.patcher.Fingerprint

// SplashActivity has noHistory="true" and inherits onCreate from CommonSplashActivity;
// HomeActivity stays live on screen for overlay prompts and Install Update dialogs.
internal const val SONYLIV_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/sonyliv/ui/home/HomeActivity;"

internal object SonyLivActivityOnCreateFingerprint : Fingerprint(
    definingClass = SONYLIV_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
