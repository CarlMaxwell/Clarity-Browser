package com.clarity.browser

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import com.clarity.browser.engine.GeckoRuntimeHolder
import com.clarity.browser.state.BrowserViewModel
import com.clarity.browser.ui.BrowserScreen
import com.clarity.browser.ui.theme.BrowserTheme
import com.clarity.browser.util.ClarityLog
import com.clarity.browser.util.PasskeyBridge
import org.mozilla.geckoview.GeckoRuntime

class MainActivity : ComponentActivity() {

    private val browserViewModel: BrowserViewModel by viewModels()
    private val passkeyBridge = PasskeyBridge(this)
    private var geckoRuntime: GeckoRuntime? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        ClarityLog.init(applicationContext)
        geckoRuntime = GeckoRuntimeHolder.get(applicationContext).also {
            passkeyBridge.attachTo(it)
        }

        browserViewModel.loadPersistedState(this)
        handleIncomingIntent(intent)

        setContent {
            BrowserTheme(
                palette = browserViewModel.themePalette,
                useMaterialYou = browserViewModel.useMaterialYou,
                customAccentArgb = browserViewModel.customAccentArgb
            ) {
                BrowserScreen(browserViewModel = browserViewModel)
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleIncomingIntent(intent)
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        browserViewModel.onTrimMemory(level)
    }

    override fun onDestroy() {
        passkeyBridge.detachFrom(geckoRuntime)
        geckoRuntime = null
        super.onDestroy()
    }

    private fun handleIncomingIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            val url = intent.dataString
            if (!url.isNullOrBlank()) {
                browserViewModel.openExternalUrl(this, url)
            }
        }
    }
}