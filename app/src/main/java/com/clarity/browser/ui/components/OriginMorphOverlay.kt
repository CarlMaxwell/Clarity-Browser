package com.clarity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.clarity.browser.ui.theme.ClarityDimens
import com.clarity.browser.ui.theme.ClarityMotion
import com.clarity.browser.ui.theme.animateToInterruptible
import com.clarity.browser.ui.theme.rememberReducedMotion
import kotlinx.coroutines.launch

@Composable
fun OriginMorphOverlay(
    visible: Boolean,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    originRect: Rect? = null,
    scrimColor: Color = Color.Black,
    scrimMaxAlpha: Float = 0.48f,
    collapsedCornerRadius: Dp = ClarityDimens.MaxCornerRadius,
    expandedCornerRadius: Dp = 0.dp,
    dragToDismissEnabled: Boolean = true,
    dismissThresholdFraction: Float = 0.28f,
    dismissVelocityThresholdPxPerSec: Float = 1100f,
    content: @Composable (dragToDismissModifier: Modifier) -> Unit
) {
    val progress = remember { Animatable(if (visible) 1f else 0f) }
    val reducedMotion = rememberReducedMotion()
    val scope = rememberCoroutineScope()
    val latestVisible by rememberUpdatedState(visible)
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    var containerBounds by remember { mutableStateOf<Rect?>(null) }
    var pendingReleaseVelocity by remember { mutableFloatStateOf(0f) }

    LaunchedEffect(visible, reducedMotion) {
        val releaseVelocity = pendingReleaseVelocity
        pendingReleaseVelocity = 0f
        val initialVelocity = if (releaseVelocity != 0f) releaseVelocity else progress.velocity
        progress.animateToInterruptible(
            targetValue = if (visible) 1f else 0f,
            reducedMotion = reducedMotion,
            animationSpec = if (visible) {
                ClarityMotion.SpatialDefault
            } else {
                ClarityMotion.SpatialSnappy
            },
            initialVelocity = initialVelocity
        )
    }

    val isMounted by remember {
        derivedStateOf { latestVisible || progress.isRunning || progress.value > 0.001f }
    }

    if (!isMounted) return

    BackHandler(enabled = visible, onBack = onDismiss)

    val dismissDragModifier = if (dragToDismissEnabled) {
        Modifier.pointerInput(
            reducedMotion,
            dismissThresholdFraction,
            dismissVelocityThresholdPxPerSec
        ) {
            val velocityTracker = VelocityTracker()
            var localDragProgress = 0f
            var cumulativeDragY = 0f

            detectVerticalDragGestures(
                onDragStart = {
                    velocityTracker.resetTracking()
                    localDragProgress = progress.value
                    cumulativeDragY = 0f
                },
                onVerticalDrag = { change, dragAmount ->
                    change.consume()
                    // Track cumulative delta rather than local position so graphicsLayer translation never skews velocity
                    cumulativeDragY += dragAmount
                    velocityTracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeDragY))
                    val travelPx = ((containerBounds?.height ?: 1000f) * 0.72f).coerceAtLeast(1f)
                    val deltaProgress = -dragAmount / travelPx
                    localDragProgress = (localDragProgress + deltaProgress).coerceIn(0f, 1.04f)
                    val target = localDragProgress
                    scope.launch { progress.snapTo(target) }
                },
                onDragEnd = {
                    val velocityY = velocityTracker.calculateVelocity().y
                    val travelPx = ((containerBounds?.height ?: 1000f) * 0.72f).coerceAtLeast(1f)
                    val progressVelocity = -velocityY / travelPx
                    val shouldDismiss =
                        localDragProgress < (1f - dismissThresholdFraction) ||
                                velocityY > dismissVelocityThresholdPxPerSec
                    if (shouldDismiss) {
                        pendingReleaseVelocity = progressVelocity
                        latestOnDismiss()
                    } else {
                        scope.launch {
                            progress.animateToInterruptible(
                                targetValue = 1f,
                                reducedMotion = reducedMotion,
                                animationSpec = ClarityMotion.SpatialDefault,
                                initialVelocity = progressVelocity
                            )
                        }
                    }
                },
                onDragCancel = {
                    scope.launch {
                        progress.animateToInterruptible(
                            targetValue = 1f,
                            reducedMotion = reducedMotion,
                            animationSpec = ClarityMotion.SpatialDefault
                        )
                    }
                }
            )
        }
    } else {
        Modifier
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .onGloballyPositioned { coordinates ->
                containerBounds = coordinates.boundsInRoot()
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = progress.value.coerceIn(0f, 1f) * scrimMaxAlpha
                }
                .background(scrimColor)
                .then(
                    if (visible) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = onDismiss
                        )
                    } else {
                        Modifier
                    }
                )
        )

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    val raw = progress.value
                    val clamped = raw.coerceIn(0f, 1f)
                    val width = size.width.coerceAtLeast(1f)
                    val height = size.height.coerceAtLeast(1f)
                    val bounds = containerBounds

                    transformOrigin = TransformOrigin.Center

                    if (originRect != null && bounds != null) {
                        val startScale = maxOf(
                            originRect.width / width,
                            originRect.height / height
                        ).coerceIn(0.14f, 1f)
                        val scale = lerpFloat(startScale, 1f, raw).coerceIn(0.10f, 1.04f)
                        val originCenterX = originRect.center.x - bounds.left
                        val originCenterY = originRect.center.y - bounds.top

                        scaleX = scale
                        scaleY = scale
                        translationX = lerpFloat(originCenterX - width * 0.5f, 0f, raw)
                        translationY = lerpFloat(originCenterY - height * 0.5f, 0f, raw)

                        val cornerPx = lerpFloat(
                            collapsedCornerRadius.toPx(),
                            expandedCornerRadius.toPx(),
                            clamped
                        )
                        val compensatedPx = (cornerPx / scale.coerceAtLeast(0.1f))
                            .coerceIn(0f, minOf(width, height) * 0.5f)
                        shape = RoundedCornerShape(compensatedPx)
                        clip = compensatedPx > 0.5f
                    } else {
                        val scale = lerpFloat(0.94f, 1f, raw).coerceIn(0.90f, 1.03f)
                        scaleX = scale
                        scaleY = scale
                        translationY = lerpFloat(height * 0.18f, 0f, raw)

                        val cornerPx = lerpFloat(
                            collapsedCornerRadius.toPx(),
                            expandedCornerRadius.toPx(),
                            clamped
                        ).coerceAtLeast(0f)
                        shape = RoundedCornerShape(cornerPx)
                        clip = cornerPx > 0.5f
                    }

                    alpha = (clamped / 0.35f).coerceIn(0f, 1f)
                }
                .then(
                    if (visible) {
                        Modifier.clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = {}
                        )
                    } else {
                        Modifier
                    }
                )
        ) {
            content(dismissDragModifier)
        }
    }
}

private fun lerpFloat(start: Float, stop: Float, fraction: Float): Float =
    start + (stop - start) * fraction