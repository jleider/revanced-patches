package app.revanced.extension.twitter.settings;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

import app.revanced.extension.shared.Logger;
import app.revanced.extension.shared.ResourceType;
import app.revanced.extension.shared.Utils;
import app.revanced.extension.shared.ui.Dim;

@SuppressWarnings("unused")
public final class SettingsHook {
    private static final String ACTION_SETTINGS = "app.revanced.extension.twitter.SETTINGS";
    private static final String TITLE = "ReVanced settings";

    /**
     * Injection point.
     */
    public static void onCreate(Activity mainActivity) {
        try {
            if (ACTION_SETTINGS.equals(mainActivity.getIntent().getAction())) {
                Utils.runOnMainThread(() -> showSettings(mainActivity));
            }
        } catch (Exception ex) {
            Logger.printException(() -> "onCreate failure", ex);
        }
    }

    /**
     * Injection point.
     */
    public static Intent getSettingsIntent() {
        return new Intent(ACTION_SETTINGS).setClassName(Utils.getContext(), "com.x.android.main.MainActivity");
    }

    /**
     * Injection point.
     */
    public static int getSettingsIcon() {
        return Utils.getResourceIdentifierOrThrow(ResourceType.DRAWABLE, "ic_vector_settings_stroke");
    }

    /**
     * Injection point.
     *
     * @param index Where to insert the item. A negative index counts from the end, so -1 inserts before the last item.
     */
    public static List<Object> addSettingsItem(List<Object> items, int index, Object item) {
        List<Object> withItem = new ArrayList<>(items);
        if (index < 0) index += withItem.size();
        withItem.add(Math.max(0, Math.min(index, withItem.size())), item);
        return withItem;
    }

    private static void showSettings(Activity mainActivity) {
        if (mainActivity.isFinishing() || mainActivity.isDestroyed()) return;

        Dialog dialog = new Dialog(mainActivity, android.R.style.Theme_DeviceDefault_Settings);
        dialog.setTitle(TITLE);

        Switch switchView = new Switch(dialog.getContext());
        switchView.setText("Disable video swipe");
        switchView.setTextSize(18);
        switchView.setChecked(Settings.DISABLE_VIDEO_SWIPE.get());
        switchView.setOnCheckedChangeListener((view, isChecked) -> Settings.DISABLE_VIDEO_SWIPE.save(isChecked));

        TextView summaryView = new TextView(dialog.getContext());
        summaryView.setText("Disables swiping to the next video in the full-screen video viewer. "
                + "Auto-advance is off unless turned on in the viewer menu. "
                + "Changes apply the next time the viewer is opened.");
        summaryView.setTextSize(14);
        summaryView.setPadding(0, Dim.dp4, Dim.dp(64), Dim.dp24);

        LinearLayout settings = new LinearLayout(dialog.getContext());
        settings.setOrientation(LinearLayout.VERTICAL);
        settings.setPadding(Dim.dp24, Dim.dp24, Dim.dp24, Dim.dp24);
        settings.addView(switchView);
        settings.addView(summaryView);

        ScrollView scrollView = new ScrollView(dialog.getContext());
        scrollView.setFitsSystemWindows(true);
        scrollView.addView(settings);
        dialog.setContentView(scrollView);

        dialog.setOnDismissListener(dismissed -> mainActivity.finish());
        dialog.show();
    }
}
