package com.clarity.browser.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.clarity.browser.ui.theme.ClarityType
import kotlinx.coroutines.launch

enum class HomeExperienceMode {
    CLASSIC,
    IMMERSION
}

enum class QuickActionShortcut(
    val label: String,
    val icon: ImageVector
) {
    HISTORY("history", Icons.Rounded.History),
    DOWNLOADS("downloads", Icons.Rounded.Download),
    EXTENSIONS("extensions", Icons.Rounded.Extension),
    PASSWORDS("passwords", Icons.Rounded.Key),
    INCOGNITO("incognito", Icons.Rounded.VisibilityOff),
    CUSTOMIZE("customize", Icons.Rounded.Tune),
    SETTINGS("settings", Icons.Rounded.Settings)
}

val DefaultQuickActionSlots: List<QuickActionShortcut> = listOf(
    QuickActionShortcut.HISTORY,
    QuickActionShortcut.DOWNLOADS,
    QuickActionShortcut.EXTENSIONS
)

private const val MAX_QUICK_ACTIONS = 3

@Immutable
data class CustomizationSettings(
    val tabLayoutStyle: TabLayoutStyle = TabLayoutStyle.IOS14_STACK,
    val tabBlurPreference: TabBlurPreference = TabBlurPreference.AUTO,
    val homeExperienceMode: HomeExperienceMode = HomeExperienceMode.IMMERSION,
    val quickActionSlots: List<QuickActionShortcut> = DefaultQuickActionSlots,
    val pillHorizontalSwipeEnabled: Boolean = true,
    val swipeHoldStackEnabled: Boolean = true,
    val swipeUpTabsEnabled: Boolean = true,
    val swipeDownFavoritesEnabled: Boolean = true,
    val predictiveBackEnabled: Boolean = false,
    val originMorphAnimationEnabled: Boolean = false
)

private val SheetTopShape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
private val TileCardShape = RoundedCornerShape(18.dp)
private val ChipCardShape = RoundedCornerShape(14.dp)

private val SheetOpenSpring = spring<Float>(
    dampingRatio = 0.82f,
    stiffness = Spring.StiffnessMediumLow
)

private val SectionLabelStyle = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold)
private val ChipSelectedStyle = ClarityType.Caption.copy(fontWeight = FontWeight.Bold)
private val ChipUnselectedStyle = ClarityType.Caption.copy(fontWeight = FontWeight.Medium)
private val TileLabelStyle = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold)

private const val MAX_SCRIM_ALPHA = 0.5f

@Composable
fun CustomizeSheet(
    settings: CustomizationSettings,
    onUpdateSettings: (CustomizationSettings) -> Unit,
    onDismiss: () -> Unit,
    showStartpageStyleOption: Boolean = false
) {
    val scope = rememberCoroutineScope()
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val slideProgress = remember { Animatable(1f) }
    val sheetHeightPx = remember { floatArrayOf(1f) }
    val isDismissing = remember { booleanArrayOf(false) }

    val scrimInteraction = remember { MutableInteractionSource() }
    val sheetInteraction = remember { MutableInteractionSource() }

    fun dismissWithAnimation() {
        if (isDismissing[0]) return
        isDismissing[0] = true
        val remaining = (1f - slideProgress.value).coerceIn(0f, 1f)
        val durationMs = (remaining * 210f).toInt().coerceIn(80, 210)
        scope.launch {
            slideProgress.animateTo(1f, tween(durationMs))
            latestOnDismiss()
        }
    }

    LaunchedEffect(Unit) {
        slideProgress.animateTo(0f, SheetOpenSpring)
    }

    BackHandler(onBack = ::dismissWithAnimation)

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .drawBehind {
                    val alpha = ((1f - slideProgress.value) * MAX_SCRIM_ALPHA)
                        .coerceIn(0f, MAX_SCRIM_ALPHA)
                    if (alpha > 0.001f) {
                        drawRect(color = Color.Black, alpha = alpha)
                    }
                }
                .clickable(
                    interactionSource = scrimInteraction,
                    indication = null,
                    onClick = ::dismissWithAnimation
                )
        )

        Surface(
            shape = SheetTopShape,
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { size ->
                    if (size.height > 0) sheetHeightPx[0] = size.height.toFloat()
                }
                .graphicsLayer {
                    translationY = slideProgress.value * size.height
                }
                .clickable(
                    interactionSource = sheetInteraction,
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
            ) {
                // Drag-to-dismiss handle + header zone
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .pointerInput(Unit) {
                            val velocityTracker = VelocityTracker()
                            detectVerticalDragGestures(
                                onDragStart = { velocityTracker.resetTracking() },
                                onVerticalDrag = { change, dragAmount ->
                                    if (isDismissing[0]) return@detectVerticalDragGestures
                                    change.consume()
                                    velocityTracker.addPosition(change.uptimeMillis, change.position)
                                    val delta = dragAmount / sheetHeightPx[0].coerceAtLeast(1f)
                                    val next = (slideProgress.value + delta).coerceIn(0f, 1f)
                                    scope.launch { slideProgress.snapTo(next) }
                                },
                                onDragCancel = {
                                    if (!isDismissing[0]) {
                                        scope.launch { slideProgress.animateTo(0f, SheetOpenSpring) }
                                    }
                                },
                                onDragEnd = {
                                    if (isDismissing[0]) return@detectVerticalDragGestures
                                    val velocityY = velocityTracker.calculateVelocity().y
                                    if (slideProgress.value > 0.28f || velocityY > 1100f) {
                                        dismissWithAnimation()
                                    } else {
                                        scope.launch { slideProgress.animateTo(0f, SheetOpenSpring) }
                                    }
                                }
                            )
                        }
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.CenterHorizontally)
                            .width(38.dp)
                            .height(4.dp)
                            .background(
                                color = MaterialTheme.colorScheme.outlineVariant,
                                shape = CircleShape
                            )
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(
                            text = "Customize",
                            style = ClarityType.Title2,
                            fontWeight = FontWeight.Bold
                        )
                        FilledTonalIconButton(onClick = ::dismissWithAnimation) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close Customize"
                            )
                        }
                    }
                }

                // Scrollable settings body
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(start = 20.dp, end = 20.dp, bottom = 18.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)
                ) {
                    // Tab Switcher Backdrop Blur
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        SectionHeader("Tab Switcher Blur")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            TabBlurPreference.entries.forEach { option ->
                                BlurOptionChip(
                                    label = option.label,
                                    selected = settings.tabBlurPreference == option,
                                    onClick = {
                                        onUpdateSettings(settings.copy(tabBlurPreference = option))
                                    },
                                    modifier = Modifier.weight(1f)
                                )
                            }
                        }

                        Text(
                            text = when (settings.tabBlurPreference) {
                                TabBlurPreference.AUTO -> "Matches blur strength to your device chipset."
                                TabBlurPreference.GAUSSIAN -> "Full frosted Gaussian backdrop (best on flagship GPUs)."
                                TabBlurPreference.SIMPLE_12PX -> "Lighter 12px frost for cooler thermals and older chips."
                                TabBlurPreference.OFF -> "Clean tinted backdrop with zero blur overhead."
                            },
                            style = ClarityType.Caption,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    // 3-dot Menu Quick Actions (compact M3E popup picker, max 3 ticks)
                    SectionHeader("3-Dot Menu")

                    QuickActionsPopupRow(
                        selected = settings.quickActionSlots.take(MAX_QUICK_ACTIONS),
                        onToggle = { shortcut ->
                            val current = settings.quickActionSlots.take(MAX_QUICK_ACTIONS)
                            val updated = when {
                                shortcut in current -> current - shortcut
                                current.size < MAX_QUICK_ACTIONS -> current + shortcut
                                else -> current
                            }
                            onUpdateSettings(settings.copy(quickActionSlots = updated))
                        }
                    )

                    // Home Experience Mode (hidden until unlocked via 7 swipes on Immersion startpage)
                    if (showStartpageStyleOption) {
                        SectionHeader("Startpage Style")

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            StyleOptionTile(
                                icon = Icons.Rounded.Star,
                                title = "Classic",
                                selected = settings.homeExperienceMode == HomeExperienceMode.CLASSIC,
                                onClick = {
                                    onUpdateSettings(settings.copy(homeExperienceMode = HomeExperienceMode.CLASSIC))
                                },
                                modifier = Modifier.weight(1f)
                            )
                            StyleOptionTile(
                                icon = Icons.Rounded.AutoAwesome,
                                title = "Immersion",
                                selected = settings.homeExperienceMode == HomeExperienceMode.IMMERSION,
                                onClick = {
                                    onUpdateSettings(settings.copy(homeExperienceMode = HomeExperienceMode.IMMERSION))
                                },
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }

                    // Page Navigation Animations
                    SectionHeader("Page Animations")

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GestureToggleRow(
                            title = "Predictive back animations",
                            subtitle = "Swipe from the screen edge to peek and pop back on any Android version",
                            checked = settings.predictiveBackEnabled,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(predictiveBackEnabled = it))
                            }
                        )
                        GestureToggleRow(
                            title = "Go where you're from",
                            subtitle = "Pages open out of the button you tapped and shrink back to it on close",
                            checked = settings.originMorphAnimationEnabled,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(originMorphAnimationEnabled = it))
                            }
                        )
                    }

                    // Gesture Toggles
                    SectionHeader("Gestures")

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        GestureToggleRow(
                            title = "Swipe pill to switch tabs",
                            subtitle = "Swipe left or right on the bottom bar",
                            checked = settings.pillHorizontalSwipeEnabled,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(pillHorizontalSwipeEnabled = it))
                            }
                        )
                        GestureToggleRow(
                            title = "Swipe & hold for tab switcher",
                            subtitle = "Drag and pause on the bottom bar",
                            checked = settings.swipeHoldStackEnabled,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(swipeHoldStackEnabled = it))
                            }
                        )
                        GestureToggleRow(
                            title = "Swipe up on Startpage",
                            subtitle = "Open the tab switcher from home",
                            checked = settings.swipeUpTabsEnabled,
                            onCheckedChange = {
                                onUpdateSettings(settings.copy(swipeUpTabsEnabled = it))
                            }
                        )
                        if (showStartpageStyleOption) {
                            GestureToggleRow(
                                title = "Swipe down on Startpage",
                                subtitle = "Pull down Favorites (Classic mode)",
                                checked = settings.swipeDownFavoritesEnabled,
                                onCheckedChange = {
                                    onUpdateSettings(settings.copy(swipeDownFavoritesEnabled = it))
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionsPopupRow(
    selected: List<QuickActionShortcut>,
    onToggle: (QuickActionShortcut) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }
    val isMaxed = selected.size >= MAX_QUICK_ACTIONS
    val summary = remember(selected) {
        if (selected.isEmpty()) "none selected" else selected.joinToString(" · ") { it.label }
    }

    Surface(
        onClick = { expanded = true },
        shape = TileCardShape,
        color = colors.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "Quick actions",
                    style = ClarityType.Heading,
                    color = colors.onSurface
                )
                Text(
                    text = summary,
                    style = ClarityType.Caption,
                    color = colors.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            Spacer(Modifier.width(10.dp))
            Box {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = "${selected.size}/$MAX_QUICK_ACTIONS",
                        style = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold),
                        color = if (isMaxed) colors.primary else colors.onSurfaceVariant
                    )
                    Spacer(Modifier.width(4.dp))
                    Icon(
                        imageVector = Icons.Rounded.UnfoldMore,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }

                ExpressiveDropdownMenu(
                    expanded = expanded,
                    onDismissRequest = { expanded = false },
                    header = {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = if (isMaxed) "max 3 chosen" else "choose up to 3",
                                style = ClarityType.Caption,
                                color = colors.onSurfaceVariant
                            )
                            Box(
                                modifier = Modifier
                                    .clip(CircleShape)
                                    .background(
                                        if (isMaxed) colors.primaryContainer
                                        else colors.surfaceContainerHighest
                                    )
                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                            ) {
                                Text(
                                    text = "${selected.size}/$MAX_QUICK_ACTIONS",
                                    style = ClarityType.Caption.copy(fontWeight = FontWeight.Bold),
                                    color = if (isMaxed) colors.onPrimaryContainer else colors.onSurfaceVariant
                                )
                            }
                        }
                    }
                ) {
                    val entries = QuickActionShortcut.entries
                    entries.forEachIndexed { index, option ->
                        val isTicked = option in selected
                        ExpressiveMenuOptionRow(
                            label = option.label,
                            icon = option.icon,
                            selected = isTicked,
                            enabled = isTicked || !isMaxed,
                            showUnselectedRing = true,
                            index = index,
                            count = entries.size,
                            onClick = { onToggle(option) }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(text: String) {
    Text(
        text = text,
        style = SectionLabelStyle,
        color = MaterialTheme.colorScheme.onSurfaceVariant
    )
}

@Composable
private fun BlurOptionChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = ChipCardShape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier.height(42.dp)
    ) {
        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.padding(horizontal = 6.dp)
        ) {
            Text(
                text = label,
                style = if (selected) ChipSelectedStyle else ChipUnselectedStyle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun StyleOptionTile(
    icon: ImageVector,
    title: String,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Surface(
        onClick = onClick,
        shape = TileCardShape,
        color = if (selected) colors.primaryContainer else colors.surfaceContainerHigh,
        contentColor = if (selected) colors.onPrimaryContainer else colors.onSurface,
        border = if (selected) BorderStroke(2.dp, colors.primary) else null,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                modifier = Modifier.size(24.dp)
            )
            Text(
                text = title,
                style = TileLabelStyle,
                textAlign = TextAlign.Center,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun GestureToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Surface(
        onClick = { onCheckedChange(!checked) },
        shape = TileCardShape,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = ClarityType.Heading
                )
                Text(
                    text = subtitle,
                    style = ClarityType.Caption,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            Switch(
                checked = checked,
                onCheckedChange = onCheckedChange
            )
        }
    }
}