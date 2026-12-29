package com.clarity.browser.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Extension
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

// Swap to FontFamily(Font(R.font.playfair_display_bold_italic, FontWeight.Bold, FontStyle.Italic))
// once playfair_display_bold_italic.ttf is added to app/src/main/res/font/
private val PlayfairBoldItalic = FontFamily.Serif

@Suppress("UNUSED_PARAMETER")
@Composable
fun WelcomeOverlay(
    settings: CustomizationSettings,
    passwordsCount: Int,
    extensionsCount: Int,
    onUpdateSettings: (CustomizationSettings) -> Unit,
    onImportPasswordsFile: (Uri) -> Unit,
    onOpenExtensions: () -> Unit,
    onFinish: () -> Unit
) {
    val lastStep = 2
    var currentStep by remember { mutableIntStateOf(0) }

    val passwordFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) onImportPasswordsFile(uri)
    }

    BackHandler(enabled = currentStep > 0) {
        currentStep -= 1
    }

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLowest,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier
            .fillMaxSize()
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = {}
            )
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle ambient shapes matching ExpressiveHomeCanvas
            Box(
                modifier = Modifier
                    .size(290.dp)
                    .align(Alignment.TopEnd)
                    .offset(x = 95.dp, y = (-70).dp)
                    .clip(RoundedCornerShape(104.dp))
                    .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.4f))
            )
            Box(
                modifier = Modifier
                    .size(240.dp)
                    .align(Alignment.BottomStart)
                    .offset(x = (-85).dp, y = (-60).dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.35f))
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
                    .navigationBarsPadding()
            ) {
                // Curated 3-step reveal (no pager, no dots; tab layout style kept as a surprise in Customize)
                AnimatedContent(
                    targetState = currentStep,
                    transitionSpec = {
                        val forward = targetState > initialState
                        val enterOffset: (Int) -> Int = { width -> if (forward) width / 4 else -width / 4 }
                        val exitOffset: (Int) -> Int = { width -> if (forward) -width / 5 else width / 5 }

                        (slideInHorizontally(
                            animationSpec = tween(320, easing = FastOutSlowInEasing),
                            initialOffsetX = enterOffset
                        ) + fadeIn(tween(280))) togetherWith (slideOutHorizontally(
                            animationSpec = tween(240, easing = FastOutSlowInEasing),
                            targetOffsetX = exitOffset
                        ) + fadeOut(tween(180)))
                    },
                    label = "welcome_step_transition",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) { step ->
                    when (step) {
                        0 -> WelcomeDefinitionPage()
                        1 -> WelcomeGesturesPage()
                        else -> WelcomeSetupPage(
                            passwordsCount = passwordsCount,
                            extensionsCount = extensionsCount,
                            onImportPasswords = {
                                passwordFileLauncher.launch(arrayOf("text/*", "application/json", "*/*"))
                            },
                            onOpenExtensions = onOpenExtensions
                        )
                    }
                }

                // Bottom bar: Skip on the left, Continue / Start Browsing on the right
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 24.dp, vertical = 20.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    if (currentStep < lastStep) {
                        TextButton(onClick = onFinish) {
                            Text(
                                text = "Skip",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    } else {
                        Spacer(modifier = Modifier.size(1.dp))
                    }

                    val isLastStep = currentStep == lastStep
                    Button(
                        onClick = {
                            if (isLastStep) {
                                onFinish()
                            } else {
                                currentStep += 1
                            }
                        },
                        shape = CircleShape,
                        modifier = Modifier.height(50.dp)
                    ) {
                        Text(
                            text = if (isLastStep) "Start Browsing" else "Continue",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        )
                        if (!isLastStep) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun WelcomeDefinitionPage() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 360.dp
        val titleSize = if (isCompact) 48.sp else 56.sp
        val bodySize = if (isCompact) 16.sp else 18.sp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isCompact) 24.dp else 30.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.Start
        ) {
            Text(
                text = "Clarity",
                fontFamily = PlayfairBoldItalic,
                fontWeight = FontWeight.Bold,
                fontStyle = FontStyle.Italic,
                fontSize = titleSize,
                lineHeight = titleSize * 1.1f,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(14.dp))

            Text(
                text = "meaning the quality of being clear, easy to understand, see, hear, or think through without confusion or ambiguity.",
                style = MaterialTheme.typography.bodyLarge.copy(
                    fontSize = bodySize,
                    lineHeight = bodySize * 1.55f
                ),
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun WelcomeGesturesPage() {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 360.dp
        val isWide = maxWidth >= 420.dp
        val headingSize = when {
            isCompact -> 22.sp   // ~4.5"–5.2" compact screens (XZ1c / XZ2c)
            isWide -> 27.sp      // ~6.7"–7" screens (GT 8 Pro)
            else -> 25.sp        // standard 6.1"–6.6" phones
        }
        val topGap = if (maxHeight < 640.dp) 24.dp else 44.dp
        val badgeSize = if (isCompact) 40.dp else 44.dp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = if (isCompact) 18.dp else 24.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Spacer(modifier = Modifier.height(topGap))

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Built for One Hand",
                    fontSize = headingSize,
                    lineHeight = headingSize * 1.18f,
                    fontWeight = FontWeight.Bold,
                    letterSpacing = (-0.5).sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = "Glide through Clarity with effortless gestures—all customizable anytime in Settings.",
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = if (isCompact) 13.sp else 14.sp,
                        lineHeight = if (isCompact) 19.sp else 21.sp
                    ),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }

            Spacer(modifier = Modifier.height(if (isCompact) 16.dp else 20.dp))

            Column(verticalArrangement = Arrangement.spacedBy(if (isCompact) 10.dp else 12.dp)) {
                GestureGuideCard(
                    icon = Icons.AutoMirrored.Rounded.ArrowForward,
                    title = "Swipe the address pill",
                    description = "Swipe left or right on the bottom pill to jump between open tabs.",
                    badgeSize = badgeSize
                )
                GestureGuideCard(
                    icon = Icons.Rounded.TouchApp,
                    title = "Swipe & hold the pill",
                    description = "Pull and pause on the address pill to pop open the Tab Switcher.",
                    badgeSize = badgeSize
                )
                GestureGuideCard(
                    icon = Icons.Rounded.KeyboardArrowUp,
                    title = "Swipe up on Startpage",
                    description = "Flick upward on the home screen to view all your open tabs.",
                    badgeSize = badgeSize
                )
                GestureGuideCard(
                    icon = Icons.Rounded.KeyboardArrowDown,
                    title = "Swipe down on Startpage",
                    description = "Pull down to reveal your Favorites & Bookmarks drawer.",
                    badgeSize = badgeSize
                )
                GestureGuideCard(
                    icon = Icons.Rounded.Refresh,
                    title = "Pull down at top of a page",
                    description = "Drag downward from the top quarter of any site to refresh.",
                    badgeSize = badgeSize
                )
            }

            Spacer(modifier = Modifier.height(24.dp))
        }
    }
}

@Composable
private fun GestureGuideCard(
    icon: ImageVector,
    title: String,
    description: String,
    badgeSize: Dp = 44.dp
) {
    Surface(
        shape = RoundedCornerShape(20.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                modifier = Modifier.size(badgeSize)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = description,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}

@Composable
private fun WelcomeSetupPage(
    passwordsCount: Int,
    extensionsCount: Int,
    onImportPasswords: () -> Unit,
    onOpenExtensions: () -> Unit
) {
    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < 360.dp
        val headingSize = if (isCompact) 22.sp else 26.sp

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = if (isCompact) 18.dp else 24.dp, vertical = 8.dp),
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = "Make It Yours",
                fontSize = headingSize,
                lineHeight = headingSize * 1.18f,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-0.5).sp,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = "Bring your saved logins or install extensions right now—or skip and do it later.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 6.dp, bottom = 20.dp)
            )

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                SetupActionCard(
                    icon = Icons.Rounded.Key,
                    title = "Import Passwords",
                    subtitle = if (passwordsCount > 0) {
                        "$passwordsCount saved logins ready"
                    } else {
                        "Import CSV or JSON logins from another browser"
                    },
                    badge = if (passwordsCount > 0) "Done" else "Import",
                    onClick = onImportPasswords
                )
                SetupActionCard(
                    icon = Icons.Rounded.Extension,
                    title = "Add Extensions",
                    subtitle = if (extensionsCount > 0) {
                        "$extensionsCount extension(s) installed"
                    } else {
                        "Install GeckoView add-ons from file or URL"
                    },
                    badge = "Browse",
                    onClick = onOpenExtensions
                )
            }
        }
    }
}

@Composable
private fun SetupActionCard(
    icon: ImageVector,
    title: String,
    subtitle: String,
    badge: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                modifier = Modifier.size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
                }
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(top = 2.dp)
                )
            }
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                contentColor = MaterialTheme.colorScheme.onPrimaryContainer
            ) {
                Text(
                    text = badge,
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                )
            }
        }
    }
}