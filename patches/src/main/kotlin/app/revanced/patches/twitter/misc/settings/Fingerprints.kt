package app.revanced.patches.twitter.misc.settings

import app.revanced.patcher.allOf
import app.revanced.patcher.composingFirstMethod
import app.revanced.patcher.definingClass
import app.revanced.patcher.gettingFirstImmutableMethodDeclaratively
import app.revanced.patcher.gettingFirstMethodDeclaratively
import app.revanced.patcher.instructions
import app.revanced.patcher.invoke
import app.revanced.patcher.method
import app.revanced.patcher.name
import app.revanced.patcher.parameterTypes
import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.patcher.returnType
import app.revanced.patcher.strings
import com.android.tools.smali.dexlib2.Opcode

internal val BytecodePatchContext.mainActivityOnCreateMethod by gettingFirstMethodDeclaratively {
    name("onCreate")
    definingClass("Lcom/x/android/main/MainActivity;")
}

internal val BytecodePatchContext.settingsItemsMethodMatch by composingFirstMethod {
    definingClass("Lcom/x/settings/")
    returnType("Ljava/util/List;")
    parameterTypes()
    instructions(
        allOf(Opcode.INVOKE_DIRECT_RANGE(), method("<init>")),
        "subscriptions_enabled"(),
        method("listOfNotNull"),
    )
}

internal val BytecodePatchContext.navigateToIntentToStringMethod by gettingFirstImmutableMethodDeclaratively {
    definingClass("Lcom/x/settings/common/")
    strings("NavigateToIntent(intent=")
}
