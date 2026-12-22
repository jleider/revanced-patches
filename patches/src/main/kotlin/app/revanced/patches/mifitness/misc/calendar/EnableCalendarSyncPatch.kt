package app.revanced.patches.mifitness.misc.calendar

import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.mifitness.misc.login.fixLoginPatch
import app.revanced.util.returnEarly

@Suppress("unused")
val enableCalendarSyncPatch = bytecodePatch(
    name = "Enable calendar sync",
    description = "Enables syncing the phone calendar to the watch on non-Xiaomi phones.",
) {
    compatibleWith("com.xiaomi.wearable")

    dependsOn(fixLoginPatch)

    apply {
        // Single gate used by both the settings toggle and SyncEngine; brand-whitelist otherwise.
        isCalendarSyncAndroidVersionMethod.returnEarly(true)
    }
}
