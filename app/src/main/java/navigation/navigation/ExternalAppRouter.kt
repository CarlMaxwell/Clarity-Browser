package com.clarity.browser.navigation

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build

object ExternalAppRouter {

    /**
     * Attempts to hand off a URL to a dedicated native app.
     * Returns true if an external non-browser app handled it (cancel GeckoView load),
     * or false if GeckoView should load it normally in the browser.
     */
    fun tryOpenInExternalApp(
        context: Context,
        url: String,
        isUserGesture: Boolean
    ): Boolean {
        val trimmed = url.trim()
        if (trimmed.isBlank() ||
            trimmed.startsWith("about:") ||
            trimmed.startsWith("blob:") ||
            trimmed.startsWith("data:") ||
            trimmed.startsWith("javascript:")
        ) {
            return false
        }

        // 1. Android intent:// URIs (e.g. Play Store, YouTube app redirects, banking apps)
        if (trimmed.startsWith("intent://", ignoreCase = true)) {
            return handleIntentScheme(context, trimmed)
        }

        val uri = runCatching { Uri.parse(trimmed) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false

        // 2. Non-HTTP custom schemes (mailto:, tel:, discord://, spotify://, market://)
        if (scheme != "http" && scheme != "https") {
            return launchExternalUri(context, uri)
        }

        // 3. Standard http/https links: only hand off to native apps on an explicit user tap
        if (!isUserGesture) return false

        return tryOpenNativeHttpAppLink(context, uri)
    }

    private fun handleIntentScheme(context: Context, intentUrl: String): Boolean {
        val parsedIntent = runCatching {
            Intent.parseUri(intentUrl, Intent.URI_INTENT_SCHEME)
        }.getOrNull() ?: return false

        // Strip sensitive selectors so malicious pages cannot target internal components
        parsedIntent.addCategory(Intent.CATEGORY_BROWSABLE)
        parsedIntent.component = null
        parsedIntent.selector = null

        val targetPackage = parsedIntent.`package`
        if (targetPackage == context.packageName) return false

        if (canResolveNonBrowser(context, parsedIntent)) {
            return runCatching {
                parsedIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(parsedIntent)
                true
            }.getOrDefault(false)
        }

        // Fallback URL embedded inside the intent:// link (browser_fallback_url)
        val fallbackUrl = parsedIntent.getStringExtra("browser_fallback_url")
        if (!fallbackUrl.isNullOrBlank()) {
            return false
        }

        // Last resort: open the target app's Play Store listing if package was specified
        if (!targetPackage.isNullOrBlank()) {
            val marketUri = Uri.parse("market://details?id=$targetPackage")
            return launchExternalUri(context, marketUri)
        }

        return false
    }

    private fun tryOpenNativeHttpAppLink(context: Context, uri: Uri): Boolean {
        val viewIntent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }

        val pm = context.packageManager
        val allHandlers = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                viewIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(viewIntent, PackageManager.MATCH_DEFAULT_ONLY)
        }

        // Collect all installed web browsers so we never bounce the link to Firefox/Chrome
        val genericBrowserIntent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
        }
        val browserPackages = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.queryIntentActivities(
                genericBrowserIntent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_ALL.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.queryIntentActivities(genericBrowserIntent, PackageManager.MATCH_ALL)
        }.map { it.activityInfo.packageName }.toSet()

        // Find a dedicated native app (e.g., YouTube, Reddit, X, GitHub) that isn't a browser
        val nativeApp = allHandlers.firstOrNull { resolveInfo ->
            val pkg = resolveInfo.activityInfo.packageName
            pkg != context.packageName && pkg !in browserPackages
        } ?: return false

        viewIntent.`package` = nativeApp.activityInfo.packageName
        return runCatching {
            context.startActivity(viewIntent)
            true
        }.getOrDefault(false)
    }

    private fun launchExternalUri(context: Context, uri: Uri): Boolean {
        val intent = Intent(Intent.ACTION_VIEW, uri).apply {
            addCategory(Intent.CATEGORY_BROWSABLE)
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        if (!canResolveNonBrowser(context, intent)) return false
        return try {
            context.startActivity(intent)
            true
        } catch (_: ActivityNotFoundException) {
            false
        }
    }

    private fun canResolveNonBrowser(context: Context, intent: Intent): Boolean {
        val pm = context.packageManager
        val info = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pm.resolveActivity(
                intent,
                PackageManager.ResolveInfoFlags.of(PackageManager.MATCH_DEFAULT_ONLY.toLong())
            )
        } else {
            @Suppress("DEPRECATION")
            pm.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
        } ?: return false

        return info.activityInfo.packageName != context.packageName
    }
}

