package app.revanced.patches.twitter.misc.settings

import app.revanced.patcher.extensions.addInstruction
import app.revanced.patcher.extensions.addInstructions
import app.revanced.patcher.extensions.getInstruction
import app.revanced.patcher.extensions.methodReference
import app.revanced.patcher.patch.bytecodePatch
import app.revanced.patches.twitter.misc.extension.sharedExtensionPatch

private const val EXTENSION_CLASS_DESCRIPTOR = "Lapp/revanced/extension/twitter/settings/SettingsHook;"

val settingsPatch = bytecodePatch(
    description = "Adds settings for ReVanced to X.",
) {
    dependsOn(sharedExtensionPatch)

    apply {
        mainActivityOnCreateMethod.addInstruction(
            0,
            "invoke-static/range { p0 .. p0 }, $EXTENSION_CLASS_DESCRIPTOR->onCreate(Landroid/app/Activity;)V",
        )

        settingsItemsMethodMatch.let { match ->
            val itemConstructor = match.method.getInstruction(match[0]).methodReference!!
            val (_, _, iconClass, literalClass) = itemConstructor.parameterTypes
            val navigateToIntentClass = navigateToIntentToStringMethod.definingClass

            match.method.addInstructions(
                match[2] + 2,
                """
                    new-instance v1, ${itemConstructor.definingClass}
                    new-instance v2, $literalClass
                    const-string v3, "ReVanced"
                    invoke-direct { v2, v3 }, $literalClass-><init>(Ljava/lang/String;)V
                    const/4 v3, 0x0
                    new-instance v4, $iconClass
                    invoke-static { }, $EXTENSION_CLASS_DESCRIPTOR->getSettingsIcon()I
                    move-result v5
                    invoke-direct { v4, v5 }, $iconClass-><init>(I)V
                    const/4 v5, 0x0
                    const/4 v6, 0x0
                    const/4 v7, 0x0
                    new-instance v8, $navigateToIntentClass
                    invoke-static { }, $EXTENSION_CLASS_DESCRIPTOR->getSettingsIntent()Landroid/content/Intent;
                    move-result-object v9
                    invoke-direct { v8, v9 }, $navigateToIntentClass-><init>(Landroid/content/Intent;)V
                    const/4 v9, 0x0
                    # Only the title, the icon and the navigation target are set, like in the items of X.
                    const/16 v10, 0x1ba
                    invoke-direct/range { v1 .. v10 }, $itemConstructor
                    const/4 v2, -0x1
                    invoke-static { v0, v2, v1 }, $EXTENSION_CLASS_DESCRIPTOR->addSettingsItem(Ljava/util/List;ILjava/lang/Object;)Ljava/util/List;
                    move-result-object v0
                """,
            )
        }
    }
}
