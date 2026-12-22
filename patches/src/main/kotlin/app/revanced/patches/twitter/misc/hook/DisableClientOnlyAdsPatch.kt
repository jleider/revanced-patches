package app.revanced.patches.twitter.misc.hook

import app.revanced.patcher.patch.bytecodePatch
import app.revanced.util.returnEarly

// Without a flag name the app never fetches ads by itself, so no ad is left for the JSON hook to miss.
internal val disableClientOnlyAdsPatch = bytecodePatch {
    apply {
        clientOnlyAdsFlagNameMethod.returnEarly()
    }
}
