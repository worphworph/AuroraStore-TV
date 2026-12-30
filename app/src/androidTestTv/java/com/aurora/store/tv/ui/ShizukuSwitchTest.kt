/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui

import android.app.Activity
import android.content.ComponentName
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.test.ExperimentalTestApi
import androidx.compose.ui.test.assertIsFocused
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performKeyInput
import androidx.compose.ui.test.pressKey
import androidx.compose.ui.test.requestFocus
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.R
import com.aurora.store.compose.composition.LocalMessenger
import com.aurora.store.compose.composition.rememberMessenger
import com.aurora.store.compose.ui.preferences.installation.InstallationPreferenceScreen
import com.aurora.store.data.installer.AppInstaller
import com.aurora.store.data.model.Installer
import com.aurora.store.tv.theme.Theme
import com.aurora.store.util.Preferences
import com.aurora.store.util.ShizukuSupport
import com.aurora.store.viewmodel.preferences.InstallerViewModel
import com.google.common.truth.Truth.assertThat
import org.junit.Rule
import org.junit.Test

@OptIn(ExperimentalTestApi::class)
class ShizukuSwitchTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private val context = InstrumentationRegistry.getInstrumentation().targetContext

    private fun component() = context.packageManager.getComponentEnabledSetting(
        ComponentName(context, "rikka.shizuku.ShizukuProvider")
    )

    @Test
    fun actualInstallationScreenTogglesProviderWithRemoteAndRetainsInstaller() {
        val prefs = Preferences.getPrefs(context)
        val savedInstaller = prefs.getInt(Preferences.PREFERENCE_INSTALLER_ID, 0)
        try {
            assertThat(ShizukuSupport.change(context, false)).isTrue()
            // A previously selected advanced installer is retained; OFF uses the existing
            // Session fallback rather than silently rewriting the user's selection.
            prefs.edit().putInt(Preferences.PREFERENCE_INSTALLER_ID, Installer.SHIZUKU.ordinal).commit()
            val model = InstallerViewModel(context)
            rule.setContent {
                Theme {
                    CompositionLocalProvider(LocalMessenger provides rememberMessenger()) {
                        InstallationPreferenceScreen(viewModel = model)
                    }
                }
            }
            val title = context.getString(R.string.shizuku_switch_title)
            fun toggle(expected: Boolean, state: Int) {
                rule.onNodeWithText(title).requestFocus().assertIsFocused()
                    .performKeyInput { pressKey(Key.DirectionCenter) }
                rule.waitUntil(timeoutMillis = 8000) {
                    ShizukuSupport.isEnabled(context) == expected && component() == state
                }
                assertThat(AppInstaller.getCurrentInstaller(context)).isEqualTo(Installer.SHIZUKU)
                assertThat(AppInstaller.isUsable(context, Installer.SESSION)).isTrue()
                assertThat(AppInstaller.isUsable(context, Installer.NATIVE)).isTrue()
            }
            assertThat(component()).isEqualTo(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            assertThat(AppInstaller.isUsable(context, Installer.SHIZUKU)).isFalse()
            assertThat(AppInstaller.installsAsAurora(context)).isTrue()
            toggle(true, PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
            toggle(false, PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
            assertThat(AppInstaller.isUsable(context, Installer.SHIZUKU)).isFalse()
            assertThat(AppInstaller.installsAsAurora(context)).isTrue()
        } finally {
            ShizukuSupport.change(context, false)
            prefs.edit().putInt(Preferences.PREFERENCE_INSTALLER_ID, savedInstaller).commit()
        }
    }
}
