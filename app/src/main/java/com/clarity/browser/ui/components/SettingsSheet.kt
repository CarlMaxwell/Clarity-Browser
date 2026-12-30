package com.clarity.browser.ui.components

import android.app.role.RoleManager
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.GridView
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Layers
import androidx.compose.material.icons.rounded.NorthEast
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.UnfoldMore
import androidx.compose.material.icons.rounded.ViewCarousel
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.boundsInRoot
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import com.clarity.browser.state.SearchEngine
import com.clarity.browser.state.TabAutoCloseRule
import com.clarity.browser.ui.theme.ClarityDimens
import com.clarity.browser.ui.theme.ClarityMotion
import com.clarity.browser.ui.theme.ClarityThemePalette
import com.clarity.browser.ui.theme.ClarityType
import com.clarity.browser.ui.theme.animateToInterruptible
import com.clarity.browser.ui.theme.rememberReducedMotion
import kotlinx.coroutines.delay

private val IncognitoPurpleContainer = Color(0xFF2B1D47)
private val IncognitoPurpleAccent = Color(0xFFD0BCFF)

enum class NavigationStyleOption(val label: String) {
    ZEN("zen"),
    CLASSIC("classic")
}

enum class TabSwitcherStyleOption(
    val label: String,
    val icon: ImageVector,
    val layoutStyle: TabLayoutStyle
) {
    GRID("grid", Icons.Rounded.GridView, TabLayoutStyle.IOS15_GRID),
    STACK("stack", Icons.Rounded.Layers, TabLayoutStyle.IOS14_STACK),
    PAGE("page", Icons.Rounded.ViewCarousel, TabLayoutStyle.ANDROID_PAGE);

    companion object {
        fun fromLayoutStyle(style: TabLayoutStyle): TabSwitcherStyleOption = when (style) {
            TabLayoutStyle.IOS15_GRID -> GRID
            TabLayoutStyle.IOS14_STACK -> STACK
            TabLayoutStyle.ANDROID_PAGE -> PAGE
        }
    }
}

internal object SheetDimens {
    val HorizontalPadding = ClarityDimens.ScreenHorizontalPadding
    val GroupItemGap = 2.dp
    val SectionGap = 16.dp
    val OuterRadius = ClarityDimens.GroupedOuterRadius
    val InnerRadius = 4.dp
}

// Cached shapes so rows never re-allocate RoundedCornerShape during scroll or recomposition
private val SingleItemShape = RoundedCornerShape(SheetDimens.OuterRadius)
private val TopItemShape = RoundedCornerShape(
    topStart = SheetDimens.OuterRadius,
    topEnd = SheetDimens.OuterRadius,
    bottomStart = SheetDimens.InnerRadius,
    bottomEnd = SheetDimens.InnerRadius
)
private val BottomItemShape = RoundedCornerShape(
    topStart = SheetDimens.InnerRadius,
    topEnd = SheetDimens.InnerRadius,
    bottomStart = SheetDimens.OuterRadius,
    bottomEnd = SheetDimens.OuterRadius
)
private val MiddleItemShape = RoundedCornerShape(SheetDimens.InnerRadius)

private val SegmentStartShape = RoundedCornerShape(
    topStart = 20.dp, bottomStart = 20.dp,
    topEnd = 8.dp, bottomEnd = 8.dp
)
private val SegmentEndShape = RoundedCornerShape(
    topStart = 8.dp, bottomStart = 8.dp,
    topEnd = 20.dp, bottomEnd = 20.dp
)
private val SegmentMiddleShape = RoundedCornerShape(8.dp)
private val DropdownChipShape = RoundedCornerShape(10.dp)
private val CreditsRowShape = RoundedCornerShape(12.dp)
private val NavTileShape = RoundedCornerShape(12.dp)
private val NavPhoneShape = RoundedCornerShape(10.dp)
private val NavClassicBarShape = RoundedCornerShape(4.dp)
private val DestructiveSquircleShape = RoundedCornerShape(16.dp)

private val ActionButtonPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp)

// Hoisted TextStyles
private val EngineInitialStyle = ClarityType.Caption.copy(fontWeight = FontWeight.ExtraBold)
private val PillSelectedStyle = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold)
private val PillUnselectedStyle = ClarityType.Caption.copy(fontWeight = FontWeight.Medium)

internal fun segmentedItemShape(index: Int, count: Int): Shape = when {
    count <= 1 -> SingleItemShape
    index == 0 -> TopItemShape
    index == count - 1 -> BottomItemShape
    else -> MiddleItemShape
}

private fun ClarityThemePalette.displayLabel(): String =
    name.lowercase().replace('_', ' ')

private fun isClarityDefaultBrowser(context: Context): Boolean {
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
        val roleManager = context.getSystemService(RoleManager::class.java)
        if (roleManager != null && roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER)) {
            return roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
        }
    }
    val intent = Intent(Intent.ACTION_VIEW, Uri.parse("https://example.com")).apply {
        addCategory(Intent.CATEGORY_BROWSABLE)
    }
    val resolved = context.packageManager.resolveActivity(intent, PackageManager.MATCH_DEFAULT_ONLY)
    return resolved?.activityInfo?.packageName == context.packageName
}

@Composable
fun SettingsSheet(
    selectedEngine: SearchEngine,
    strictTrackingProtection: Boolean,
    isIncognito: Boolean,
    historyCount: Int,
    extensionsCount: Int,
    passwordsCount: Int,
    tabAutoCloseRule: TabAutoCloseRule,
    onSelectEngine: (SearchEngine) -> Unit,
    onToggleTrackingProtection: (Boolean) -> Unit,
    onToggleIncognito: () -> Unit,
    onOpenHistory: () -> Unit,
    onOpenExtensions: () -> Unit,
    onOpenPasswords: () -> Unit,
    onSelectTabAutoCloseRule: (TabAutoCloseRule) -> Unit,
    onClearBrowsingData: () -> Unit,
    onOpenCustomize: () -> Unit,
    onDismiss: () -> Unit,
    selectedPalette: ClarityThemePalette = ClarityThemePalette.EMERALD,
    onSelectPalette: ((ClarityThemePalette) -> Unit)? = null,
    onSetDefaultBrowser: (() -> Unit)? = null,
    onOpenSitePermissions: (() -> Unit)? = null,
    onOpenCredits: (() -> Unit)? = null,
    creditsText: String = "no data is ever collected. everything in your browser stays in your browser.",
    navigationStyle: NavigationStyleOption? = null,
    onSelectNavigationStyle: ((NavigationStyleOption) -> Unit)? = null,
    tabLayoutStyle: TabLayoutStyle? = null,
    onSelectTabLayout: ((TabLayoutStyle) -> Unit)? = null,
    predictiveBackEnabled: Boolean = false,
    originMorphEnabled: Boolean = false,
    originBounds: Rect? = null,
    onOpenHistoryFrom: ((Rect?) -> Unit)? = null,
    onOpenPasswordsFrom: ((Rect?) -> Unit)? = null
) {
    val context = LocalContext.current
    val listState = rememberLazyListState()
    var searchQuery by remember { mutableStateOf("") }
    val trimmedQuery = remember(searchQuery) { searchQuery.trim() }
    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    // Check default browser status and refresh whenever returning from Android's default-apps dialog
    var isAlreadyDefault by remember { mutableStateOf(isClarityDefaultBrowser(context)) }
    val defaultRoleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) {
        isAlreadyDefault = isClarityDefaultBrowser(context)
    }

    DisposableEffect(context) {
        val owner = context as? LifecycleOwner
        if (owner != null) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_RESUME) {
                    isAlreadyDefault = isClarityDefaultBrowser(context)
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        } else {
            onDispose { }
        }
    }

    fun requestDefaultBrowser() {
        if (onSetDefaultBrowser != null) {
            onSetDefaultBrowser()
            return
        }
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val roleManager = context.getSystemService(RoleManager::class.java)
                if (roleManager != null &&
                    roleManager.isRoleAvailable(RoleManager.ROLE_BROWSER) &&
                    !roleManager.isRoleHeld(RoleManager.ROLE_BROWSER)
                ) {
                    defaultRoleLauncher.launch(
                        roleManager.createRequestRoleIntent(RoleManager.ROLE_BROWSER)
                    )
                    return
                }
            }

            val isHuaweiOrHonor = Build.MANUFACTURER.equals("huawei", ignoreCase = true) ||
                    Build.BRAND.equals("huawei", ignoreCase = true) ||
                    Build.BRAND.equals("honor", ignoreCase = true)

            if (isHuaweiOrHonor) {
                val emuiDefaultApps = Intent("com.android.settings.PREFERRED_SETTINGS")
                if (context.packageManager.resolveActivity(emuiDefaultApps, 0) != null) {
                    defaultRoleLauncher.launch(emuiDefaultApps)
                    return
                }
            }

            defaultRoleLauncher.launch(Intent(Settings.ACTION_MANAGE_DEFAULT_APPS_SETTINGS))
        }
    }

    // Safari-style scroll visibility: hides while scrolling, springs back 0.5s after scroll stops
    var hasScrolledOnce by remember { mutableStateOf(false) }
    var showDefaultPromptBar by remember { mutableStateOf(!isAlreadyDefault && trimmedQuery.isEmpty()) }
    LaunchedEffect(listState.isScrollInProgress, isAlreadyDefault, trimmedQuery) {
        if (isAlreadyDefault || trimmedQuery.isNotEmpty()) {
            showDefaultPromptBar = false
        } else if (listState.isScrollInProgress) {
            hasScrolledOnce = true
            showDefaultPromptBar = false
        } else {
            if (hasScrolledOnce) delay(500L)
            showDefaultPromptBar = true
        }
    }

    var showSuggestions by remember { mutableStateOf(true) }
    var saveRecentQueries by remember { mutableStateOf(true) }
    var skipOptionalCookies by remember { mutableStateOf(true) }
    var forceDarkMode by remember { mutableStateOf(false) }
    var localNavigationStyle by remember {
        mutableStateOf(navigationStyle ?: NavigationStyleOption.ZEN)
    }
    val activeNavigationStyle = navigationStyle ?: localNavigationStyle

    var localTabSwitcherStyle by remember {
        mutableStateOf(
            tabLayoutStyle?.let { TabSwitcherStyleOption.fromLayoutStyle(it) }
                ?: TabSwitcherStyleOption.STACK
        )
    }
    val activeTabSwitcherStyle = tabLayoutStyle?.let { TabSwitcherStyleOption.fromLayoutStyle(it) }
        ?: localTabSwitcherStyle

    var passwordManagerEnabled by remember { mutableStateOf(true) }
    var showPasswordsInQuickSettings by remember { mutableStateOf(true) }

    // Non-state holders avoid recomposing on every layout pass during scroll
    val historyRowBounds = remember { arrayOfNulls<Rect>(1) }
    val passwordsRowBounds = remember { arrayOfNulls<Rect>(1) }

    val paletteSearchTerms = remember {
        ClarityThemePalette.entries.map { it.displayLabel() }.toTypedArray()
    }

    fun matches(vararg terms: String): Boolean =
        trimmedQuery.isEmpty() || terms.any { it.contains(trimmedQuery, ignoreCase = true) }

    FullscreenPageContainer(
        onDismiss = onDismiss,
        predictiveBackEnabled = predictiveBackEnabled,
        originMorphEnabled = originMorphEnabled,
        originBounds = originBounds
    ) { requestClose ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(
                    start = SheetDimens.HorizontalPadding,
                    end = SheetDimens.HorizontalPadding,
                    top = statusTopPadding + 12.dp,
                    bottom = (if (!isAlreadyDefault) 180.dp else 116.dp) + navBottomPadding
                )
            ) {
                item(key = "header") {
                    ExpressiveLowerHeader("preferences")
                }

                // --- searching ---
                if (matches("searching", "provide results from", "google", "duckduckgo", "brave", "startpage", "show suggestions", "save recent queries")) {
                    item(key = "searching") {
                        SectionHeading("searching")
                        val rows = buildList<@Composable (Shape) -> Unit> {
                            if (matches("searching", "provide results from", selectedEngine.label, "google", "duckduckgo", "brave", "startpage")) {
                                add { shape ->
                                    SearchEngineGroupRow(
                                        selected = selectedEngine,
                                        shape = shape,
                                        onSelect = onSelectEngine
                                    )
                                }
                            }
                            if (matches("searching", "show suggestions")) {
                                add { shape ->
                                    PreferenceSwitchRow(
                                        title = "show suggestions",
                                        checked = showSuggestions,
                                        shape = shape,
                                        onCheckedChange = { showSuggestions = it }
                                    )
                                }
                            }
                            if (matches("searching", "save recent queries")) {
                                add { shape ->
                                    PreferenceSwitchRow(
                                        title = "save recent queries",
                                        checked = saveRecentQueries,
                                        shape = shape,
                                        onCheckedChange = { saveRecentQueries = it }
                                    )
                                }
                            }
                        }
                        SegmentedCardGroup(rows)
                        Spacer(Modifier.height(SheetDimens.SectionGap))
                    }
                }

                // --- browsing ---
                if (matches("browsing", "incognito", "private", "skip optional cookies", "prevent tracking", "cross-site trackers", "strict", "force dark mode", "experimental", "close tabs after", "auto-close", tabAutoCloseRule.label, "extensions", "firefox", "add-ons", ".xpi")) {
                    item(key = "browsing") {
                        SectionHeading("browsing")
                        val rows = buildList<@Composable (Shape) -> Unit> {
                            if (matches("browsing", "incognito", "private")) {
                                add { shape ->
                                    IncognitoSwitchRow(
                                        isIncognito = isIncognito,
                                        shape = shape,
                                        onToggle = onToggleIncognito
                                    )
                                }
                            }
                            if (matches("browsing", "skip optional cookies")) {
                                add { shape ->
                                    PreferenceSwitchRow(
                                        title = "skip optional cookies",
                                        checked = skipOptionalCookies,
                                        shape = shape,
                                        onCheckedChange = { skipOptionalCookies = it }
                                    )
                                }
                            }
                            if (matches("browsing", "prevent tracking", "cross-site trackers", "strict")) {
                                add { shape ->
                                    PreferenceSwitchRow(
                                        title = "prevent tracking",
                                        subtitle = "block cross-site trackers and social scripts",
                                        checked = strictTrackingProtection,
                                        shape = shape,
                                        onCheckedChange = onToggleTrackingProtection
                                    )
                                }
                            }
                            if (matches("browsing", "force dark mode", "experimental")) {
                                add { shape ->
                                    PreferenceSwitchRow(
                                        title = "force dark mode",
                                        subtitle = "experimental, may cause issues on some websites.",
                                        checked = forceDarkMode,
                                        shape = shape,
                                        onCheckedChange = { forceDarkMode = it }
                                    )
                                }
                            }
                            if (matches("browsing", "close tabs after", "auto-close", tabAutoCloseRule.label)) {
                                add { shape ->
                                    AutoCloseTabsRow(
                                        selected = tabAutoCloseRule,
                                        shape = shape,
                                        onSelect = onSelectTabAutoCloseRule
                                    )
                                }
                            }
                            if (matches("browsing", "extensions", "firefox", "add-ons", ".xpi")) {
                                add { shape ->
                                    PreferenceNavRow(
                                        title = "extensions",
                                        subtitle = if (extensionsCount == 0) {
                                            "install firefox .xpi add-ons"
                                        } else {
                                            "$extensionsCount installed"
                                        },
                                        shape = shape,
                                        onClick = onOpenExtensions
                                    )
                                }
                            }
                        }
                        SegmentedCardGroup(rows)
                        Spacer(Modifier.height(SheetDimens.SectionGap))
                    }
                }

                // --- personalization ---
                val supportsCustomPalette = Build.VERSION.SDK_INT < Build.VERSION_CODES.S
                val matchesPalette = supportsCustomPalette && onSelectPalette != null && (
                        matches("personalization", "theme", "palette", "color", "colour", "accent") ||
                                matches(*paletteSearchTerms)
                        )
                if (matchesPalette || matches("personalization", "navigation", "zen", "classic", "tab layout", "tab switcher style", "grid", "stack", "page", "customize", "blur", "quick actions", "appearance", "gestures", "animations", "predictive back")) {
                    item(key = "personalization") {
                        SectionHeading("personalization")
                        val rows = buildList<@Composable (Shape) -> Unit> {
                            if (matchesPalette && onSelectPalette != null) {
                                add { shape ->
                                    ThemePaletteRow(
                                        selected = selectedPalette,
                                        shape = shape,
                                        onSelect = onSelectPalette
                                    )
                                }
                            }
                            if (matches("personalization", "navigation", "zen", "classic")) {
                                add { shape ->
                                    NavigationPreviewRow(
                                        selected = activeNavigationStyle,
                                        shape = shape,
                                        onSelect = { option ->
                                            localNavigationStyle = option
                                            onSelectNavigationStyle?.invoke(option)
                                        }
                                    )
                                }
                            }
                            if (matches("personalization", "tab layout", "tab switcher style", "grid", "stack", "page")) {
                                add { shape ->
                                    TabSwitcherStyleRow(
                                        selected = activeTabSwitcherStyle,
                                        shape = shape,
                                        onSelect = { option ->
                                            localTabSwitcherStyle = option
                                            onSelectTabLayout?.invoke(option.layoutStyle)
                                        }
                                    )
                                }
                            }
                            if (matches("personalization", "customize", "blur", "quick actions", "appearance", "gestures", "animations", "predictive back")) {
                                add { shape ->
                                    PreferenceNavRow(
                                        title = "customize & blur",
                                        subtitle = "blur tier, quick actions, startpage & gestures",
                                        shape = shape,
                                        onClick = onOpenCustomize
                                    )
                                }
                            }
                        }
                        SegmentedCardGroup(rows)
                        Spacer(Modifier.height(SheetDimens.SectionGap))
                    }
                }

                // --- passwords ---
                if (matches("passwords", "password manager", "autofill", "show in quick settings", "quick settings")) {
                    item(key = "passwords") {
                        SectionHeading("passwords")
                        val rows = buildList<@Composable (Shape) -> Unit> {
                            if (matches("passwords", "password manager", "autofill")) {
                                add { shape ->
                                    PreferenceSwitchNavRow(
                                        title = "password manager",
                                        subtitle = "$passwordsCount saved • disabling this requires bringing your own password manager.",
                                        checked = passwordManagerEnabled,
                                        shape = shape,
                                        onCheckedChange = { passwordManagerEnabled = it },
                                        onClick = {
                                            if (onOpenPasswordsFrom != null) {
                                                onOpenPasswordsFrom(passwordsRowBounds[0])
                                            } else {
                                                onOpenPasswords()
                                            }
                                        },
                                        modifier = Modifier.onGloballyPositioned {
                                            passwordsRowBounds[0] = it.boundsInRoot()
                                        }
                                    )
                                }
                            }
                            if (matches("passwords", "show in quick settings", "quick settings")) {
                                add { shape ->
                                    PreferenceSwitchRow(
                                        title = "show in quick settings",
                                        checked = showPasswordsInQuickSettings,
                                        shape = shape,
                                        onCheckedChange = { showPasswordsInQuickSettings = it }
                                    )
                                }
                            }
                        }
                        SegmentedCardGroup(rows)
                        Spacer(Modifier.height(SheetDimens.SectionGap))
                    }
                }

                // --- data and privacy ---
                if (matches("data and privacy", "history", "browsing history", "site's permissions", "permissions", "wipe")) {
                    item(key = "privacy") {
                        SectionHeading("data and privacy")
                        val rows = buildList<@Composable (Shape) -> Unit> {
                            if (matches("data and privacy", "history", "browsing history")) {
                                add { shape ->
                                    PreferenceNavRow(
                                        title = "browsing history",
                                        subtitle = if (historyCount == 0) {
                                            "no visited sites yet"
                                        } else {
                                            "$historyCount entries"
                                        },
                                        shape = shape,
                                        onClick = {
                                            if (onOpenHistoryFrom != null) {
                                                onOpenHistoryFrom(historyRowBounds[0])
                                            } else {
                                                onOpenHistory()
                                            }
                                        },
                                        modifier = Modifier.onGloballyPositioned {
                                            historyRowBounds[0] = it.boundsInRoot()
                                        }
                                    )
                                }
                            }
                            if (matches("data and privacy", "site's permissions", "permissions")) {
                                add { shape ->
                                    PreferenceNavRow(
                                        title = "site's permissions",
                                        shape = shape,
                                        onClick = { onOpenSitePermissions?.invoke() }
                                    )
                                }
                            }
                        }
                        SegmentedCardGroup(rows)
                    }
                }

                // --- wipe button & credits ---
                if (trimmedQuery.isEmpty()) {
                    item(key = "footer") {
                        Spacer(Modifier.height(14.dp))
                        Button(
                            onClick = onClearBrowsingData,
                            shape = DestructiveSquircleShape,
                            contentPadding = ActionButtonPadding,
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.errorContainer,
                                contentColor = MaterialTheme.colorScheme.onErrorContainer
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteOutline,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(Modifier.width(8.dp))
                            Text(
                                text = "wipe my browsing",
                                style = ClarityType.Body
                            )
                        }

                        Spacer(Modifier.height(14.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(CreditsRowShape)
                                .clickable(enabled = onOpenCredits != null) {
                                    onOpenCredits?.invoke()
                                }
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = creditsText,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                style = ClarityType.Caption,
                                modifier = Modifier.weight(1f)
                            )
                            Spacer(Modifier.width(8.dp))
                            Icon(
                                imageVector = Icons.Rounded.NorthEast,
                                contentDescription = "Credits",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    }
                }
            }

            DefaultBrowserFloatingBar(
                visible = !isAlreadyDefault && showDefaultPromptBar,
                onClick = ::requestDefaultBrowser,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .navigationBarsPadding()
                    .imePadding()
                    .padding(bottom = 92.dp, start = 24.dp, end = 24.dp)
            )

            FloatingSheetBottomBar(
                searchQuery = searchQuery,
                placeholder = "search settings",
                onSearchQueryChange = { searchQuery = it },
                onBack = requestClose,
                trailingAction = null,
                modifier = Modifier.align(Alignment.BottomCenter)
            )
        }
    }
}

@Composable
private fun DefaultBrowserFloatingBar(
    visible: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val reducedMotion = rememberReducedMotion()
    val progress = remember { Animatable(if (visible) 1f else 0f) }

    LaunchedEffect(visible, reducedMotion) {
        progress.animateToInterruptible(
            targetValue = if (visible) 1f else 0f,
            reducedMotion = reducedMotion,
            animationSpec = if (visible) ClarityMotion.SpatialBouncy else ClarityMotion.SpatialSnappy
        )
    }

    if (progress.value <= 0.01f && !visible) return

    Surface(
        onClick = onClick,
        enabled = visible,
        shape = CircleShape,
        color = colors.primaryContainer,
        contentColor = colors.onPrimaryContainer,
        modifier = modifier.graphicsLayer {
            val p = progress.value
            val clamped = p.coerceIn(0f, 1f)
            transformOrigin = TransformOrigin(0.5f, 1f)
            scaleX = 0.62f + 0.38f * p
            scaleY = 0.48f + 0.52f * p
            translationY = (1f - p) * 40.dp.toPx()
            alpha = (clamped / 0.35f).coerceIn(0f, 1f)
            shape = CircleShape
            clip = true
            shadowElevation = 6.dp.toPx() * clamped
        }
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.Public,
                contentDescription = null,
                modifier = Modifier.size(19.dp)
            )
            Text(
                text = "set clarity as default",
                style = ClarityType.Body.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

// --- Theme Palette Picker Row ---

@Composable
private fun ThemePaletteRow(
    selected: ClarityThemePalette,
    shape: Shape,
    onSelect: (ClarityThemePalette) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "theme palette",
                color = colors.onSurface,
                style = ClarityType.Heading,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = selected.displayLabel(),
                color = colors.onSurfaceVariant,
                style = ClarityType.Caption
            )
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val entries = ClarityThemePalette.entries
            val lastIndex = entries.lastIndex
            entries.forEachIndexed { index, palette ->
                val isSelected = palette == selected
                val radius by animateDpAsState(
                    targetValue = if (isSelected) 28.dp else 10.dp,
                    animationSpec = ClarityMotion.effectsDefault(),
                    label = "paletteCorner"
                )
                val pillShape = when {
                    isSelected -> RoundedCornerShape(radius)
                    index == 0 -> SegmentStartShape
                    index == lastIndex -> SegmentEndShape
                    else -> SegmentMiddleShape
                }
                val bgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.primary else colors.secondaryContainer,
                    animationSpec = ClarityMotion.effectsDefault(),
                    label = "paletteBg"
                )
                val fgColor by animateColorAsState(
                    targetValue = if (isSelected) colors.onPrimary else colors.onSecondaryContainer,
                    animationSpec = ClarityMotion.effectsDefault(),
                    label = "paletteFg"
                )

                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(bgColor)
                        .clickable { onSelect(palette) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (isSelected) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = fgColor,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                    Text(
                        text = palette.displayLabel(),
                        color = fgColor,
                        style = if (isSelected) PillSelectedStyle else PillUnselectedStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

// --- Purple Incognito Row ---

@Composable
private fun IncognitoSwitchRow(
    isIncognito: Boolean,
    shape: Shape,
    onToggle: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    val bgColor by animateColorAsState(
        targetValue = if (isIncognito) IncognitoPurpleContainer else colors.surfaceContainer,
        animationSpec = ClarityMotion.effectsDefault(),
        label = "incognitoRowBg"
    )
    val titleColor by animateColorAsState(
        targetValue = if (isIncognito) IncognitoPurpleAccent else colors.onSurface,
        animationSpec = ClarityMotion.effectsDefault(),
        label = "incognitoRowTitle"
    )
    val subtitleColor by animateColorAsState(
        targetValue = if (isIncognito) {
            IncognitoPurpleAccent.copy(alpha = 0.78f)
        } else {
            colors.onSurfaceVariant
        },
        animationSpec = ClarityMotion.effectsDefault(),
        label = "incognitoRowSubtitle"
    )

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(bgColor)
            .clickable(onClick = onToggle)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = "incognito mode",
                color = titleColor,
                style = ClarityType.Heading
            )
            Text(
                text = if (isIncognito) "active — tabs won't be saved" else "browse without saving history",
                color = subtitleColor,
                style = ClarityType.Caption
            )
        }
        Spacer(Modifier.width(12.dp))
        Switch(
            checked = isIncognito,
            onCheckedChange = { onToggle() },
            colors = SwitchDefaults.colors(
                checkedThumbColor = IncognitoPurpleContainer,
                checkedTrackColor = IncognitoPurpleAccent,
                uncheckedThumbColor = colors.onSurfaceVariant,
                uncheckedTrackColor = colors.surfaceContainerHighest,
                uncheckedBorderColor = Color.Transparent
            )
        )
    }
}

// --- Shared Expressive Building Blocks (also used by PasswordSheet.kt) ---

@Composable
internal fun ExpressiveLowerHeader(title: String) {
    Text(
        text = title,
        color = MaterialTheme.colorScheme.onSurface,
        style = ClarityType.LargeTitle,
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 2.dp, bottom = 12.dp)
    )
}

@Composable
private fun SectionHeading(text: String) {
    Text(
        text = text,
        color = MaterialTheme.colorScheme.onSurface,
        style = ClarityType.Title1,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SegmentedCardGroup(items: List<@Composable (Shape) -> Unit>) {
    Column(verticalArrangement = Arrangement.spacedBy(SheetDimens.GroupItemGap)) {
        val count = items.size
        items.forEachIndexed { index, content ->
            content(segmentedItemShape(index, count))
        }
    }
}

@Composable
private fun ClarityExpressiveSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Switch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        colors = SwitchDefaults.colors(
            checkedThumbColor = colors.onPrimary,
            checkedTrackColor = colors.primary,
            uncheckedThumbColor = colors.onSurfaceVariant,
            uncheckedTrackColor = colors.surfaceContainerHighest,
            uncheckedBorderColor = Color.Transparent
        )
    )
}

@Composable
private fun PreferenceSwitchRow(
    title: String,
    checked: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit,
    subtitle: String? = null
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                style = ClarityType.Heading
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    style = ClarityType.Caption
                )
            }
        }
        Spacer(Modifier.width(12.dp))
        ClarityExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
private fun PreferenceSwitchNavRow(
    title: String,
    checked: Boolean,
    shape: Shape,
    onCheckedChange: (Boolean) -> Unit,
    onClick: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(vertical = 4.dp)
        ) {
            Text(
                text = title,
                color = colors.onSurface,
                style = ClarityType.Heading
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    style = ClarityType.Caption
                )
            }
        }
        Spacer(Modifier.width(10.dp))
        ClarityExpressiveSwitch(checked = checked, onCheckedChange = onCheckedChange)
        Spacer(Modifier.width(6.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun PreferenceNavRow(
    title: String,
    shape: Shape,
    onClick: () -> Unit,
    subtitle: String? = null,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                color = colors.onSurface,
                style = ClarityType.Heading
            )
            if (!subtitle.isNullOrBlank()) {
                Text(
                    text = subtitle,
                    color = colors.onSurfaceVariant,
                    style = ClarityType.Caption
                )
            }
        }
        Spacer(Modifier.width(8.dp))
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
            contentDescription = null,
            tint = colors.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
    }
}

@Composable
private fun SearchEngineGroupRow(
    selected: SearchEngine,
    shape: Shape,
    onSelect: (SearchEngine) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Text(
                text = "provide results from",
                color = colors.onSurface,
                style = ClarityType.Heading,
                modifier = Modifier.weight(1f)
            )
            Box {
                Row(
                    modifier = Modifier
                        .clip(DropdownChipShape)
                        .clickable { menuExpanded = true }
                        .padding(horizontal = 6.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = selected.label.lowercase(),
                        color = colors.onSurface,
                        style = ClarityType.Caption
                    )
                    Spacer(Modifier.width(2.dp))
                    Icon(
                        imageVector = Icons.Rounded.KeyboardArrowDown,
                        contentDescription = null,
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                DropdownMenu(
                    expanded = menuExpanded,
                    onDismissRequest = { menuExpanded = false }
                ) {
                    SearchEngine.entries.forEach { engine ->
                        DropdownMenuItem(
                            text = { Text(engine.label.lowercase(), style = ClarityType.Caption) },
                            onClick = {
                                onSelect(engine)
                                menuExpanded = false
                            }
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val entries = SearchEngine.entries
            val lastIndex = entries.lastIndex
            entries.forEachIndexed { index, engine ->
                val isSelected = engine == selected
                val radius by animateDpAsState(
                    targetValue = if (isSelected) 28.dp else 10.dp,
                    animationSpec = ClarityMotion.effectsDefault(),
                    label = "engineCorner"
                )
                val pillShape = when {
                    isSelected -> RoundedCornerShape(radius)
                    index == 0 -> SegmentStartShape
                    index == lastIndex -> SegmentEndShape
                    else -> SegmentMiddleShape
                }
                val bgColor = if (isSelected) colors.primary else colors.secondaryContainer
                val fgColor = if (isSelected) colors.onPrimary else colors.onSecondaryContainer

                Row(
                    modifier = Modifier
                        .clip(pillShape)
                        .background(bgColor)
                        .clickable { onSelect(engine) }
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center
                ) {
                    Text(
                        text = engine.label.first().uppercase(),
                        color = fgColor,
                        style = EngineInitialStyle
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = engine.label.lowercase(),
                        color = fgColor,
                        style = if (isSelected) PillSelectedStyle else PillUnselectedStyle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            }
        }
    }
}

@Composable
private fun AutoCloseTabsRow(
    selected: TabAutoCloseRule,
    shape: Shape,
    onSelect: (TabAutoCloseRule) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .clickable { expanded = true }
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "close tabs after",
            color = colors.onSurface,
            style = ClarityType.Heading,
            modifier = Modifier.weight(1f)
        )
        Box {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Text(
                    text = selected.label.lowercase(),
                    color = colors.onSurface,
                    style = ClarityType.Caption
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
                onDismissRequest = { expanded = false }
            ) {
                val rules = TabAutoCloseRule.entries
                rules.forEachIndexed { index, rule ->
                    ExpressiveMenuOptionRow(
                        label = rule.label.lowercase(),
                        selected = rule == selected,
                        index = index,
                        count = rules.size,
                        onClick = {
                            onSelect(rule)
                            expanded = false
                        }
                    )
                }
            }
        }
    }
}

private val ExpressivePopupContainerShape = RoundedCornerShape(22.dp)
private val PopupSingleItemShape = RoundedCornerShape(14.dp)
private val PopupTopItemShape = RoundedCornerShape(
    topStart = 14.dp, topEnd = 14.dp,
    bottomStart = 6.dp, bottomEnd = 6.dp
)
private val PopupBottomItemShape = RoundedCornerShape(
    topStart = 6.dp, topEnd = 6.dp,
    bottomStart = 14.dp, bottomEnd = 14.dp
)
private val PopupMiddleItemShape = RoundedCornerShape(6.dp)

@Composable
internal fun ExpressiveDropdownMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    header: (@Composable () -> Unit)? = null,
    content: @Composable androidx.compose.foundation.layout.ColumnScope.() -> Unit
) {
    val colors = MaterialTheme.colorScheme
    MaterialTheme(
        shapes = MaterialTheme.shapes.copy(extraSmall = ExpressivePopupContainerShape),
        colorScheme = colors.copy(
            surface = colors.surfaceContainerHigh,
            surfaceContainer = colors.surfaceContainerHigh
        )
    ) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            modifier = Modifier
                .widthIn(min = 216.dp)
                .padding(horizontal = 6.dp, vertical = 2.dp)
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                header?.invoke()
                content()
            }
        }
    }
}

@Composable
internal fun ExpressiveMenuOptionRow(
    label: String,
    selected: Boolean,
    index: Int,
    count: Int,
    onClick: () -> Unit,
    icon: ImageVector? = null,
    enabled: Boolean = true,
    showUnselectedRing: Boolean = false
) {
    val colors = MaterialTheme.colorScheme
    val itemShape = when {
        selected -> CircleShape
        count <= 1 -> PopupSingleItemShape
        index == 0 -> PopupTopItemShape
        index == count - 1 -> PopupBottomItemShape
        else -> PopupMiddleItemShape
    }
    val bgColor = when {
        selected -> colors.primaryContainer
        !enabled -> colors.surfaceContainer.copy(alpha = 0.42f)
        else -> colors.surfaceContainer
    }
    val fgColor = when {
        selected -> colors.onPrimaryContainer
        !enabled -> colors.onSurface.copy(alpha = 0.36f)
        else -> colors.onSurface
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(itemShape)
            .background(bgColor)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = fgColor,
                modifier = Modifier.size(18.dp)
            )
            Spacer(Modifier.width(10.dp))
        }
        Text(
            text = label,
            color = fgColor,
            style = if (selected) PillSelectedStyle else PillUnselectedStyle,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f)
        )
        Spacer(Modifier.width(10.dp))
        if (selected) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .clip(CircleShape)
                    .background(colors.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Check,
                    contentDescription = null,
                    tint = colors.onPrimary,
                    modifier = Modifier.size(13.dp)
                )
            }
        } else if (showUnselectedRing) {
            Box(
                modifier = Modifier
                    .size(20.dp)
                    .border(
                        width = 1.5.dp,
                        color = colors.outlineVariant.copy(alpha = if (enabled) 1f else 0.35f),
                        shape = CircleShape
                    )
            )
        }
    }
}

@Composable
private fun NavigationPreviewRow(
    selected: NavigationStyleOption,
    shape: Shape,
    onSelect: (NavigationStyleOption) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "navigation",
                color = colors.onSurface,
                style = ClarityType.Title2
            )
            Spacer(Modifier.height(4.dp))
            Text(
                text = "take zen for a spin, or stick to old but gold classic",
                color = colors.onSurfaceVariant,
                style = ClarityType.Caption
            )
        }
        Spacer(Modifier.width(12.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            NavigationStyleOption.entries.forEach { option ->
                val isSelected = option == selected
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier = Modifier
                        .clip(NavTileShape)
                        .clickable { onSelect(option) }
                        .padding(2.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .width(50.dp)
                            .height(90.dp)
                            .clip(NavPhoneShape)
                            .background(
                                if (isSelected) colors.onSurface
                                else colors.onSurfaceVariant.copy(alpha = 0.55f)
                            )
                            .padding(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .fillMaxWidth()
                                .height(if (option == NavigationStyleOption.ZEN) 10.dp else 13.dp)
                                .clip(
                                    if (option == NavigationStyleOption.ZEN) CircleShape
                                    else NavClassicBarShape
                                )
                                .background(colors.surfaceContainerLowest)
                        )
                    }
                    Spacer(Modifier.height(4.dp))
                    Text(
                        text = option.label,
                        color = colors.onSurface,
                        style = ClarityType.Caption
                    )
                    Spacer(Modifier.height(3.dp))
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                if (isSelected) colors.onSurface else Color.Transparent
                            )
                            .border(
                                width = 1.5.dp,
                                color = if (isSelected) colors.onSurface else colors.onSurfaceVariant,
                                shape = CircleShape
                            ),
                        contentAlignment = Alignment.Center
                    ) {
                        if (isSelected) {
                            Icon(
                                imageVector = Icons.Rounded.Check,
                                contentDescription = null,
                                tint = colors.surface,
                                modifier = Modifier.size(11.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TabSwitcherStyleRow(
    selected: TabSwitcherStyleOption,
    shape: Shape,
    onSelect: (TabSwitcherStyleOption) -> Unit
) {
    val colors = MaterialTheme.colorScheme
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(
            text = "tab switcher style",
            color = colors.onSurface,
            style = ClarityType.Title2,
            modifier = Modifier.padding(start = 2.dp, bottom = 10.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            val entries = TabSwitcherStyleOption.entries
            val lastIndex = entries.lastIndex
            entries.forEachIndexed { index, option ->
                val isSelected = option == selected
                val radius by animateDpAsState(
                    targetValue = if (isSelected) 32.dp else 10.dp,
                    animationSpec = ClarityMotion.effectsDefault(),
                    label = "switcherCorner"
                )
                val pillShape = when {
                    isSelected -> RoundedCornerShape(radius)
                    index == 0 -> SegmentStartShape
                    index == lastIndex -> SegmentEndShape
                    else -> SegmentMiddleShape
                }
                val bgColor = if (isSelected) colors.primary else colors.secondaryContainer
                val fgColor = if (isSelected) colors.onPrimary else colors.onSecondaryContainer

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .clip(pillShape)
                        .background(bgColor)
                        .clickable { onSelect(option) }
                        .padding(vertical = 10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = option.icon,
                        contentDescription = null,
                        tint = fgColor,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(Modifier.height(3.dp))
                    Text(
                        text = option.label,
                        color = fgColor,
                        style = if (isSelected) PillSelectedStyle else PillUnselectedStyle
                    )
                }
            }
        }
    }
}

@Composable
internal fun FloatingSheetBottomBar(
    searchQuery: String,
    placeholder: String,
    onSearchQueryChange: (String) -> Unit,
    onBack: () -> Unit,
    trailingAction: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier
) {
    val colors = MaterialTheme.colorScheme
    val surfaceColor = colors.surface
    val onSurfaceColor = colors.onSurface
    val primaryColor = colors.primary

    val fadeBrush = remember(surfaceColor) {
        Brush.verticalGradient(
            colors = listOf(
                Color.Transparent,
                surfaceColor.copy(alpha = 0.92f),
                surfaceColor
            )
        )
    }
    val inputTextStyle = remember(onSurfaceColor) {
        ClarityType.Body.copy(color = onSurfaceColor)
    }
    val cursorBrush = remember(primaryColor) { SolidColor(primaryColor) }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(fadeBrush)
            .navigationBarsPadding()
            .imePadding()
            .padding(start = 24.dp, end = 24.dp, top = 8.dp, bottom = 24.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(56.dp)
                    .clip(CircleShape)
                    .background(colors.secondaryContainer)
                    .clickable(onClick = onBack),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                    contentDescription = "Back",
                    tint = colors.onSecondaryContainer,
                    modifier = Modifier.size(24.dp)
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(56.dp)
                    .clip(CircleShape)
                    .background(colors.surfaceContainerHighest)
                    .padding(horizontal = 20.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Search,
                    contentDescription = null,
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(24.dp)
                )
                Spacer(Modifier.width(12.dp))
                Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.CenterStart) {
                    if (searchQuery.isEmpty()) {
                        Text(
                            text = placeholder,
                            color = colors.onSurfaceVariant,
                            style = ClarityType.Body,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    BasicTextField(
                        value = searchQuery,
                        onValueChange = onSearchQueryChange,
                        singleLine = true,
                        textStyle = inputTextStyle,
                        cursorBrush = cursorBrush,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (searchQuery.isNotEmpty()) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = "Clear search",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier
                            .size(24.dp)
                            .clickable { onSearchQueryChange("") }
                    )
                }
            }

            if (trailingAction != null) {
                trailingAction()
            }
        }
    }
}