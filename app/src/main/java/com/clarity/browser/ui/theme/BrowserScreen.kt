package com.clarity.browser.ui

import android.app.Activity
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.webkit.MimeTypeMap
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.FindInPage
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.PhoneAndroid
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.StarOutline
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.viewmodel.compose.viewModel
import com.clarity.browser.state.BrowserViewModel
import com.clarity.browser.state.PendingContentPermission
import com.clarity.browser.state.SearchMode
import com.clarity.browser.ui.components.CustomizationSettings
import com.clarity.browser.ui.components.CustomizeSheet
import com.clarity.browser.ui.components.DefaultQuickActionSlots
import com.clarity.browser.ui.components.DownloadItem
import com.clarity.browser.ui.components.DownloadsSheet
import com.clarity.browser.ui.components.ExtensionsSheet
import com.clarity.browser.ui.components.FloatingBottomBar
import com.clarity.browser.ui.components.HistorySheet
import com.clarity.browser.ui.components.HomeExperienceMode
import com.clarity.browser.ui.components.HomeGestureContainer
import com.clarity.browser.ui.components.LoginSaveSheet
import com.clarity.browser.ui.components.LoginSelectSheet
import com.clarity.browser.ui.components.MediaContextMenuSheet
import com.clarity.browser.ui.components.NavigationStyleOption
import com.clarity.browser.ui.components.PasswordsSheet
import com.clarity.browser.ui.components.QuickActionShortcut
import com.clarity.browser.ui.components.SavedLink
import com.clarity.browser.ui.components.SearchOverlay
import com.clarity.browser.ui.components.SettingsSheet
import com.clarity.browser.ui.components.SiteAutofillSheet
import com.clarity.browser.ui.components.TabBlurPreference
import com.clarity.browser.ui.components.TabCardItem
import com.clarity.browser.ui.components.TabLayoutStyle
import com.clarity.browser.ui.components.TabSwitcherOverlay
import com.clarity.browser.ui.components.TileSize
import com.clarity.browser.ui.components.WebEngineView
import com.clarity.browser.ui.components.WelcomeOverlay
import com.clarity.browser.ui.theme.ClarityDimens
import com.clarity.browser.ui.theme.ClarityMotion
import com.clarity.browser.ui.theme.ClarityType
import com.clarity.browser.ui.theme.animateToInterruptible
import com.clarity.browser.ui.theme.rememberReducedMotion
import com.clarity.browser.util.ExtensionInstallDialog
import com.clarity.browser.util.MediaActionHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoView
import java.io.File
import java.io.FileOutputStream
import java.util.UUID
import kotlin.math.abs
import kotlin.math.roundToInt

@Composable
fun BrowserScreen(
    browserViewModel: BrowserViewModel = viewModel()
) {
    val context = LocalContext.current
    val view = LocalView.current
    val scope = rememberCoroutineScope()
    val activeTab = browserViewModel.activeTab
    val activeSession = browserViewModel.activeSession
    val onWebpage = activeTab != null && activeSession != null

    // Persisted customization preferences
    val customizationPrefs = remember {
        context.getSharedPreferences("clarity_customization_prefs", Context.MODE_PRIVATE)
    }
    var classicStartpageUnlocked by remember {
        mutableStateOf(customizationPrefs.getBoolean("classic_startpage_unlocked", false))
    }
    var customizationSettings by remember {
        val savedLayout = customizationPrefs.getString("tab_layout_style", null)
            ?.let { runCatching { TabLayoutStyle.valueOf(it) }.getOrNull() }
            ?: TabLayoutStyle.IOS14_STACK
        val savedBlur = customizationPrefs.getString("tab_blur_preference", null)
            ?.let { runCatching { TabBlurPreference.valueOf(it) }.getOrNull() }
            ?: TabBlurPreference.AUTO
        val savedHomeMode = if (!classicStartpageUnlocked) {
            HomeExperienceMode.IMMERSION
        } else {
            customizationPrefs.getString("home_experience_mode", null)
                ?.let { runCatching { HomeExperienceMode.valueOf(it) }.getOrNull() }
                ?: HomeExperienceMode.IMMERSION
        }
        val savedQuickActions = if (customizationPrefs.contains("quick_action_slots")) {
            customizationPrefs.getString("quick_action_slots", "")
                .orEmpty()
                .split(",")
                .mapNotNull { runCatching { QuickActionShortcut.valueOf(it) }.getOrNull() }
                .take(3)
        } else {
            DefaultQuickActionSlots
        }

        mutableStateOf(
            CustomizationSettings(
                tabLayoutStyle = savedLayout,
                tabBlurPreference = savedBlur,
                homeExperienceMode = savedHomeMode,
                quickActionSlots = savedQuickActions,
                pillHorizontalSwipeEnabled = customizationPrefs.getBoolean("pill_horizontal_swipe_enabled", true),
                swipeHoldStackEnabled = customizationPrefs.getBoolean("swipe_hold_stack_enabled", true),
                swipeUpTabsEnabled = customizationPrefs.getBoolean("swipe_up_tabs_enabled", true),
                swipeDownFavoritesEnabled = customizationPrefs.getBoolean("swipe_down_favorites_enabled", true),
                predictiveBackEnabled = customizationPrefs.getBoolean("predictive_back_enabled", false),
                originMorphAnimationEnabled = customizationPrefs.getBoolean("origin_morph_enabled", false)
            )
        )
    }
    fun updateCustomizationSettings(updated: CustomizationSettings) {
        val coerced = if (!classicStartpageUnlocked && updated.homeExperienceMode == HomeExperienceMode.CLASSIC) {
            updated.copy(homeExperienceMode = HomeExperienceMode.IMMERSION)
        } else {
            updated
        }
        customizationSettings = coerced
        customizationPrefs.edit()
            .putString("tab_layout_style", coerced.tabLayoutStyle.name)
            .putString("tab_blur_preference", coerced.tabBlurPreference.name)
            .putString("home_experience_mode", coerced.homeExperienceMode.name)
            .putString("quick_action_slots", coerced.quickActionSlots.joinToString(",") { it.name })
            .putBoolean("pill_horizontal_swipe_enabled", coerced.pillHorizontalSwipeEnabled)
            .putBoolean("swipe_hold_stack_enabled", coerced.swipeHoldStackEnabled)
            .putBoolean("swipe_up_tabs_enabled", coerced.swipeUpTabsEnabled)
            .putBoolean("swipe_down_favorites_enabled", coerced.swipeDownFavoritesEnabled)
            .putBoolean("predictive_back_enabled", coerced.predictiveBackEnabled)
            .putBoolean("origin_morph_enabled", coerced.originMorphAnimationEnabled)
            .apply()
    }

    var isCustomizeOpen by remember { mutableStateOf(false) }

    // Persisted Downloads list
    val downloadsPrefs = remember {
        context.getSharedPreferences("clarity_downloads_prefs", Context.MODE_PRIVATE)
    }
    var isDownloadsOpen by remember { mutableStateOf(false) }
    var downloads by remember { mutableStateOf(loadDownloadsList(downloadsPrefs)) }

    fun updateDownloads(updated: List<DownloadItem>) {
        downloads = updated
        saveDownloadsList(downloadsPrefs, updated)
    }

    // Exact origin bounds from BottomBar & Settings rows for icon-to-icon morph
    var settingsOrigin by remember { mutableStateOf<Rect?>(null) }
    var pillOrigin by remember { mutableStateOf<Rect?>(null) }
    var tabButtonOrigin by remember { mutableStateOf<Rect?>(null) }
    var tabSwitcherOrigin by remember { mutableStateOf<Rect?>(null) }
    var passwordsOrigin by remember { mutableStateOf<Rect?>(null) }
    var historyOrigin by remember { mutableStateOf<Rect?>(null) }
    var keepSettingsUnderOverlay by remember { mutableStateOf(false) }

    val onboardingPrefs = remember {
        context.getSharedPreferences("clarity_onboarding_prefs", Context.MODE_PRIVATE)
    }
    var showWelcome by remember {
        mutableStateOf(!onboardingPrefs.getBoolean("has_completed_welcome", false))
    }

    // Permanent disk-backed tab snapshots (stored in filesDir/tab_snapshots, deleted when tab is closed)
    var geckoViewRef by remember { mutableStateOf<GeckoView?>(null) }
    val tabSnapshots = remember { mutableStateMapOf<String, ImageBitmap>() }
    var isCapturingSnapshot by remember { mutableStateOf(false) }
    var hasLoadedPersistedState by remember { mutableStateOf(false) }

    // Persisted pinned tab IDs
    val pinnedTabsPrefs = remember {
        context.getSharedPreferences("clarity_pinned_tabs_prefs", Context.MODE_PRIVATE)
    }
    var pinnedTabIds by remember {
        mutableStateOf(pinnedTabsPrefs.getStringSet("pinned_ids", emptySet())?.toSet() ?: emptySet())
    }
    fun togglePinTab(tabId: String) {
        val updated = if (tabId in pinnedTabIds) pinnedTabIds - tabId else pinnedTabIds + tabId
        pinnedTabIds = updated
        pinnedTabsPrefs.edit().putStringSet("pinned_ids", updated).apply()
    }

    fun captureActiveTabSnapshot(onDone: () -> Unit = {}) {
        val tabId = browserViewModel.activeTab?.id
        val isPrivateSurface = browserViewModel.isCurrentSurfacePrivate
        val geckoView = geckoViewRef
        if (isCapturingSnapshot || !onWebpage || tabId == null ||
            geckoView == null || geckoView.width <= 0 || geckoView.height <= 0
        ) {
            onDone()
            return
        }
        isCapturingSnapshot = true
        runCatching {
            geckoView.capturePixels().accept(
                { bitmap ->
                    if (bitmap != null && bitmap.width > 0 && bitmap.height > 0) {
                        scope.launch {
                            val imageBitmap = withContext(Dispatchers.Default) {
                                val maxWidth = 720
                                val scaled = if (bitmap.width > maxWidth) {
                                    val targetHeight = (bitmap.height * (maxWidth.toFloat() / bitmap.width))
                                        .toInt()
                                        .coerceAtLeast(1)
                                    Bitmap.createScaledBitmap(bitmap, maxWidth, targetHeight, true).also {
                                        if (it !== bitmap) bitmap.recycle()
                                    }
                                } else {
                                    bitmap
                                }
                                if (!isPrivateSurface) {
                                    withContext(Dispatchers.IO) {
                                        saveTabSnapshotToDisk(context, tabId, scaled)
                                    }
                                }
                                scaled.asImageBitmap()
                            }
                            tabSnapshots[tabId] = imageBitmap
                            isCapturingSnapshot = false
                            onDone()
                        }
                    } else {
                        isCapturingSnapshot = false
                        onDone()
                    }
                },
                {
                    isCapturingSnapshot = false
                    onDone()
                }
            )
        }.onFailure {
            isCapturingSnapshot = false
            onDone()
        }
    }

    // Also save the active tab's snapshot before app goes to background
    val latestCaptureSnapshot by rememberUpdatedState(::captureActiveTabSnapshot)
    DisposableEffect(context) {
        val owner = context as? LifecycleOwner
        if (owner != null) {
            val observer = LifecycleEventObserver { _, event ->
                if (event == Lifecycle.Event.ON_PAUSE) {
                    latestCaptureSnapshot {}
                }
            }
            owner.lifecycle.addObserver(observer)
            onDispose { owner.lifecycle.removeObserver(observer) }
        } else {
            onDispose { }
        }
    }

    // Restore persisted snapshots from storage for open tabs, and delete files once a tab is gone
    val currentTabIds = browserViewModel.tabs.map { it.id }
    LaunchedEffect(currentTabIds, hasLoadedPersistedState) {
        val activeIds = currentTabIds.toSet()

        // 1. Load any persisted snapshots from disk that aren't in RAM yet
        val missingIds = activeIds.filter { it !in tabSnapshots }
        if (missingIds.isNotEmpty()) {
            val loaded = withContext(Dispatchers.IO) {
                buildMap<String, ImageBitmap> {
                    for (id in missingIds) {
                        loadTabSnapshotFromDisk(context, id)?.let { put(id, it) }
                    }
                }
            }
            loaded.forEach { (id, bmp) ->
                if (id !in tabSnapshots) tabSnapshots[id] = bmp
            }
        }

        // 2. Remove in-memory snapshots & pinned IDs for closed tabs, and prune disk files safely after startup restore
        if (hasLoadedPersistedState) {
            if (activeIds.isEmpty()) delay(1200L)
            val confirmedActiveIds = browserViewModel.tabs.mapTo(mutableSetOf()) { it.id }
            tabSnapshots.keys.retainAll(confirmedActiveIds)
            val prunedPins = pinnedTabIds.intersect(confirmedActiveIds)
            if (prunedPins != pinnedTabIds) {
                pinnedTabIds = prunedPins
                pinnedTabsPrefs.edit().putStringSet("pinned_ids", prunedPins).apply()
            }
            withContext(Dispatchers.IO) {
                pruneOrphanedSnapshotsFromDisk(context, confirmedActiveIds)
            }
        }
    }

    // Persisted Favourites & Bookmarks (with icons, tile colours, and sizes)
    val linksPrefs = remember {
        context.getSharedPreferences("clarity_links_prefs", Context.MODE_PRIVATE)
    }
    val defaultFavorites = remember {
        listOf(
            SavedLink("GitHub", "https://github.com", iconKey = "code", tileColorArgb = 0xFF3E4A59, tileSize = TileSize.WIDE),
            SavedLink("Wikipedia", "https://wikipedia.org", iconKey = "news", tileColorArgb = 0xFF008299, tileSize = TileSize.MEDIUM),
            SavedLink("DuckDuckGo", "https://duckduckgo.com", iconKey = "search", tileColorArgb = 0xFFD24726, tileSize = TileSize.MEDIUM)
        )
    }
    val defaultBookmarks = remember {
        listOf(
            SavedLink("Android Developers", "https://developer.android.com", iconKey = "code", tileColorArgb = 0xFF008A00, tileSize = TileSize.WIDE),
            SavedLink("GeckoView Docs", "https://mozilla.github.io/geckoview", iconKey = "globe", tileColorArgb = 0xFF2B579A, tileSize = TileSize.MEDIUM)
        )
    }
    var favorites by remember { mutableStateOf(loadSavedLinks(linksPrefs, "favourites_json", defaultFavorites)) }
    var bookmarks by remember { mutableStateOf(loadSavedLinks(linksPrefs, "bookmarks_json", defaultBookmarks)) }

    fun updateFavorites(updated: List<SavedLink>) {
        favorites = updated
        saveSavedLinks(linksPrefs, "favourites_json", updated)
    }
    fun updateBookmarks(updated: List<SavedLink>) {
        bookmarks = updated
        saveSavedLinks(linksPrefs, "bookmarks_json", updated)
    }

    LaunchedEffect(Unit) {
        browserViewModel.loadPersistedState(context)
        hasLoadedPersistedState = true
    }

    // Immersive Fullscreen Video Controller
    val isFullscreen = browserViewModel.isFullscreen
    DisposableEffect(isFullscreen) {
        val window = (context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        if (controller != null) {
            if (isFullscreen) {
                controller.systemBarsBehavior =
                    WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                controller.hide(WindowInsetsCompat.Type.systemBars())
            } else {
                controller.show(WindowInsetsCompat.Type.systemBars())
            }
        }
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
        }
    }

    // File Upload Launchers (Single & Multiple)
    val singleFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        browserViewModel.resolveFilePrompt(context, listOfNotNull(uri))
    }

    val multiFileLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenMultipleDocuments()
    ) { uris ->
        browserViewModel.resolveFilePrompt(context, uris)
    }

    val pendingFilePrompt = browserViewModel.pendingFilePrompt
    LaunchedEffect(pendingFilePrompt) {
        val pending = pendingFilePrompt ?: return@LaunchedEffect
        val safeMimes = sanitizeFilePromptMimeTypes(pending.prompt.mimeTypes)
        runCatching {
            when (pending.prompt.type) {
                GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE ->
                    multiFileLauncher.launch(safeMimes)
                else ->
                    singleFileLauncher.launch(safeMimes)
            }
        }.onFailure {
            Toast.makeText(context, "No file picker available", Toast.LENGTH_SHORT).show()
            browserViewModel.resolveFilePrompt(context, emptyList())
        }
    }

    // Android Runtime Permissions Launcher (Camera, Mic, Location)
    val androidPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        val allGranted = results.values.all { it }
        browserViewModel.resolveAndroidPermissions(allGranted)
    }

    val pendingAndroidPerms = browserViewModel.pendingAndroidPermissions
    LaunchedEffect(pendingAndroidPerms) {
        val pending = pendingAndroidPerms ?: return@LaunchedEffect
        androidPermissionLauncher.launch(pending.permissions.toTypedArray())
    }

    // Settings, Passwords, Customize, Downloads, SearchOverlay, and TabSwitcher own their own BackHandler
    val handleBack by remember {
        derivedStateOf {
            browserViewModel.isFullscreen ||
                    browserViewModel.pendingContextMenu != null ||
                    browserViewModel.pendingContentPermission != null ||
                    browserViewModel.pendingLoginSelect != null ||
                    browserViewModel.pendingLoginSave != null ||
                    browserViewModel.isPageActionsOpen ||
                    browserViewModel.isFindInPageOpen ||
                    browserViewModel.isSiteAutofillOpen ||
                    browserViewModel.isExtensionsOpen ||
                    browserViewModel.isHistoryOpen ||
                    (browserViewModel.activeTab != null &&
                            browserViewModel.activeSession != null &&
                            browserViewModel.canGoBack)
        }
    }

    BackHandler(enabled = handleBack) {
        when {
            browserViewModel.isFullscreen -> browserViewModel.exitFullscreen()
            browserViewModel.pendingContextMenu != null -> browserViewModel.dismissContextMenu()
            browserViewModel.pendingContentPermission != null ->
                browserViewModel.resolveContentPermission(false)
            browserViewModel.pendingLoginSelect != null -> browserViewModel.dismissLoginSelect()
            browserViewModel.pendingLoginSave != null -> browserViewModel.dismissLoginSave()
            browserViewModel.isPageActionsOpen -> browserViewModel.closePageActions()
            browserViewModel.isFindInPageOpen -> browserViewModel.closeFindInPage()
            browserViewModel.isSiteAutofillOpen -> browserViewModel.closeSiteAutofill()
            browserViewModel.isExtensionsOpen -> browserViewModel.closeExtensions()
            browserViewModel.isHistoryOpen -> {
                val returnToSettings = keepSettingsUnderOverlay
                keepSettingsUnderOverlay = false
                browserViewModel.closeHistory()
                if (returnToSettings && !browserViewModel.isSettingsOpen) {
                    browserViewModel.openSettings()
                }
            }
            onWebpage && browserViewModel.canGoBack -> browserViewModel.goBackInActiveTab()
        }
    }

    val showImmersionStartBar =
        !onWebpage &&
                browserViewModel.navigationStyle == NavigationStyleOption.ZEN &&
                customizationSettings.homeExperienceMode == HomeExperienceMode.IMMERSION

    val isDarkTheme = MaterialTheme.colorScheme.surfaceContainerLowest.luminance() < 0.5f

    val frameBackgroundColor by animateColorAsState(
        targetValue = when {
            isFullscreen -> Color.Black
            onWebpage && browserViewModel.isCurrentSurfacePrivate -> Color(0xFF1F1633)
            onWebpage -> MaterialTheme.colorScheme.surfaceContainer
            !showImmersionStartBar &&
                    customizationSettings.homeExperienceMode == HomeExperienceMode.IMMERSION &&
                    isDarkTheme -> Color.Black
            else -> MaterialTheme.colorScheme.surfaceContainerLowest
        },
        animationSpec = ClarityMotion.effectsDefault(),
        label = "viewport_frame_bg"
    )

    val viewportBottomRadius by animateDpAsState(
        targetValue = if (onWebpage && !isFullscreen) 28.dp else 0.dp,
        animationSpec = ClarityMotion.effectsDefault(),
        label = "viewport_bottom_radius"
    )

    Box(modifier = Modifier.fillMaxSize()) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .background(frameBackgroundColor)
        ) {
            AnimatedVisibility(visible = onWebpage && browserViewModel.isFindInPageOpen) {
                FindInPageBar(
                    query = browserViewModel.findQuery,
                    onQueryChange = browserViewModel::updateFindQuery,
                    onPrevious = { browserViewModel.findNext(backwards = true) },
                    onNext = { browserViewModel.findNext(backwards = false) },
                    onClose = browserViewModel::closeFindInPage
                )
            }

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .clip(
                        RoundedCornerShape(
                            bottomStart = viewportBottomRadius,
                            bottomEnd = viewportBottomRadius
                        )
                    )
            ) {
                if (!onWebpage) {
                    HomeGestureContainer(
                        favorites = favorites,
                        homeExperienceMode = customizationSettings.homeExperienceMode,
                        showStartBar = showImmersionStartBar,
                        searchEngineLabel = browserViewModel.selectedEngine.label,
                        strictProtection = browserViewModel.strictTrackingProtection,
                        swipeDownEnabled = customizationSettings.swipeDownFavoritesEnabled,
                        swipeUpEnabled = customizationSettings.swipeUpTabsEnabled,
                        onOpenUrl = { url -> browserViewModel.submitSearchOrUrl(context, url) },
                        onSwipeUpOpenTabs = {
                            if (customizationSettings.swipeUpTabsEnabled) {
                                tabSwitcherOrigin = null
                                browserViewModel.openTabSwitcher()
                            }
                        },
                        onAddFavorite = { item -> updateFavorites(favorites + item) },
                        onDeleteFavorite = { item ->
                            updateFavorites(favorites.filterNot { it == item })
                            Toast.makeText(context, "Removed from Favourites", Toast.LENGTH_SHORT).show()
                        },
                        onEditFavorite = { oldItem, newItem ->
                            updateFavorites(favorites.map { if (it == oldItem) newItem else it })
                        },
                        onSearchClick = browserViewModel::openNewTabSearch,
                        onOpenHistory = {
                            keepSettingsUnderOverlay = false
                            historyOrigin = null
                            browserViewModel.openHistory()
                        },
                        onOpenSettings = {
                            keepSettingsUnderOverlay = false
                            browserViewModel.openSettings()
                        },
                        onSettingsBoundsChanged = { settingsOrigin = it },
                        onEasterEggTriggered = {
                            if (!classicStartpageUnlocked) {
                                classicStartpageUnlocked = true
                                customizationPrefs.edit()
                                    .putBoolean("classic_startpage_unlocked", true)
                                    .apply()
                                updateCustomizationSettings(
                                    customizationSettings.copy(homeExperienceMode = HomeExperienceMode.CLASSIC)
                                )
                                Toast.makeText(
                                    context,
                                    "Classic startpage unlocked! Switch anytime in Settings → Customize.",
                                    Toast.LENGTH_LONG
                                ).show()
                            } else if (customizationSettings.homeExperienceMode == HomeExperienceMode.IMMERSION) {
                                Toast.makeText(
                                    context,
                                    "Classic startpage is already unlocked in Settings → Customize.",
                                    Toast.LENGTH_SHORT
                                ).show()
                            }
                        },
                        modifier = Modifier.fillMaxSize()
                    ) {
                        ExpressiveHomeCanvas(
                            searchEngineLabel = browserViewModel.selectedEngine.label,
                            strictProtection = browserViewModel.strictTrackingProtection,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                } else {
                    TopQuarterPullToRefresh(
                        enabled = !isFullscreen,
                        isRefreshing = browserViewModel.isRefreshing,
                        isPageAtTop = browserViewModel.isPageAtTop,
                        onRefresh = browserViewModel::reloadActiveTab,
                        modifier = Modifier
                            .fillMaxSize()
                            .then(
                                if (isFullscreen || browserViewModel.isFindInPageOpen) {
                                    Modifier
                                } else {
                                    Modifier.statusBarsPadding()
                                }
                            )
                    ) {
                        WebEngineView(
                            session = activeSession,
                            onGeckoViewReady = { geckoViewRef = it },
                            modifier = Modifier.fillMaxSize()
                        )
                    }

                    if (!isFullscreen && activeTab.progress in 1..99) {
                        LinearProgressIndicator(
                            progress = { activeTab.progress / 100f },
                            color = MaterialTheme.colorScheme.primary,
                            trackColor = Color.Transparent,
                            modifier = Modifier
                                .fillMaxWidth()
                                .then(
                                    if (browserViewModel.isFindInPageOpen) {
                                        Modifier
                                    } else {
                                        Modifier.statusBarsPadding()
                                    }
                                )
                                .height(3.dp)
                                .align(Alignment.TopCenter)
                        )
                    }
                }
            }

            if (!isFullscreen && !showImmersionStartBar) {
                FloatingBottomBar(
                    hasOpenTab = onWebpage,
                    currentUrl = activeTab?.url,
                    tabCount = browserViewModel.tabs.size,
                    isPrivate = browserViewModel.isCurrentSurfacePrivate,
                    onAddressClick = {
                        if (onWebpage) {
                            browserViewModel.openEditUrlSearch()
                        } else {
                            browserViewModel.openNewTabSearch()
                        }
                    },
                    onAddressLongClick = {
                        if (onWebpage) {
                            browserViewModel.openPageActions()
                        } else {
                            keepSettingsUnderOverlay = false
                            passwordsOrigin = pillOrigin
                            browserViewModel.openPasswords()
                        }
                    },
                    onPageMenuClick = browserViewModel::openPageActions,
                    onNewTabClick = {
                        if (onWebpage) {
                            captureActiveTabSnapshot {
                                browserViewModel.goToHome()
                            }
                        } else {
                            browserViewModel.openNewTabSearch()
                        }
                    },
                    onTabSwitcherClick = {
                        captureActiveTabSnapshot {
                            tabSwitcherOrigin = tabButtonOrigin
                            browserViewModel.openTabSwitcher()
                        }
                    },
                    onSettingsClick = {
                        keepSettingsUnderOverlay = false
                        browserViewModel.openSettings()
                    },
                    onSwipeLeftTab = {
                        if (!customizationSettings.pillHorizontalSwipeEnabled) return@FloatingBottomBar
                        val tabs = browserViewModel.tabs
                        val currentIndex = browserViewModel.activeTabIndex
                        captureActiveTabSnapshot {
                            when {
                                !onWebpage && tabs.isNotEmpty() ->
                                    browserViewModel.selectTab(0)
                                onWebpage && currentIndex in 0 until tabs.lastIndex ->
                                    browserViewModel.selectTab(currentIndex + 1)
                                onWebpage -> browserViewModel.goToHome()
                            }
                        }
                    },
                    onSwipeRightTab = {
                        if (!customizationSettings.pillHorizontalSwipeEnabled) return@FloatingBottomBar
                        val tabs = browserViewModel.tabs
                        val currentIndex = browserViewModel.activeTabIndex
                        captureActiveTabSnapshot {
                            when {
                                !onWebpage && tabs.isNotEmpty() ->
                                    browserViewModel.selectTab(tabs.lastIndex)
                                onWebpage && currentIndex > 0 ->
                                    browserViewModel.selectTab(currentIndex - 1)
                                onWebpage -> browserViewModel.goToHome()
                            }
                        }
                    },
                    onSwipeHoldStackSwitcher = {
                        if (!customizationSettings.swipeHoldStackEnabled) return@FloatingBottomBar
                        captureActiveTabSnapshot {
                            tabSwitcherOrigin = pillOrigin
                            browserViewModel.openTabSwitcher()
                        }
                    },
                    onSettingsBoundsChanged = { settingsOrigin = it },
                    onPillBoundsChanged = { pillOrigin = it },
                    onTabButtonBoundsChanged = { tabButtonOrigin = it }
                )
            }
        }

        if (browserViewModel.isSearchOpen) {
            SearchOverlay(
                query = browserViewModel.searchQuery,
                isEditingActiveTab = browserViewModel.searchMode == SearchMode.EDIT_ACTIVE_TAB,
                searchEngine = browserViewModel.selectedEngine,
                onQueryChange = browserViewModel::updateSearchQuery,
                onSubmit = { input -> browserViewModel.submitSearchOrUrl(context, input) },
                onReload = browserViewModel::reloadActiveTab,
                onDismiss = browserViewModel::closeSearch
            )
        }

        if (browserViewModel.isTabSwitcherOpen) {
            TabSwitcherOverlay(
                tabs = browserViewModel.tabs.mapIndexed { index, tab ->
                    TabCardItem(
                        id = tab.id,
                        title = tab.title,
                        url = tab.url,
                        isActive = index == browserViewModel.activeTabIndex,
                        isPinned = tab.id in pinnedTabIds,
                        previewBitmap = tabSnapshots[tab.id]
                    )
                },
                layoutStyle = customizationSettings.tabLayoutStyle,
                blurPreference = customizationSettings.tabBlurPreference,
                onSelectTab = { id ->
                    val idx = browserViewModel.tabs.indexOfFirst { it.id == id }
                    if (idx != -1) {
                        browserViewModel.selectTab(idx)
                        browserViewModel.closeTabSwitcher()
                    }
                },
                onCloseTab = { id ->
                    val idx = browserViewModel.tabs.indexOfFirst { it.id == id }
                    if (idx != -1) {
                        tabSnapshots.remove(id)
                        pinnedTabIds = pinnedTabIds - id
                        pinnedTabsPrefs.edit().putStringSet("pinned_ids", pinnedTabIds).apply()
                        scope.launch(Dispatchers.IO) {
                            deleteTabSnapshotFromDisk(context, id)
                        }
                        browserViewModel.closeTab(idx)
                    }
                },
                onTogglePinTab = ::togglePinTab,
                onNewTab = browserViewModel::openNewTabSearch,
                onDismiss = browserViewModel::closeTabSwitcher,
                predictiveBackEnabled = customizationSettings.predictiveBackEnabled,
                originMorphEnabled = customizationSettings.originMorphAnimationEnabled,
                originBounds = tabSwitcherOrigin
            )
        }

        // Keep Settings mounted behind Passwords / History so predictive back peeks Settings underneath
        val showSettingsLayer = browserViewModel.isSettingsOpen ||
                (keepSettingsUnderOverlay &&
                        (browserViewModel.isPasswordsOpen || browserViewModel.isHistoryOpen))

        if (showSettingsLayer) {
            SettingsSheet(
                selectedEngine = browserViewModel.selectedEngine,
                strictTrackingProtection = browserViewModel.strictTrackingProtection,
                isIncognito = browserViewModel.isIncognitoMode,
                historyCount = browserViewModel.history.size,
                extensionsCount = browserViewModel.installedExtensions.size,
                passwordsCount = browserViewModel.savedPasswords.size,
                tabAutoCloseRule = browserViewModel.tabAutoCloseRule,
                onSelectEngine = browserViewModel::setSearchEngine,
                onToggleTrackingProtection = { strict ->
                    browserViewModel.setTrackingProtection(context, strict)
                },
                onToggleIncognito = browserViewModel::toggleIncognitoMode,
                onOpenHistory = {
                    keepSettingsUnderOverlay = true
                    browserViewModel.openHistory()
                },
                onOpenExtensions = { browserViewModel.openExtensions(context) },
                onOpenPasswords = {
                    keepSettingsUnderOverlay = true
                    browserViewModel.openPasswords()
                },
                onSelectTabAutoCloseRule = browserViewModel::updateTabAutoCloseRule,
                onClearBrowsingData = {
                    browserViewModel.clearBrowsingData(context)
                    Toast.makeText(context, "Browsing data cleared", Toast.LENGTH_SHORT).show()
                },
                onOpenCustomize = {
                    keepSettingsUnderOverlay = false
                    browserViewModel.closeSettings()
                    isCustomizeOpen = true
                },
                onDismiss = {
                    keepSettingsUnderOverlay = false
                    browserViewModel.closeSettings()
                },
                selectedPalette = browserViewModel.themePalette,
                onSelectPalette = browserViewModel::setThemePalette,
                useMaterialYou = browserViewModel.useMaterialYou,
                customAccentArgb = browserViewModel.customAccentArgb,
                onToggleMaterialYou = browserViewModel::setUseMaterialYou,
                onSelectCustomAccent = browserViewModel::setCustomAccent,
                navigationStyle = browserViewModel.navigationStyle,
                onSelectNavigationStyle = browserViewModel::setNavigationStyle,
                tabLayoutStyle = customizationSettings.tabLayoutStyle,
                onSelectTabLayout = { style ->
                    updateCustomizationSettings(customizationSettings.copy(tabLayoutStyle = style))
                },
                predictiveBackEnabled = customizationSettings.predictiveBackEnabled,
                originMorphEnabled = customizationSettings.originMorphAnimationEnabled,
                originBounds = settingsOrigin,
                onOpenHistoryFrom = { rect ->
                    historyOrigin = rect
                    keepSettingsUnderOverlay = true
                    browserViewModel.openHistory()
                },
                onOpenPasswordsFrom = { rect ->
                    passwordsOrigin = rect
                    keepSettingsUnderOverlay = true
                    browserViewModel.openPasswords()
                }
            )
        }

        if (isCustomizeOpen) {
            CustomizeSheet(
                settings = customizationSettings,
                showStartpageStyleOption = classicStartpageUnlocked,
                onUpdateSettings = ::updateCustomizationSettings,
                onDismiss = { isCustomizeOpen = false }
            )
        }

        if (browserViewModel.isHistoryOpen) {
            HistorySheet(
                history = browserViewModel.history,
                onSelectItem = { item ->
                    keepSettingsUnderOverlay = false
                    browserViewModel.closeSettings()
                    browserViewModel.openHistoryItem(context, item)
                },
                onDeleteItem = { id -> browserViewModel.deleteHistoryItem(context, id) },
                onClearHistory = {
                    browserViewModel.clearHistory(context)
                    Toast.makeText(context, "History cleared", Toast.LENGTH_SHORT).show()
                },
                onDismiss = {
                    val returnToSettings = keepSettingsUnderOverlay
                    keepSettingsUnderOverlay = false
                    browserViewModel.closeHistory()
                    if (returnToSettings && !browserViewModel.isSettingsOpen) {
                        browserViewModel.openSettings()
                    }
                },
                predictiveBackEnabled = customizationSettings.predictiveBackEnabled,
                originMorphEnabled = customizationSettings.originMorphAnimationEnabled,
                originBounds = historyOrigin
            )
        }

        // First-launch onboarding sits underneath ExtensionsSheet so Dot 5 can open Extensions on top
        if (showWelcome) {
            WelcomeOverlay(
                settings = customizationSettings,
                passwordsCount = browserViewModel.savedPasswords.size,
                extensionsCount = browserViewModel.installedExtensions.size,
                onUpdateSettings = ::updateCustomizationSettings,
                onImportPasswordsFile = { uri ->
                    val count = browserViewModel.importPasswordsFromUri(context, uri)
                    val msg = if (count > 0) "Imported $count logins" else "No new logins found"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onOpenExtensions = { browserViewModel.openExtensions(context) },
                onFinish = {
                    onboardingPrefs.edit().putBoolean("has_completed_welcome", true).apply()
                    showWelcome = false
                }
            )
        }

        if (browserViewModel.isExtensionsOpen) {
            ExtensionsSheet(
                extensions = browserViewModel.installedExtensions,
                onInstallFromFile = { uri ->
                    browserViewModel.installExtensionFromFileUri(context, uri) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                },
                onInstallFromUrl = { url ->
                    browserViewModel.installExtensionFromUrl(context, url) { _, msg ->
                        Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                    }
                },
                onToggleExtension = { ext -> browserViewModel.toggleExtension(context, ext) },
                onUninstallExtension = { ext -> browserViewModel.uninstallExtension(context, ext) },
                onDismiss = browserViewModel::closeExtensions
            )
        }

        if (browserViewModel.isPasswordsOpen) {
            PasswordsSheet(
                passwords = browserViewModel.savedPasswords,
                onImportFile = { uri ->
                    val count = browserViewModel.importPasswordsFromUri(context, uri)
                    val msg = if (count > 0) "Imported $count logins" else "No new logins found"
                    Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                },
                onDeletePassword = { id -> browserViewModel.deletePassword(context, id) },
                onClearPasswords = {
                    browserViewModel.clearPasswords(context)
                    Toast.makeText(context, "Saved passwords cleared", Toast.LENGTH_SHORT).show()
                },
                onDismiss = {
                    val returnToSettings = keepSettingsUnderOverlay
                    keepSettingsUnderOverlay = false
                    browserViewModel.closePasswords()
                    if (returnToSettings && !browserViewModel.isSettingsOpen) {
                        browserViewModel.openSettings()
                    }
                },
                predictiveBackEnabled = customizationSettings.predictiveBackEnabled,
                originMorphEnabled = customizationSettings.originMorphAnimationEnabled,
                originBounds = passwordsOrigin
            )
        }

        if (browserViewModel.isPageActionsOpen && activeTab != null) {
            val isFavorite = remember(favorites, activeTab.url) {
                favorites.any { it.url == activeTab.url }
            }

            PageActionsSheet(
                url = activeTab.url,
                canGoBack = browserViewModel.canGoBack,
                isFavorite = isFavorite,
                isDesktopMode = browserViewModel.isDesktopMode,
                isIncognito = browserViewModel.isIncognitoMode,
                quickActionSlots = customizationSettings.quickActionSlots,
                onQuickActionClick = { shortcut ->
                    when (shortcut) {
                        QuickActionShortcut.HISTORY -> {
                            keepSettingsUnderOverlay = false
                            historyOrigin = null
                            browserViewModel.openHistory()
                        }
                        QuickActionShortcut.DOWNLOADS -> isDownloadsOpen = true
                        QuickActionShortcut.EXTENSIONS -> browserViewModel.openExtensions(context)
                        QuickActionShortcut.PASSWORDS -> {
                            keepSettingsUnderOverlay = false
                            passwordsOrigin = null
                            browserViewModel.openPasswords()
                        }
                        QuickActionShortcut.INCOGNITO -> browserViewModel.toggleIncognitoMode()
                        QuickActionShortcut.CUSTOMIZE -> isCustomizeOpen = true
                        QuickActionShortcut.SETTINGS -> {
                            keepSettingsUnderOverlay = false
                            browserViewModel.openSettings()
                        }
                    }
                },
                onBack = browserViewModel::goBackInActiveTab,
                onForward = { activeSession?.goForward() },
                onReload = browserViewModel::reloadActiveTab,
                onToggleFavorite = {
                    if (isFavorite) {
                        Toast.makeText(context, "Removed from Favourites", Toast.LENGTH_SHORT).show()
                        updateFavorites(favorites.filterNot { it.url == activeTab.url })
                    } else {
                        Toast.makeText(context, "Added to Favourites", Toast.LENGTH_SHORT).show()
                        updateFavorites(
                            favorites + SavedLink(
                                title = activeTab.title.ifBlank { activeTab.url },
                                url = activeTab.url
                            )
                        )
                    }
                },
                onOpenFindInPage = browserViewModel::openFindInPage,
                onToggleDesktopMode = browserViewModel::toggleDesktopMode,
                onDismiss = browserViewModel::closePageActions
            )
        }

        if (isDownloadsOpen) {
            DownloadsSheet(
                downloads = downloads,
                onDeleteItem = { item ->
                    updateDownloads(downloads.filterNot { it.id == item.id })
                },
                onClearAll = {
                    updateDownloads(emptyList())
                    Toast.makeText(context, "Downloads cleared", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { isDownloadsOpen = false }
            )
        }

        if (browserViewModel.isSiteAutofillOpen && activeTab != null) {
            SiteAutofillSheet(
                currentUrl = activeTab.url,
                matchingLogins = browserViewModel.getPasswordsForUrl(activeTab.url),
                onOpenAllPasswords = {
                    keepSettingsUnderOverlay = false
                    passwordsOrigin = null
                    browserViewModel.openPasswords()
                },
                onDismiss = browserViewModel::closeSiteAutofill
            )
        }

        browserViewModel.pendingLoginSelect?.let { pending ->
            LoginSelectSheet(
                pending = pending,
                onSelect = browserViewModel::confirmLoginSelect,
                onDismiss = browserViewModel::dismissLoginSelect
            )
        }

        browserViewModel.pendingLoginSave?.let { pending ->
            LoginSaveSheet(
                pending = pending,
                onSave = browserViewModel::confirmLoginSave,
                onDismiss = browserViewModel::dismissLoginSave
            )
        }

        browserViewModel.pendingContentPermission?.let { perm ->
            SitePermissionSheet(
                permission = perm,
                onAllow = { browserViewModel.resolveContentPermission(true) },
                onBlock = { browserViewModel.resolveContentPermission(false) }
            )
        }

        browserViewModel.pendingExtensionInstall?.let { request ->
            ExtensionInstallDialog(
                request = request,
                onDismissed = browserViewModel::dismissExtensionInstall
            )
        }

        browserViewModel.pendingContextMenu?.let { menu ->
            val currentPageUrl = browserViewModel.activeTab?.url
            MediaContextMenuSheet(
                menu = menu,
                onDownloadMedia = { url, isVideo ->
                    if (isVideo) {
                        Toast.makeText(context, "Downloading video...", Toast.LENGTH_SHORT).show()
                    }
                    scope.launch {
                        val res = MediaActionHelper.downloadToGallery(context, url, isVideo, currentPageUrl)
                        res.onSuccess {
                            val guessedName = url.substringBefore("?").substringAfterLast("/").ifBlank {
                                if (isVideo) "video.mp4" else "image.jpg"
                            }
                            updateDownloads(
                                listOf(
                                    DownloadItem(
                                        id = UUID.randomUUID().toString(),
                                        fileName = guessedName,
                                        sourceUrl = url,
                                        mimeType = if (isVideo) "video/*" else "image/*"
                                    )
                                ) + downloads
                            )
                        }
                        val msg = res.getOrElse { it.message ?: "Download failed" }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onCopyMedia = { url, isVideo ->
                    if (isVideo) {
                        Toast.makeText(context, "Copying video...", Toast.LENGTH_SHORT).show()
                    }
                    scope.launch {
                        val res = MediaActionHelper.copyMediaToClipboard(context, url, isVideo, currentPageUrl)
                        val msg = res.getOrElse {
                            MediaActionHelper.copyText(context, "Media link", url)
                            "Copied link instead"
                        }
                        Toast.makeText(context, msg, Toast.LENGTH_SHORT).show()
                    }
                },
                onShareMedia = { url, isVideo ->
                    if (isVideo) {
                        Toast.makeText(context, "Preparing video...", Toast.LENGTH_SHORT).show()
                    }
                    scope.launch {
                        MediaActionHelper.shareMedia(context, url, isVideo, currentPageUrl).onFailure {
                            Toast.makeText(context, it.message ?: "Share failed", Toast.LENGTH_SHORT).show()
                        }
                    }
                },
                onCopyLink = { url ->
                    MediaActionHelper.copyText(context, "Link", url)
                    Toast.makeText(context, "Link copied", Toast.LENGTH_SHORT).show()
                },
                onOpenInNewTab = { url ->
                    browserViewModel.openExternalUrl(context, url)
                },
                onDismiss = browserViewModel::dismissContextMenu
            )
        }
    }
}

// --- Permanent Tab Snapshot Disk Storage (filesDir/tab_snapshots) ---

private fun snapshotStorageDir(context: Context): File =
    File(context.filesDir, "tab_snapshots").apply { if (!exists()) mkdirs() }

private fun snapshotFileName(tabId: String): String =
    "${tabId.replace(Regex("[^A-Za-z0-9._-]"), "_")}.jpg"

private fun saveTabSnapshotToDisk(context: Context, tabId: String, bitmap: Bitmap) {
    runCatching {
        val dir = snapshotStorageDir(context)
        val target = File(dir, snapshotFileName(tabId))
        val tmp = File(dir, "${target.name}.tmp")
        FileOutputStream(tmp).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 88, out)
            out.flush()
        }
        if (target.exists()) target.delete()
        tmp.renameTo(target)
    }
}

private fun loadTabSnapshotFromDisk(context: Context, tabId: String): ImageBitmap? =
    runCatching {
        val file = File(snapshotStorageDir(context), snapshotFileName(tabId))
        if (!file.exists()) return null
        BitmapFactory.decodeFile(file.absolutePath)?.asImageBitmap()
    }.getOrNull()

private fun deleteTabSnapshotFromDisk(context: Context, tabId: String) {
    runCatching {
        File(snapshotStorageDir(context), snapshotFileName(tabId)).delete()
    }
}

private fun pruneOrphanedSnapshotsFromDisk(context: Context, activeTabIds: Set<String>) {
    runCatching {
        val dir = snapshotStorageDir(context)
        val keepNames = activeTabIds.mapTo(mutableSetOf()) { snapshotFileName(it) }
        dir.listFiles()?.forEach { file ->
            if (file.isFile && file.name !in keepNames) {
                file.delete()
            }
        }
    }
}

// --- Downloads Persistence ---

private fun loadDownloadsList(prefs: android.content.SharedPreferences): List<DownloadItem> {
    val raw = prefs.getString("items_json", null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                add(
                    DownloadItem(
                        id = obj.optString("id", UUID.randomUUID().toString()),
                        fileName = obj.optString("fileName", "downloaded file"),
                        sourceUrl = obj.optString("sourceUrl", ""),
                        contentUri = obj.optString("contentUri").takeIf { it.isNotBlank() },
                        mimeType = obj.optString("mimeType").takeIf { it.isNotBlank() },
                        downloadedAt = obj.optLong("downloadedAt", 0L)
                    )
                )
            }
        }
    }.getOrDefault(emptyList())
}

private fun saveDownloadsList(prefs: android.content.SharedPreferences, items: List<DownloadItem>) {
    val array = JSONArray()
    items.forEach { item ->
        array.put(
            JSONObject().apply {
                put("id", item.id)
                put("fileName", item.fileName)
                put("sourceUrl", item.sourceUrl)
                put("contentUri", item.contentUri.orEmpty())
                put("mimeType", item.mimeType.orEmpty())
                put("downloadedAt", item.downloadedAt)
            }
        )
    }
    prefs.edit().putString("items_json", array.toString()).apply()
}

// --- Saved Links (Favourites & Bookmarks) Persistence ---

private fun loadSavedLinks(
    prefs: android.content.SharedPreferences,
    key: String,
    defaults: List<SavedLink>
): List<SavedLink> {
    if (!prefs.contains(key)) return defaults
    val raw = prefs.getString(key, null) ?: return emptyList()
    return runCatching {
        val array = JSONArray(raw)
        buildList {
            for (i in 0 until array.length()) {
                val obj = array.getJSONObject(i)
                val colorRaw = if (obj.has("tileColorArgb") && !obj.isNull("tileColorArgb")) {
                    obj.getLong("tileColorArgb")
                } else null
                val size = obj.optString("tileSize", TileSize.MEDIUM.name)
                    .let { name -> runCatching { TileSize.valueOf(name) }.getOrNull() }
                    ?: TileSize.MEDIUM
                add(
                    SavedLink(
                        title = obj.optString("title", ""),
                        url = obj.optString("url", ""),
                        iconKey = obj.optString("iconKey").takeIf { it.isNotBlank() },
                        tileColorArgb = colorRaw,
                        tileSize = size
                    )
                )
            }
        }
    }.getOrDefault(defaults)
}

private fun saveSavedLinks(
    prefs: android.content.SharedPreferences,
    key: String,
    items: List<SavedLink>
) {
    val array = JSONArray()
    items.forEach { link ->
        array.put(
            JSONObject().apply {
                put("title", link.title)
                put("url", link.url)
                put("iconKey", link.iconKey.orEmpty())
                if (link.tileColorArgb != null) put("tileColorArgb", link.tileColorArgb)
                put("tileSize", link.tileSize.name)
            }
        )
    }
    prefs.edit().putString(key, array.toString()).apply()
}

@Composable
private fun Modifier.noRippleClickable(onClick: () -> Unit): Modifier =
    clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        onClick = onClick
    )

@Composable
private fun TopQuarterPullToRefresh(
    enabled: Boolean,
    isRefreshing: Boolean,
    isPageAtTop: Boolean,
    onRefresh: () -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit
) {
    val density = LocalDensity.current
    val triggerThresholdPx = with(density) { 84.dp.toPx() }
    val maxPullPx = with(density) { 128.dp.toPx() }
    val pullOffset = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()

    val latestEnabled by rememberUpdatedState(enabled)
    val latestIsRefreshing by rememberUpdatedState(isRefreshing)
    val latestIsPageAtTop by rememberUpdatedState(isPageAtTop)
    val latestOnRefresh by rememberUpdatedState(onRefresh)

    LaunchedEffect(isRefreshing, reducedMotion) {
        if (!isRefreshing && pullOffset.value > 0f) {
            pullOffset.animateToInterruptible(
                targetValue = 0f,
                reducedMotion = reducedMotion,
                animationSpec = ClarityMotion.SpatialBouncy
            )
        }
    }

    Box(
        modifier = modifier.pointerInput(reducedMotion) {
            val touchSlop = viewConfiguration.touchSlop
            awaitEachGesture {
                val down = awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                val startedInTopQuarter = down.position.y <= size.height * 0.25f
                if (!latestEnabled || !startedInTopQuarter || !latestIsPageAtTop || latestIsRefreshing) {
                    return@awaitEachGesture
                }

                var trackingPull = false
                var rejectedGesture = false
                var totalDy = 0f
                var currentPull = 0f

                while (true) {
                    val event = awaitPointerEvent(PointerEventPass.Initial)
                    val change = event.changes.firstOrNull { it.id == down.id }
                        ?: event.changes.firstOrNull()
                        ?: break

                    if (!change.pressed) {
                        if (trackingPull) {
                            if (currentPull >= triggerThresholdPx) {
                                latestOnRefresh()
                            }
                            scope.launch {
                                pullOffset.animateToInterruptible(
                                    targetValue = 0f,
                                    reducedMotion = reducedMotion,
                                    animationSpec = ClarityMotion.SpatialBouncy
                                )
                            }
                        }
                        break
                    }

                    if (rejectedGesture) continue

                    val dy = change.position.y - change.previousPosition.y
                    val dx = change.position.x - change.previousPosition.x
                    totalDy += dy

                    if (!trackingPull) {
                        if (totalDy < -touchSlop || abs(dx) > abs(totalDy) + touchSlop) {
                            rejectedGesture = true
                            continue
                        }
                        if (totalDy > touchSlop) {
                            trackingPull = true
                        }
                    }

                    if (trackingPull) {
                        change.consume()
                        currentPull = (currentPull + dy * 0.55f).coerceIn(0f, maxPullPx)
                        scope.launch { pullOffset.snapTo(currentPull) }
                    }
                }
            }
        }
    ) {
        content()

        // Isolated indicator so pullOffset state reads never recompose WebEngineView
        PullToRefreshIndicator(
            enabled = enabled,
            isRefreshing = isRefreshing,
            triggerThresholdPx = triggerThresholdPx,
            pullOffsetProvider = { pullOffset.value },
            modifier = Modifier.align(Alignment.TopCenter)
        )
    }
}

@Composable
private fun PullToRefreshIndicator(
    enabled: Boolean,
    isRefreshing: Boolean,
    triggerThresholdPx: Float,
    pullOffsetProvider: () -> Float,
    modifier: Modifier = Modifier
) {
    val currentPull = pullOffsetProvider()
    if (!enabled || (currentPull <= 2f && !isRefreshing)) return

    val progress = (currentPull / triggerThresholdPx).coerceIn(0f, 1f)
    val indicatorY = if (isRefreshing && currentPull < triggerThresholdPx * 0.6f) {
        (triggerThresholdPx * 0.6f).roundToInt()
    } else {
        (currentPull * 0.75f).roundToInt()
    }

    Surface(
        modifier = modifier
            .offset { IntOffset(0, indicatorY) }
            .size(42.dp)
            .graphicsLayer {
                scaleX = if (isRefreshing) 1f else (0.7f + 0.3f * progress)
                scaleY = if (isRefreshing) 1f else (0.7f + 0.3f * progress)
                alpha = if (isRefreshing) 1f else progress.coerceIn(0.2f, 1f)
            },
        shape = CircleShape,
        color = MaterialTheme.colorScheme.secondaryContainer,
        shadowElevation = 4.dp
    ) {
        Box(contentAlignment = Alignment.Center) {
            if (isRefreshing) {
                CircularProgressIndicator(
                    modifier = Modifier.size(20.dp),
                    strokeWidth = 2.5.dp,
                    color = MaterialTheme.colorScheme.onSecondaryContainer
                )
            } else {
                Icon(
                    imageVector = Icons.Rounded.Refresh,
                    contentDescription = "Pull to refresh",
                    tint = MaterialTheme.colorScheme.onSecondaryContainer,
                    modifier = Modifier
                        .size(22.dp)
                        .graphicsLayer { rotationZ = progress * 270f }
                )
            }
        }
    }
}

@Composable
private fun FindInPageBar(
    query: String,
    onQueryChange: (String) -> Unit,
    onPrevious: () -> Unit,
    onNext: () -> Unit,
    onClose: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier
            .fillMaxWidth()
            .statusBarsPadding()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = onQueryChange,
                singleLine = true,
                placeholder = { Text("Find in page") },
                shape = CircleShape,
                modifier = Modifier.weight(1f)
            )
            IconButton(onClick = onPrevious) {
                Icon(Icons.Rounded.KeyboardArrowUp, contentDescription = "Previous match")
            }
            IconButton(onClick = onNext) {
                Icon(Icons.Rounded.KeyboardArrowDown, contentDescription = "Next match")
            }
            IconButton(onClick = onClose) {
                Icon(Icons.Rounded.Close, contentDescription = "Close find")
            }
        }
    }
}

@Composable
private fun PageActionsSheet(
    url: String,
    canGoBack: Boolean,
    isFavorite: Boolean,
    isDesktopMode: Boolean,
    isIncognito: Boolean,
    quickActionSlots: List<QuickActionShortcut>,
    onQuickActionClick: (QuickActionShortcut) -> Unit,
    onBack: () -> Unit,
    onForward: () -> Unit,
    onReload: () -> Unit,
    onToggleFavorite: () -> Unit,
    onOpenFindInPage: () -> Unit,
    onToggleDesktopMode: () -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val sheetProgress = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(650f) }
    var dismissJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(reducedMotion) {
        sheetProgress.animateToInterruptible(
            targetValue = 1f,
            reducedMotion = reducedMotion,
            animationSpec = ClarityMotion.SpatialSheet
        )
    }

    fun animateClose(
        initialVelocity: Float = sheetProgress.velocity,
        after: () -> Unit = { latestOnDismiss() }
    ) {
        if (dismissJob?.isActive == true) return
        dismissJob = scope.launch {
            sheetProgress.animateToInterruptible(
                targetValue = 0f,
                reducedMotion = reducedMotion,
                animationSpec = ClarityMotion.SpatialSnappy,
                initialVelocity = initialVelocity
            )
            after()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = sheetProgress.value.coerceIn(0f, 1f) * 0.5f
                }
                .background(Color.Black)
                .noRippleClickable { animateClose() }
        )

        Surface(
            shape = RoundedCornerShape(
                topStart = ClarityDimens.GroupedOuterRadius,
                topEnd = ClarityDimens.GroupedOuterRadius
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { if (it.height > 0) sheetHeightPx = it.height.toFloat() }
                .graphicsLayer {
                    val p = sheetProgress.value
                    translationY = (1f - p) * sheetHeightPx
                    alpha = (p / 0.35f).coerceIn(0f, 1f)
                }
                .pointerInput(reducedMotion) {
                    val velocityTracker = VelocityTracker()
                    var localProgress = 1f
                    var cumulativeY = 0f
                    detectVerticalDragGestures(
                        onDragStart = {
                            dismissJob?.cancel()
                            dismissJob = null
                            velocityTracker.resetTracking()
                            localProgress = sheetProgress.value
                            cumulativeY = 0f
                        },
                        onVerticalDrag = { change, dragAmount ->
                            change.consume()
                            cumulativeY += dragAmount
                            velocityTracker.addPosition(change.uptimeMillis, Offset(0f, cumulativeY))
                            val travel = sheetHeightPx.coerceAtLeast(240f)
                            localProgress = (localProgress - dragAmount / travel).coerceIn(0f, 1.03f)
                            val target = localProgress
                            scope.launch { sheetProgress.snapTo(target) }
                        },
                        onDragEnd = {
                            val vy = velocityTracker.calculateVelocity().y
                            val travel = sheetHeightPx.coerceAtLeast(240f)
                            val progressVelocity = -vy / travel
                            if (localProgress < 0.70f || vy > 1000f) {
                                animateClose(initialVelocity = progressVelocity)
                            } else {
                                scope.launch {
                                    sheetProgress.animateToInterruptible(
                                        targetValue = 1f,
                                        reducedMotion = reducedMotion,
                                        animationSpec = ClarityMotion.SpatialSheet,
                                        initialVelocity = progressVelocity
                                    )
                                }
                            }
                        },
                        onDragCancel = {
                            scope.launch {
                                sheetProgress.animateToInterruptible(
                                    targetValue = 1f,
                                    reducedMotion = reducedMotion,
                                    animationSpec = ClarityMotion.SpatialSheet
                                )
                            }
                        }
                    )
                }
                .noRippleClickable {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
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
                        text = url,
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    FilledTonalIconButton(onClick = { animateClose() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                // 4 icon-only staggered website action tiles
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    val quickActions = listOf(
                        Triple(Icons.AutoMirrored.Rounded.ArrowBack, "Back") {
                            animateClose {
                                onBack()
                                onDismiss()
                            }
                        },
                        Triple(Icons.AutoMirrored.Rounded.ArrowForward, "Forward") {
                            animateClose {
                                onForward()
                                onDismiss()
                            }
                        },
                        Triple(Icons.Rounded.Refresh, "Refresh") {
                            animateClose {
                                onReload()
                                onDismiss()
                            }
                        },
                        Triple(
                            if (isFavorite) Icons.Rounded.Star else Icons.Rounded.StarOutline,
                            "Favourite",
                            onToggleFavorite
                        )
                    )

                    quickActions.forEachIndexed { idx, (icon, desc, action) ->
                        QuickActionRectButton(
                            icon = icon,
                            contentDescription = desc,
                            enabled = if (idx == 0) canGoBack else true,
                            selected = idx == 3 && isFavorite,
                            onClick = action,
                            modifier = Modifier
                                .weight(1f)
                                .graphicsLayer {
                                    val p = sheetProgress.value
                                    val itemProgress = ((p - idx * 0.05f) / 0.75f).coerceIn(0f, 1f)
                                    val itemScale = 0.80f + 0.20f * itemProgress
                                    scaleX = itemScale
                                    scaleY = itemScale
                                    alpha = itemProgress
                                }
                        )
                    }
                }

                // 3 user-editable Quick Action shortcuts (defaults: history, downloads, extensions)
                val slots = quickActionSlots.take(3)
                if (slots.isNotEmpty()) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        slots.forEachIndexed { idx, shortcut ->
                            val isSelected = shortcut == QuickActionShortcut.INCOGNITO && isIncognito

                            Surface(
                                onClick = {
                                    animateClose {
                                        onDismiss()
                                        onQuickActionClick(shortcut)
                                    }
                                },
                                shape = RoundedCornerShape(16.dp),
                                color = if (isSelected) {
                                    MaterialTheme.colorScheme.primaryContainer
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHigh
                                },
                                contentColor = if (isSelected) {
                                    MaterialTheme.colorScheme.onPrimaryContainer
                                } else {
                                    MaterialTheme.colorScheme.onSurface
                                },
                                modifier = Modifier
                                    .weight(1f)
                                    .graphicsLayer {
                                        val p = sheetProgress.value
                                        val itemProgress = ((p - (idx + 3) * 0.05f) / 0.72f).coerceIn(0f, 1f)
                                        val itemScale = 0.84f + 0.16f * itemProgress
                                        scaleX = itemScale
                                        scaleY = itemScale
                                        alpha = itemProgress
                                    }
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 10.dp, horizontal = 6.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Icon(
                                        imageVector = shortcut.icon,
                                        contentDescription = shortcut.label,
                                        modifier = Modifier.size(20.dp)
                                    )
                                    Text(
                                        text = shortcut.label,
                                        style = ClarityType.Caption,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    }
                }

                // Find in page
                Surface(
                    onClick = {
                        animateClose {
                            onDismiss()
                            onOpenFindInPage()
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(Icons.Rounded.FindInPage, contentDescription = null)
                        Text(
                            text = "Find in page",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                // Desktop site
                Surface(
                    onClick = onToggleDesktopMode,
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.surfaceContainerHigh,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        Icon(
                            imageVector = if (isDesktopMode) Icons.Rounded.Computer else Icons.Rounded.PhoneAndroid,
                            contentDescription = null
                        )
                        Text(
                            text = "Desktop site",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.SemiBold,
                            modifier = Modifier.weight(1f)
                        )
                        Switch(
                            checked = isDesktopMode,
                            onCheckedChange = { onToggleDesktopMode() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun QuickActionRectButton(
    icon: ImageVector,
    contentDescription: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    selected: Boolean = false
) {
    val bgColor = if (selected) {
        MaterialTheme.colorScheme.primaryContainer
    } else {
        MaterialTheme.colorScheme.surfaceContainerHigh
    }
    val fgColor = when {
        !enabled -> MaterialTheme.colorScheme.onSurface.copy(alpha = 0.35f)
        selected -> MaterialTheme.colorScheme.onPrimaryContainer
        else -> MaterialTheme.colorScheme.onSurface
    }

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = RoundedCornerShape(16.dp),
        color = bgColor,
        contentColor = fgColor,
        modifier = modifier.height(50.dp)
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = icon,
                contentDescription = contentDescription,
                modifier = Modifier.size(22.dp)
            )
        }
    }
}

@Composable
private fun SitePermissionSheet(
    permission: PendingContentPermission,
    onAllow: () -> Unit,
    onBlock: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val sheetProgress = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(360f) }
    var dismissJob by remember { mutableStateOf<Job?>(null) }

    LaunchedEffect(reducedMotion) {
        sheetProgress.animateToInterruptible(
            targetValue = 1f,
            reducedMotion = reducedMotion,
            animationSpec = ClarityMotion.SpatialSheet
        )
    }

    fun closeThen(action: () -> Unit) {
        if (dismissJob?.isActive == true) return
        dismissJob = scope.launch {
            sheetProgress.animateToInterruptible(
                targetValue = 0f,
                reducedMotion = reducedMotion,
                animationSpec = ClarityMotion.SpatialSnappy
            )
            action()
        }
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = sheetProgress.value.coerceIn(0f, 1f) * 0.5f
                }
                .background(Color.Black)
                .noRippleClickable { closeThen(onBlock) }
        )

        Surface(
            shape = RoundedCornerShape(
                topStart = ClarityDimens.GroupedOuterRadius,
                topEnd = ClarityDimens.GroupedOuterRadius
            ),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .onSizeChanged { if (it.height > 0) sheetHeightPx = it.height.toFloat() }
                .graphicsLayer {
                    val p = sheetProgress.value
                    translationY = (1f - p) * sheetHeightPx
                    alpha = (p / 0.35f).coerceIn(0f, 1f)
                }
                .noRippleClickable {}
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp, vertical = 18.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Text(
                    text = "Allow ${permission.host} to use ${permission.permissionLabel}?",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    FilledTonalButton(
                        onClick = { closeThen(onBlock) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Block")
                    }
                    Button(
                        onClick = { closeThen(onAllow) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Allow")
                    }
                }
            }
        }
    }
}

@Composable
private fun ExpressiveHomeCanvas(
    searchEngineLabel: String,
    strictProtection: Boolean,
    modifier: Modifier = Modifier
) {
    Box(
        modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainerLowest),
        contentAlignment = Alignment.Center
    ) {
        Box(
            modifier = Modifier
                .size(280.dp)
                .align(Alignment.TopEnd)
                .offset(x = 90.dp, y = (-60).dp)
                .clip(RoundedCornerShape(96.dp))
                .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
        )
        Box(
            modifier = Modifier
                .size(240.dp)
                .align(Alignment.BottomStart)
                .offset(x = (-80).dp, y = (-90).dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.4f))
        )

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier = Modifier.padding(bottom = 40.dp)
        ) {
            Text(
                text = "Clarity Browser",
                style = MaterialTheme.typography.displayMedium,
                fontWeight = FontWeight.Bold,
                letterSpacing = (-1.5).sp,
                color = MaterialTheme.colorScheme.onSurface
            )

            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.secondaryContainer,
                contentColor = MaterialTheme.colorScheme.onSecondaryContainer
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 7.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Shield,
                        contentDescription = null,
                        modifier = Modifier.size(15.dp)
                    )
                    Text(
                        text = if (strictProtection) {
                            "$searchEngineLabel · Strict Protection"
                        } else {
                            "$searchEngineLabel · Standard"
                        },
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }
        }
    }
}

private fun sanitizeFilePromptMimeTypes(rawTypes: Array<out String>?): Array<String> {
    if (rawTypes.isNullOrEmpty()) return arrayOf("*/*")
    val resolved = mutableSetOf<String>()
    val mimeMap = MimeTypeMap.getSingleton()

    for (entry in rawTypes) {
        for (token in entry.split(",")) {
            val clean = token.trim().lowercase()
            if (clean.isEmpty()) continue
            when {
                clean == "*/*" -> return arrayOf("*/*")
                clean.startsWith(".") -> {
                    val mapped = mimeMap.getMimeTypeFromExtension(clean.removePrefix("."))
                    if (mapped != null) resolved.add(mapped) else return arrayOf("*/*")
                }
                clean.contains("/") -> resolved.add(clean)
                else -> return arrayOf("*/*")
            }
        }
    }
    return if (resolved.isEmpty()) arrayOf("*/*") else resolved.toTypedArray()
}