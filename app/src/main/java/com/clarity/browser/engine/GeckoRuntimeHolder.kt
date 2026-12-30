package com.clarity.browser.engine

import android.content.Context
import com.clarity.browser.util.ExtensionSecurity
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoRuntimeSettings

object GeckoRuntimeHolder {
    @Volatile
    private var runtime: GeckoRuntime? = null

    fun get(context: Context): GeckoRuntime {
        return runtime ?: synchronized(this) {
            runtime ?: run {
                val appContext = context.applicationContext
                val settings = GeckoRuntimeSettings.Builder()
                    .configFilePath(ExtensionSecurity.ensureGeckoConfigYaml(appContext))
                    .aboutConfigEnabled(false)
                    .contentBlocking(
                        ContentBlocking.Settings.Builder()
                            .antiTracking(ContentBlocking.AntiTracking.DEFAULT)
                            .cookieBehavior(
                                ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS
                            )
                            .enhancedTrackingProtectionLevel(ContentBlocking.EtpLevel.DEFAULT)
                            .strictSocialTrackingProtection(false)
                            .build()
                    )
                    .build()
                GeckoRuntime.create(appContext, settings).also {
                    runtime = it
                }
            }
        }
    }
}