package app.revanced.extension.twitter.settings;

import static java.lang.Boolean.TRUE;

import app.revanced.extension.shared.settings.BaseSettings;
import app.revanced.extension.shared.settings.BooleanSetting;

public class Settings extends BaseSettings {
    public static final BooleanSetting DISABLE_VIDEO_SWIPE = new BooleanSetting("revanced_disable_video_swipe", TRUE);
}
