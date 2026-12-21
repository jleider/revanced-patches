package app.revanced.extension.twitter.patches;

import app.revanced.extension.twitter.settings.Settings;

@SuppressWarnings("unused")
public final class DisableVideoSwipePatch {

    /**
     * Injection point.
     */
    public static boolean isUserScrollEnabled(boolean original) {
        return original && !Settings.DISABLE_VIDEO_SWIPE.get();
    }

    /**
     * Injection point.
     */
    public static boolean isAutoAdvanceEnabledByDefault(boolean original) {
        return original && !Settings.DISABLE_VIDEO_SWIPE.get();
    }
}
