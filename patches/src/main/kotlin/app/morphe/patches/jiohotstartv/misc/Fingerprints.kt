/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstartv.misc

import app.morphe.patcher.Fingerprint
import app.morphe.patcher.methodCall

internal object SplashSoundPlayFingerprint : Fingerprint(
    returnType = "V",
    filters = listOf(
        methodCall(
            definingClass = "Landroid/media/SoundPool;",
            name = "play",
        ),
    ),
    custom = { _, classDef ->
        classDef.type.startsWith("Lcom/hotstar/feature/splash/")
    },
)

internal object SplashLogoSetSpeedFingerprint : Fingerprint(
    definingClass = "Lcom/hotstar/feature/splash/SplashFragment;",
    filters = listOf(
        methodCall(
            definingClass = "Lcom/airbnb/lottie/LottieAnimationView;",
            name = "setSpeed",
        ),
    ),
)
