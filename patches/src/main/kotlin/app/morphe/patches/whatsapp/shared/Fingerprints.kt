package app.morphe.patches.whatsapp.shared

import app.morphe.patcher.Fingerprint

internal const val WHATSAPP_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/whatsapp/Main;"

internal object WhatsAppActivityOnCreateFingerprint : Fingerprint(
    definingClass = WHATSAPP_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
