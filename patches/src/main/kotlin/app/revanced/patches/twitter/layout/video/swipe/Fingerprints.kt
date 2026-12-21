package app.revanced.patches.twitter.layout.video.swipe

import app.revanced.patcher.after
import app.revanced.patcher.allOf
import app.revanced.patcher.composingFirstMethod
import app.revanced.patcher.definingClass
import app.revanced.patcher.instructions
import app.revanced.patcher.invoke
import app.revanced.patcher.method
import app.revanced.patcher.patch.BytecodePatchContext
import com.android.tools.smali.dexlib2.Opcode

internal val BytecodePatchContext.videoViewerPagerMethodMatch by composingFirstMethod {
    definingClass("Lcom/x/video/tab/")
    instructions(
        allOf(
            Opcode.INVOKE_STATIC_RANGE(),
            method {
                parameterTypes.firstOrNull()?.startsWith("Landroidx/compose/foundation/pager/") == true &&
                    parameterTypes.count { it == "Z" } == 1
            },
        ),
    )
}

internal val BytecodePatchContext.autoAdvanceEnabledMethodMatch by composingFirstMethod {
    instructions(
        "persistent_video_settings_auto_advance_enabled"(),
        after(method("getBoolean")),
    )
}
