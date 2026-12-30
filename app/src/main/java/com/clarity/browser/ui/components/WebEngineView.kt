package com.clarity.browser.ui.components

import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.viewinterop.AndroidView
import com.clarity.browser.util.attachPasskeyContext
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView

@Composable
fun WebEngineView(
    session: GeckoSession?,
    onGeckoViewReady: (GeckoView) -> Unit = {},
    modifier: Modifier = Modifier
) {
    AndroidView(
        modifier = modifier,
        factory = { context ->
            GeckoView(context).apply {
                attachPasskeyContext(context)
            }.also(onGeckoViewReady)
        },
        update = { geckoView ->
            onGeckoViewReady(geckoView)
            if (geckoView.session != session) {
                geckoView.releaseSession()
                if (session != null) {
                    geckoView.setSession(session)
                }
            }
        },
        onRelease = { geckoView ->
            geckoView.releaseSession()
        }
    )
}