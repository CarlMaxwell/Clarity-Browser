package com.clarity.browser.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalHapticFeedback
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

@Composable
fun SwipeToCloseTabContainer(
    tabId: String,
    onDismiss: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit
) {
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current

    val offsetX = remember(tabId) { Animatable(0f) }
    var cardWidthPx by remember { mutableFloatStateOf(1f) }
    var isDismissed by remember(tabId) { mutableStateOf(false) }
    var crossedThreshold by remember(tabId) { mutableStateOf(false) }

    // Outer Box stays stationary so drag coordinates never jitter
    Box(
        modifier = modifier
            .onSizeChanged { size ->
                if (size.width > 0) cardWidthPx = size.width.toFloat()
            }
            .pointerInput(tabId) {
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

                        val nextOffset = offsetX.value + dragAmount
                        scope.launch { offsetX.snapTo(nextOffset) }

                        val pastThreshold = abs(nextOffset) > cardWidthPx * 0.35f
                        if (pastThreshold && !crossedThreshold) {
                            crossedThreshold = true
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        } else if (!pastThreshold && crossedThreshold) {
                            crossedThreshold = false
                        }
                    },
                    onDragCancel = {
                        if (!isDismissed) {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    },
                    onDragEnd = {
                        if (isDismissed) return@detectHorizontalDragGestures
                        val velocityX = velocityTracker.calculateVelocity().x
                        val currentOffset = offsetX.value
                        val dismissByDistance = abs(currentOffset) > cardWidthPx * 0.35f
                        val dismissByFling = abs(velocityX) > 900f &&
                                abs(currentOffset) > cardWidthPx * 0.08f

                        if (dismissByDistance || dismissByFling) {
                            isDismissed = true
                            val direction = when {
                                abs(velocityX) > 250f -> sign(velocityX)
                                currentOffset != 0f -> sign(currentOffset)
                                else -> 1f
                            }
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = direction * cardWidthPx * 1.35f,
                                    animationSpec = tween(durationMillis = 190)
                                )
                                onDismiss()
                            }
                        } else {
                            scope.launch {
                                offsetX.animateTo(
                                    targetValue = 0f,
                                    animationSpec = spring(
                                        dampingRatio = 0.72f,
                                        stiffness = Spring.StiffnessMediumLow
                                    )
                                )
                            }
                        }
                    }
                )
            }
    ) {
        val progress = (abs(offsetX.value) / cardWidthPx).coerceIn(0f, 1.2f)
        Box(
            modifier = Modifier.graphicsLayer {
                translationX = offsetX.value
                rotationZ = (offsetX.value / cardWidthPx) * 7f
                alpha = (1f - progress * 0.85f).coerceIn(0.05f, 1f)
            }
        ) {
            content()
        }
    }
}

