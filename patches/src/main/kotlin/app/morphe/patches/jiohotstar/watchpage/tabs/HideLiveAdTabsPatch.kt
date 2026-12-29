/*
 * Copyright 2026 Morphe.
 * https://github.com/MorpheApp/morphe-patches
 *
 * Portions adapted from WZSE/aapam-patches (GPL-3.0).
 * See the included NOTICE file for GPLv3 Section 7 terms that apply to this code.
 */

package app.morphe.patches.jiohotstar.watchpage.tabs

import app.morphe.patcher.extensions.InstructionExtensions.addInstructions
import app.morphe.patcher.patch.mutableClassDefBy
import app.morphe.patcher.patch.patch
import app.morphe.patcher.util.p0Register
import app.morphe.patches.jiohotstar.shared.Constants.COMPATIBILITY_JIOHOTSTAR_LIVE_EXTRAS
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction11x
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction35c
import com.android.tools.smali.dexlib2.builder.instruction.BuilderInstruction3rc
import com.android.tools.smali.dexlib2.immutable.reference.ImmutableMethodReference

private const val ADAPTIVE_TAB_CONTAINER =
    "Lcom/hotstar/bff/models/widget/BffAdaptiveTabContainerWidget;"
private const val TAB_FILTER_HELPER =
    "Lapp/aapam/extension/hotstarmobile/LiveAdTabFilter;"

@Suppress("unused")
val hideMobileLiveAdTabsPatch = patch(
    name = "Hide live ad tabs",
    description = "Hides sponsored tabs and buttons (like Order Food and Shop) during live matches.",
    default = false,
) {
    compatibleWith(COMPATIBILITY_JIOHOTSTAR_LIVE_EXTRAS)
    extendWith("extensions/jiohotstar-tv.mpe")

    execute {
        val container = mutableClassDefBy(ADAPTIVE_TAB_CONTAINER)
        val ctor = container.methods.firstOrNull {
            it.name == "<init>" &&
                it.parameterTypes == listOf(
                    "Lcom/hotstar/bff/models/widget/BffWidgetCommons;",
                    "Ljava/util/List;",
                    "Ljava/util/List;",
                    "Ljava/util/List;",
                    "Ljava/util/ArrayList;",
                )
        } ?: error("Constructor not found in $ADAPTIVE_TAB_CONTAINER")

        val p0 = ctor.p0Register
        val filterListRef = ImmutableMethodReference(
            TAB_FILTER_HELPER,
            "filterTabs",
            listOf("Ljava/util/List;"),
            "Ljava/util/List;",
        )
        val filterArrayListRef = ImmutableMethodReference(
            TAB_FILTER_HELPER,
            "filterTabsArrayList",
            listOf("Ljava/util/ArrayList;"),
            "Ljava/util/ArrayList;",
        )
        fun invokeStaticSingle(reg: Int, ref: ImmutableMethodReference) = if (reg < 16) {
            BuilderInstruction35c(Opcode.INVOKE_STATIC, 1, reg, 0, 0, 0, 0, ref)
        } else {
            BuilderInstruction3rc(Opcode.INVOKE_STATIC_RANGE, reg, 1, ref)
        }

        ctor.addInstructions(
            0,
            listOf(
                invokeStaticSingle(p0 + 2, filterListRef),
                BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, p0 + 2),
                invokeStaticSingle(p0 + 3, filterListRef),
                BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, p0 + 3),
                invokeStaticSingle(p0 + 4, filterListRef),
                BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, p0 + 4),
                invokeStaticSingle(p0 + 5, filterArrayListRef),
                BuilderInstruction11x(Opcode.MOVE_RESULT_OBJECT, p0 + 5),
            ),
        )
    }
}
