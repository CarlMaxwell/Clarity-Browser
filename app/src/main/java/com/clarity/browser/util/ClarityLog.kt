package com.clarity.browser.util

import android.content.Context
import android.content.pm.ApplicationInfo
import android.util.Log

/**
 * Debug-only logger so sensitive browser subsystems (autofill, passwords, sessions)
 * never emit logs in release APKs.
 */
object ClarityLog {

    @Volatile
    private var debuggable: Boolean = false

    fun init(context: Context) {
        debuggable = (context.applicationInfo.flags and ApplicationInfo.FLAG_DEBUGGABLE) != 0
    }

    inline fun d(tag: String, message: () -> String) {
        if (isEnabled()) Log.d(tag, message())
    }

    inline fun w(tag: String, message: () -> String) {
        if (isEnabled()) Log.w(tag, message())
    }

    fun isEnabled(): Boolean = debuggable
}

