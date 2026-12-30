/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.tv.ui

import android.view.KeyEvent
import android.os.Build
import android.view.WindowInsets
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import androidx.compose.ui.viewinterop.AndroidView
import androidx.test.platform.app.InstrumentationRegistry
import com.aurora.store.compose.ui.accounts.TvLoginWebView
import com.aurora.store.tv.theme.Theme
import com.google.common.truth.Truth.assertThat
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import org.junit.Rule
import org.junit.Test

class TvLoginWebViewFocusTest {
    @get:Rule val rule = createAndroidComposeRule<ComponentActivity>()
    private lateinit var web: TvLoginWebView

    @Test fun remoteMovesFromEmailToPasswordAfterDynamicStep() {
        val loaded = CountDownLatch(1)
        rule.setContent {
            Theme {
                AndroidView(
                    modifier = Modifier.fillMaxSize(),
                    factory = { context ->
                        TvLoginWebView(context).apply {
                            web = this
                            settings.javaScriptEnabled = true
                            webViewClient = object : WebViewClient() {
                                override fun onPageFinished(view: WebView, url: String) {
                                    loaded.countDown()
                                }
                            }
                            // Dummy local form; no accounts, endpoint or authentication data.
                            loadDataWithBaseURL(null, """
                                <!doctype html><html><body>
                                <div id="step1">
                                  <input id="email" type="email" aria-label="Dummy email">
                                  <button id="next" onclick="document.getElementById('step1').hidden=true;document.getElementById('step2').hidden=false">Next</button>
                                </div>
                                <div id="step2" hidden>
                                  <input id="password" type="password" aria-label="Dummy password">
                                  <button id="done" onclick="document.body.dataset.done='yes'">Done</button>
                                </div>
                                </body></html>
                            """.trimIndent(), "text/html", "UTF-8", null)
                        }
                    },
                    onRelease = { it.destroy() }
                )
            }
        }
        assertThat(loaded.await(15, TimeUnit.SECONDS)).isTrue()
        rule.waitForIdle()
        fun active(): String {
            val latch = CountDownLatch(1)
            var result = ""
            rule.runOnUiThread {
                // The fixture's identifier only: no values are read.
                web.evaluateJavascript("document.activeElement.id") { result = it.trim('"'); latch.countDown() }
            }
            assertThat(latch.await(5, TimeUnit.SECONDS)).isTrue()
            return result
        }
        fun press(code: Int) {
            InstrumentationRegistry.getInstrumentation().sendKeyDownUpSync(code)
            Thread.sleep(250)
        }
        if (active() != "email") press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertThat(active()).isEqualTo("email")
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertThat(active()).isEqualTo("next")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertThat(active()).isEqualTo("password")
        // As on a real TV, type into the focused field before leaving its IME.
        // The local fixture receives dummy data only; check length, never a value.
        InstrumentationRegistry.getInstrumentation().sendStringSync("neutral")
        Thread.sleep(300)
        val typed = CountDownLatch(1)
        var length = ""
        rule.runOnUiThread {
            web.evaluateJavascript("document.getElementById('password').value.length") {
                length = it
                typed.countDown()
            }
        }
        assertThat(typed.await(5, TimeUnit.SECONDS)).isTrue()
        assertThat(length).isEqualTo("7")
        var imeVisible = false
        rule.runOnUiThread {
            if (Build.VERSION.SDK_INT >= 30) {
                imeVisible = web.rootWindowInsets?.isVisible(WindowInsets.Type.ime()) == true
            }
        }
        val shell = InstrumentationRegistry.getInstrumentation().uiAutomation
            .executeShellCommand("dumpsys input_method")
        val imeState = android.os.ParcelFileDescriptor.AutoCloseInputStream(shell).bufferedReader().use { it.readText() }
        imeVisible = imeVisible || imeState.contains("mInputShown=true")
        println("DUMMY_PASSWORD_FOCUSED_AND_TYPED imeVisible=$imeVisible")
        if (imeVisible) {
            press(KeyEvent.KEYCODE_BACK)
            Thread.sleep(300)
        }
        press(KeyEvent.KEYCODE_DPAD_DOWN)
        assertThat(active()).isEqualTo("done")
        press(KeyEvent.KEYCODE_DPAD_CENTER)
        val completed = CountDownLatch(1)
        var done = ""
        rule.runOnUiThread {
            web.evaluateJavascript("document.body.dataset.done") {
                done = it.trim('"')
                completed.countDown()
            }
        }
        assertThat(completed.await(5, TimeUnit.SECONDS)).isTrue()
        assertThat(done).isEqualTo("yes")
        println("DUMMY_LOGIN_REMOTE_DONE")
    }
}
