package app.revanced.patches.instagram.hide.explore

import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.replaceInstruction
import app.revanced.patcher.extensions.string
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.util.indexOfFirstInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

@Suppress("unused")
val hideExploreFeedPatch = bytecodePatch(
    name = "Hide explore feed",
    description = "Hides posts and reels from the explore/search page.",
    use = false,
) {
    compatibleWith("com.instagram.android")

    apply {
        exploreResponseJsonParserMethod.apply {
            // Newer versions compare the "sectional_items" key against a plain string constant.
            val sectionalItemsIndex = indexOfFirstInstruction { string == "sectional_items" }

            // Older versions (v435+) obtain the key through an obfuscated string lookup.
            val targetIndex = if (sectionalItemsIndex >= 0) sectionalItemsIndex else exploreResponseJsonParserMethodMatch[2]
            val targetStringRegister = getInstruction<OneRegisterInstruction>(targetIndex).registerA

            replaceInstruction(targetIndex, "const-string v$targetStringRegister, \"BOGUS\"")
        }
    }
}
