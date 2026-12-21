package app.revanced.patches.music.misc.spoof

import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.firstMethodDeclaratively
import app.revanced.patcher.instructions
import app.revanced.patcher.invoke
import app.revanced.patcher.name
import app.revanced.patcher.parameterTypes
import app.revanced.patcher.returnType
import app.revanced.patches.all.misc.resources.addResources
import app.revanced.patches.all.misc.resources.addResourcesPatch
import app.revanced.patches.music.misc.extension.sharedExtensionPatch
import app.revanced.patches.music.misc.gms.musicActivityOnCreateMethod
import app.revanced.patches.music.misc.settings.PreferenceScreen
import app.revanced.patches.music.misc.settings.settingsPatch
import app.revanced.patches.music.playservice.*
import app.revanced.patches.shared.misc.settings.preference.ListPreference
import app.revanced.patches.shared.misc.settings.preference.PreferenceScreenPreference
import app.revanced.patches.shared.misc.settings.preference.SwitchPreference
import app.revanced.patches.shared.misc.spoof.spoofVideoStreamsPatch

val spoofVideoStreamsPatch = spoofVideoStreamsPatch(
    extensionClassDescriptor = "Lapp/revanced/extension/music/patches/spoof/SpoofVideoStreamsPatch;",
    getMainActivityOnCreateMethod = { musicActivityOnCreateMethod },
    fixMediaFetchHotConfig = { is_7_16_or_greater },
    fixMediaFetchHotConfigAlternative = { is_8_11_or_greater && !is_8_15_or_greater },
    fixParsePlaybackResponseFeatureFlag = { is_7_33_or_greater },

    block = {
        dependsOn(
            sharedExtensionPatch,
            settingsPatch,
            addResourcesPatch,
            versionCheckPatch,
            userAgentClientSpoofPatch
        )

        compatibleWith(
            "com.google.android.apps.youtube.music"(
                "7.29.52",
                "8.10.52",
                "8.37.56",
                "8.40.54"
            )
        )
    },

    executeBlock = {
        addResources("music", "misc.fix.playback.spoofVideoStreamsPatch")

        PreferenceScreen.MISC.addPreferences(
            PreferenceScreenPreference(
                key = "revanced_spoof_video_streams_screen",
                sorting = PreferenceScreenPreference.Sorting.UNSORTED,
                preferences = setOf(
                    SwitchPreference("revanced_spoof_video_streams"),
                    ListPreference("revanced_spoof_video_streams_client_type"),
                )
            )
        )

        // Also apply the selected client when the app process starts, not only when MusicActivity opens.
        // Background starts (Android Auto, media buttons, notification resume) never create MusicActivity,
        // so the selected client was ignored and the default client order was used instead.
        // This is the same Application.onCreate method the shared extension hook uses to set the context.
        // That hook is inserted later at index 0, so setContext still runs before this call.
        firstMethodDeclaratively {
            name("onCreate")
            returnType("V")
            parameterTypes()
            instructions("activity"())
        }.addInstruction(
            0,
            "invoke-static { }, Lapp/revanced/extension/music/patches/spoof/SpoofVideoStreamsPatch;->setClientOrderToUse()V",
        )
    }
)
