package app.revanced.patches.reddit.customclients.sync.syncforreddit.fix.morecomments

import app.revanced.patcher.after
import app.revanced.patcher.allOf
import app.revanced.patcher.composingFirstMethod
import app.revanced.patcher.custom
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.methodReference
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
import com.android.tools.smali.dexlib2.iface.reference.MethodReference

internal val BytecodePatchContext.moreRequestConstructorMethodMatch by composingFirstMethod {
    name("<init>")
    instructions(
        string { contains("api/morechildren?") },
        // The request method argument of the super constructor call.
        Opcode.CONST_4(),
        allOf(Opcode.INVOKE_DIRECT_RANGE(), method("<init>")),
    )
    custom { immutableClassDef.sourceFile == "OAuthCommentsMoreRequest.java" }
}

internal val BytecodePatchContext.parseMoreCommentsMethodMatch by composingFirstMethod {
    name("parseNetworkResponse")
    instructions(
        allOf(Opcode.INVOKE_DIRECT(), method { toString() == "Ljava/lang/String;-><init>([B)V" }),
        string { contains("things") },
    )
    custom { immutableClassDef.sourceFile == "OAuthCommentsMoreRequest.java" }
}

internal fun BytecodePatchContext.getLoadMoreCommentsMethodMatch(childrenGetter: MethodReference) = firstMethodComposite {
    instructions(
        string { contains("Requesting more: ") },
        allOf(Opcode.INVOKE_VIRTUAL(), method { name == childrenGetter.name && isStringGetter() }),
    )
    custom { immutableClassDef.sourceFile == "CommentsPresenterImpl.java" }
}

private fun MethodReference.isStringGetter() = parameterTypes.isEmpty() && returnType == "Ljava/lang/String;"

// AutoValue_Post's ContentValues serializer calls each getter right before loading its column name.
private val BytecodePatchContext.commentMoreIdsColumnMethodMatch by composingFirstMethod {
    instructions(
        allOf(Opcode.INVOKE_VIRTUAL(), method { isStringGetter() }),
        after(2..2, "commentMoreIds"()),
    )
    custom { immutableClassDef.sourceFile == "AutoValue_Post.java" }
}

private val BytecodePatchContext.parentIdColumnMethodMatch by composingFirstMethod {
    instructions(
        allOf(Opcode.INVOKE_VIRTUAL(), method { isStringGetter() }),
        after(2..2, "parent_id"()),
    )
    custom { immutableClassDef.sourceFile == "AutoValue_Post.java" }
}

/** The getter for the IDs of the comments hidden behind a "load more" row. */
internal val BytecodePatchContext.getCommentMoreIdsReference: MethodReference
    get() = commentMoreIdsColumnMethodMatch.let { it.method.getInstruction(it[0]).methodReference!! }

/** The getter for the full name of the parent. */
internal val BytecodePatchContext.getParentIdReference: MethodReference
    get() = parentIdColumnMethodMatch.let { it.method.getInstruction(it[0]).methodReference!! }

// RedditRequest.getParams(): returns the request's form-parameter map field.
internal val BytecodePatchContext.getRequestParamsMethodMatch by composingFirstMethod {
    name("getParams")
    returnType("Ljava/util/Map;")
    parameterTypes()
    instructions(Opcode.IGET_OBJECT())
    custom { immutableClassDef.sourceFile == "RedditRequest.java" }
}
