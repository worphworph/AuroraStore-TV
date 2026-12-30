/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv

import android.content.ComponentName
import android.content.pm.PackageManager
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.util.ShizukuSupport
import com.google.common.truth.Truth.assertThat
import org.junit.Test

class ShizukuProviderStateTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private fun state() = context.packageManager.getComponentEnabledSetting(ComponentName(context, "rikka.shizuku.ShizukuProvider"))

    @Test fun enableForExternalWake() {
        assertThat(ShizukuSupport.change(context, true)).isTrue()
        assertThat(state()).isEqualTo(PackageManager.COMPONENT_ENABLED_STATE_ENABLED)
    }

    @Test fun disableForExternalWake() {
        assertThat(ShizukuSupport.change(context, false)).isTrue()
        assertThat(state()).isEqualTo(PackageManager.COMPONENT_ENABLED_STATE_DISABLED)
    }
}
