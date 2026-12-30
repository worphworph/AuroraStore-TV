/*
 * SPDX-License-Identifier: GPL-3.0-or-later
 */
package com.aurora.store.compose.ui.accounts

import android.content.Context
import android.view.KeyEvent
import android.webkit.WebView
import com.aurora.store.BuildConfig

/**
 * TV login navigation only. Use WebView's native sequential focus navigation for
 * vertical remote keys, including a newly displayed password form. No page text,
 * input values, credentials, URLs or JavaScript are inspected or changed.
 */
internal class TvLoginWebView(context: Context) : WebView(context) {
    private val tv = BuildConfig.FLAVOR == "tv"

    init {
        if (tv) {
            isFocusable = true
            isFocusableInTouchMode = true
            settings.setNeedInitialFocus(true)
        }
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (tv) post { if (isAttachedToWindow) requestFocus() }
    }

    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if (!tv || (event.keyCode != KeyEvent.KEYCODE_DPAD_DOWN &&
                    event.keyCode != KeyEvent.KEYCODE_DPAD_UP)) {
            return super.dispatchKeyEvent(event)
        }
        val meta = if (event.keyCode == KeyEvent.KEYCODE_DPAD_UP)
            event.metaState or KeyEvent.META_SHIFT_ON
        else event.metaState
        val tab = KeyEvent(
            event.downTime, event.eventTime, event.action, KeyEvent.KEYCODE_TAB,
            event.repeatCount, meta, event.deviceId, event.scanCode, event.flags, event.source
        )
        return super.dispatchKeyEvent(tab)
    }
}
