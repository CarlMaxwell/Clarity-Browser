package com.clarity.browser.ui.components

import android.app.ActivityManager
import android.content.Context
import android.graphics.Bitmap
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.scale
import androidx.core.net.toUri
import com.clarity.browser.ui.theme.ClarityButtonRole
import com.clarity.browser.ui.theme.ClarityDimens
import com.clarity.browser.ui.theme.ClarityMotion
import com.clarity.browser.ui.theme.ClarityType
import com.clarity.browser.ui.theme.animateToInterruptible
import com.clarity.browser.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.sign
import kotlin.time.Duration.Companion.milliseconds

enum class TabLayoutStyle {
    IOS14_STACK,
    IOS15_GRID,
    ANDROID_PAGE
}

enum class TabBlurPreference(val label: String) {
    AUTO("Auto"),
    GAUSSIAN("Gaussian"),
    SIMPLE_12PX("12px"),
    OFF("Off")
}

data class TabCardItem(
    val id: String,
    val title: String,
    val url: String,
    val isActive: Boolean,
    val isPinned: Boolean = false,
    val previewBitmap: ImageBitmap? = null
)

private enum class HardwareBlurTier {
    FULL,
    SIMPLE,
    NONE
}

private object BlurCapabilityDetector {
    private var cachedTier: HardwareBlurTier? = null

    fun resolveTier(
        context: Context,
        preference: TabBlurPreference = TabBlurPreference.AUTO
    ): HardwareBlurTier {
        when (preference) {
            TabBlurPreference.GAUSSIAN -> return HardwareBlurTier.FULL
            TabBlurPreference.SIMPLE_12PX -> return HardwareBlurTier.SIMPLE
            TabBlurPreference.OFF -> return HardwareBlurTier.NONE
            TabBlurPreference.AUTO -> Unit
        }

        cachedTier?.let { return it }

        val am = context.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalRamMb = memInfo.totalMem / (1024L * 1024L)
        val isLowRam = am?.isLowRamDevice == true

        val socModel = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Build.SOC_MODEL.orEmpty()
        } else {
            ""
        }
        val fingerprint = listOf(
            socModel,
            Build.HARDWARE.orEmpty(),
            Build.BOARD.orEmpty(),
            Build.DEVICE.orEmpty(),
            Build.PRODUCT.orEmpty()
        ).joinToString(" ").uppercase()

        val tier = when {
            isLowRam || totalRamMb in 1L..2500L -> HardwareBlurTier.NONE
            Regex("\\b(SM4\\d{3}|SDM4\\d{2}|QM215|MT676[1-9])").containsMatchIn(fingerprint) ->
                HardwareBlurTier.NONE
            Regex("\\b(KIRIN620|KIRIN65\\d|KIRIN710|KIRIN9[1-3]\\d|HI6220|HI6250|HI6260)")
                .containsMatchIn(fingerprint) -> HardwareBlurTier.NONE
            listOf("XRING", "XUANJIE", "O1_ASIC", "O3_ASIC", "V101C0B", "V11101C")
                .any { fingerprint.contains(it) } ||
                    Regex("\\bO\\d+_ASIC").containsMatchIn(fingerprint) -> HardwareBlurTier.FULL
            listOf(
                "KIRIN950", "KIRIN955", "KIRIN960", "HI3650", "HI3660",
                "KIRIN810", "HI6280", "MSM8998", "SDM835", "APQ8098", "LILAC"
            ).any { fingerprint.contains(it) } -> HardwareBlurTier.SIMPLE
            totalRamMb in 1L..3200L -> HardwareBlurTier.NONE
            listOf("TENSOR", "GS101", "GS201", "ZUMA", "LAGUNA", "FRANKEL", "SLIDER")
                .any { fingerprint.contains(it) } -> HardwareBlurTier.FULL
            totalRamMb >= 3400L && Regex(
                "\\b(KIRIN970|KIRIN98[05]|KIRIN990|KIRIN90\\d{2}|KIRIN820|KIRIN80\\d{2}|KIRINT[89]\\d|KIRINXE90|HI3670|HI3680|HI3690|HI36[A-D]0|HI6290)"
            ).containsMatchIn(fingerprint) -> HardwareBlurTier.FULL
            totalRamMb >= 3400L && (
                    Regex("\\b(SDM845|SM8\\d{3}|SM7[1-9]\\d{2})").containsMatchIn(fingerprint) ||
                            listOf("LITO", "YUPIK", "ATOLL", "KONA", "MSMNILE", "LAHAINA", "LAHIANA", "TARO", "KALAMA", "PINEAPPLE", "SUN")
                                .any { fingerprint.contains(it) }
                    ) -> HardwareBlurTier.FULL
            totalRamMb >= 3400L && (
                    Regex("(EXYNOS|UNIVERSAL|S5E)(8895|9810|9820|9825|9830|990|1080|1280|1380|1480|1580|2100|2200|2400|2500|2600|99\\d{2}|98\\d{2}|88\\d{2})")
                        .containsMatchIn(fingerprint) ||
                            fingerprint.contains("8895")
                    ) -> HardwareBlurTier.FULL
            totalRamMb >= 3400L && (
                    Regex("\\b(MT687[7-9]|MT688[569]|MT689[1-9]|MT698[3-9]|MT699\\d)")
                        .containsMatchIn(fingerprint) ||
                            (fingerprint.contains("DIMENSITY") && totalRamMb >= 5200L)
                    ) -> HardwareBlurTier.FULL
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && totalRamMb >= 5400L ->
                HardwareBlurTier.FULL
            totalRamMb >= 3400L -> HardwareBlurTier.SIMPLE
            else -> HardwareBlurTier.NONE
        }

        cachedTier = tier
        return tier
    }
}

private fun createSmoothBlurredBitmap(source: ImageBitmap, simple: Boolean): ImageBitmap? {
    return runCatching {
        val src = source.asAndroidBitmap()
        if (src.isRecycled || src.width <= 0 || src.height <= 0) return null

        val w = 120.coerceAtMost(src.width)
        val h = ((src.height.toFloat() / src.width.toFloat()) * w).toInt().coerceAtLeast(1)
        val scaled = src.scale(w, h)
        val working = if (scaled !== src && scaled.config == Bitmap.Config.ARGB_8888 && scaled.isMutable) {
            scaled
        } else {
            scaled.copy(Bitmap.Config.ARGB_8888, true).also {
                if (scaled !== src) scaled.recycle()
            }
        }

        val pixels = IntArray(w * h)
        val temp = IntArray(w * h)
        working.getPixels(pixels, 0, w, 0, 0, w, h)

        val radius = if (simple) 4 else 9
        repeat(2) {
            boxBlurHorizontal(pixels, temp, w, h, radius)
            boxBlurVertical(temp, pixels, w, h, radius)
        }

        working.setPixels(pixels, 0, w, 0, 0, w, h)
        working.asImageBitmap()
    }.getOrNull()
}

private fun boxBlurHorizontal(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val div = r * 2 + 1
    for (y in 0 until h) {
        val row = y * w
        var rSum = 0
        var gSum = 0
        var bSum = 0
        for (i in -r..r) {
            val c = src[row + i.coerceIn(0, w - 1)]
            rSum += (c ushr 16) and 0xFF
            gSum += (c ushr 8) and 0xFF
            bSum += c and 0xFF
        }
        for (x in 0 until w) {
            dst[row + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
            val addPx = src[row + (x + r + 1).coerceAtMost(w - 1)]
            val remPx = src[row + (x - r).coerceAtLeast(0)]
            rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
            gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
            bSum += (addPx and 0xFF) - (remPx and 0xFF)
        }
    }
}

private fun boxBlurVertical(src: IntArray, dst: IntArray, w: Int, h: Int, r: Int) {
    val div = r * 2 + 1
    for (x in 0 until w) {
        var rSum = 0
        var gSum = 0
        var bSum = 0
        for (i in -r..r) {
            val c = src[i.coerceIn(0, h - 1) * w + x]
            rSum += (c ushr 16) and 0xFF
            gSum += (c ushr 8) and 0xFF
            bSum += c and 0xFF
        }
        for (y in 0 until h) {
            dst[y * w + x] = (0xFF shl 24) or ((rSum / div) shl 16) or ((gSum / div) shl 8) or (bSum / div)
            val addPx = src[(y + r + 1).coerceAtMost(h - 1) * w + x]
            val remPx = src[(y - r).coerceAtLeast(0) * w + x]
            rSum += ((addPx ushr 16) and 0xFF) - ((remPx ushr 16) and 0xFF)
            gSum += ((addPx ushr 8) and 0xFF) - ((remPx ushr 8) and 0xFF)
            bSum += (addPx and 0xFF) - (remPx and 0xFF)
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun TabSwitcherOverlay(
    tabs: List<TabCardItem>,
    layoutStyle: TabLayoutStyle,
    blurPreference: TabBlurPreference = TabBlurPreference.AUTO,
    onSelectTab: (String) -> Unit,
    onCloseTab: (String) -> Unit,
    onTogglePinTab: (String) -> Unit = {},
    onNewTab: () -> Unit,
    onDismiss: () -> Unit,
    predictiveBackEnabled: Boolean = false,
    originMorphEnabled: Boolean = false,
    originBounds: Rect? = null
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnSelectTab by rememberUpdatedState(onSelectTab)

    val orderedTabs = remember(tabs) { tabs.sortedByDescending { it.isPinned } }
    val pinnedCount = remember(orderedTabs) { orderedTabs.count { it.isPinned } }

    val overlayProgress = remember { Animatable(0f) }
    val selectExitProgress = remember { Animatable(0f) }
    val backShiftX = remember { Animatable(0f) }
    var containerWidthPx by remember { mutableFloatStateOf(1f) }
    var containerHeightPx by remember { mutableFloatStateOf(1f) }
    val isExiting = remember { booleanArrayOf(false) }

    val useOriginMorph = originMorphEnabled && originBounds != null
    val edgeWidthPx = with(density) { 28.dp.toPx() }
    val backShiftMaxPx = with(density) { 44.dp.toPx() }

    LaunchedEffect(reducedMotion) {
        overlayProgress.animateToInterruptible(
            targetValue = 1f,
            reducedMotion = reducedMotion,
            animationSpec = ClarityMotion.SpatialSheet
        )
    }

    fun dismissAnimated(initialVelocity: Float = overlayProgress.velocity) {
        if (isExiting[0]) return
        isExiting[0] = true
        scope.launch {
            launch {
                backShiftX.animateToInterruptible(
                    targetValue = 0f,
                    reducedMotion = reducedMotion,
                    animationSpec = ClarityMotion.SpatialSnappy
                )
            }
            overlayProgress.animateToInterruptible(
                targetValue = 0f,
                reducedMotion = reducedMotion,
                animationSpec = ClarityMotion.SpatialSnappy,
                initialVelocity = initialVelocity
            )
            latestOnDismiss()
        }
    }

    fun selectTabAnimated(tabId: String) {
        if (isExiting[0]) return
        isExiting[0] = true
        scope.launch {
            selectExitProgress.animateToInterruptible(
                targetValue = 1f,
                reducedMotion = reducedMotion,
                animationSpec = ClarityMotion.SpatialSnappy
            )
            latestOnSelectTab(tabId)
        }
    }

    BackHandler(onBack = { dismissAnimated() })

    val blurTier = remember(context, blurPreference) {
        BlurCapabilityDetector.resolveTier(context, blurPreference)
    }
    val backdropSource = remember(orderedTabs) {
        orderedTabs.firstOrNull { it.isActive }?.previewBitmap
            ?: orderedTabs.lastOrNull { it.previewBitmap != null }?.previewBitmap
    }
    val useNativeGpuBlur = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    val legacyBlurredBackdrop by produceState<ImageBitmap?>(
        initialValue = null,
        key1 = backdropSource,
        key2 = blurTier,
        key3 = useNativeGpuBlur
    ) {
        value = if (!useNativeGpuBlur && backdropSource != null && blurTier != HardwareBlurTier.NONE) {
            withContext(Dispatchers.Default) {
                createSmoothBlurredBitmap(
                    source = backdropSource,
                    simple = blurTier == HardwareBlurTier.SIMPLE
                )
            }
        } else {
            null
        }
    }

    val loadedLegacyBlur = legacyBlurredBackdrop
    val hasVisibleBlur = backdropSource != null && blurTier != HardwareBlurTier.NONE &&
            (useNativeGpuBlur || loadedLegacyBlur != null)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { size ->
                if (size.width > 0) containerWidthPx = size.width.toFloat()
                if (size.height > 0) containerHeightPx = size.height.toFloat()
            }
            .pointerInput(predictiveBackEnabled, containerWidthPx, reducedMotion) {
                if (!predictiveBackEnabled) return@pointerInput
                val touchSlop = viewConfiguration.touchSlop
                awaitEachGesture {
                    val down = awaitFirstDown(
                        requireUnconsumed = false,
                        pass = PointerEventPass.Initial
                    )
                    val fromLeft = down.position.x <= edgeWidthPx
                    val fromRight = down.position.x >= size.width - edgeWidthPx
                    if ((!fromLeft && !fromRight) || isExiting[0]) return@awaitEachGesture

                    val edgeSign = if (fromLeft) 1f else -1f
                    var trackingBack = false
                    var rejected = false
                    var totalDx = 0f
                    var totalDy = 0f
                    var swipeProgress = 0f
                    val velocityTracker = VelocityTracker()
                    velocityTracker.addPosition(down.uptimeMillis, down.position)

                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Initial)
                        val change = event.changes.firstOrNull { it.id == down.id }
                            ?: event.changes.firstOrNull()
                            ?: break

                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        if (!change.pressed) {
                            if (trackingBack) {
                                val vx = velocityTracker.calculateVelocity().x * edgeSign
                                val progressVelocity = -(vx / (size.width * 0.45f).coerceAtLeast(1f)) * 0.62f
                                if (swipeProgress > 0.30f || vx > 900f) {
                                    dismissAnimated(initialVelocity = progressVelocity)
                                } else {
                                    scope.launch {
                                        launch {
                                            backShiftX.animateToInterruptible(
                                                targetValue = 0f,
                                                reducedMotion = reducedMotion,
                                                animationSpec = ClarityMotion.SpatialDefault
                                            )
                                        }
                                        overlayProgress.animateToInterruptible(
                                            targetValue = 1f,
                                            reducedMotion = reducedMotion,
                                            animationSpec = ClarityMotion.SpatialDefault,
                                            initialVelocity = progressVelocity
                                        )
                                    }
                                }
                            }
                            break
                        }

                        if (rejected) continue

                        val dx = change.position.x - change.previousPosition.x
                        val dy = change.position.y - change.previousPosition.y
                        totalDx += dx
                        totalDy += dy

                        if (!trackingBack) {
                            if (totalDx * edgeSign < -touchSlop || abs(totalDy) > abs(totalDx) + touchSlop) {
                                rejected = true
                                continue
                            }
                            if (totalDx * edgeSign > touchSlop) {
                                trackingBack = true
                            }
                        }

                        if (trackingBack) {
                            change.consume()
                            val inward = (totalDx * edgeSign).coerceAtLeast(0f)
                            swipeProgress = (inward / (size.width * 0.45f)).coerceIn(0f, 1f)
                            scope.launch {
                                overlayProgress.snapTo((1f - swipeProgress * 0.62f).coerceIn(0.22f, 1f))
                                backShiftX.snapTo(edgeSign * swipeProgress * backShiftMaxPx)
                            }
                        }
                    }
                }
            }
    ) {
        if (backdropSource != null && blurTier != HardwareBlurTier.NONE) {
            val backdropAlphaMod = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = overlayProgress.value.coerceIn(0f, 1f)
                    val s = selectExitProgress.value.coerceIn(0f, 1f)
                    alpha = (p * (1f - s)).coerceIn(0f, 1f)
                }

            if (useNativeGpuBlur) {
                val radius = if (blurTier == HardwareBlurTier.FULL) 24.dp else 12.dp
                Image(
                    bitmap = backdropSource,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = backdropAlphaMod.blur(
                        radius = radius,
                        edgeTreatment = BlurredEdgeTreatment.Unbounded
                    )
                )
            } else if (loadedLegacyBlur != null) {
                Image(
                    bitmap = loadedLegacyBlur,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    filterQuality = FilterQuality.High,
                    modifier = backdropAlphaMod
                )
            }
        }

        Surface(
            color = MaterialTheme.colorScheme.surface.copy(
                alpha = when {
                    !hasVisibleBlur -> 1f
                    blurTier == HardwareBlurTier.FULL -> 0.62f
                    else -> 0.74f
                }
            ),
            contentColor = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val p = overlayProgress.value.coerceIn(0f, 1.05f)
                    val s = selectExitProgress.value.coerceIn(0f, 1f)

                    if (useOriginMorph && originBounds != null && containerWidthPx > 1f && containerHeightPx > 1f) {
                        val startScaleX = (originBounds.width / containerWidthPx).coerceIn(0.06f, 0.9f)
                        val startScaleY = (originBounds.height / containerHeightPx).coerceIn(0.05f, 0.9f)
                        val zoomOut = 1f + s * 0.05f
                        scaleX = (startScaleX + (1f - startScaleX) * p) * zoomOut
                        scaleY = (startScaleY + (1f - startScaleY) * p) * zoomOut
                        translationX = (originBounds.center.x - containerWidthPx / 2f) * (1f - p) + backShiftX.value
                        translationY = (originBounds.center.y - containerHeightPx / 2f) * (1f - p)
                        val cornerDp = ((1f - p.coerceIn(0f, 1f)) * 40f).roundToInt()
                        if (cornerDp > 0) {
                            shape = RoundedCornerShape(cornerDp.dp)
                            clip = true
                        } else {
                            shape = RectangleShape
                            clip = false
                        }
                        alpha = ((p * 1.45f).coerceIn(0f, 1f)) * (1f - s)
                    } else {
                        val zoomOut = 1f + s * 0.04f
                        scaleX = zoomOut
                        scaleY = zoomOut
                        translationX = backShiftX.value
                        translationY = (1f - p) * 160f
                        shape = RectangleShape
                        clip = false
                        alpha = (p.coerceIn(0f, 1f)) * (1f - s)
                    }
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
                        .padding(
                            horizontal = ClarityDimens.ScreenHorizontalPadding,
                            vertical = 12.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (pinnedCount > 0) {
                            "${orderedTabs.size} Tabs · $pinnedCount pinned"
                        } else {
                            "${orderedTabs.size} Tabs"
                        },
                        style = ClarityType.Title2,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )

                    ClarityIconButton(
                        icon = Icons.Rounded.Close,
                        contentDescription = "Close tab switcher",
                        role = ClarityButtonRole.SecondaryContainer,
                        onClick = { dismissAnimated() }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                        val screenAspect = (maxWidth.value / maxHeight.value).coerceIn(0.42f, 0.65f)

                        when (layoutStyle) {
                            TabLayoutStyle.IOS14_STACK -> {
                                val cardWidth = (maxWidth - 48.dp).coerceAtLeast(240.dp)
                                val stackCardHeight = (cardWidth / screenAspect)
                                    .coerceIn(maxHeight * 0.80f, maxHeight * 0.94f)
                                val stackOverlap = -(stackCardHeight * 0.70f)

                                LazyColumn(
                                    contentPadding = PaddingValues(
                                        start = ClarityDimens.ScreenHorizontalPadding,
                                        end = ClarityDimens.ScreenHorizontalPadding,
                                        top = 12.dp,
                                        bottom = 160.dp
                                    ),
                                    verticalArrangement = Arrangement.spacedBy(stackOverlap),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    itemsIndexed(orderedTabs, key = { _, tab -> tab.id }) { index, tab ->
                                        val cardOffsetY = remember(tab.id) { Animatable(140f) }
                                        val cardAlpha = remember(tab.id) { Animatable(0f) }

                                        LaunchedEffect(tab.id, reducedMotion) {
                                            if (!reducedMotion) {
                                                delay((index.coerceAtMost(6) * 32L).milliseconds)
                                            }
                                            launch {
                                                cardOffsetY.animateToInterruptible(
                                                    targetValue = 0f,
                                                    reducedMotion = reducedMotion,
                                                    animationSpec = ClarityMotion.SpatialBouncy
                                                )
                                            }
                                            launch {
                                                cardAlpha.animateToInterruptible(
                                                    targetValue = 1f,
                                                    reducedMotion = reducedMotion,
                                                    animationSpec = ClarityMotion.EffectsDefault
                                                )
                                            }
                                        }

                                        SwipeToCloseTabCard(
                                            tabId = tab.id,
                                            isPinned = tab.isPinned,
                                            onDismiss = { onCloseTab(tab.id) }
                                        ) {
                                            TabPreviewCard(
                                                tab = tab,
                                                cardHeight = stackCardHeight,
                                                isStackStyle = true,
                                                onClick = { selectTabAnimated(tab.id) },
                                                onTogglePin = { onTogglePinTab(tab.id) },
                                                onClose = { onCloseTab(tab.id) },
                                                modifier = Modifier.graphicsLayer {
                                                    translationY = cardOffsetY.value
                                                    alpha = cardAlpha.value
                                                    rotationX = -18f
                                                    cameraDistance = 18f * density.density
                                                    transformOrigin = TransformOrigin(0.5f, 0f)
                                                }
                                            )
                                        }
                                    }
                                }
                            }

                            TabLayoutStyle.IOS15_GRID -> {
                                val colWidth = ((maxWidth - 60.dp) / 2f).coerceAtLeast(120.dp)
                                val gridCardHeight = (colWidth / screenAspect).coerceIn(240.dp, 380.dp)

                                LazyVerticalGrid(
                                    columns = GridCells.Fixed(2),
                                    contentPadding = PaddingValues(
                                        start = ClarityDimens.ScreenHorizontalPadding,
                                        end = ClarityDimens.ScreenHorizontalPadding,
                                        top = 16.dp,
                                        bottom = 112.dp
                                    ),
                                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                    modifier = Modifier.fillMaxSize()
                                ) {
                                    items(orderedTabs, key = { it.id }) { tab ->
                                        SwipeToCloseTabCard(
                                            tabId = tab.id,
                                            isPinned = tab.isPinned,
                                            onDismiss = { onCloseTab(tab.id) }
                                        ) {
                                            TabPreviewCard(
                                                tab = tab,
                                                cardHeight = gridCardHeight,
                                                isStackStyle = false,
                                                onClick = { selectTabAnimated(tab.id) },
                                                onTogglePin = { onTogglePinTab(tab.id) },
                                                onClose = { onCloseTab(tab.id) }
                                            )
                                        }
                                    }
                                }
                            }

                            TabLayoutStyle.ANDROID_PAGE -> {
                                val initialPage = remember {
                                    orderedTabs.indexOfFirst { it.isActive }
                                        .coerceIn(0, (orderedTabs.size - 1).coerceAtLeast(0))
                                }
                                val pagerState = rememberPagerState(
                                    initialPage = initialPage,
                                    pageCount = { orderedTabs.size }
                                )

                                val sidePadding = (maxWidth * 0.13f).coerceIn(38.dp, 72.dp)
                                val pageWidth = (maxWidth - sidePadding * 2).coerceAtLeast(220.dp)
                                val pageCardHeight = (pageWidth / screenAspect)
                                    .coerceIn(maxHeight * 0.64f, maxHeight * 0.80f)

                                HorizontalPager(
                                    state = pagerState,
                                    key = { index -> orderedTabs.getOrNull(index)?.id ?: index },
                                    beyondViewportPageCount = 1,
                                    contentPadding = PaddingValues(horizontal = sidePadding),
                                    pageSpacing = 14.dp,
                                    verticalAlignment = Alignment.CenterVertically,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .navigationBarsPadding()
                                        .padding(bottom = 88.dp)
                                ) { page ->
                                    val tab = orderedTabs.getOrNull(page) ?: return@HorizontalPager

                                    SwipeUpToCloseTabCard(
                                        tabId = tab.id,
                                        isPinned = tab.isPinned,
                                        onDismiss = { onCloseTab(tab.id) },
                                        onPullDownExit = { dismissAnimated() },
                                        modifier = Modifier.graphicsLayer {
                                            val pageOffset = abs(
                                                (pagerState.currentPage - page) + pagerState.currentPageOffsetFraction
                                            ).coerceIn(0f, 1f)
                                            val scale = 1f - (pageOffset * 0.08f)
                                            scaleX = scale
                                            scaleY = scale
                                            alpha = 1f - (pageOffset * 0.18f)
                                        }
                                    ) {
                                        TabPreviewCard(
                                            tab = tab,
                                            cardHeight = pageCardHeight,
                                            isStackStyle = false,
                                            onClick = { selectTabAnimated(tab.id) },
                                            onTogglePin = { onTogglePinTab(tab.id) },
                                            onClose = { onCloseTab(tab.id) }
                                        )
                                    }
                                }
                            }
                        }
                    }

                    // Solid M3E floating New Tab pill (56dp height, 24dp bottom clearance)
                    Surface(
                        onClick = onNewTab,
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .navigationBarsPadding()
                            .padding(bottom = ClarityDimens.FloatingEdgePadding)
                            .height(ClarityDimens.ButtonHeight)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 24.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = null,
                                modifier = Modifier.size(ClarityDimens.ButtonIconSize)
                            )
                            Text(
                                text = "New Tab",
                                style = ClarityType.Body
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun SwipeUpToCloseTabCard(
    tabId: String,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    onPullDownExit: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val latestIsPinned by rememberUpdatedState(isPinned)
    val latestOnDismiss by rememberUpdatedState(onDismiss)
    val latestOnPullDownExit by rememberUpdatedState(onPullDownExit)

    val offsetY = remember(tabId) { Animatable(0f) }
    var cardHeightPx by remember { mutableFloatStateOf(1f) }
    var isDismissed by remember(tabId) { mutableStateOf(false) }
    var crossedUpThreshold by remember(tabId) { mutableStateOf(false) }
    var crossedDownThreshold by remember(tabId) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                if (size.height > 0) cardHeightPx = size.height.toFloat()
            }
            .pointerInput(tabId, reducedMotion) {
                val velocityTracker = VelocityTracker()
                detectVerticalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        crossedUpThreshold = false
                        crossedDownThreshold = false
                    },
                    onVerticalDrag = { change, dragAmount ->
                        if (isDismissed) return@detectVerticalDragGestures
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        val rawNext = offsetY.value + dragAmount
                        val nextOffset = when {
                            rawNext < 0f && latestIsPinned -> rawNext * 0.16f
                            rawNext > 0f -> rawNext * 0.42f
                            else -> rawNext
                        }
                        scope.launch { offsetY.snapTo(nextOffset) }

                        if (latestIsPinned && nextOffset < -cardHeightPx * 0.06f && !crossedUpThreshold) {
                            crossedUpThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        } else if (!latestIsPinned) {
                            val pastUp = nextOffset < -cardHeightPx * 0.22f
                            if (pastUp && !crossedUpThreshold) {
                                crossedUpThreshold = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (!pastUp && crossedUpThreshold) {
                                crossedUpThreshold = false
                            }
                        }

                        val pastDown = nextOffset > cardHeightPx * 0.24f
                        if (pastDown && !crossedDownThreshold) {
                            crossedDownThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!pastDown && crossedDownThreshold) {
                            crossedDownThreshold = false
                        }
                    },
                    onDragCancel = {
                        if (!isDismissed) {
                            scope.launch {
                                offsetY.animateToInterruptible(
                                    targetValue = 0f,
                                    reducedMotion = reducedMotion,
                                    animationSpec = ClarityMotion.SpatialBouncy
                                )
                            }
                        }
                    },
                    onDragEnd = {
                        if (isDismissed) return@detectVerticalDragGestures
                        val velocityY = velocityTracker.calculateVelocity().y
                        val currentOffset = offsetY.value

                        val closeByUp = !latestIsPinned && (
                                currentOffset < -cardHeightPx * 0.22f ||
                                        (velocityY < -850f && currentOffset < -cardHeightPx * 0.05f)
                                )
                        val exitByDown = currentOffset > cardHeightPx * 0.24f ||
                                (velocityY > 1100f && currentOffset > cardHeightPx * 0.08f)

                        when {
                            closeByUp -> {
                                isDismissed = true
                                scope.launch {
                                    if (reducedMotion) {
                                        offsetY.snapTo(-cardHeightPx * 1.35f)
                                    } else {
                                        offsetY.animateTo(
                                            targetValue = -cardHeightPx * 1.35f,
                                            animationSpec = tween(durationMillis = 175),
                                            initialVelocity = velocityY
                                        )
                                    }
                                    latestOnDismiss()
                                }
                            }
                            exitByDown -> {
                                isDismissed = true
                                latestOnPullDownExit()
                            }
                            else -> {
                                scope.launch {
                                    offsetY.animateToInterruptible(
                                        targetValue = 0f,
                                        reducedMotion = reducedMotion,
                                        animationSpec = ClarityMotion.SpatialBouncy,
                                        initialVelocity = velocityY
                                    )
                                }
                            }
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                translationY = offsetY.value
                val upwardProgress = ((-offsetY.value) / cardHeightPx).coerceIn(0f, 1.2f)
                val downwardProgress = (offsetY.value / cardHeightPx).coerceIn(0f, 1f)
                val interactiveScale = 1f - upwardProgress * 0.08f - downwardProgress * 0.05f
                scaleX = interactiveScale.coerceIn(0.84f, 1f)
                scaleY = interactiveScale.coerceIn(0.84f, 1f)
                alpha = (1f - upwardProgress * 0.85f).coerceIn(0.05f, 1f)
            }
        ) {
            content()
        }
    }
}

@Composable
private fun SwipeToCloseTabCard(
    tabId: String,
    isPinned: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = rememberReducedMotion()
    val latestIsPinned by rememberUpdatedState(isPinned)
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val offsetX = remember(tabId) { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(1f) }
    var isDismissed by remember(tabId) { mutableStateOf(false) }
    var crossedThreshold by remember(tabId) { mutableStateOf(false) }

    Box(
        modifier = modifier
            .onSizeChanged { size ->
                if (size.width > 0) cardWidthPx = size.width.toFloat()
            }
            .pointerInput(tabId, reducedMotion) {
                val velocityTracker = VelocityTracker()
                detectHorizontalDragGestures(
                    onDragStart = {
                        velocityTracker.resetTracking()
                        crossedThreshold = false
                    },
                    onHorizontalDrag = { change, dragAmount ->
                        if (isDismissed) return@detectHorizontalDragGestures
                        change.consume()
                        velocityTracker.addPosition(change.uptimeMillis, change.position)

                        val rawNext = offsetX.value + dragAmount
                        val nextOffset = if (latestIsPinned) rawNext * 0.16f else rawNext
                        scope.launch { offsetX.snapTo(nextOffset) }

                        if (latestIsPinned) {
                            if (abs(nextOffset) > cardWidthPx * 0.05f && !crossedThreshold) {
                                crossedThreshold = true
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                        } else {
                            val pastThreshold = abs(nextOffset) > cardWidthPx * 0.35f
                            if (pastThreshold && !crossedThreshold) {
                                crossedThreshold = true
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            } else if (!pastThreshold && crossedThreshold) {
                                crossedThreshold = false
                            }
                        }
                    },
                    onDragCancel = {
                        if (!isDismissed) {
                            scope.launch {
                                offsetX.animateToInterruptible(
                                    targetValue = 0f,
                                    reducedMotion = reducedMotion,
                                    animationSpec = ClarityMotion.SpatialBouncy
                                )
                            }
                        }
                    },
                    onDragEnd = {
                        if (isDismissed) return@detectHorizontalDragGestures
                        val velocityX = velocityTracker.calculateVelocity().x
                        val currentOffset = offsetX.value
                        val dismissByDistance = !latestIsPinned && abs(currentOffset) > cardWidthPx * 0.35f
                        val dismissByFling = !latestIsPinned && abs(velocityX) > 900f &&
                                abs(currentOffset) > cardWidthPx * 0.08f

                        if (dismissByDistance || dismissByFling) {
                            isDismissed = true
                            val direction = when {
                                abs(velocityX) > 250f -> sign(velocityX)
                                currentOffset != 0f -> sign(currentOffset)
                                else -> 1f
                            }
                            scope.launch {
                                if (reducedMotion) {
                                    offsetX.snapTo(direction * cardWidthPx * 1.35f)
                                } else {
                                    offsetX.animateTo(
                                        targetValue = direction * cardWidthPx * 1.35f,
                                        animationSpec = tween(durationMillis = 190),
                                        initialVelocity = velocityX
                                    )
                                }
                                latestOnDismiss()
                            }
                        } else {
                            scope.launch {
                                offsetX.animateToInterruptible(
                                    targetValue = 0f,
                                    reducedMotion = reducedMotion,
                                    animationSpec = ClarityMotion.SpatialBouncy,
                                    initialVelocity = velocityX
                                )
                            }
                        }
                    }
                )
            }
    ) {
        Box(
            modifier = Modifier.graphicsLayer {
                translationX = offsetX.value
                val progress = (abs(offsetX.value) / cardWidthPx).coerceIn(0f, 1.2f)
                rotationZ = (offsetX.value / cardWidthPx) * 7f
                alpha = (1f - progress * 0.85f).coerceIn(0.05f, 1f)
            }
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun TabPreviewCard(
    tab: TabCardItem,
    cardHeight: Dp,
    isStackStyle: Boolean,
    onClick: () -> Unit,
    onTogglePin: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val haptic = LocalHapticFeedback.current
    var menuExpanded by remember { mutableStateOf(false) }

    val host = remember(tab.url) {
        runCatching { tab.url.toUri().host?.removePrefix("www.") }
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: tab.url.ifBlank { "Clarity Home" }
    }
    val initial = remember(host, tab.title) {
        (tab.title.firstOrNull() ?: host.firstOrNull() ?: 'C').uppercaseChar().toString()
    }
    val cardShape = RoundedCornerShape(ClarityDimens.GroupedOuterRadius)

    Box(modifier = modifier.fillMaxWidth()) {
        Surface(
            shape = cardShape,
            color = colors.surfaceContainerHigh,
            tonalElevation = 4.dp,
            shadowElevation = 12.dp,
            border = when {
                tab.isActive -> BorderStroke(2.dp, colors.primary)
                tab.isPinned -> BorderStroke(1.5.dp, colors.tertiary)
                else -> null
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(cardHeight)
                .clip(cardShape)
                .combinedClickable(
                    onClick = onClick,
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuExpanded = true
                    }
                )
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(colors.surfaceContainerHighest)
                        .padding(
                            horizontal = if (isStackStyle) 16.dp else 14.dp,
                            vertical = if (isStackStyle) 14.dp else 10.dp
                        ),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(if (isStackStyle) 10.dp else 8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = if (tab.isPinned) colors.tertiaryContainer else colors.primaryContainer,
                        contentColor = if (tab.isPinned) colors.onTertiaryContainer else colors.onPrimaryContainer,
                        modifier = Modifier.size(if (isStackStyle) 28.dp else 22.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = initial,
                                style = if (isStackStyle) {
                                    MaterialTheme.typography.labelMedium
                                } else {
                                    MaterialTheme.typography.labelSmall
                                },
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }
                    Text(
                        text = tab.title.ifBlank { host },
                        style = if (isStackStyle) {
                            ClarityType.Heading.copy(fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                        } else {
                            ClarityType.Caption.copy(fontWeight = FontWeight.Medium)
                        },
                        color = colors.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onTogglePin()
                        },
                        modifier = Modifier.size(if (isStackStyle) 28.dp else 24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.PushPin,
                            contentDescription = if (tab.isPinned) "Unpin tab" else "Pin tab",
                            tint = if (tab.isPinned) {
                                colors.primary
                            } else {
                                colors.onSurfaceVariant.copy(alpha = 0.45f)
                            },
                            modifier = Modifier
                                .size(if (isStackStyle) 17.dp else 15.dp)
                                .graphicsLayer {
                                    rotationZ = if (tab.isPinned) 0f else 45f
                                }
                        )
                    }
                    if (!tab.isPinned) {
                        IconButton(
                            onClick = onClose,
                            modifier = Modifier.size(if (isStackStyle) 28.dp else 24.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close tab",
                                modifier = Modifier.size(if (isStackStyle) 18.dp else 16.dp)
                            )
                        }
                    }
                }

                if (isStackStyle) {
                    HorizontalDivider(
                        thickness = 0.5.dp,
                        color = colors.outlineVariant.copy(alpha = 0.5f)
                    )
                }

                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(colors.surfaceContainerLowest),
                    contentAlignment = Alignment.Center
                ) {
                    if (tab.previewBitmap != null) {
                        Image(
                            bitmap = tab.previewBitmap,
                            contentDescription = tab.title,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize()
                        )
                    } else {
                        Text(
                            text = host,
                            style = ClarityType.Caption,
                            color = colors.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(16.dp)
                        )
                    }
                }
            }
        }

        DropdownMenu(
            expanded = menuExpanded,
            onDismissRequest = { menuExpanded = false }
        ) {
            DropdownMenuItem(
                text = { Text(if (tab.isPinned) "Unpin tab" else "Pin tab") },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.PushPin,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    menuExpanded = false
                    onTogglePin()
                }
            )
            DropdownMenuItem(
                enabled = !tab.isPinned,
                text = {
                    Text(
                        text = if (tab.isPinned) "Unpin to close" else "Close tab",
                        color = if (tab.isPinned) colors.onSurfaceVariant else colors.error
                    )
                },
                leadingIcon = {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = null,
                        tint = if (tab.isPinned) colors.onSurfaceVariant else colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                },
                onClick = {
                    menuExpanded = false
                    onClose()
                }
            )
        }
    }
}