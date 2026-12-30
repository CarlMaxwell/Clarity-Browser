package com.clarity.browser.ui.components

import android.net.Uri
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlin.math.abs

private class PillGestureState {
    var consumedByParent: Boolean = false
}

@Composable
fun FloatingBottomBar(
    hasOpenTab: Boolean,
    currentUrl: String?,
    tabCount: Int,
    isPrivate: Boolean,
    onAddressClick: () -> Unit,
    onAddressLongClick: () -> Unit,
    onPageMenuClick: () -> Unit,
    onNewTabClick: () -> Unit,
    onTabSwitcherClick: () -> Unit,
    onSettingsClick: () -> Unit,
    onSwipeLeftTab: () -> Unit = {},
    onSwipeRightTab: () -> Unit = {},
    onSwipeHoldStackSwitcher: () -> Unit = onTabSwitcherClick,
    onSettingsBoundsChanged: ((Rect) -> Unit)? = null,
    onPillBoundsChanged: ((Rect) -> Unit)? = null,
    onTabButtonBoundsChanged: ((Rect) -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val controlSize = 56.dp
    val pillGestureState = remember { PillGestureState() }

    val dockTopRadius by animateDpAsState(
        targetValue = if (hasOpenTab) 0.dp else 28.dp,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioNoBouncy,
            stiffness = Spring.StiffnessMedium
        ),
        label = "dock_top_radius"
    )

    val dockContainerColor by animateColorAsState(
        targetValue = if (isPrivate) Color(0xFF1F1633) else MaterialTheme.colorScheme.surfaceContainer,
        label = "dock_bg"
    )

    val sideButtonColor by animateColorAsState(
        targetValue = if (isPrivate) Color(0xFF31244E) else MaterialTheme.colorScheme.surfaceContainerHighest,
        label = "side_btn_bg"
    )
    val sideContentColor by animateColorAsState(
        targetValue = if (isPrivate) Color(0xFFE9DDFF) else MaterialTheme.colorScheme.onSurface,
        label = "side_btn_fg"
    )

    val pillContainerColor by animateColorAsState(
        targetValue = when {
            isPrivate && !hasOpenTab -> Color(0xFF46346E)
            isPrivate -> Color(0xFF31244E)
            !hasOpenTab -> MaterialTheme.colorScheme.primaryContainer
            else -> MaterialTheme.colorScheme.surfaceContainerHighest
        },
        label = "pill_bg"
    )
    val pillContentColor by animateColorAsState(
        targetValue = when {
            isPrivate -> Color(0xFFE9DDFF)
            !hasOpenTab -> MaterialTheme.colorScheme.onPrimaryContainer
            else -> MaterialTheme.colorScheme.onSurface
        },
        label = "pill_fg"
    )

    val innerActionBg by animateColorAsState(
        targetValue = if (isPrivate) Color(0xFF46346E) else MaterialTheme.colorScheme.primaryContainer,
        label = "inner_action_bg"
    )
    val innerActionFg by animateColorAsState(
        targetValue = if (isPrivate) Color(0xFFE9DDFF) else MaterialTheme.colorScheme.onPrimaryContainer,
        label = "inner_action_fg"
    )

    val displayDomain = remember(currentUrl) {
        val raw = currentUrl?.trim().orEmpty()
        if (raw.isBlank()) {
            ""
        } else {
            runCatching {
                Uri.parse(raw).host?.removePrefix("www.")
            }.getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: raw
                    .removePrefix("https://")
                    .removePrefix("http://")
                    .removePrefix("www.")
                    .substringBefore("/")
                    .substringBefore("?")
        }
    }

    Surface(
        shape = RoundedCornerShape(
            topStart = dockTopRadius,
            topEnd = dockTopRadius,
            bottomStart = 0.dp,
            bottomEnd = 0.dp
        ),
        color = dockContainerColor,
        modifier = modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(start = 14.dp, end = 14.dp, top = 12.dp, bottom = 18.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            // 1. Left: Cogwheel Settings Button (exact bounds captured for origin morph)
            Surface(
                onClick = onSettingsClick,
                shape = CircleShape,
                color = sideButtonColor,
                contentColor = sideContentColor,
                modifier = Modifier
                    .size(controlSize)
                    .onGloballyPositioned { coords ->
                        onSettingsBoundsChanged?.invoke(coords.boundsInRoot())
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Rounded.Settings,
                        contentDescription = "Settings",
                        modifier = Modifier.size(26.dp)
                    )
                }
            }

            // 2. Middle: Morphing "+" New Tab Pill <-> [ 3-Dots | Centered URL | "+" ] Pill
            Surface(
                shape = CircleShape,
                color = pillContainerColor,
                contentColor = pillContentColor,
                modifier = Modifier
                    .weight(1f)
                    .height(controlSize)
                    .onGloballyPositioned { coords ->
                        onPillBoundsChanged?.invoke(coords.boundsInRoot())
                    }
                    .bottomBarPillGestures(
                        gestureState = pillGestureState,
                        onTap = {
                            if (hasOpenTab) onAddressClick() else onNewTabClick()
                        },
                        onLongClick = onAddressLongClick,
                        onSwipeLeft = onSwipeLeftTab,
                        onSwipeRight = onSwipeRightTab,
                        onSwipeAndHoldStackSwitcher = onSwipeHoldStackSwitcher
                    )
            ) {
                AnimatedContent(
                    targetState = hasOpenTab,
                    transitionSpec = {
                        val animSpec = spring<androidx.compose.ui.unit.IntOffset>(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow
                        )
                        if (targetState) {
                            (slideInVertically(animSpec) { it } + fadeIn(tween(220))) togetherWith
                                    (slideOutVertically(animSpec) { -it } + fadeOut(tween(180)))
                        } else {
                            (slideInVertically(animSpec) { -it } + fadeIn(tween(220))) togetherWith
                                    (slideOutVertically(animSpec) { it } + fadeOut(tween(180)))
                        } using SizeTransform(clip = true)
                    },
                    label = "pill_vertical_morph"
                ) { showingPage ->
                    if (!showingPage) {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Add,
                                contentDescription = "New tab",
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    } else {
                        Row(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Left: Vertical 3-dots button
                            Surface(
                                onClick = {
                                    if (!pillGestureState.consumedByParent) {
                                        onPageMenuClick()
                                    }
                                },
                                shape = CircleShape,
                                color = innerActionBg,
                                contentColor = innerActionFg,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.MoreVert,
                                        contentDescription = "Page menu",
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                            }

                            // Middle: Dead-center Lock + Domain
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(horizontal = 4.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Lock,
                                        contentDescription = null,
                                        modifier = Modifier.size(15.dp),
                                        tint = if (isPrivate) {
                                            Color(0xFFD0BCFF)
                                        } else {
                                            MaterialTheme.colorScheme.primary
                                        }
                                    )
                                    Text(
                                        text = displayDomain.ifBlank { "Search" },
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        textAlign = TextAlign.Center,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }

                            // Right: "+" New Tab button
                            Surface(
                                onClick = {
                                    if (!pillGestureState.consumedByParent) {
                                        onNewTabClick()
                                    }
                                },
                                shape = CircleShape,
                                color = innerActionBg,
                                contentColor = innerActionFg,
                                modifier = Modifier.size(38.dp)
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = "New tab",
                                        modifier = Modifier.size(21.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 3. Right: Tab Count Button (exact bounds captured for origin morph)
            Surface(
                onClick = onTabSwitcherClick,
                shape = CircleShape,
                color = sideButtonColor,
                contentColor = sideContentColor,
                modifier = Modifier
                    .size(controlSize)
                    .onGloballyPositioned { coords ->
                        onTabButtonBoundsChanged?.invoke(coords.boundsInRoot())
                    }
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Surface(
                        shape = RoundedCornerShape(7.dp),
                        color = Color.Transparent,
                        border = BorderStroke(2.dp, sideContentColor),
                        modifier = Modifier.size(24.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (tabCount > 99) "99+" else tabCount.toString(),
                                style = if (tabCount > 99) {
                                    MaterialTheme.typography.labelSmall.copy(fontSize = 9.sp)
                                } else {
                                    MaterialTheme.typography.labelLarge
                                },
                                fontWeight = FontWeight.Bold,
                                maxLines = 1,
                                softWrap = false
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun Modifier.bottomBarPillGestures(
    gestureState: PillGestureState,
    onTap: () -> Unit,
    onLongClick: () -> Unit,
    onSwipeLeft: () -> Unit,
    onSwipeRight: () -> Unit,
    onSwipeAndHoldStackSwitcher: () -> Unit
): Modifier {
    val density = LocalDensity.current
    val haptic = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val currentOnTap by rememberUpdatedState(onTap)
    val currentOnLongClick by rememberUpdatedState(onLongClick)
    val currentOnSwipeLeft by rememberUpdatedState(onSwipeLeft)
    val currentOnSwipeRight by rememberUpdatedState(onSwipeRight)
    val currentOnSwipeHold by rememberUpdatedState(onSwipeAndHoldStackSwitcher)

    val visualOffsetX = remember { Animatable(0f) }
    val visualOffsetY = remember { Animatable(0f) }
    val visualScale = remember { Animatable(1f) }

    val swipeThresholdPx = with(density) { 32.dp.toPx() }
    val holdJitterPx = with(density) { 10.dp.toPx() }
    val maxNudgeXPx = with(density) { 18.dp.toPx() }
    val maxNudgeUpPx = with(density) { 14.dp.toPx() }
    val maxNudgeDownPx = with(density) { 6.dp.toPx() }

    return this
        .graphicsLayer {
            translationX = visualOffsetX.value
            translationY = visualOffsetY.value
            scaleX = visualScale.value
            scaleY = visualScale.value
        }
        .pointerInput(Unit) {
            awaitEachGesture {
                awaitFirstDown(requireUnconsumed = false)
                gestureState.consumedByParent = false

                var totalDrag = Offset.Zero
                var holdAnchor = Offset.Zero
                var hasMovedPastSlop = false
                var hasCrossedSwipeThreshold = false
                var longPressTriggered = false
                var holdTriggered = false
                var lastUpConsumed = false
                var holdJob: Job? = null

                val touchSlop = viewConfiguration.touchSlop
                val longPressTimeout = viewConfiguration.longPressTimeoutMillis

                scope.launch {
                    visualOffsetX.stop()
                    visualOffsetY.stop()
                    visualScale.animateTo(0.96f, tween(90))
                }

                val longPressJob = scope.launch {
                    delay(longPressTimeout)
                    if (!hasMovedPastSlop && !holdTriggered) {
                        longPressTriggered = true
                        gestureState.consumedByParent = true
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        currentOnLongClick()
                    }
                }

                try {
                    while (true) {
                        val event = awaitPointerEvent(PointerEventPass.Main)
                        val change = event.changes.firstOrNull() ?: break

                        if (!change.pressed) {
                            lastUpConsumed = change.isConsumed
                            break
                        }

                        val delta = change.positionChange()
                        if (delta != Offset.Zero) {
                            totalDrag += delta

                            if (!hasMovedPastSlop && totalDrag.getDistance() > touchSlop) {
                                hasMovedPastSlop = true
                                gestureState.consumedByParent = true
                                longPressJob.cancel()
                            }

                            if (hasMovedPastSlop) {
                                change.consume()

                                scope.launch {
                                    visualOffsetX.snapTo(
                                        (totalDrag.x * 0.45f).coerceIn(-maxNudgeXPx, maxNudgeXPx)
                                    )
                                    visualOffsetY.snapTo(
                                        (totalDrag.y * 0.35f).coerceIn(-maxNudgeUpPx, maxNudgeDownPx)
                                    )
                                }

                                val movedFarEnough = totalDrag.getDistance() >= swipeThresholdPx
                                if (movedFarEnough && !holdTriggered) {
                                    if (!hasCrossedSwipeThreshold) {
                                        hasCrossedSwipeThreshold = true
                                        holdAnchor = totalDrag
                                    }

                                    val driftFromAnchor = (totalDrag - holdAnchor).getDistance()
                                    if (holdJob == null || driftFromAnchor > holdJitterPx) {
                                        holdAnchor = totalDrag
                                        holdJob?.cancel()
                                        holdJob = scope.launch {
                                            delay(280L)
                                            holdTriggered = true
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            visualScale.animateTo(1.04f, spring(stiffness = Spring.StiffnessMedium))
                                            currentOnSwipeHold()
                                        }
                                    }
                                }
                            }
                        }
                    }
                } finally {
                    longPressJob.cancel()
                    holdJob?.cancel()
                    scope.launch {
                        visualOffsetX.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        visualOffsetY.animateTo(0f, spring(stiffness = Spring.StiffnessMedium))
                        visualScale.animateTo(1f, spring(stiffness = Spring.StiffnessMedium))
                    }
                }

                if (!holdTriggered && !longPressTriggered) {
                    when {
                        !hasMovedPastSlop && !lastUpConsumed -> currentOnTap()
                        abs(totalDrag.x) >= abs(totalDrag.y) && totalDrag.x < -swipeThresholdPx -> {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSwipeLeft()
                        }
                        abs(totalDrag.x) >= abs(totalDrag.y) && totalDrag.x > swipeThresholdPx -> {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSwipeRight()
                        }
                        totalDrag.y < -swipeThresholdPx -> {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            currentOnSwipeHold()
                        }
                    }
                }
            }
        }
}