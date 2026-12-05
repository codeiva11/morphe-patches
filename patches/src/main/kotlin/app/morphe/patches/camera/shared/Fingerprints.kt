package app.morphe.patches.camera.shared

import app.morphe.patcher.Fingerprint

internal const val CAMERA_MAIN_ACTIVITY_CLASS_TYPE = "Lcom/google/android/apps/camera/activity/main/CameraActivity;"

internal object CameraActivityOnCreateFingerprint : Fingerprint(
    definingClass = CAMERA_MAIN_ACTIVITY_CLASS_TYPE,
    name = "onCreate",
    returnType = "V",
    parameters = listOf("Landroid/os/Bundle;"),
)
