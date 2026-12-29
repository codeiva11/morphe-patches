package app.morphe.patches.jiohotstar.shared

import app.morphe.patcher.Fingerprint

internal const val JIOHOTSTAR_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/hotstar/MainActivity;"

internal object JioHotstarActivityOnCreateFingerprint : Fingerprint(
    definingClass = JIOHOTSTAR_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
