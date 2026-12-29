package app.morphe.patches.zee5tv.shared

import app.morphe.patcher.Fingerprint

// AppStartActivity hands off to HomeActivity, which stays mounted for TV prompts.
internal const val ZEE5_TV_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/zee5/androidtv/home/presentation/HomeActivity;"

internal object Zee5TvActivityOnCreateFingerprint : Fingerprint(
    definingClass = ZEE5_TV_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
