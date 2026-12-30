package com.clarity.browser.util

import android.app.Activity
import android.app.PendingIntent
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.os.Build
import androidx.activity.ComponentActivity
import androidx.activity.result.ActivityResultLauncher
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoRuntime
import org.mozilla.geckoview.GeckoView

/**
 * Bridges GeckoView 162 WebAuthn / Passkey requests with Android's Credential Manager
 * (Android 14+) and FIDO2 PendingIntent flow (Android 9–13).
 *
 * Instantiate as a property on MainActivity (before onStart) so the ActivityResultLauncher
 * is registered safely with the Activity lifecycle.
 */
class PasskeyBridge(activity: ComponentActivity) {

    private var pendingResult: GeckoResult<Intent>? = null

    private val intentSenderLauncher: ActivityResultLauncher<IntentSenderRequest> =
        activity.registerForActivityResult(
            ActivityResultContracts.StartIntentSenderForResult()
        ) { activityResult ->
            val current = pendingResult
            pendingResult = null
            if (current != null) {
                if (activityResult.resultCode == Activity.RESULT_OK && activityResult.data != null) {
                    current.complete(activityResult.data)
                } else {
                    current.completeExceptionally(
                        IllegalStateException("Passkey request canceled (resultCode=${activityResult.resultCode})")
                    )
                }
            }
        }

    private val activityDelegate = GeckoRuntime.ActivityDelegate { pendingIntent: PendingIntent ->
        val result = GeckoResult<Intent>()
        pendingResult?.completeExceptionally(
            IllegalStateException("Passkey request superseded by a newer request")
        )
        pendingResult = result

        runCatching {
            val request = IntentSenderRequest.Builder(pendingIntent.intentSender).build()
            intentSenderLauncher.launch(request)
        }.onFailure { error ->
            pendingResult = null
            result.completeExceptionally(error)
        }

        result
    }

    /**
     * Attaches the WebAuthn ActivityDelegate to [runtime] on Android 9+ (API 28+).
     * No-op on Android 8.0/8.1 (API 26–27) so minSdk 26 remains safe.
     */
    fun attachTo(runtime: GeckoRuntime) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
        runtime.activityDelegate = activityDelegate
    }

    /**
     * Detaches the delegate and cancels any in-flight WebAuthn prompt.
     * Call from MainActivity.onDestroy().
     */
    fun detachFrom(runtime: GeckoRuntime?) {
        pendingResult?.completeExceptionally(IllegalStateException("Activity destroyed"))
        pendingResult = null
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P && runtime?.activityDelegate === activityDelegate) {
            runtime.activityDelegate = null
        }
    }
}

/**
 * Unwraps Compose / ContextWrapper layers to retrieve the hosting [Activity].
 */
tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

/**
 * Provides GeckoView with an Activity context required by Android 14+ Credential Manager
 * when launching system passkey sheets.
 */
fun GeckoView.attachPasskeyContext(context: Context) {
    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) return
    val hostActivity = context.findActivity() ?: return
    setActivityContextDelegate { hostActivity }
}

