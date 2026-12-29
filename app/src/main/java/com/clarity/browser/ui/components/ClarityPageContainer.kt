package com.clarity.browser.ui.components

import androidx.activity.BackEventCompat
import androidx.activity.compose.BackHandler
import androidx.activity.compose.PredictiveBackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Outline
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch
import kotlin.math.max
import kotlin.math.min

private val EmphasizedDecelerate = CubicBezierEasing(0.05f, 0.7f, 0.1f, 1.0f)
private val EmphasizedAccelerate = CubicBezierEasing(0.3f, 0.0f, 0.8f, 0.15f)

// Smooth, critically-damped springs tuned for 60/120Hz container transforms
private val OpenMorphSpring = spring(
    dampingRatio = 0.88f,
    stiffness = 420f,
    visibilityThreshold = 0.0005f
)
private val CloseMorphSpring = spring(
    dampingRatio = 0.92f,
    stiffness = 480f,
    visibilityThreshold = 0.0005f
)
private val SettleSpring = spring(
    dampingRatio = 0.82f,
    stiffness = 420f,
    visibilityThreshold = 0.0005f
)

private fun lerpFloat(start: Float, end: Float, fraction: Float): Float =
    start + (end - start) * fraction

private fun lerpRect(start: Rect, end: Rect, fraction: Float): Rect = Rect(
    left = lerpFloat(start.left, end.left, fraction),
    top = lerpFloat(start.top, end.top, fraction),
    right = lerpFloat(start.right, end.right, fraction),
    bottom = lerpFloat(start.bottom, end.bottom, fraction)
)

private data class MorphClipShape(
    val left: Float,
    val top: Float,
    val right: Float,
    val bottom: Float,
    val radius: Float
) : Shape {
    override fun createOutline(
        size: Size,
        layoutDirection: LayoutDirection,
        density: Density
    ): Outline {
        val l = left.coerceIn(0f, size.width)
        val t = top.coerceIn(0f, size.height)
        val r = right.coerceIn(l, size.width)
        val b = bottom.coerceIn(t, size.height)
        val maxR = min(r - l, b - t) / 2f
        val rad = radius.coerceIn(0f, maxR)
        return Outline.Rounded(
            RoundRect(
                left = l,
                top = t,
                right = r,
                bottom = b,
                cornerRadius = CornerRadius(rad, rad)
            )
        )
    }
}

@Composable
fun FullscreenPageContainer(
    onDismiss: () -> Unit,
    predictiveBackEnabled: Boolean = false,
    originMorphEnabled: Boolean = false,
    originBounds: Rect? = null,
    originCornerRadius: Dp = 28.dp,
    originColor: Color = Color.Unspecified,
    @Suppress("UNUSED_PARAMETER") allowRightEdgeSwipe: Boolean = true,
    content: @Composable (requestClose: () -> Unit) -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val localDensity = LocalDensity.current
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val surfaceColor = MaterialTheme.colorScheme.surface
    val resolvedOriginColor = if (originColor != Color.Unspecified) {
        originColor
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }

    val openProgress = remember { Animatable(0f) }
    val backProgress = remember { Animatable(0f) }
    val verticalFollowPx = remember { Animatable(0f) }
    val exitProgress = remember { Animatable(0f) }

    var backEdgeSign by remember { mutableFloatStateOf(1f) }
    var isDismissing by remember { mutableStateOf(false) }

    val containerRect = remember { arrayOfNulls<Rect>(1) }
    val exitStartRect = remember { arrayOfNulls<Rect>(1) }
    val exitStartCorner = remember { floatArrayOf(0f) }

    val maxVertShiftPx = with(localDensity) { 26.dp.toPx() }
    val floatingCornerPx = with(localDensity) { 28.dp.toPx() }
    val originCornerPx = with(localDensity) { originCornerRadius.toPx() }

    fun relativeOriginRect(w: Float, h: Float): Rect {
        val cRect = containerRect[0]
        return if (originBounds != null && cRect != null && originBounds.width > 0f && originBounds.height > 0f) {
            originBounds.translate(-cRect.left, -cRect.top)
        } else {
            Rect(
                left = w * 0.04f,
                top = h * 0.88f,
                right = w * 0.18f,
                bottom = h * 0.95f
            )
        }
    }

    fun activeRect(w: Float, h: Float): Pair<Rect, Float> {
        val full = Rect(0f, 0f, w, h)
        val p = openProgress.value.coerceIn(0f, 1f)
        val rawB = backProgress.value.coerceIn(0f, 1f)
        // Ease-out curve makes the floating preview respond immediately and cushion softly
        val b = 1f - (1f - rawB) * (1f - rawB)

        val baseRect = if (originMorphEnabled) {
            lerpRect(relativeOriginRect(w, h), full, p)
        } else {
            val shiftX = (1f - p) * w
            Rect(shiftX, 0f, shiftX + w, h)
        }
        val baseCorner = if (originMorphEnabled) lerpFloat(originCornerPx, 0f, p) else 0f

        if (b <= 0.0005f) return baseRect to baseCorner

        val backScale = lerpFloat(1f, 0.86f, b)
        val newW = baseRect.width * backScale
        val newH = baseRect.height * backScale
        val cx = baseRect.center.x + (backEdgeSign * b * w * 0.075f)
        val cy = baseRect.center.y +
                (verticalFollowPx.value * 0.16f).coerceIn(-maxVertShiftPx, maxVertShiftPx)

        val popped = Rect(cx - newW / 2f, cy - newH / 2f, cx + newW / 2f, cy + newH / 2f)
        val poppedCorner = max(baseCorner, lerpFloat(0f, floatingCornerPx, b))
        return popped to poppedCorner
    }

    fun dismissAnimated() {
        if (isDismissing) return
        val cRect = containerRect[0]
        val w = cRect?.width?.coerceAtLeast(1f) ?: 1080f
        val h = cRect?.height?.coerceAtLeast(1f) ?: 2400f
        val (snapRect, snapCorner) = activeRect(w, h)
        exitStartRect[0] = snapRect
        exitStartCorner[0] = snapCorner
        isDismissing = true

        scope.launch {
            if (originMorphEnabled) {
                exitProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = CloseMorphSpring
                )
            } else {
                exitProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 240, easing = EmphasizedAccelerate)
                )
            }
            latestOnDismiss()
        }
    }

    LaunchedEffect(Unit) {
        if (originMorphEnabled) {
            openProgress.animateTo(1f, OpenMorphSpring)
        } else {
            openProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = 300, easing = EmphasizedDecelerate)
            )
        }
    }

    PredictiveBackHandler(enabled = predictiveBackEnabled) { progress ->
        var startTouchY: Float? = null
        var crossedThreshold = false
        try {
            progress.collect { backEvent ->
                if (isDismissing) return@collect
                backEdgeSign = when (backEvent.swipeEdge) {
                    BackEventCompat.EDGE_RIGHT -> -1f
                    else -> 1f
                }
                val initialY = startTouchY ?: backEvent.touchY.also { startTouchY = it }
                val nextProgress = backEvent.progress.coerceIn(0f, 1f)
                backProgress.snapTo(nextProgress)
                verticalFollowPx.snapTo(backEvent.touchY - initialY)

                val pastThreshold = nextProgress >= 0.30f
                if (pastThreshold && !crossedThreshold) {
                    crossedThreshold = true
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                } else if (!pastThreshold && crossedThreshold) {
                    crossedThreshold = false
                }
            }
            dismissAnimated()
        } catch (_: CancellationException) {
            if (!isDismissing) {
                scope.launch {
                    launch { backProgress.animateTo(0f, SettleSpring) }
                    verticalFollowPx.animateTo(0f, SettleSpring)
                }
            }
        }
    }

    BackHandler(enabled = !predictiveBackEnabled, onBack = ::dismissAnimated)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onGloballyPositioned { coords ->
                containerRect[0] = coords.boundsInRoot()
            }
    ) {
        // Draw-phase scrim revealing the layer underneath (Settings or Startpage/Website)
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val p = openProgress.value.coerceIn(0f, 1f)
                    val b = backProgress.value.coerceIn(0f, 1f)
                    val e = if (isDismissing) exitProgress.value.coerceIn(0f, 1f) else 0f
                    val scrimAlpha = (0.36f * p * (1f - b * 0.78f) * (1f - e))
                        .coerceIn(0f, 0.36f)
                    if (scrimAlpha > 0.001f) {
                        drawRect(color = Color.Black, alpha = scrimAlpha)
                    }
                }
        )

        // Outer morphing container
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val w = size.width.coerceAtLeast(1f)
                    val h = size.height.coerceAtLeast(1f)
                    val p = openProgress.value.coerceIn(0f, 1f)
                    val b = backProgress.value.coerceIn(0f, 1f)
                    val e = if (isDismissing) exitProgress.value.coerceIn(0f, 1f) else 0f

                    val (curRect, curCornerPx) = if (isDismissing) {
                        val startR = exitStartRect[0] ?: Rect(0f, 0f, w, h)
                        val startC = exitStartCorner[0]
                        if (originMorphEnabled) {
                            val endR = relativeOriginRect(w, h)
                            lerpRect(startR, endR, e) to lerpFloat(startC, originCornerPx, e)
                        } else {
                            val endR = Rect(w, startR.top, w + startR.width, startR.bottom)
                            lerpRect(startR, endR, e) to startC
                        }
                    } else {
                        activeRect(w, h)
                    }

                    val isRestingFull = p >= 0.9995f && b <= 0.0005f && !isDismissing
                    if (isRestingFull) {
                        scaleX = 1f
                        scaleY = 1f
                        translationX = 0f
                        translationY = 0f
                        alpha = 1f
                        clip = false
                        shadowElevation = 0f
                    } else if (originMorphEnabled || b > 0.0005f) {
                        val s = max(curRect.width / w, curRect.height / h).coerceAtLeast(0.01f)
                        val clipW = (curRect.width / s).coerceIn(1f, w)
                        val clipH = (curRect.height / s).coerceIn(1f, h)

                        scaleX = s
                        scaleY = s
                        translationX = curRect.center.x - (w / 2f)
                        translationY = curRect.center.y - (h / 2f)

                        shape = MorphClipShape(
                            left = (w - clipW) / 2f,
                            top = (h - clipH) / 2f,
                            right = (w + clipW) / 2f,
                            bottom = (h + clipH) / 2f,
                            radius = curCornerPx / s
                        )
                        clip = true

                        val shadowFactor = when {
                            isDismissing && originMorphEnabled -> (1f - e).coerceIn(0f, 1f)
                            originMorphEnabled -> p.coerceIn(0f, 1f)
                            else -> 1f
                        }
                        shadowElevation = 18f * density * shadowFactor

                        alpha = when {
                            isDismissing && originMorphEnabled ->
                                ((1f - e) / 0.16f).coerceIn(0f, 1f)
                            originMorphEnabled && !isDismissing ->
                                (p / 0.10f).coerceIn(0f, 1f)
                            else -> 1f
                        }
                    } else {
                        scaleX = 1f
                        scaleY = 1f
                        translationX = curRect.left
                        translationY = 0f
                        clip = false
                        shadowElevation = 0f
                        alpha = if (isDismissing) lerpFloat(1f, 0.88f, e) else lerpFloat(0.88f, 1f, p)
                    }
                }
                .drawBehind {
                    val p = openProgress.value.coerceIn(0f, 1f)
                    val e = if (isDismissing) exitProgress.value.coerceIn(0f, 1f) else 0f
                    val bgColor = if (originMorphEnabled) {
                        val surfaceBlend = if (isDismissing) {
                            (1f - e / 0.72f).coerceIn(0f, 1f)
                        } else {
                            (p / 0.45f).coerceIn(0f, 1f)
                        }
                        lerp(resolvedOriginColor, surfaceColor, surfaceBlend)
                    } else {
                        surfaceColor
                    }
                    drawRect(color = bgColor)
                }
        ) {
            // Inner content crossfades smoothly so text never compresses visibly into an icon
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer {
                        if (!originMorphEnabled) {
                            alpha = 1f
                        } else if (isDismissing) {
                            val e = exitProgress.value.coerceIn(0f, 1f)
                            alpha = (1f - (e / 0.52f)).coerceIn(0f, 1f)
                        } else {
                            val p = openProgress.value.coerceIn(0f, 1f)
                            alpha = ((p - 0.08f) / 0.34f).coerceIn(0f, 1f)
                        }
                    }
            ) {
                content(::dismissAnimated)
            }
        }
    }
}