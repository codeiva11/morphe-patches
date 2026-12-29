package app.morphe.patches.jiohotstartv.shared

import app.morphe.patcher.Fingerprint

internal const val JIOHOTSTAR_TV_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/hotstar/MainActivity;"

internal object JioHotstarTvActivityOnCreateFingerprint : Fingerprint(
    definingClass = JIOHOTSTAR_TV_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
