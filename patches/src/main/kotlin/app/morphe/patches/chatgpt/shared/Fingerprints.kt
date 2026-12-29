package app.morphe.patches.chatgpt.shared

import app.morphe.patcher.Fingerprint

internal const val CHATGPT_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/openai/chatgpt/MainActivity;"

internal object ChatGptActivityOnCreateFingerprint : Fingerprint(
    definingClass = CHATGPT_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
