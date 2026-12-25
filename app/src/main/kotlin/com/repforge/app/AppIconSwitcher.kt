package com.repforge.app

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import com.repforge.core.model.AppIcon

/**
 * Turns on the launcher entry for [icon] and the others off. Android may close an app whose entry goes, so call
 * this only once the app is out of sight. True when something changed.
 */
internal fun switchAppIcon(context: Context, icon: AppIcon): Boolean {
    if (isOn(context, icon) && AppIcon.entries.none { it != icon && isOn(context, it) }) return false
    // First on, then off: with no entry at all the launcher would drop the app from the home screen.
    turn(context, icon, on = true)
    AppIcon.entries.filter { it != icon }.forEach { turn(context, it, on = false) }
    return true
}

private fun isOn(context: Context, icon: AppIcon): Boolean =
    when (context.packageManager.getComponentEnabledSetting(entry(context, icon))) {
        PackageManager.COMPONENT_ENABLED_STATE_ENABLED -> true

        // As in the manifest, which starts with this one.
        PackageManager.COMPONENT_ENABLED_STATE_DEFAULT -> icon == AppIcon.Forest

        else -> false
    }

private fun turn(context: Context, icon: AppIcon, on: Boolean) = context.packageManager.setComponentEnabledSetting(
    entry(context, icon),
    if (on) PackageManager.COMPONENT_ENABLED_STATE_ENABLED else PackageManager.COMPONENT_ENABLED_STATE_DISABLED,
    PackageManager.DONT_KILL_APP,
)

/** The class part ignores the suffix of debug builds, as the manifest does. */
private fun entry(context: Context, icon: AppIcon) =
    ComponentName(context.packageName, "${MainActivity::class.java.name.substringBeforeLast('.')}.Launcher${icon.name}")
