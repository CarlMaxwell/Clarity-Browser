package com.clarity.browser.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clarity.browser.ui.theme.ClarityType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.ConcurrentHashMap

private enum class TabFaviconTone {
    RAW,
    TINT_MONO,
    LIGHT_PLATE
}

private data class CachedTabFavicon(
    val bitmap: ImageBitmap,
    val tone: TabFaviconTone
)

private object TabFaviconMemoryCache {
    val entries = ConcurrentHashMap<String, CachedTabFavicon>()
}

private fun extractFaviconHost(rawUrl: String): String {
    val trimmed = rawUrl.trim()
    if (trimmed.isEmpty() || trimmed.startsWith("about:") || trimmed.startsWith("clarity:")) {
        return ""
    }
    val normalized = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
    return runCatching { Uri.parse(normalized).host?.lowercase() }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        .orEmpty()
}

private fun classifyFaviconTone(bitmap: Bitmap): TabFaviconTone {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return TabFaviconTone.RAW

    val stepX = (w / 12).coerceAtLeast(1)
    val stepY = (h / 12).coerceAtLeast(1)
    val hsv = FloatArray(3)

    var total = 0
    var opaque = 0
    var darkNeutral = 0
    var brightOpaque = 0

    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bitmap.getPixel(x, y)
            total++
            if (AndroidColor.alpha(px) >= 140) {
                opaque++
                val r = AndroidColor.red(px)
                val g = AndroidColor.green(px)
                val b = AndroidColor.blue(px)
                val lum = (0.299f * r + 0.587f * g + 0.114f * b) / 255f
                AndroidColor.RGBToHSV(r, g, b, hsv)
                val sat = hsv[1]
                if (lum < 0.32f && sat < 0.25f) darkNeutral++
                if (lum > 0.85f && sat < 0.15f) brightOpaque++
            }
            x += stepX
        }
        y += stepY
    }

    if (total == 0 || opaque == 0) return TabFaviconTone.RAW
    val transparentRatio = 1f - (opaque.toFloat() / total)
    val darkNeutralRatio = darkNeutral.toFloat() / opaque
    val brightOpaqueRatio = brightOpaque.toFloat() / total

    return when {
        transparentRatio >= 0.12f && darkNeutralRatio >= 0.72f -> TabFaviconTone.TINT_MONO
        transparentRatio < 0.05f && brightOpaqueRatio >= 0.40f -> TabFaviconTone.LIGHT_PLATE
        else -> TabFaviconTone.RAW
    }
}

private fun loadOrFetchTabFavicon(context: Context, host: String): CachedTabFavicon? {
    if (host.isBlank() || !host.contains(".")) return null
    TabFaviconMemoryCache.entries[host]?.let { return it }

    val cacheDir = File(context.cacheDir, "favicons").apply { if (!exists()) mkdirs() }
    val safeName = host.replace(Regex("[^a-z0-9._-]"), "_") + ".png"
    val cacheFile = File(cacheDir, safeName)

    if (cacheFile.exists()) {
        val cached = runCatching {
            BitmapFactory.decodeFile(cacheFile.absolutePath)?.let { bmp ->
                CachedTabFavicon(
                    bitmap = bmp.asImageBitmap(),
                    tone = classifyFaviconTone(bmp)
                )
            }
        }.getOrNull()
        if (cached != null) {
            TabFaviconMemoryCache.entries[host] = cached
            return cached
        }
    }

    val encodedHost = Uri.encode(host)
    val candidates = listOf(
        "https://www.google.com/s2/favicons?domain=$encodedHost&sz=64",
        "https://icons.duckduckgo.com/ip3/$encodedHost.ico"
    )

    for (candidate in candidates) {
        var conn: HttpURLConnection? = null
        val bmp = try {
            conn = (URL(candidate).openConnection() as HttpURLConnection).apply {
                connectTimeout = 3000
                readTimeout = 3000
                instanceFollowRedirects = true
                setRequestProperty("User-Agent", "Mozilla/5.0 (Android) ClarityBrowser")
            }
            if (conn.responseCode in 200..299) {
                conn.inputStream.use { BitmapFactory.decodeStream(it) }
                    ?.takeIf { it.width >= 16 && it.height >= 16 }
            } else {
                null
            }
        } catch (_: Throwable) {
            null
        } finally {
            conn?.disconnect()
        } ?: continue

        runCatching {
            FileOutputStream(cacheFile).use { out ->
                bmp.compress(Bitmap.CompressFormat.PNG, 90, out)
                out.flush()
            }
        }
        val loaded = CachedTabFavicon(
            bitmap = bmp.asImageBitmap(),
            tone = classifyFaviconTone(bmp)
        )
        TabFaviconMemoryCache.entries[host] = loaded
        return loaded
    }

    return null
}

@Composable
fun TabFaviconBadge(
    url: String,
    title: String,
    modifier: Modifier = Modifier,
    size: Dp = 20.dp,
    cornerRadius: Dp = 6.dp
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDarkSurface = colors.surfaceContainerLowest.luminance() < 0.5f
    val host = remember(url) { extractFaviconHost(url) }

    val cached = remember(host) {
        if (host.isNotEmpty()) TabFaviconMemoryCache.entries[host] else null
    }
    val favicon by produceState(initialValue = cached, key1 = host) {
        value = if (host.isNotEmpty()) {
            withContext(Dispatchers.IO) { loadOrFetchTabFavicon(context, host) }
        } else {
            null
        }
    }

    val loaded = favicon
    val shape = RoundedCornerShape(cornerRadius)

    when {
        loaded != null && loaded.tone == TabFaviconTone.TINT_MONO -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Image(
                    bitmap = loaded.bitmap,
                    contentDescription = null,
                    contentScale = ContentScale.Fit,
                    filterQuality = FilterQuality.High,
                    colorFilter = ColorFilter.tint(colors.onSurface),
                    modifier = Modifier.size(size * 0.9f)
                )
            }
        }

        loaded != null && loaded.tone == TabFaviconTone.LIGHT_PLATE -> {
            Surface(
                shape = shape,
                color = Color(0xFFF3F5F3),
                border = if (isDarkSurface) null else BorderStroke(
                    0.5.dp,
                    colors.outlineVariant.copy(alpha = 0.45f)
                ),
                modifier = modifier.size(size)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.1f),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = loaded.bitmap,
                        contentDescription = null,
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        loaded != null -> {
            Image(
                bitmap = loaded.bitmap,
                contentDescription = null,
                contentScale = ContentScale.Fit,
                filterQuality = FilterQuality.High,
                modifier = modifier
                    .size(size)
                    .clip(shape)
            )
        }

        else -> {
            val monogram = (title.trim().firstOrNull()
                ?: host.removePrefix("www.").firstOrNull()
                ?: 'C').uppercaseChar().toString()

            Box(
                modifier = modifier
                    .size(size)
                    .clip(CircleShape)
                    .background(colors.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = monogram,
                    style = ClarityType.Caption.copy(
                        fontSize = (size.value * 0.54f).sp,
                        fontWeight = FontWeight.Bold
                    ),
                    color = colors.onSecondaryContainer
                )
            }
        }
    }
}
