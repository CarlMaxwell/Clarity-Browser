package com.clarity.browser.ui.components

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Color as AndroidColor
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.ChatBubble
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Language
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Newspaper
import androidx.compose.material.icons.rounded.Photo
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.ShoppingBag
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Work
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.SwipeToDismissBox
import androidx.compose.material3.SwipeToDismissBoxValue
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberSwipeToDismissBoxState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.em
import androidx.compose.ui.unit.sp
import androidx.core.graphics.get
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.clarity.browser.ui.theme.ClarityType
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream
import java.net.HttpURLConnection
import java.net.URL
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlin.time.Duration.Companion.milliseconds

// Kept for SavedLink storage compatibility with BrowserScreen
enum class TileSize(val label: String) {
    SMALL("Small"),
    MEDIUM("Medium"),
    WIDE("Wide")
}

data class SavedLink(
    val title: String,
    val url: String,
    // null = website logo (default); "file:<name>" = gallery picture; preset key = Material icon
    val iconKey: String? = null,
    val tileColorArgb: Long? = null,
    val tileSize: TileSize = TileSize.MEDIUM
)

private const val CUSTOM_ICON_PREFIX = "file:"
private const val EASTER_EGG_SWIPE_TARGET = 7
private const val EASTER_EGG_RESET_MS = 4000L

private enum class FaviconStyle {
    RAW,          // Colorful or self-backed icon (Google, Figma, YouTube)
    TINT_MONO,    // Transparent dark monochrome glyph (GitHub, Apple)
    LIGHT_PLATE   // Dark icon baked onto an opaque white square
}

private data class LoadedFavicon(
    val bitmap: ImageBitmap,
    val style: FaviconStyle
)

private val SavedLinkIconChoices: List<Pair<String, ImageVector>> = listOf(
    "globe" to Icons.Rounded.Language,
    "star" to Icons.Rounded.Star,
    "code" to Icons.Rounded.Code,
    "public" to Icons.Rounded.Public,
    "play" to Icons.Rounded.PlayArrow,
    "shopping" to Icons.Rounded.ShoppingBag,
    "news" to Icons.Rounded.Newspaper,
    "photo" to Icons.Rounded.Photo,
    "music" to Icons.Rounded.MusicNote,
    "chat" to Icons.Rounded.ChatBubble,
    "search" to Icons.Rounded.Search,
    "work" to Icons.Rounded.Work,
    "school" to Icons.Rounded.School,
    "heart" to Icons.Rounded.Favorite,
    "bolt" to Icons.Rounded.Bolt
)

private val AccentColorPresets: List<Long?> = listOf(
    null,           // Clean default
    0xFF2B579A,     // Cobalt
    0xFF008299,     // Teal
    0xFF008A00,     // Emerald
    0xFFD24726,     // Terracotta
    0xFFA20025,     // Crimson
    0xFF6A00FF,     // Plum
    0xFF3E4A59      // Slate
)

private fun resolvePresetIcon(key: String?): ImageVector? {
    if (key.isNullOrBlank() || key.startsWith(CUSTOM_ICON_PREFIX)) return null
    return SavedLinkIconChoices.firstOrNull { it.first == key }?.second
}

private fun isPresetIconKey(key: String?): Boolean = resolvePresetIcon(key) != null

private object LinkIconMemoryCache {
    val favicons = ConcurrentHashMap<String, LoadedFavicon>()
    val customPictures = ConcurrentHashMap<String, ImageBitmap>()
}

private fun normalizeLinkUrl(raw: String): String {
    val trimmed = raw.trim()
    if (trimmed.isEmpty()) return ""
    return if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
        trimmed
    } else {
        "https://$trimmed"
    }
}

private fun extractRawHost(url: String): String {
    val normalized = normalizeLinkUrl(url)
    if (normalized.isEmpty()) return ""
    return runCatching { normalized.toUri().host?.lowercase() }
        .getOrNull()
        ?.takeIf { it.isNotBlank() }
        ?: normalized
            .removePrefix("https://")
            .removePrefix("http://")
            .substringBefore("/")
            .substringBefore("?")
            .lowercase()
}

private fun linkHostLabel(url: String): String =
    extractRawHost(url).removePrefix("www.")

private fun formatSearchPlaceholder(engineLabel: String): String {
    val clean = engineLabel.trim().lowercase()
    return when {
        clean.isEmpty() -> "search"
        clean.endsWith("search") -> clean
        else -> "$clean search"
    }
}

private fun customIconsDir(context: Context): File =
    File(context.filesDir, "link_icons").apply { if (!exists()) mkdirs() }

private fun faviconCacheDir(context: Context): File =
    File(context.cacheDir, "favicons").apply { if (!exists()) mkdirs() }

private fun analyzeFaviconStyle(bitmap: Bitmap): FaviconStyle {
    val w = bitmap.width
    val h = bitmap.height
    if (w <= 0 || h <= 0) return FaviconStyle.RAW

    val stepX = (w / 16).coerceAtLeast(1)
    val stepY = (h / 16).coerceAtLeast(1)
    val hsv = FloatArray(3)

    var total = 0
    var opaque = 0
    var darkNeutral = 0
    var brightOpaque = 0

    var y = 0
    while (y < h) {
        var x = 0
        while (x < w) {
            val px = bitmap[x, y]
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

    if (total == 0 || opaque == 0) return FaviconStyle.RAW
    val transparentRatio = 1f - (opaque.toFloat() / total)
    val darkNeutralRatio = darkNeutral.toFloat() / opaque
    val brightOpaqueRatio = brightOpaque.toFloat() / total

    return when {
        transparentRatio >= 0.12f && darkNeutralRatio >= 0.72f -> FaviconStyle.TINT_MONO
        transparentRatio < 0.05f && brightOpaqueRatio >= 0.40f -> FaviconStyle.LIGHT_PLATE
        else -> FaviconStyle.RAW
    }
}

private fun saveCustomLinkPicture(context: Context, uri: Uri): String? {
    return runCatching {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, bounds)
        }
        val rawW = bounds.outWidth
        val rawH = bounds.outHeight
        if (rawW <= 0 || rawH <= 0) return null

        var sample = 1
        while (minOf(rawW / sample, rawH / sample) > 512) {
            sample *= 2
        }

        val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sample }
        val decoded = context.contentResolver.openInputStream(uri)?.use {
            BitmapFactory.decodeStream(it, null, decodeOpts)
        } ?: return null

        val side = minOf(decoded.width, decoded.height)
        val x = (decoded.width - side) / 2
        val y = (decoded.height - side) / 2
        val cropped = Bitmap.createBitmap(decoded, x, y, side, side)
        if (cropped !== decoded) decoded.recycle()

        val target = 256.coerceAtMost(side)
        val finalBmp = if (side > target) {
            cropped.scale(target, target).also {
                if (it !== cropped) cropped.recycle()
            }
        } else {
            cropped
        }

        val fileName = "${UUID.randomUUID()}.png"
        val outFile = File(customIconsDir(context), fileName)
        FileOutputStream(outFile).use { out ->
            finalBmp.compress(Bitmap.CompressFormat.PNG, 94, out)
            out.flush()
        }
        val key = "$CUSTOM_ICON_PREFIX$fileName"
        LinkIconMemoryCache.customPictures[key] = finalBmp.asImageBitmap()
        key
    }.getOrNull()
}

private fun loadCustomLinkPicture(context: Context, iconKey: String): ImageBitmap? {
    LinkIconMemoryCache.customPictures[iconKey]?.let { return it }
    val fileName = iconKey.removePrefix(CUSTOM_ICON_PREFIX)
    if (fileName.isBlank()) return null
    return runCatching {
        val file = File(customIconsDir(context), fileName)
        if (!file.exists()) return null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()?.also {
            LinkIconMemoryCache.customPictures[iconKey] = it
        }
    }.getOrNull()
}

private fun deleteCustomLinkPicture(context: Context, iconKey: String?) {
    if (iconKey == null || !iconKey.startsWith(CUSTOM_ICON_PREFIX)) return
    LinkIconMemoryCache.customPictures.remove(iconKey)
    runCatching {
        val fileName = iconKey.removePrefix(CUSTOM_ICON_PREFIX)
        if (fileName.isNotBlank()) {
            File(customIconsDir(context), fileName).delete()
        }
    }
}

private fun downloadBitmap(urlString: String): Bitmap? {
    var conn: HttpURLConnection? = null
    return try {
        conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 4000
            readTimeout = 4000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", "Mozilla/5.0 (Android) ClarityBrowser")
        }
        if (conn.responseCode in 200..299) {
            conn.inputStream.use { stream ->
                BitmapFactory.decodeStream(stream)
            }?.takeIf { it.width >= 16 && it.height >= 16 }
        } else {
            null
        }
    } catch (_: Throwable) {
        null
    } finally {
        conn?.disconnect()
    }
}

private fun loadOrFetchWebsiteLogo(context: Context, url: String): LoadedFavicon? {
    val host = extractRawHost(url)
    if (host.isBlank() || !host.contains(".")) return null

    LinkIconMemoryCache.favicons[host]?.let { return it }

    val safeName = host.replace(Regex("[^a-z0-9._-]"), "_") + ".png"
    val cacheFile = File(faviconCacheDir(context), safeName)
    if (cacheFile.exists()) {
        val cached = runCatching {
            BitmapFactory.decodeFile(cacheFile.absolutePath)?.let { bmp ->
                LoadedFavicon(
                    bitmap = bmp.asImageBitmap(),
                    style = analyzeFaviconStyle(bmp)
                )
            }
        }.getOrNull()
        if (cached != null) {
            LinkIconMemoryCache.favicons[host] = cached
            return cached
        }
    }

    val encodedHost = Uri.encode(host)
    val candidates = listOf(
        "https://www.google.com/s2/favicons?domain=$encodedHost&sz=128",
        "https://icons.duckduckgo.com/ip3/$encodedHost.ico",
        "https://$host/apple-touch-icon.png",
        "https://$host/favicon.ico"
    )

    for (candidate in candidates) {
        val bmp = downloadBitmap(candidate) ?: continue
        val scaled = if (bmp.width > 128 || bmp.height > 128) {
            bmp.scale(128, 128).also {
                if (it !== bmp) bmp.recycle()
            }
        } else {
            bmp
        }
        runCatching {
            FileOutputStream(cacheFile).use { out ->
                scaled.compress(Bitmap.CompressFormat.PNG, 92, out)
                out.flush()
            }
        }
        val loaded = LoadedFavicon(
            bitmap = scaled.asImageBitmap(),
            style = analyzeFaviconStyle(scaled)
        )
        LinkIconMemoryCache.favicons[host] = loaded
        return loaded
    }

    return null
}

/**
 * Renders:
 * 1) Preset Material icon (bare on Immersion canvas when default color, or tinted badge otherwise)
 * 2) Custom gallery photo (edge-to-edge rounded square)
 * 3) Auto-fetched website logo (bare on Immersion canvas; monochrome glyphs tint to onSurface)
 * 4) Letter monogram fallback
 */
@Composable
private fun SavedLinkIconBadge(
    title: String,
    url: String,
    iconKey: String?,
    fallbackColorArgb: Long?,
    modifier: Modifier = Modifier,
    size: Dp = 30.dp,
    cornerRadius: Dp = 8.dp,
    bareOnCanvas: Boolean = false
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val isDarkSurface = colors.surfaceContainerLowest.luminance() < 0.5f
    val presetIcon = remember(iconKey) { resolvePresetIcon(iconKey) }
    val customIconKey = iconKey?.takeIf { it.startsWith(CUSTOM_ICON_PREFIX) }

    val cachedCustom = remember(customIconKey) {
        customIconKey?.let { LinkIconMemoryCache.customPictures[it] }
    }
    val cachedFavicon = remember(presetIcon, customIconKey, url) {
        if (presetIcon == null && customIconKey == null) {
            LinkIconMemoryCache.favicons[extractRawHost(url)]
        } else {
            null
        }
    }

    val customBitmap by produceState(
        initialValue = cachedCustom,
        key1 = customIconKey
    ) {
        value = if (customIconKey != null) {
            withContext(Dispatchers.IO) { loadCustomLinkPicture(context, customIconKey) }
        } else {
            null
        }
    }

    val favicon by produceState(
        initialValue = cachedFavicon,
        key1 = presetIcon,
        key2 = customIconKey,
        key3 = url
    ) {
        value = if (presetIcon == null && customIconKey == null) {
            withContext(Dispatchers.IO) { loadOrFetchWebsiteLogo(context, url) }
        } else {
            null
        }
    }

    val shape = RoundedCornerShape(cornerRadius)
    val loadedCustomBitmap = customBitmap
    val loadedFavicon = favicon

    when {
        presetIcon != null && bareOnCanvas && fallbackColorArgb == null -> {
            Box(
                modifier = modifier.size(size),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = presetIcon,
                    contentDescription = title,
                    tint = colors.onSurface,
                    modifier = Modifier.size(size * 0.86f)
                )
            }
        }

        presetIcon != null -> {
            val bg = fallbackColorArgb?.let { Color(it) } ?: colors.primaryContainer
            val fg = if (fallbackColorArgb != null) Color.White else colors.onPrimaryContainer

            Surface(
                shape = shape,
                color = bg,
                contentColor = fg,
                modifier = modifier.size(size)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = presetIcon,
                        contentDescription = title,
                        modifier = Modifier.size(size * 0.56f)
                    )
                }
            }
        }

        loadedCustomBitmap != null && customIconKey != null -> {
            Image(
                bitmap = loadedCustomBitmap,
                contentDescription = title,
                contentScale = ContentScale.Crop,
                filterQuality = FilterQuality.High,
                modifier = modifier
                    .size(size)
                    .clip(shape)
            )
        }

        loadedFavicon != null && bareOnCanvas -> {
            when (loadedFavicon.style) {
                FaviconStyle.TINT_MONO -> {
                    Box(
                        modifier = modifier.size(size),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = loadedFavicon.bitmap,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.High,
                            colorFilter = ColorFilter.tint(colors.onSurface),
                            modifier = Modifier.size(size * 0.92f)
                        )
                    }
                }

                FaviconStyle.LIGHT_PLATE -> {
                    Surface(
                        shape = shape,
                        color = Color(0xFFF3F5F3),
                        border = if (isDarkSurface) {
                            null
                        } else {
                            BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.4f))
                        },
                        modifier = modifier.size(size)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(size * 0.10f),
                            contentAlignment = Alignment.Center
                        ) {
                            Image(
                                bitmap = loadedFavicon.bitmap,
                                contentDescription = title,
                                contentScale = ContentScale.Fit,
                                filterQuality = FilterQuality.High,
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    }
                }

                FaviconStyle.RAW -> {
                    Box(
                        modifier = modifier.size(size),
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            bitmap = loadedFavicon.bitmap,
                            contentDescription = title,
                            contentScale = ContentScale.Fit,
                            filterQuality = FilterQuality.High,
                            modifier = Modifier
                                .size(size * 0.94f)
                                .clip(RoundedCornerShape(6.dp))
                        )
                    }
                }
            }
        }

        loadedFavicon != null -> {
            Surface(
                shape = shape,
                color = Color(0xFFF6F7F9),
                border = BorderStroke(0.75.dp, colors.outlineVariant.copy(alpha = 0.55f)),
                modifier = modifier.size(size)
            ) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(size * 0.16f),
                    contentAlignment = Alignment.Center
                ) {
                    Image(
                        bitmap = loadedFavicon.bitmap,
                        contentDescription = title,
                        contentScale = ContentScale.Fit,
                        filterQuality = FilterQuality.High,
                        modifier = Modifier.fillMaxSize()
                    )
                }
            }
        }

        else -> {
            val monogram = (title.trim().firstOrNull()
                ?: linkHostLabel(url).firstOrNull()
                ?: 'W').uppercaseChar().toString()
            val bg = if (bareOnCanvas) {
                colors.secondaryContainer
            } else {
                fallbackColorArgb?.let { Color(it) } ?: colors.primaryContainer
            }
            val fg = if (bareOnCanvas) {
                colors.onSecondaryContainer
            } else if (fallbackColorArgb != null) {
                Color.White
            } else {
                colors.onPrimaryContainer
            }

            Surface(
                shape = shape,
                color = bg,
                contentColor = fg,
                modifier = modifier.size(size)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = monogram,
                        fontSize = (size.value * 0.46f).sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }
    }
}

@Composable
fun HomeGestureContainer(
    favorites: List<SavedLink>,
    onOpenUrl: (String) -> Unit,
    onSwipeUpOpenTabs: () -> Unit,
    modifier: Modifier = Modifier,
    homeExperienceMode: HomeExperienceMode = HomeExperienceMode.CLASSIC,
    showStartBar: Boolean = true,
    searchEngineLabel: String = "",
    @Suppress("UNUSED_PARAMETER") strictProtection: Boolean = true,
    swipeDownEnabled: Boolean = true,
    swipeUpEnabled: Boolean = true,
    onAddFavorite: (SavedLink) -> Unit = {},
    onDeleteFavorite: (SavedLink) -> Unit = {},
    onEditFavorite: (SavedLink, SavedLink) -> Unit = { _, _ -> },
    onSearchClick: (() -> Unit)? = null,
    onOpenHistory: (() -> Unit)? = null,
    onOpenSettings: (() -> Unit)? = null,
    onSettingsBoundsChanged: ((Rect) -> Unit)? = null,
    onEasterEggTriggered: (() -> Unit)? = null,
    content: @Composable BoxScope.() -> Unit
) {
    val context = LocalContext.current
    val haptic = LocalHapticFeedback.current
    var isDrawerOpen by remember { mutableStateOf(false) }
    var dragAccumulated by remember { mutableFloatStateOf(0f) }

    var contextMenuLink by remember { mutableStateOf<SavedLink?>(null) }
    var editingLink by remember { mutableStateOf<SavedLink?>(null) }
    var isAddingNewLink by remember { mutableStateOf(false) }

    var easterEggSwipes by remember { mutableIntStateOf(0) }
    var showEasterEggDialog by remember { mutableStateOf(false) }

    val thresholdPx = with(LocalDensity.current) { 56.dp.toPx() }
    val latestSwipeDownEnabled by rememberUpdatedState(swipeDownEnabled)
    val latestOnSwipeUp by rememberUpdatedState(onSwipeUpOpenTabs)
    val latestOnEasterEggTriggered by rememberUpdatedState(onEasterEggTriggered)

    LaunchedEffect(easterEggSwipes) {
        if (easterEggSwipes in 1 until EASTER_EGG_SWIPE_TARGET) {
            delay(EASTER_EGG_RESET_MS.milliseconds)
            easterEggSwipes = 0
        }
    }

    fun registerEasterEggSwipe() {
        val nextCount = easterEggSwipes + 1
        if (nextCount >= EASTER_EGG_SWIPE_TARGET) {
            easterEggSwipes = 0
            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
            val callback = latestOnEasterEggTriggered
            if (callback != null) {
                callback()
            } else {
                showEasterEggDialog = true
            }
        } else {
            easterEggSwipes = nextCount
            if (nextCount >= EASTER_EGG_SWIPE_TARGET - 2) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            }
        }
    }
    val latestRegisterEasterEggSwipe by rememberUpdatedState(::registerEasterEggSwipe)

    fun openEditorFor(link: SavedLink) {
        isAddingNewLink = false
        editingLink = link
    }

    fun openAddDialog() {
        isAddingNewLink = true
        editingLink = SavedLink(title = "", url = "")
    }

    fun deleteFavoriteLink(link: SavedLink) {
        deleteCustomLinkPicture(context, link.iconKey)
        onDeleteFavorite(link)
    }

    if (homeExperienceMode == HomeExperienceMode.IMMERSION) {
        Box(modifier = modifier) {
            ImmersionStartPage(
                favorites = favorites,
                searchEngineLabel = searchEngineLabel,
                showStartBar = showStartBar,
                swipeUpEnabled = swipeUpEnabled,
                onOpenUrl = onOpenUrl,
                onSwipeUpOpenTabs = onSwipeUpOpenTabs,
                onAddRequest = ::openAddDialog,
                onEditRequest = ::openEditorFor,
                onDeleteRequest = ::deleteFavoriteLink,
                onSearchClick = onSearchClick,
                onOpenHistory = onOpenHistory,
                onOpenSettings = onOpenSettings,
                onSettingsBoundsChanged = onSettingsBoundsChanged,
                onRegisterEasterEggSwipe = { latestRegisterEasterEggSwipe() },
                modifier = Modifier.fillMaxSize()
            )

            editingLink?.let { target ->
                SavedLinkEditorDialog(
                    initial = target,
                    isNew = isAddingNewLink,
                    onSave = { updated ->
                        if (target.iconKey != updated.iconKey) {
                            deleteCustomLinkPicture(context, target.iconKey)
                        }
                        if (isAddingNewLink) {
                            onAddFavorite(updated)
                        } else {
                            onEditFavorite(target, updated)
                        }
                        editingLink = null
                    },
                    onDismiss = { editingLink = null }
                )
            }

            if (showEasterEggDialog) {
                StartPageEasterEggDialog(onDismiss = { showEasterEggDialog = false })
            }
        }
        return
    }

    // CLASSIC mode: start page canvas + pull-down Favorites drawer
    Box(
        modifier = modifier.pointerInput(Unit) {
            detectVerticalDragGestures(
                onDragStart = { dragAccumulated = 0f },
                onDragEnd = {
                    when {
                        dragAccumulated > thresholdPx -> {
                            if (latestSwipeDownEnabled) {
                                isDrawerOpen = true
                            }
                            latestRegisterEasterEggSwipe()
                        }
                        dragAccumulated < -thresholdPx -> {
                            latestOnSwipeUp()
                        }
                    }
                    dragAccumulated = 0f
                },
                onDragCancel = { dragAccumulated = 0f },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    dragAccumulated += dragAmount
                }
            )
        }
    ) {
        content()

        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = fadeIn(),
            exit = fadeOut()
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = { isDrawerOpen = false }
                    )
            )
        }

        AnimatedVisibility(
            visible = isDrawerOpen,
            enter = slideInVertically(
                animationSpec = spring(
                    dampingRatio = 0.86f,
                    stiffness = Spring.StiffnessMediumLow
                )
            ) { -it } + fadeIn(),
            exit = slideOutVertically { -it } + fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            var drawerPullY by remember { mutableFloatStateOf(0f) }

            Surface(
                shape = RoundedCornerShape(bottomStart = 30.dp, bottomEnd = 30.dp),
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                tonalElevation = 6.dp,
                shadowElevation = 12.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { drawerPullY = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                drawerPullY += dragAmount
                            },
                            onDragEnd = {
                                if (drawerPullY >= thresholdPx) {
                                    latestRegisterEasterEggSwipe()
                                }
                                drawerPullY = 0f
                            },
                            onDragCancel = { drawerPullY = 0f }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    )
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .statusBarsPadding()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Favorites",
                            style = ClarityType.Title2,
                            fontWeight = FontWeight.Bold
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            FilledTonalIconButton(onClick = ::openAddDialog) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = "Add to Favorites"
                                )
                            }
                            FilledTonalIconButton(onClick = { isDrawerOpen = false }) {
                                Icon(
                                    imageVector = Icons.Rounded.Close,
                                    contentDescription = "Close Favorites"
                                )
                            }
                        }
                    }

                    if (favorites.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(120.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "No favorites saved yet",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        LazyColumn(
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 320.dp)
                        ) {
                            itemsIndexed(
                                items = favorites,
                                key = { index, link -> "fav_${index}_${link.url}" }
                            ) { _, link ->
                                val dismissState = rememberSwipeToDismissBoxState()

                                LaunchedEffect(dismissState.currentValue, link) {
                                    if (dismissState.currentValue == SwipeToDismissBoxValue.StartToEnd ||
                                        dismissState.currentValue == SwipeToDismissBoxValue.EndToStart
                                    ) {
                                        deleteFavoriteLink(link)
                                    }
                                }

                                Box {
                                    SwipeToDismissBox(
                                        state = dismissState,
                                        backgroundContent = {
                                            val align = when (dismissState.dismissDirection) {
                                                SwipeToDismissBoxValue.StartToEnd -> Alignment.CenterStart
                                                else -> Alignment.CenterEnd
                                            }
                                            Box(
                                                modifier = Modifier
                                                    .fillMaxSize()
                                                    .clip(RoundedCornerShape(18.dp))
                                                    .background(MaterialTheme.colorScheme.errorContainer)
                                                    .padding(horizontal = 20.dp),
                                                contentAlignment = align
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = "Delete",
                                                    tint = MaterialTheme.colorScheme.onErrorContainer
                                                )
                                            }
                                        }
                                    ) {
                                        Surface(
                                            shape = RoundedCornerShape(18.dp),
                                            color = MaterialTheme.colorScheme.surfaceContainerHigh,
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(18.dp))
                                                .combinedClickable(
                                                    onClick = {
                                                        isDrawerOpen = false
                                                        onOpenUrl(link.url)
                                                    },
                                                    onLongClick = {
                                                        contextMenuLink = link
                                                    }
                                                )
                                        ) {
                                            Row(
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 14.dp, vertical = 11.dp),
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                                            ) {
                                                SavedLinkIconBadge(
                                                    title = link.title,
                                                    url = link.url,
                                                    iconKey = link.iconKey,
                                                    fallbackColorArgb = link.tileColorArgb,
                                                    size = 36.dp,
                                                    cornerRadius = 10.dp
                                                )
                                                Column(modifier = Modifier.weight(1f)) {
                                                    Text(
                                                        text = link.title,
                                                        style = MaterialTheme.typography.bodyLarge,
                                                        fontWeight = FontWeight.Medium,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                    Text(
                                                        text = linkHostLabel(link.url),
                                                        style = MaterialTheme.typography.bodySmall,
                                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                        }
                                    }

                                    DropdownMenu(
                                        expanded = contextMenuLink == link,
                                        onDismissRequest = { contextMenuLink = null }
                                    ) {
                                        DropdownMenuItem(
                                            text = { Text("Edit details & icon") },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.Edit,
                                                    contentDescription = null
                                                )
                                            },
                                            onClick = {
                                                contextMenuLink = null
                                                openEditorFor(link)
                                            }
                                        )
                                        DropdownMenuItem(
                                            text = {
                                                Text(
                                                    text = "Delete",
                                                    color = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            leadingIcon = {
                                                Icon(
                                                    imageVector = Icons.Rounded.DeleteOutline,
                                                    contentDescription = null,
                                                    tint = MaterialTheme.colorScheme.error
                                                )
                                            },
                                            onClick = {
                                                contextMenuLink = null
                                                deleteFavoriteLink(link)
                                            }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(40.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                    )
                }
            }
        }

        editingLink?.let { target ->
            SavedLinkEditorDialog(
                initial = target,
                isNew = isAddingNewLink,
                onSave = { updated ->
                    if (target.iconKey != updated.iconKey) {
                        deleteCustomLinkPicture(context, target.iconKey)
                    }
                    if (isAddingNewLink) {
                        onAddFavorite(updated)
                    } else {
                        onEditFavorite(target, updated)
                    }
                    editingLink = null
                },
                onDismiss = { editingLink = null }
            )
        }

        if (showEasterEggDialog) {
            StartPageEasterEggDialog(onDismiss = { showEasterEggDialog = false })
        }
    }
}

/**
 * Immersion start page:
 * Full-bleed vertical gradient, bold "where to?" hero header,
 * bare icons + bold lowercase titles, and optional Zen floating bottom bar
 * (history · search pill · settings) hidden cleanly in Classic mode.
 */
@Composable
private fun ImmersionStartPage(
    favorites: List<SavedLink>,
    searchEngineLabel: String,
    showStartBar: Boolean,
    swipeUpEnabled: Boolean,
    onOpenUrl: (String) -> Unit,
    onSwipeUpOpenTabs: () -> Unit,
    onAddRequest: () -> Unit,
    onEditRequest: (SavedLink) -> Unit,
    onDeleteRequest: (SavedLink) -> Unit,
    onSearchClick: (() -> Unit)?,
    onOpenHistory: (() -> Unit)?,
    onOpenSettings: (() -> Unit)?,
    onSettingsBoundsChanged: ((Rect) -> Unit)?,
    onRegisterEasterEggSwipe: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val density = LocalDensity.current
    val swipeThresholdPx = with(density) { 40.dp.toPx() }
    val easterEggThresholdPx = with(density) { 56.dp.toPx() }
    val latestOnSwipeUp by rememberUpdatedState(onSwipeUpOpenTabs)
    val latestOnRegisterEasterEggSwipe by rememberUpdatedState(onRegisterEasterEggSwipe)

    val isDarkSurface = colors.surfaceContainerLowest.luminance() < 0.5f
    val bottomOverlayColor = if (isDarkSurface) Color.Black else colors.surfaceContainerLowest
    val topTintColor = if (isDarkSurface) {
        lerp(Color.Black, colors.primaryContainer, 0.50f)
    } else {
        lerp(colors.surfaceContainerLowest, colors.primaryContainer, 0.55f)
    }
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val effectiveNavBottomPadding = if (showStartBar) navBottomPadding else 0.dp
    val bottomGradientHeight = if (showStartBar) {
        navBottomPadding + 24.dp + 56.dp + 56.dp
    } else {
        96.dp
    }

    val hasBottomBar = showStartBar &&
            onSearchClick != null &&
            onOpenHistory != null &&
            onOpenSettings != null
    val bottomContentPadding = when {
        hasBottomBar -> 112.dp + navBottomPadding
        swipeUpEnabled -> 44.dp + effectiveNavBottomPadding
        else -> 20.dp + effectiveNavBottomPadding
    }

    val pillColor = if (isDarkSurface) {
        colors.surfaceContainerHigh.copy(alpha = 0.90f)
    } else {
        colors.surfaceContainerLowest.copy(alpha = 0.92f)
    }
    val actionButtonColor = colors.secondaryContainer
    val actionButtonContentColor = colors.onSecondaryContainer

    var headerDragY by remember { mutableFloatStateOf(0f) }

    Box(
        modifier = modifier
            .clipToBounds()
            .drawBehind {
                drawRect(color = topTintColor)
                val startY = (size.height - bottomGradientHeight.toPx()).coerceAtLeast(0f)
                drawRect(
                    brush = Brush.verticalGradient(
                        colors = listOf(Color.Transparent, bottomOverlayColor),
                        startY = startY,
                        endY = size.height
                    )
                )
            }
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { headerDragY = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                headerDragY += dragAmount
                            },
                            onDragEnd = {
                                if (headerDragY >= easterEggThresholdPx) {
                                    latestOnRegisterEasterEggSwipe()
                                }
                                headerDragY = 0f
                            },
                            onDragCancel = { headerDragY = 0f }
                        )
                    }
                    .padding(start = 24.dp, end = 16.dp, top = 24.dp, bottom = 12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "where to?",
                    fontSize = 56.sp,
                    letterSpacing = (-0.06).em,
                    fontWeight = FontWeight.ExtraBold,
                    maxLines = 1,
                    softWrap = false,
                    color = colors.onSurface,
                    modifier = Modifier.weight(1f)
                )

                IconButton(
                    onClick = onAddRequest,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Add shortcut",
                        tint = colors.onSurfaceVariant.copy(alpha = 0.72f),
                        modifier = Modifier.size(24.dp)
                    )
                }
            }

            ImmersionLinkList(
                items = favorites,
                emptyText = "no shortcuts yet",
                onOpenUrl = onOpenUrl,
                onAdd = onAddRequest,
                onEdit = onEditRequest,
                onDelete = onDeleteRequest,
                onRegisterEasterEggSwipe = { latestOnRegisterEasterEggSwipe() },
                easterEggThresholdPx = easterEggThresholdPx,
                bottomContentPadding = bottomContentPadding,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                    .drawWithContent {
                        drawContent()
                        if (size.height > 0f && hasBottomBar) {
                            val solidEnd = ((size.height - (116.dp + navBottomPadding).toPx()) / size.height)
                                .coerceIn(0f, 1f)
                            val fadeEnd = ((size.height - (64.dp + navBottomPadding).toPx()) / size.height)
                                .coerceIn(solidEnd, 1f)
                            drawRect(
                                brush = Brush.verticalGradient(
                                    0f to Color.Black,
                                    solidEnd to Color.Black,
                                    fadeEnd to Color.Transparent,
                                    1f to Color.Transparent
                                ),
                                blendMode = BlendMode.DstIn
                            )
                        }
                    }
            )
        }

        if (swipeUpEnabled && !hasBottomBar) {
            var handleDragY by remember { mutableFloatStateOf(0f) }
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .then(if (showStartBar) Modifier.navigationBarsPadding() else Modifier)
                    .pointerInput(Unit) {
                        detectVerticalDragGestures(
                            onDragStart = { handleDragY = 0f },
                            onVerticalDrag = { change, dragAmount ->
                                change.consume()
                                handleDragY += dragAmount
                            },
                            onDragEnd = {
                                if (handleDragY < -swipeThresholdPx) {
                                    latestOnSwipeUp()
                                }
                                handleDragY = 0f
                            },
                            onDragCancel = { handleDragY = 0f }
                        )
                    }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = onSwipeUpOpenTabs
                    )
                    .padding(vertical = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowUp,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = "tabs",
                        style = ClarityType.Caption,
                        color = colors.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                }
            }
        }

        if (hasBottomBar) {
            var barDragY by remember { mutableFloatStateOf(0f) }

            Row(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(start = 24.dp, end = 24.dp, top = 12.dp, bottom = 24.dp)
                    .then(
                        if (swipeUpEnabled) {
                            Modifier.pointerInput(Unit) {
                                detectVerticalDragGestures(
                                    onDragStart = { barDragY = 0f },
                                    onVerticalDrag = { change, dragAmount ->
                                        change.consume()
                                        barDragY += dragAmount
                                    },
                                    onDragEnd = {
                                        if (barDragY < -swipeThresholdPx) {
                                            latestOnSwipeUp()
                                        }
                                        barDragY = 0f
                                    },
                                    onDragCancel = { barDragY = 0f }
                                )
                            }
                        } else {
                            Modifier
                        }
                    ),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Surface(
                    onClick = onOpenHistory,
                    shape = CircleShape,
                    color = actionButtonColor,
                    contentColor = actionButtonContentColor,
                    modifier = Modifier.size(56.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.History,
                            contentDescription = "History",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }

                Surface(
                    onClick = onSearchClick,
                    shape = CircleShape,
                    color = pillColor,
                    contentColor = colors.onSurfaceVariant,
                    modifier = Modifier
                        .weight(1f)
                        .height(56.dp)
                ) {
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 18.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Search,
                            contentDescription = null,
                            modifier = Modifier.size(22.dp)
                        )
                        Spacer(modifier = Modifier.width(10.dp))
                        Text(
                            text = formatSearchPlaceholder(searchEngineLabel),
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Normal,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                Surface(
                    onClick = onOpenSettings,
                    shape = CircleShape,
                    color = actionButtonColor,
                    contentColor = actionButtonContentColor,
                    modifier = Modifier
                        .size(56.dp)
                        .onGloballyPositioned { coordinates ->
                            onSettingsBoundsChanged?.invoke(coordinates.boundsInRoot())
                        }
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Rounded.Tune,
                            contentDescription = "Settings",
                            modifier = Modifier.size(24.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ImmersionLinkList(
    items: List<SavedLink>,
    emptyText: String,
    onOpenUrl: (String) -> Unit,
    onAdd: () -> Unit,
    onEdit: (SavedLink) -> Unit,
    onDelete: (SavedLink) -> Unit,
    onRegisterEasterEggSwipe: () -> Unit,
    easterEggThresholdPx: Float,
    modifier: Modifier = Modifier,
    bottomContentPadding: Dp = 28.dp
) {
    val colors = MaterialTheme.colorScheme
    val latestOnRegisterSwipe by rememberUpdatedState(onRegisterEasterEggSwipe)

    val easterEggNestedScroll = remember(easterEggThresholdPx) {
        var overscrollDownY = 0f
        object : NestedScrollConnection {
            override fun onPostScroll(
                consumed: Offset,
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source == NestedScrollSource.UserInput) {
                    if (consumed.y == 0f && available.y != 0f) {
                        overscrollDownY = (overscrollDownY + available.y).coerceAtLeast(0f)
                    } else if (consumed.y < 0f) {
                        overscrollDownY = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                if (easterEggThresholdPx > 0f && overscrollDownY >= easterEggThresholdPx) {
                    latestOnRegisterSwipe()
                }
                overscrollDownY = 0f
                return Velocity.Zero
            }
        }
    }

    if (items.isEmpty()) {
        var emptyDragY by remember { mutableFloatStateOf(0f) }
        Box(
            modifier = modifier
                .pointerInput(easterEggThresholdPx) {
                    detectVerticalDragGestures(
                        onDragStart = { emptyDragY = 0f },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            emptyDragY += dragAmount
                        },
                        onDragEnd = {
                            if (easterEggThresholdPx > 0f && emptyDragY >= easterEggThresholdPx) {
                                latestOnRegisterSwipe()
                            }
                            emptyDragY = 0f
                        },
                        onDragCancel = { emptyDragY = 0f }
                    )
                }
                .padding(horizontal = 24.dp),
            contentAlignment = Alignment.CenterStart
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(
                    text = emptyText,
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Medium,
                    color = colors.onSurfaceVariant.copy(alpha = 0.7f)
                )
                Surface(
                    onClick = onAdd,
                    shape = CircleShape,
                    color = colors.secondaryContainer,
                    contentColor = colors.onSecondaryContainer
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Icon(Icons.Rounded.Add, contentDescription = null, modifier = Modifier.size(17.dp))
                        Text("add link", style = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold))
                    }
                }
            }
        }
        return
    }

    LazyColumn(
        contentPadding = PaddingValues(
            start = 24.dp,
            end = 24.dp,
            top = 12.dp,
            bottom = bottomContentPadding
        ),
        verticalArrangement = Arrangement.spacedBy(2.dp),
        modifier = modifier.nestedScroll(easterEggNestedScroll)
    ) {
        itemsIndexed(
            items = items,
            key = { index, link -> "${index}_${link.url}_${link.title}" }
        ) { _, link ->
            ImmersionListRow(
                link = link,
                onClick = { onOpenUrl(link.url) },
                onEdit = { onEdit(link) },
                onDelete = { onDelete(link) }
            )
        }
    }
}

@Composable
private fun ImmersionListRow(
    link: SavedLink,
    onClick: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    Box(modifier = Modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuExpanded = true
                    }
                )
                .padding(horizontal = 4.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)
        ) {
            SavedLinkIconBadge(
                title = link.title,
                url = link.url,
                iconKey = link.iconKey,
                fallbackColorArgb = link.tileColorArgb,
                size = 28.dp,
                cornerRadius = 7.dp,
                bareOnCanvas = true
            )

            Text(
                text = link.title.lowercase(),
                fontSize = 24.sp,
                letterSpacing = (-0.5).sp,
                fontWeight = FontWeight.Bold,
                color = colors.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text("Edit details & icon") },
                leadingIcon = { Icon(Icons.Rounded.Edit, contentDescription = null) },
                onClick = {
                    menuExpanded = false
                    onEdit()
                }
            )
            DropdownMenuItem(
                text = { Text("Delete", color = colors.error) },
                leadingIcon = {
                    Icon(
                        Icons.Rounded.DeleteOutline,
                        contentDescription = null,
                        tint = colors.error
                    )
                },
                onClick = {
                    menuExpanded = false
                    onDelete()
                }
            )
        }
    }
}

@Composable
private fun StartPageEasterEggDialog(
    onDismiss: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    AlertDialog(
        onDismissRequest = onDismiss,
        icon = {
            Icon(
                imageVector = Icons.Rounded.Bolt,
                contentDescription = null,
                tint = colors.primary,
                modifier = Modifier.size(32.dp)
            )
        },
        title = {
            Text(
                text = "you found it.",
                fontSize = 24.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = (-0.03).em
            )
        },
        text = {
            Text(
                text = "7 swipes unlocked the hidden corner of Clarity Browser.",
                style = MaterialTheme.typography.bodyMedium,
                color = colors.onSurfaceVariant
            )
        },
        confirmButton = {
            FilledTonalButton(onClick = onDismiss) {
                Text("nice")
            }
        }
    )
}

@Composable
private fun SavedLinkEditorDialog(
    initial: SavedLink,
    isNew: Boolean,
    onSave: (SavedLink) -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val colors = MaterialTheme.colorScheme
    val scope = rememberCoroutineScope()

    val initialPresetKey = remember(initial.iconKey) {
        initial.iconKey?.takeIf { isPresetIconKey(it) }
    }

    var titleInput by remember(initial) { mutableStateOf(initial.title) }
    var urlInput by remember(initial) { mutableStateOf(initial.url) }
    var previewUrl by remember(initial) { mutableStateOf(initial.url) }

    // 0 = Image (website logo default or custom gallery photo), 1 = Material icon + accent color
    var iconMode by remember(initial) { mutableIntStateOf(if (initialPresetKey != null) 1 else 0) }
    var customPictureKey by remember(initial) {
        mutableStateOf(initial.iconKey?.takeIf { it.startsWith(CUSTOM_ICON_PREFIX) })
    }
    var selectedPresetIconKey by remember(initial) {
        mutableStateOf(initialPresetKey ?: "globe")
    }
    var selectedColorArgb by remember(initial) { mutableStateOf(initial.tileColorArgb) }
    var newlyCreatedKeys by remember(initial) { mutableStateOf(emptyList<String>()) }

    LaunchedEffect(urlInput) {
        delay(400.milliseconds)
        previewUrl = urlInput
    }

    val effectiveIconKey = if (iconMode == 0) customPictureKey else selectedPresetIconKey

    val imagePickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val savedKey = withContext(Dispatchers.IO) {
                saveCustomLinkPicture(context, uri)
            }
            if (savedKey != null) {
                newlyCreatedKeys = newlyCreatedKeys + savedKey
                customPictureKey = savedKey
                iconMode = 0
            }
        }
    }

    fun cleanupUnusedTempFiles(keepKey: String?) {
        newlyCreatedKeys.forEach { created ->
            if (created != keepKey) deleteCustomLinkPicture(context, created)
        }
    }

    AlertDialog(
        onDismissRequest = {
            cleanupUnusedTempFiles(initial.iconKey)
            onDismiss()
        },
        title = {
            Text(
                text = if (isNew) "Add shortcut" else "Edit details & icon",
                style = ClarityType.Title2,
                fontWeight = FontWeight.Bold
            )
        },
        text = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .animateContentSize(),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    Surface(
                        shape = RoundedCornerShape(15.dp),
                        color = colors.surfaceContainerLowest,
                        border = BorderStroke(0.5.dp, colors.outlineVariant.copy(alpha = 0.5f)),
                        modifier = Modifier.size(56.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            SavedLinkIconBadge(
                                title = titleInput.ifBlank { linkHostLabel(previewUrl) },
                                url = previewUrl,
                                iconKey = effectiveIconKey,
                                fallbackColorArgb = selectedColorArgb,
                                size = 34.dp,
                                cornerRadius = 8.dp,
                                bareOnCanvas = true
                            )
                        }
                    }
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        Text(
                            text = titleInput.ifBlank { linkHostLabel(urlInput).ifBlank { "Shortcut" } },
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = when {
                                iconMode == 1 -> "Built-in icon"
                                customPictureKey != null -> "Custom picture"
                                else -> "Website logo (default)"
                            },
                            style = ClarityType.Caption,
                            color = colors.onSurfaceVariant
                        )
                    }
                }

                SingleChoiceSegmentedButtonRow(modifier = Modifier.fillMaxWidth()) {
                    listOf("Image", "Icons").forEachIndexed { idx, label ->
                        val isSelected = iconMode == idx
                        SegmentedButton(
                            selected = isSelected,
                            onClick = { iconMode = idx },
                            shape = SegmentedButtonDefaults.itemShape(index = idx, count = 2),
                            icon = { SegmentedButtonDefaults.Icon(active = isSelected) },
                            label = {
                                Text(
                                    text = label,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        )
                    }
                }

                if (iconMode == 0) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilledTonalButton(
                            onClick = { imagePickerLauncher.launch("image/*") },
                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Image,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(8.dp))
                            Text(if (customPictureKey != null) "Change picture" else "Pick picture")
                        }

                        if (customPictureKey != null) {
                            OutlinedButton(
                                onClick = { customPictureKey = null },
                                contentPadding = PaddingValues(horizontal = 14.dp, vertical = 8.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Language,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text("Use website logo")
                            }
                        }
                    }
                } else {
                    Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "Icon",
                            style = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            SavedLinkIconChoices.chunked(4).forEach { rowIcons ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                ) {
                                    rowIcons.forEach { (key, icon) ->
                                        val isSelected = key == selectedPresetIconKey
                                        Surface(
                                            onClick = { selectedPresetIconKey = key },
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isSelected) colors.primaryContainer else colors.surfaceContainerHigh,
                                            contentColor = if (isSelected) colors.onPrimaryContainer else colors.onSurface,
                                            border = if (isSelected) BorderStroke(2.dp, colors.primary) else null,
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(44.dp)
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = icon,
                                                    contentDescription = key,
                                                    modifier = Modifier.size(22.dp)
                                                )
                                            }
                                        }
                                    }
                                    repeat(4 - rowIcons.size) {
                                        Spacer(modifier = Modifier.weight(1f))
                                    }
                                }
                            }
                        }

                        Text(
                            text = "Accent color",
                            style = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurfaceVariant
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            AccentColorPresets.chunked(4).forEach { rowColors ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowColors.forEach { argb ->
                                        val isSelected = argb == selectedColorArgb
                                        val swatchColor = argb?.let { Color(it) } ?: colors.primaryContainer
                                        Box(
                                            modifier = Modifier
                                                .weight(1f)
                                                .height(36.dp)
                                                .clip(CircleShape)
                                                .background(swatchColor)
                                                .border(
                                                    width = if (isSelected) 2.5.dp else 1.dp,
                                                    color = if (isSelected) colors.onSurface else colors.outlineVariant,
                                                    shape = CircleShape
                                                )
                                                .clickable { selectedColorArgb = argb },
                                            contentAlignment = Alignment.Center
                                        ) {
                                            if (isSelected) {
                                                Icon(
                                                    imageVector = Icons.Rounded.Check,
                                                    contentDescription = "Selected color",
                                                    tint = if (argb != null) Color.White else colors.onPrimaryContainer,
                                                    modifier = Modifier.size(18.dp)
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                OutlinedTextField(
                    value = titleInput,
                    onValueChange = { titleInput = it },
                    label = { Text("Name") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = urlInput,
                    onValueChange = { urlInput = it },
                    label = { Text("Website") },
                    singleLine = true,
                    shape = RoundedCornerShape(14.dp),
                    modifier = Modifier.fillMaxWidth()
                )
            }
        },
        confirmButton = {
            TextButton(
                enabled = urlInput.trim().isNotEmpty(),
                onClick = {
                    val normalizedUrl = normalizeLinkUrl(urlInput)
                    val finalTitle = titleInput.trim().ifEmpty { linkHostLabel(normalizedUrl) }
                    val finalIconKey = if (iconMode == 0) customPictureKey else selectedPresetIconKey
                    cleanupUnusedTempFiles(finalIconKey)
                    onSave(
                        SavedLink(
                            title = finalTitle,
                            url = normalizedUrl,
                            iconKey = finalIconKey,
                            tileColorArgb = selectedColorArgb,
                            tileSize = initial.tileSize
                        )
                    )
                }
            ) {
                Text(if (isNew) "Add" else "Save")
            }
        },
        dismissButton = {
            TextButton(
                onClick = {
                    cleanupUnusedTempFiles(initial.iconKey)
                    onDismiss()
                }
            ) {
                Text("Cancel")
            }
        }
    )
}