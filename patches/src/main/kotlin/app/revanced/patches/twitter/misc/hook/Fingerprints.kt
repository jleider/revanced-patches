package app.revanced.patches.twitter.misc.hook

import app.revanced.patcher.gettingFirstMethodDeclaratively
import app.revanced.patcher.patch.BytecodePatchContext
import app.revanced.patcher.returnType

internal val BytecodePatchContext.clientOnlyAdsFlagNameMethod by gettingFirstMethodDeclaratively("ssp_ads_home_client_only_integration") {
    returnType("Ljava/lang/String;")
}
