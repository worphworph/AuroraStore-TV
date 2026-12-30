/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.util

import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import android.util.Log
import com.aurora.store.BuildConfig

/** TV fork only. The ordinary installer remains available even when this component is off. */
object ShizukuSupport {
    val isTv: Boolean get() = BuildConfig.FLAVOR == "tv"

    fun isEnabled(context: Context): Boolean =
        !isTv || Preferences.getBoolean(context, Preferences.PREFERENCE_SHIZUKU_ENABLED)

    @Synchronized
    fun sync(context: Context): Boolean = setProvider(context, isEnabled(context))

    @Synchronized
    fun change(context: Context, requested: Boolean): Boolean {
        if (!isTv) return false
        val prefs = Preferences.getPrefs(context)
        val before = isEnabled(context)
        // Refuse new privileged work immediately when turning it off. Only this one
        // preference changes; the selected installer is retained for the existing fallback.
        if (!prefs.edit().putBoolean(Preferences.PREFERENCE_SHIZUKU_ENABLED, requested).commit()) return false
        if (setProvider(context, requested)) return true
        prefs.edit().putBoolean(Preferences.PREFERENCE_SHIZUKU_ENABLED, before).commit()
        setProvider(context, before)
        return false
    }

    private fun setProvider(context: Context, requested: Boolean): Boolean {
        if (!isTv) return true
        val component = ComponentName(context, "rikka.shizuku.ShizukuProvider")
        val target = if (requested) PackageManager.COMPONENT_ENABLED_STATE_ENABLED
            else PackageManager.COMPONENT_ENABLED_STATE_DISABLED
        return try {
            val pm = context.packageManager
            if (pm.getComponentEnabledSetting(component) != target) {
                pm.setComponentEnabledSetting(component, target, PackageManager.DONT_KILL_APP)
            }
            true
        } catch (e: RuntimeException) {
            Log.w("ShizukuSupport", "Could not change TV provider state", e)
            false
        }
    }
}
