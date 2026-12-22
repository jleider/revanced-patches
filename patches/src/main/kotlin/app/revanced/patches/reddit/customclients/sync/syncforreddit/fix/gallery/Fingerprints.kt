package app.revanced.patches.reddit.customclients.sync.syncforreddit.fix.gallery

import app.revanced.patcher.allOf
import app.revanced.patcher.composingFirstMethod
import app.revanced.patcher.custom
import app.revanced.patcher.firstMethodComposite
import app.revanced.patcher.immutableClassDef
import app.revanced.patcher.instructions
import app.revanced.patcher.invoke
import app.revanced.patcher.method
import app.revanced.patcher.name
import app.revanced.patcher.parameterTypes
import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.patcher.returnType
import app.revanced.patcher.string
import com.android.tools.smali.dexlib2.Opcode
import com.android.tools.smali.dexlib2.iface.Method

// Builds the /api/info.json URL.
internal val BytecodePatchContext.galleryUrlMethodMatch by composingFirstMethod {
    returnType("Ljava/lang/String;")
    parameterTypes("Ljava/lang/String;")
    instructions(string { contains("api/info.json?id=t3_") })
    custom { immutableClassDef.sourceFile == "OAuthGalleryRequest.java" }
}

// OAuthGalleryRequest.parseNetworkResponse(NetworkResponse).
internal val BytecodePatchContext.galleryParseMethodMatch by composingFirstMethod {
    name("parseNetworkResponse")
    returnType("Lcom/android/volley/Response;")
    parameterTypes("Lcom/android/volley/NetworkResponse;")
    instructions(allOf(Opcode.INVOKE_DIRECT(), method { toString() == "Ljava/lang/String;-><init>([B)V" }))
    custom { immutableClassDef.sourceFile == "OAuthGalleryRequest.java" }
}

// MultiImageActivity.onDestroy(): writes the last viewed "position" into the cached gallery response.
internal fun BytecodePatchContext.getGalleryActivityOnDestroyMethodMatch(galleryUrlMethod: Method) = firstMethodComposite {
    name("onDestroy")
    returnType("V")
    parameterTypes()
    instructions(
        // The method also handles the Imgur and Eroshare caches. Match the one looked up by the gallery URL.
        method { toString() == galleryUrlMethod.toString() },
        allOf(Opcode.INVOKE_DIRECT(), method { toString() == "Ljava/lang/String;-><init>([B)V" }),
    )
    custom { immutableClassDef.sourceFile == "MultiImageActivity.java" }
}
