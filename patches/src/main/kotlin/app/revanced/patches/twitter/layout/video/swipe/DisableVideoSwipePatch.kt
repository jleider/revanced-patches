package app.revanced.patches.twitter.layout.video.swipe

import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.methodReference
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.twitter.misc.extension.sharedExtensionPatch
import app.revanced.patches.twitter.misc.settings.settingsPatch
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.RegisterRangeInstruction

private const val EXTENSION_CLASS_DESCRIPTOR = "Lapp/revanced/extension/twitter/patches/DisableVideoSwipePatch;"

@Suppress("unused")
val disableVideoSwipePatch = bytecodePatch(
    name = "Disable video swipe",
    description = "Adds an option to disable swiping to the next video in the full-screen video viewer.",
    use = false,
) {
    dependsOn(
        sharedExtensionPatch,
        settingsPatch,
    )

    compatibleWith(
        "com.twitter.android"(
            "12.46.1-prod.01",
            "12.50.0-prod.01",
        ),
    )

    apply {
        videoViewerPagerMethodMatch.let { match ->
            val pagerIndex = match[0]
            val pagerCall = match.method.getInstruction<RegisterRangeInstruction>(pagerIndex)

            // userScrollEnabled is the only boolean parameter.
            val userScrollEnabledRegister =
                pagerCall.startRegister + pagerCall.methodReference!!.parameterTypes.indexOf("Z")

            match.method.addInstructions(
                pagerIndex,
                """
                    invoke-static/range { v$userScrollEnabledRegister .. v$userScrollEnabledRegister }, $EXTENSION_CLASS_DESCRIPTOR->isUserScrollEnabled(Z)Z
                    move-result v$userScrollEnabledRegister
                """,
            )
        }

        autoAdvanceEnabledMethodMatch.let { match ->
            val getBooleanIndex = match[1]
            val defaultValueRegister =
                match.method.getInstruction<FiveRegisterInstruction>(getBooleanIndex).registerE

            // A value chosen in the viewer menu still takes precedence.
            match.method.addInstructions(
                getBooleanIndex,
                """
                    invoke-static { v$defaultValueRegister }, $EXTENSION_CLASS_DESCRIPTOR->isAutoAdvanceEnabledByDefault(Z)Z
                    move-result v$defaultValueRegister
                """,
            )
        }
    }
}
