package app.revanced.patches.reddit.customclients.sync.syncforreddit.fix.gallery

import app.revanced.com.android.tools.smali.dexlib2.mutable.MutableMethod
import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.patch.PatchException
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.reddit.customclients.sync.syncforreddit.extension.sharedExtensionPatch
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.instruction.FiveRegisterInstruction
import com.android.tools.smali.dexlib2.iface.instruction.OneRegisterInstruction

private const val EXTENSION_CLASS_DESCRIPTOR = "Lapp/revanced/extension/syncforreddit/FixGalleryPatch;"
private const val UNWRAP_POST_LISTING_METHOD_DESCRIPTOR = "$EXTENSION_CLASS_DESCRIPTOR->unwrapPostListing(Ljava/lang/String;)Ljava/lang/String;"

@Suppress("unused")
val fixGalleriesPatch = bytecodePatch(
    name = "Fix galleries",
    description = "Fixes loading image galleries.",
) {
    dependsOn(sharedExtensionPatch)

    compatibleWith(
        "com.laurencedawson.reddit_sync",
        "com.laurencedawson.reddit_sync.pro",
        "com.laurencedawson.reddit_sync.dev",
    )

    apply {
        val galleryUrlMethod = galleryUrlMethodMatch.method

        // 1. Rewrite the request URL before every return.
        galleryUrlMethod.apply {
            val returns = implementation!!.instructions.withIndex()
                .filter { it.value.opcode == Opcode.RETURN_OBJECT }.map { it.index }.reversed()
            if (returns.isEmpty()) throw PatchException("No return-object in gallery URL builder")
            returns.forEach { index ->
                val register = getInstruction<OneRegisterInstruction>(index).registerA
                addInstructions(
                    index,
                    """
                        invoke-static { v$register }, $EXTENSION_CLASS_DESCRIPTOR->rewriteGalleryUrl(Ljava/lang/String;)Ljava/lang/String;
                        move-result-object v$register
                    """,
                )
            }
        }

        // Insert `body = unwrapPostListing(body)` right after `new String(bytes)` at [index].
        fun unwrapAfter(method: MutableMethod, index: Int) {
            val register = method.getInstruction<FiveRegisterInstruction>(index).registerC
            method.addInstructions(
                index + 1,
                """
                    invoke-static { v$register }, $UNWRAP_POST_LISTING_METHOD_DESCRIPTOR
                    move-result-object v$register
                """,
            )
        }

        // 2. Unwrap the [post, comments] array in the parser.
        unwrapAfter(galleryParseMethodMatch.method, galleryParseMethodMatch[0])

        // 3. MultiImageActivity.onDestroy rewrites the cached gallery response to store the last viewed
        //    position; it does `new JSONObject(new String(entry.data))`, which needs the unwrapped object.
        val galleryActivityOnDestroyMethodMatch = getGalleryActivityOnDestroyMethodMatch(galleryUrlMethod)
        unwrapAfter(galleryActivityOnDestroyMethodMatch.method, galleryActivityOnDestroyMethodMatch[1])
    }
}
