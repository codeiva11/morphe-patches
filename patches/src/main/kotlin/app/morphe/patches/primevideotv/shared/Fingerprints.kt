package app.morphe.patches.primevideotv.shared

import app.morphe.patcher.Fingerprint

// IgnitionActivity alias resolves to MainActivity.
internal const val PRIME_VIDEO_TV_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/amazon/ignitionshared/MainActivity;"

internal object PrimeVideoTvActivityOnCreateFingerprint : Fingerprint(
    definingClass = PRIME_VIDEO_TV_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
