package app.revanced.patches.mifitness.misc.calendar

import app.revanced.patcher.definingClass
import app.revanced.patcher.gettingFirstMethodDeclaratively
import app.revanced.patcher.name
import app.revanced.patcher.patch.BytecodePatchContext

internal val BytecodePatchContext.isCalendarSyncAndroidVersionMethod by gettingFirstMethodDeclaratively {
    name("isCalendarSyncAndroidVersion")
    definingClass("Lcom/xiaomi/fitness/devicesettings/di/DeviceSettingsSyncHelperImpl;")
}
