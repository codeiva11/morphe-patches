package app.morphe.patches.zee5.shared

import app.morphe.patcher.Fingerprint

internal const val ZEE5_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/zee5/MainActivity;"

internal object Zee5ActivityOnCreateFingerprint : Fingerprint(
    definingClass = ZEE5_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
