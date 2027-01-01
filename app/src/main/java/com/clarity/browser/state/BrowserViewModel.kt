package com.clarity.browser.state

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.ComponentCallbacks2
import android.content.Context
import android.net.Uri
import android.os.Environment
import android.provider.OpenableColumns
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import android.webkit.MimeTypeMap
import android.webkit.URLUtil
import android.widget.Toast
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.edit
import androidx.core.net.toUri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.clarity.browser.engine.GeckoRuntimeHolder
import com.clarity.browser.model.BrowserTab
import com.clarity.browser.navigation.ExternalAppRouter
import com.clarity.browser.ui.components.DownloadItem
import com.clarity.browser.ui.components.NavigationStyleOption
import com.clarity.browser.ui.components.PendingContextMenu
import com.clarity.browser.ui.theme.ClarityThemePalette
import com.clarity.browser.util.ExtensionSecurity
import com.clarity.browser.util.PendingExtensionInstall
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.mozilla.geckoview.AllowOrDeny
import org.mozilla.geckoview.Autocomplete
import org.mozilla.geckoview.ContentBlocking
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.GeckoSession
import org.mozilla.geckoview.GeckoSessionSettings
import org.mozilla.geckoview.StorageController
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import org.mozilla.geckoview.WebResponse
import java.io.File
import java.security.KeyStore
import java.util.UUID
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

enum class SearchMode {
    NEW_TAB,
    EDIT_ACTIVE_TAB
}

enum class SearchEngine(val label: String, val searchUrlTemplate: String) {
    GOOGLE("Google", "https://www.google.com/search?q=%s"),
    DUCKDUCKGO("DuckDuckGo", "https://duckduckgo.com/?q=%s"),
    BRAVE("Brave", "https://search.brave.com/search?q=%s"),
    STARTPAGE("Startpage", "https://www.startpage.com/sp/search?query=%s")
}

enum class TabAutoCloseRule(val label: String) {
    OFF("Never"),
    ONE_DAY("After 1 Day"),
    ONE_WEEK("After 1 Week"),
    ONE_MONTH("After 1 Month"),
    EVERY_WEEK("Every Week (Sweep)")
}

data class HistoryItem(
    val id: String = UUID.randomUUID().toString(),
    val url: String,
    val title: String,
    val visitedAt: Long = System.currentTimeMillis()
)

data class SavedPasswordItem(
    val id: String = UUID.randomUUID().toString(),
    val origin: String,
    val username: String,
    val password: String
)

data class PendingLoginSelect(
    val prompt: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSelectOption>,
    val options: List<Autocomplete.LoginSelectOption>,
    val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
)

data class PendingLoginSave(
    val prompt: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSaveOption>,
    val option: Autocomplete.LoginSaveOption,
    val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
)

data class PendingFilePrompt(
    val prompt: GeckoSession.PromptDelegate.FilePrompt,
    val result: GeckoResult<GeckoSession.PromptDelegate.PromptResponse>
)

data class PendingAndroidPermissions(
    val permissions: List<String>,
    val callback: GeckoSession.PermissionDelegate.Callback
)

data class PendingContentPermission(
    val host: String,
    val permissionLabel: String,
    val permissionKey: String,
    val result: GeckoResult<Int>
)

data class InstalledExtensionItem(
    val id: String,
    val name: String,
    val version: String,
    val enabled: Boolean,
    val extension: WebExtension
)

private object PasswordVaultCrypto {
    private const val KEYSTORE_PROVIDER = "AndroidKeyStore"
    private const val KEY_ALIAS = "clarity_vault_aes256_v1"
    private const val TRANSFORMATION = "AES/GCM/NoPadding"
    private const val PREFIX = "ENC_V1:"
    private const val GCM_TAG_BITS = 128

    private fun getOrCreateKey(): SecretKey {
        val keyStore = KeyStore.getInstance(KEYSTORE_PROVIDER).apply { load(null) }
        (keyStore.getKey(KEY_ALIAS, null) as? SecretKey)?.let { return it }

        val keyGen = KeyGenerator.getInstance(KeyProperties.KEY_ALGORITHM_AES, KEYSTORE_PROVIDER)
        val spec = KeyGenParameterSpec.Builder(
            KEY_ALIAS,
            KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT
        )
            .setBlockModes(KeyProperties.BLOCK_MODE_GCM)
            .setEncryptionPaddings(KeyProperties.ENCRYPTION_PADDING_NONE)
            .setKeySize(256)
            .build()
        keyGen.init(spec)
        return keyGen.generateKey()
    }

    fun encrypt(plainText: String): String {
        return runCatching {
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.ENCRYPT_MODE, getOrCreateKey())
            val ivB64 = Base64.encodeToString(cipher.iv, Base64.NO_WRAP)
            val cipherB64 = Base64.encodeToString(
                cipher.doFinal(plainText.toByteArray(Charsets.UTF_8)),
                Base64.NO_WRAP
            )
            "$PREFIX$ivB64:$cipherB64"
        }.getOrDefault(plainText)
    }

    fun decrypt(stored: String): Pair<String, Boolean> {
        if (!stored.startsWith(PREFIX)) {
            return stored to true
        }
        return runCatching {
            val parts = stored.removePrefix(PREFIX).split(":", limit = 2)
            val iv = Base64.decode(parts[0], Base64.NO_WRAP)
            val cipherBytes = Base64.decode(parts[1], Base64.NO_WRAP)
            val cipher = Cipher.getInstance(TRANSFORMATION)
            cipher.init(Cipher.DECRYPT_MODE, getOrCreateKey(), GCMParameterSpec(GCM_TAG_BITS, iv))
            String(cipher.doFinal(cipherBytes), Charsets.UTF_8) to false
        }.getOrDefault("[]" to false)
    }
}

class BrowserViewModel : ViewModel() {

    companion object {
        private const val PREFS_NAME = "clarity_browser_prefs"
        private const val KEY_HISTORY_JSON = "browsing_history_json"
        private const val KEY_DOWNLOADS_JSON = "downloads_json"
        private const val KEY_PASSWORDS_JSON = "saved_passwords_json"
        private const val KEY_TABS_JSON = "persisted_tabs_json"
        private const val KEY_ACTIVE_TAB_INDEX = "persisted_active_tab_index"
        private const val KEY_SEARCH_ENGINE = "pref_search_engine"
        private const val KEY_STRICT_TP = "pref_strict_tp"
        private const val KEY_AUTO_CLOSE_RULE = "pref_auto_close_rule"
        private const val KEY_SITE_PERMS_JSON = "pref_site_permissions_json"
        private const val KEY_THEME_PALETTE = "pref_theme_palette"
        private const val KEY_NAVIGATION_STYLE = "pref_navigation_style"
        private const val KEY_USE_MATERIAL_YOU = "pref_use_material_you"
        private const val KEY_CUSTOM_ACCENT_ARGB = "pref_custom_accent_argb"
        const val DEFAULT_ACCENT_ARGB = 0xFFCDE4FB.toInt()
        private const val MAX_HISTORY_ITEMS = 250
    }

    val tabs = mutableStateListOf<BrowserTab>()
    val history = mutableStateListOf<HistoryItem>()
    val downloads = mutableStateListOf<DownloadItem>()
    val savedPasswords = mutableStateListOf<SavedPasswordItem>()
    val installedExtensions = mutableStateListOf<InstalledExtensionItem>()

    private val sessions = mutableStateMapOf<String, GeckoSession>()
    private val sessionStates = mutableMapOf<String, String>()
    private val tabLastAccessed = mutableMapOf<String, Long>()
    private val sitePermissions = mutableMapOf<String, Int>()

    private var appContextRef: Context? = null
    private var hasInitializedRuntimeState = false
    private var maxLiveSessions = 4

    var activeTabIndex by mutableIntStateOf(-1)
        private set

    var isSearchOpen by mutableStateOf(false)
        private set

    var searchMode by mutableStateOf(SearchMode.NEW_TAB)
        private set

    var isTabSwitcherOpen by mutableStateOf(false)
        private set

    var isSettingsOpen by mutableStateOf(false)
        private set

    var isHistoryOpen by mutableStateOf(false)
        private set

    var isDownloadsOpen by mutableStateOf(false)
        private set

    var isExtensionsOpen by mutableStateOf(false)
        private set

    var isPasswordsOpen by mutableStateOf(false)
        private set

    var isSiteAutofillOpen by mutableStateOf(false)
        private set

    var isPageActionsOpen by mutableStateOf(false)
        private set

    var isFindInPageOpen by mutableStateOf(false)
        private set

    var findQuery by mutableStateOf("")
        private set

    var isDesktopMode by mutableStateOf(false)
        private set

    var isFullscreen by mutableStateOf(false)
        private set

    var isPageAtTop by mutableStateOf(true)
        private set

    var isRefreshing by mutableStateOf(false)
        private set

    var pendingLoginSelect by mutableStateOf<PendingLoginSelect?>(null)
        private set

    var pendingLoginSave by mutableStateOf<PendingLoginSave?>(null)
        private set

    var pendingFilePrompt by mutableStateOf<PendingFilePrompt?>(null)
        private set

    var pendingAndroidPermissions by mutableStateOf<PendingAndroidPermissions?>(null)
        private set

    var pendingContentPermission by mutableStateOf<PendingContentPermission?>(null)
        private set

    var pendingExtensionInstall by mutableStateOf<PendingExtensionInstall?>(null)
        private set

    var pendingContextMenu by mutableStateOf<PendingContextMenu?>(null)
        private set

    var searchQuery by mutableStateOf("")
        private set

    var selectedEngine by mutableStateOf(SearchEngine.GOOGLE)
        private set

    var strictTrackingProtection by mutableStateOf(false)
        private set

    var isIncognitoMode by mutableStateOf(false)
        private set

    var tabAutoCloseRule by mutableStateOf(TabAutoCloseRule.OFF)
        private set

    var themePalette by mutableStateOf(ClarityThemePalette.EMERALD)
        private set

    var useMaterialYou by mutableStateOf(false)
        private set

    var customAccentArgb by mutableIntStateOf(DEFAULT_ACCENT_ARGB)
        private set

    var navigationStyle by mutableStateOf(NavigationStyleOption.ZEN)
        private set

    private var lastWeeklySweepTimestamp by mutableLongStateOf(System.currentTimeMillis())

    val isCurrentSurfacePrivate: Boolean
        get() = activeTab?.isPrivate ?: isIncognitoMode

    val activeTab: BrowserTab?
        get() = tabs.getOrNull(activeTabIndex)

    val activeSession: GeckoSession?
        get() = activeTab?.let { tab ->
            sessions[tab.id]?.takeIf { it.isOpen } ?: appContextRef?.let { ctx ->
                ensureSessionForTab(ctx, tab, loadIfNoState = true)
            }
        }

    val hasOpenTab: Boolean
        get() = activeTab != null

    val canGoBack: Boolean
        get() = activeTab?.canGoBack == true

    fun loadPersistedState(context: Context) {
        val appContext = context.applicationContext
        appContextRef = appContext
        if (hasInitializedRuntimeState) return
        hasInitializedRuntimeState = true

        detectDeviceMemoryTier(appContext)

        val prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

        prefs.getString(KEY_SEARCH_ENGINE, null)?.let { name ->
            runCatching { selectedEngine = SearchEngine.valueOf(name) }
        }
        strictTrackingProtection = prefs.getBoolean(KEY_STRICT_TP, false)
        prefs.getString(KEY_AUTO_CLOSE_RULE, null)?.let { name ->
            runCatching { tabAutoCloseRule = TabAutoCloseRule.valueOf(name) }
        }
        themePalette = ClarityThemePalette.fromName(prefs.getString(KEY_THEME_PALETTE, null))
        prefs.getString(KEY_NAVIGATION_STYLE, null)?.let { name ->
            runCatching { navigationStyle = NavigationStyleOption.valueOf(name) }
        }
        useMaterialYou = prefs.getBoolean(KEY_USE_MATERIAL_YOU, false)
        customAccentArgb = prefs.getInt(KEY_CUSTOM_ACCENT_ARGB, DEFAULT_ACCENT_ARGB)

        prefs.getString(KEY_SITE_PERMS_JSON, null)?.let { raw ->
            runCatching {
                val obj = JSONObject(raw)
                obj.keys().forEach { key ->
                    sitePermissions[key] = obj.getInt(key)
                }
            }
        }

        prefs.getString(KEY_HISTORY_JSON, null)?.let { rawJson ->
            runCatching {
                val array = JSONArray(rawJson)
                val loaded = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val url = obj.optString("url")
                        if (url.isBlank()) continue
                        add(
                            HistoryItem(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                url = url,
                                title = obj.optString("title"),
                                visitedAt = obj.optLong("visitedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                history.clear()
                history.addAll(loaded)
            }
        }

        prefs.getString(KEY_DOWNLOADS_JSON, null)?.let { rawJson ->
            runCatching {
                val array = JSONArray(rawJson)
                val loaded = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val fileName = obj.optString("fileName")
                        val sourceUrl = obj.optString("sourceUrl")
                        if (fileName.isBlank() || sourceUrl.isBlank()) continue
                        add(
                            DownloadItem(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                fileName = fileName,
                                sourceUrl = sourceUrl,
                                contentUri = obj.optString("contentUri").ifBlank { null },
                                mimeType = obj.optString("mimeType").ifBlank { null },
                                downloadedAt = obj.optLong("downloadedAt", System.currentTimeMillis())
                            )
                        )
                    }
                }
                downloads.clear()
                downloads.addAll(loaded)
            }
        }

        prefs.getString(KEY_PASSWORDS_JSON, null)?.let { stored ->
            val (rawJson, needsMigration) = PasswordVaultCrypto.decrypt(stored)
            runCatching {
                val array = JSONArray(rawJson)
                val loaded = buildList {
                    for (i in 0 until array.length()) {
                        val obj = array.optJSONObject(i) ?: continue
                        val origin = obj.optString("origin")
                        val password = obj.optString("password")
                        if (origin.isBlank() || password.isBlank()) continue
                        add(
                            SavedPasswordItem(
                                id = obj.optString("id").ifBlank { UUID.randomUUID().toString() },
                                origin = origin,
                                username = obj.optString("username"),
                                password = password
                            )
                        )
                    }
                }
                savedPasswords.clear()
                savedPasswords.addAll(loaded)
                if (needsMigration && loaded.isNotEmpty()) {
                    persistPasswords(appContext)
                }
            }
        }

        prefs.getString(KEY_TABS_JSON, null)?.let { rawJson ->
            runCatching {
                val array = JSONArray(rawJson)
                val now = System.currentTimeMillis()
                for (i in 0 until array.length()) {
                    val obj = array.optJSONObject(i) ?: continue
                    val id = obj.optString("id").ifBlank { UUID.randomUUID().toString() }
                    val url = obj.optString("url")
                    if (url.isBlank()) continue
                    val title = obj.optString("title")
                    val stateStr = obj.optString("sessionState")
                    if (stateStr.isNotBlank()) {
                        sessionStates[id] = stateStr
                    }
                    tabLastAccessed[id] = obj.optLong("lastAccessed", now)
                    tabs.add(
                        BrowserTab(
                            id = id,
                            url = url,
                            title = title,
                            isPrivate = false
                        )
                    )
                }
                val savedIdx = prefs.getInt(KEY_ACTIVE_TAB_INDEX, -1)
                activeTabIndex = if (savedIdx in tabs.indices) savedIdx else -1
            }
        }

        configureRuntimeDelegates(appContext)
        refreshExtensions(appContext)
        runScheduledTabCleanup()

        activeTab?.let { tab ->
            ensureSessionForTab(appContext, tab, loadIfNoState = true)
        }
    }

    private fun detectDeviceMemoryTier(appContext: Context) {
        val am = appContext.getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
        val memInfo = ActivityManager.MemoryInfo()
        am?.getMemoryInfo(memInfo)
        val totalBytes = memInfo.totalMem
        maxLiveSessions = when (totalBytes) {
            in 1L..4_600_000_000L -> 3
            in 1L..6_600_000_000L -> 5
            else -> 8
        }
    }

    fun onTrimMemory(level: Int) {
        val appContext = appContextRef ?: return
        when {
            level >= ComponentCallbacks2.TRIM_MEMORY_BACKGROUND -> {
                val keepId = activeTab?.id
                hibernateTabsExcept(
                    appContext,
                    keepTabIds = if (keepId != null) setOf(keepId) else emptySet()
                )
            }
            level >= ComponentCallbacks2.TRIM_MEMORY_RUNNING_LOW -> {
                val keepIds = getMostRecentTabIds(limit = 2)
                hibernateTabsExcept(appContext, keepTabIds = keepIds)
            }
        }
    }

    private fun getMostRecentTabIds(limit: Int): Set<String> {
        val result = linkedSetOf<String>()
        activeTab?.id?.let { result.add(it) }
        tabs.sortedByDescending { tabLastAccessed[it.id] ?: 0L }
            .forEach { tab ->
                if (result.size < limit) result.add(tab.id)
            }
        return result
    }

    private fun evictExcessSessionsIfNeeded(appContext: Context, keepTabId: String) {
        if (sessions.size < maxLiveSessions) return
        val keepIds = getMostRecentTabIds(limit = (maxLiveSessions - 1).coerceAtLeast(1)).toMutableSet()
        keepIds.add(keepTabId)
        hibernateTabsExcept(appContext, keepTabIds = keepIds)
    }

    private fun hibernateTabsExcept(appContext: Context, keepTabIds: Set<String>) {
        val toHibernate = sessions.keys.filter { it !in keepTabIds }
        if (toHibernate.isEmpty()) return

        toHibernate.forEach { id ->
            val session = sessions.remove(id)
            if (session != null && session.isOpen) {
                runCatching {
                    session.setActive(false)
                    session.close()
                }
            }
        }
        persistTabs(appContext)
    }

    private fun ensureSessionForTab(
        appContext: Context,
        tab: BrowserTab,
        loadIfNoState: Boolean
    ): GeckoSession {
        sessions[tab.id]?.takeIf { it.isOpen }?.let { existing ->
            existing.setActive(true)
            existing.setPriorityHint(GeckoSession.PRIORITY_HIGH)
            return existing
        }

        evictExcessSessionsIfNeeded(appContext, keepTabId = tab.id)

        val session = createSessionForTab(
            appContext = appContext,
            tabId = tab.id,
            openImmediately = true,
            isPrivate = tab.isPrivate
        )
        sessions[tab.id] = session
        session.setActive(true)
        session.setPriorityHint(GeckoSession.PRIORITY_HIGH)

        val rawState = sessionStates[tab.id]
        val restoredState = rawState?.let {
            runCatching { GeckoSession.SessionState.fromString(it) }.getOrNull()
        }

        if (restoredState != null) {
            session.restoreState(restoredState)
        } else if (loadIfNoState && tab.url.isNotBlank()) {
            session.loadUri(tab.url)
        }
        return session
    }

    private fun configureRuntimeDelegates(appContext: Context) {
        val runtime = GeckoRuntimeHolder.get(appContext)
        runtime.settings.loginAutofillEnabled = true
        setTrackingProtection(appContext, strictTrackingProtection)

        runtime.webExtensionController.promptDelegate =
            ExtensionSecurity.createPromptDelegate { pending ->
                pendingExtensionInstall?.deny()
                pendingExtensionInstall = pending
            }

        runtime.autocompleteStorageDelegate =
            object : Autocomplete.StorageDelegate {
                override fun onLoginFetch(domain: String): GeckoResult<Array<Autocomplete.LoginEntry>> {
                    val targetHost = extractNormalizedHost(domain)
                    val matches = savedPasswords
                        .filter { item ->
                            val itemHost = extractNormalizedHost(item.origin)
                            targetHost.isNotEmpty() &&
                                    (itemHost == targetHost ||
                                            itemHost.endsWith(".$targetHost") ||
                                            targetHost.endsWith(".$itemHost"))
                        }
                        .map { it.toGeckoLoginEntry() }
                        .toTypedArray()
                    return GeckoResult.fromValue(matches)
                }

                override fun onLoginFetch(): GeckoResult<Array<Autocomplete.LoginEntry>> {
                    val all = savedPasswords.map { it.toGeckoLoginEntry() }.toTypedArray()
                    return GeckoResult.fromValue(all)
                }

                override fun onLoginSave(login: Autocomplete.LoginEntry) {
                    val normalizedOrigin = normalizeOrigin(login.origin)
                    if (normalizedOrigin.isBlank() || login.password.isBlank()) return

                    val existingIdx = savedPasswords.indexOfFirst {
                        extractNormalizedHost(it.origin) == extractNormalizedHost(normalizedOrigin) &&
                                it.username == login.username
                    }
                    if (existingIdx != -1) {
                        savedPasswords[existingIdx] = savedPasswords[existingIdx].copy(
                            origin = normalizedOrigin,
                            password = login.password
                        )
                    } else {
                        savedPasswords.add(
                            0,
                            SavedPasswordItem(
                                id = login.guid ?: UUID.randomUUID().toString(),
                                origin = normalizedOrigin,
                                username = login.username,
                                password = login.password
                            )
                        )
                    }
                    persistPasswords(appContext)
                }
            }
    }

    fun dismissExtensionInstall() {
        pendingExtensionInstall = null
    }

    fun openPageActions() {
        closeAllOverlays()
        isDesktopMode = activeSession?.settings?.userAgentMode ==
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        isPageActionsOpen = true
    }

    fun closePageActions() {
        isPageActionsOpen = false
    }

    fun toggleDesktopMode() {
        val session = activeSession ?: return
        val nextDesktop = !isDesktopMode
        isDesktopMode = nextDesktop
        session.settings.userAgentMode = if (nextDesktop) {
            GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        } else {
            GeckoSessionSettings.USER_AGENT_MODE_MOBILE
        }
        session.reload()
        isPageActionsOpen = false
    }

    fun openFindInPage() {
        closeAllOverlays()
        findQuery = ""
        isFindInPageOpen = true
    }

    fun updateFindQuery(query: String) {
        findQuery = query
        val session = activeSession ?: return
        if (query.isBlank()) {
            session.finder.clear()
        } else {
            session.finder.find(query, 0)
        }
    }

    fun findNext(backwards: Boolean = false) {
        val session = activeSession ?: return
        if (findQuery.isBlank()) return
        val flags = if (backwards) GeckoSession.FINDER_FIND_BACKWARDS else 0
        session.finder.find(findQuery, flags)
    }

    fun closeFindInPage() {
        activeSession?.finder?.clear()
        isFindInPageOpen = false
        findQuery = ""
    }

    fun exitFullscreen() {
        activeSession?.exitFullScreen()
        isFullscreen = false
    }

    fun openSiteAutofill() {
        closeAllOverlays()
        isSiteAutofillOpen = true
    }

    fun closeSiteAutofill() {
        isSiteAutofillOpen = false
    }

    fun getPasswordsForUrl(url: String): List<SavedPasswordItem> {
        val targetHost = extractNormalizedHost(url)
        if (targetHost.isEmpty()) return emptyList()
        return savedPasswords.filter { item ->
            val itemHost = extractNormalizedHost(item.origin)
            itemHost == targetHost ||
                    itemHost.endsWith(".$targetHost") ||
                    targetHost.endsWith(".$itemHost")
        }
    }

    fun confirmLoginSelect(option: Autocomplete.LoginSelectOption) {
        val pending = pendingLoginSelect ?: return
        pendingLoginSelect = null
        pending.result.complete(pending.prompt.confirm(option))
    }

    fun dismissLoginSelect() {
        val pending = pendingLoginSelect ?: return
        pendingLoginSelect = null
        pending.result.complete(pending.prompt.dismiss())
    }

    fun confirmLoginSave() {
        val pending = pendingLoginSave ?: return
        pendingLoginSave = null
        pending.result.complete(pending.prompt.confirm(pending.option))
    }

    fun dismissLoginSave() {
        val pending = pendingLoginSave ?: return
        pendingLoginSave = null
        pending.result.complete(pending.prompt.dismiss())
    }

    fun resolveFilePrompt(context: Context, uris: List<Uri>) {
        val pending = pendingFilePrompt ?: return
        pendingFilePrompt = null

        if (uris.isEmpty()) {
            pending.result.complete(pending.prompt.dismiss())
            return
        }

        val appContext = context.applicationContext
        viewModelScope.launch(Dispatchers.IO) {
            val stagedUris = stageUrisToCache(appContext, uris)
            val response = runCatching {
                when {
                    stagedUris.isEmpty() -> pending.prompt.dismiss()
                    pending.prompt.type == GeckoSession.PromptDelegate.FilePrompt.Type.MULTIPLE ->
                        pending.prompt.confirm(appContext, stagedUris.toTypedArray())
                    else ->
                        pending.prompt.confirm(appContext, stagedUris.first())
                }
            }.getOrElse {
                pending.prompt.dismiss()
            }

            withContext(Dispatchers.Main) {
                if (stagedUris.isEmpty()) {
                    Toast.makeText(appContext, "Could not read selected file", Toast.LENGTH_SHORT).show()
                }
                pending.result.complete(response)
            }
        }
    }

    private fun stageUrisToCache(appContext: Context, uris: List<Uri>): List<Uri> {
        val stagingRoot = File(appContext.cacheDir, "upload_staging").apply {
            deleteRecursively()
            mkdirs()
        }

        return uris.mapIndexedNotNull { index, uri ->
            runCatching {
                val resolver = appContext.contentResolver
                val queriedName = resolver.query(
                    uri,
                    arrayOf(OpenableColumns.DISPLAY_NAME),
                    null,
                    null,
                    null
                )?.use { cursor ->
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx != -1 && cursor.moveToFirst()) cursor.getString(nameIdx) else null
                }

                val fallbackExt = resolver.getType(uri)?.let { mime ->
                    MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                }?.takeIf { it.isNotBlank() }?.let { ".$it" }.orEmpty()

                val rawName = queriedName?.takeIf { it.isNotBlank() }
                    ?: "upload_${System.currentTimeMillis()}_$index$fallbackExt"
                val safeName = rawName.replace(Regex("[^a-zA-Z0-9._-]"), "_")

                val itemDir = File(stagingRoot, "${System.currentTimeMillis()}_$index").apply {
                    mkdirs()
                }
                val targetFile = File(itemDir, safeName)

                resolver.openInputStream(uri)?.use { input ->
                    targetFile.outputStream().use { output ->
                        input.copyTo(output)
                    }
                } ?: return@runCatching null

                if (targetFile.exists()) Uri.fromFile(targetFile) else null
            }.getOrNull()
        }
    }

    fun resolveAndroidPermissions(granted: Boolean) {
        val pending = pendingAndroidPermissions ?: return
        pendingAndroidPermissions = null
        if (granted) {
            pending.callback.grant()
        } else {
            pending.callback.reject()
        }
    }

    fun resolveContentPermission(allow: Boolean) {
        val pending = pendingContentPermission ?: return
        pendingContentPermission = null
        val decision = if (allow) {
            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
        } else {
            GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
        }
        sitePermissions[pending.permissionKey] = decision
        appContextRef?.let { persistSitePermissions(it) }
        pending.result.complete(decision)
    }

    fun dismissContextMenu() {
        pendingContextMenu = null
    }

    fun openExtensions(context: Context) {
        closeAllOverlays()
        isExtensionsOpen = true
        refreshExtensions(context.applicationContext)
    }

    fun closeExtensions() {
        isExtensionsOpen = false
    }

    fun refreshExtensions(context: Context) {
        val controller = GeckoRuntimeHolder.get(context.applicationContext).webExtensionController
        controller.list().accept(
            { list ->
                installedExtensions.clear()
                list.orEmpty()
                    .filter { !it.isBuiltIn }
                    .forEach { ext ->
                        installedExtensions.add(
                            InstalledExtensionItem(
                                id = ext.id,
                                name = ext.metaData.name.orEmpty().ifBlank { ext.id },
                                version = ext.metaData.version.orEmpty().ifBlank { "1.0" },
                                enabled = ext.metaData.enabled,
                                extension = ext
                            )
                        )
                    }
            },
            { /* ignore list errors */ }
        )
    }

    fun installExtensionFromUrl(
        context: Context,
        rawUrl: String,
        onResult: (Boolean, String) -> Unit
    ) {
        val trimmed = rawUrl.trim()
        if (!trimmed.startsWith("https://") && !trimmed.startsWith("http://")) {
            onResult(false, "Enter a valid https:// .xpi link")
            return
        }
        val appContext = context.applicationContext
        val controller = GeckoRuntimeHolder.get(appContext).webExtensionController
        controller.install(trimmed, WebExtensionController.INSTALLATION_METHOD_MANAGER).accept(
            { ext ->
                refreshExtensions(appContext)
                onResult(true, "Installed ${ext?.metaData?.name ?: "extension"}")
            },
            { err ->
                onResult(false, err?.message ?: "Failed to install extension")
            }
        )
    }

    fun installExtensionFromFileUri(
        context: Context,
        uri: Uri,
        onResult: (Boolean, String) -> Unit
    ) {
        val appContext = context.applicationContext
        val cachedFile = runCatching {
            val extDir = File(appContext.cacheDir, "xpi_imports").apply { mkdirs() }
            val outFile = File(extDir, "ext_${System.currentTimeMillis()}.xpi")
            appContext.contentResolver.openInputStream(uri)?.use { input ->
                outFile.outputStream().use { output -> input.copyTo(output) }
            } ?: error("Cannot read selected file")
            outFile
        }.getOrElse { ex ->
            onResult(false, ex.message ?: "Could not read .xpi file")
            return
        }

        val fileUri = Uri.fromFile(cachedFile).toString()
        val controller = GeckoRuntimeHolder.get(appContext).webExtensionController
        controller.install(fileUri, WebExtensionController.INSTALLATION_METHOD_FROM_FILE).accept(
            { ext ->
                cachedFile.delete()
                refreshExtensions(appContext)
                onResult(true, "Installed ${ext?.metaData?.name ?: "extension"}")
            },
            { err ->
                cachedFile.delete()
                onResult(false, err?.message ?: "Extension must be a signed Firefox .xpi")
            }
        )
    }

    fun toggleExtension(context: Context, item: InstalledExtensionItem) {
        val appContext = context.applicationContext
        val controller = GeckoRuntimeHolder.get(appContext).webExtensionController
        val action = if (item.enabled) {
            controller.disable(item.extension, WebExtensionController.EnableSource.USER)
        } else {
            controller.enable(item.extension, WebExtensionController.EnableSource.USER)
        }
        action.accept(
            { refreshExtensions(appContext) },
            { refreshExtensions(appContext) }
        )
    }

    fun uninstallExtension(context: Context, item: InstalledExtensionItem) {
        val appContext = context.applicationContext
        val controller = GeckoRuntimeHolder.get(appContext).webExtensionController
        controller.uninstall(item.extension).accept(
            { refreshExtensions(appContext) },
            { refreshExtensions(appContext) }
        )
    }

    fun openPasswords() {
        closeAllOverlays()
        isPasswordsOpen = true
    }

    fun closePasswords() {
        isPasswordsOpen = false
    }

    fun deletePassword(context: Context, id: String) {
        if (savedPasswords.removeAll { it.id == id }) {
            persistPasswords(context.applicationContext)
        }
    }

    fun clearPasswords(context: Context) {
        savedPasswords.clear()
        persistPasswords(context.applicationContext)
    }

    fun importPasswordsFromUri(context: Context, uri: Uri): Int {
        val appContext = context.applicationContext
        val rawText = runCatching {
            appContext.contentResolver.openInputStream(uri)?.bufferedReader()?.use { it.readText() }
        }.getOrNull()?.trim().orEmpty()

        if (rawText.isEmpty()) return 0

        val parsed = if (rawText.startsWith("{") || rawText.startsWith("[")) {
            parsePasswordsJson(rawText)
        } else {
            parsePasswordsCsv(rawText)
        }

        var addedCount = 0
        parsed.forEach { incoming ->
            val exists = savedPasswords.any {
                extractNormalizedHost(it.origin) == extractNormalizedHost(incoming.origin) &&
                        it.username == incoming.username &&
                        it.password == incoming.password
            }
            if (!exists) {
                savedPasswords.add(0, incoming)
                addedCount++
            }
        }

        if (addedCount > 0) {
            persistPasswords(appContext)
        }
        return addedCount
    }

    private fun parsePasswordsJson(raw: String): List<SavedPasswordItem> {
        val results = mutableListOf<SavedPasswordItem>()
        runCatching {
            val array = if (raw.startsWith("[")) {
                JSONArray(raw)
            } else {
                val root = JSONObject(raw)
                root.optJSONArray("items")
                    ?: root.optJSONArray("logins")
                    ?: root.optJSONArray("passwords")
                    ?: JSONArray()
            }

            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val loginObj = obj.optJSONObject("login")
                if (loginObj != null) {
                    val username = loginObj.optString("username")
                    val password = loginObj.optString("password")
                    val uris = loginObj.optJSONArray("uris")
                    val firstUri = uris?.optJSONObject(0)?.optString("uri").orEmpty()
                    val origin = normalizeOrigin(firstUri)
                    if (origin.isNotBlank() && password.isNotBlank()) {
                        results.add(
                            SavedPasswordItem(
                                origin = origin,
                                username = username,
                                password = password
                            )
                        )
                    }
                } else {
                    val rawUrl = obj.optString("origin")
                        .ifBlank { obj.optString("url") }
                        .ifBlank { obj.optString("hostname") }
                        .ifBlank { obj.optString("uri") }
                    val username = obj.optString("username")
                        .ifBlank { obj.optString("email") }
                        .ifBlank { obj.optString("user") }
                    val password = obj.optString("password")
                        .ifBlank { obj.optString("pass") }
                    val origin = normalizeOrigin(rawUrl)
                    if (origin.isNotBlank() && password.isNotBlank()) {
                        results.add(
                            SavedPasswordItem(
                                origin = origin,
                                username = username,
                                password = password
                            )
                        )
                    }
                }
            }
        }
        return results
    }

    private fun parsePasswordsCsv(raw: String): List<SavedPasswordItem> {
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        if (lines.size < 2) return emptyList()

        val headers = splitCsvLine(lines.first()).map { it.trim().lowercase() }
        val urlIdx = headers.indexOfFirst {
            it in listOf("url", "origin", "hostname", "login_uri", "website", "uri")
        }
        val userIdx = headers.indexOfFirst {
            it in listOf("username", "login_username", "user", "email", "login")
        }
        val passIdx = headers.indexOfFirst {
            it in listOf("password", "login_password", "pass")
        }

        if (urlIdx == -1 || passIdx == -1) return emptyList()

        val results = mutableListOf<SavedPasswordItem>()
        for (i in 1 until lines.size) {
            val cols = splitCsvLine(lines[i])
            val rawUrl = cols.getOrNull(urlIdx).orEmpty().trim()
            val username = if (userIdx != -1) cols.getOrNull(userIdx).orEmpty().trim() else ""
            val password = cols.getOrNull(passIdx).orEmpty().trim()
            val origin = normalizeOrigin(rawUrl)
            if (origin.isNotBlank() && password.isNotBlank()) {
                results.add(
                    SavedPasswordItem(
                        origin = origin,
                        username = username,
                        password = password
                    )
                )
            }
        }
        return results
    }

    private fun splitCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val current = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when (c) {
                '"' -> {
                    if (inQuotes && i + 1 < line.length && line[i + 1] == '"') {
                        current.append('"')
                        i++
                    } else {
                        inQuotes = !inQuotes
                    }
                }
                ',' -> {
                    if (!inQuotes) {
                        result.add(current.toString())
                        current.clear()
                    } else {
                        current.append(c)
                    }
                }
                else -> current.append(c)
            }
            i++
        }
        result.add(current.toString())
        return result
    }

    private fun SavedPasswordItem.toGeckoLoginEntry(): Autocomplete.LoginEntry {
        return Autocomplete.LoginEntry.Builder()
            .guid(id)
            .origin(normalizeOrigin(origin))
            .username(username)
            .password(password)
            .build()
    }

    private fun normalizeOrigin(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isEmpty()) return ""
        val withScheme = if (trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            trimmed
        } else {
            "https://$trimmed"
        }
        return runCatching {
            val uri = withScheme.toUri()
            val scheme = uri.scheme ?: "https"
            val host = uri.host ?: return@runCatching withScheme
            val port = if (uri.port != -1) ":${uri.port}" else ""
            "$scheme://$host$port"
        }.getOrDefault(withScheme)
    }

    private fun extractNormalizedHost(raw: String): String {
        val normalized = normalizeOrigin(raw)
        return runCatching {
            normalized.toUri().host?.lowercase()?.removePrefix("www.") ?: ""
        }.getOrDefault("")
    }

    private fun persistPasswords(appContext: Context) {
        val array = JSONArray()
        savedPasswords.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("origin", item.origin)
                    put("username", item.username)
                    put("password", item.password)
                }
            )
        }
        val encryptedPayload = PasswordVaultCrypto.encrypt(array.toString())
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_PASSWORDS_JSON, encryptedPayload)
            }
    }

    private fun closeAllOverlays() {
        isSearchOpen = false
        isTabSwitcherOpen = false
        isSettingsOpen = false
        isHistoryOpen = false
        isDownloadsOpen = false
        isExtensionsOpen = false
        isPasswordsOpen = false
        isSiteAutofillOpen = false
        isPageActionsOpen = false
        pendingContextMenu = null
    }

    fun openNewTabSearch() {
        closeAllOverlays()
        searchMode = SearchMode.NEW_TAB
        searchQuery = ""
        isSearchOpen = true
    }

    fun openEditUrlSearch() {
        closeAllOverlays()
        searchMode = SearchMode.EDIT_ACTIVE_TAB
        searchQuery = activeTab?.url.orEmpty()
        isSearchOpen = true
    }

    fun toggleIncognitoMode() {
        isIncognitoMode = !isIncognitoMode
    }

    fun updateTabAutoCloseRule(rule: TabAutoCloseRule) {
        tabAutoCloseRule = rule
        if (rule == TabAutoCloseRule.EVERY_WEEK) {
            lastWeeklySweepTimestamp = System.currentTimeMillis()
        }
        appContextRef?.let { persistSettings(it) }
        runScheduledTabCleanup()
    }

    fun runScheduledTabCleanup(nowMillis: Long = System.currentTimeMillis()) {
        if (tabAutoCloseRule == TabAutoCloseRule.OFF || tabs.isEmpty()) return

        val dayMillis = 24L * 60L * 60L * 1000L
        val weekMillis = 7L * dayMillis
        val monthMillis = 30L * dayMillis

        if (tabAutoCloseRule == TabAutoCloseRule.EVERY_WEEK) {
            if (nowMillis - lastWeeklySweepTimestamp >= weekMillis) {
                lastWeeklySweepTimestamp = nowMillis
                closeAllTabs()
            }
            return
        }

        val maxAgeMillis = when (tabAutoCloseRule) {
            TabAutoCloseRule.ONE_DAY -> dayMillis
            TabAutoCloseRule.ONE_WEEK -> weekMillis
            TabAutoCloseRule.ONE_MONTH -> monthMillis
            else -> return
        }

        val currentActiveId = activeTab?.id
        val expiredIndices = tabs.indices.filter { idx ->
            val tab = tabs[idx]
            if (tab.id == currentActiveId) return@filter false
            val lastUsed = tabLastAccessed[tab.id] ?: nowMillis
            (nowMillis - lastUsed) >= maxAgeMillis
        }

        for (idx in expiredIndices.asReversed()) {
            closeTab(idx)
        }
    }

    fun closeSearch() {
        isSearchOpen = false
        searchQuery = ""
    }

    fun openTabSwitcher() {
        closeAllOverlays()
        isTabSwitcherOpen = true
    }

    fun closeTabSwitcher() {
        isTabSwitcherOpen = false
    }

    fun openSettings() {
        closeAllOverlays()
        isSettingsOpen = true
    }

    fun closeSettings() {
        isSettingsOpen = false
    }

    fun openHistory() {
        closeAllOverlays()
        isHistoryOpen = true
    }

    fun closeHistory() {
        isHistoryOpen = false
    }

    fun openHistoryItem(context: Context, item: HistoryItem) {
        isHistoryOpen = false
        openExternalUrl(context, item.url)
    }

    fun deleteHistoryItem(context: Context, itemId: String) {
        val removed = history.removeAll { it.id == itemId }
        if (removed) {
            persistHistory(context.applicationContext)
        }
    }

    fun clearHistory(context: Context) {
        history.clear()
        persistHistory(context.applicationContext)
    }

    fun openDownloads() {
        closeAllOverlays()
        isDownloadsOpen = true
    }

    fun closeDownloads() {
        isDownloadsOpen = false
    }

    fun deleteDownload(context: Context, item: DownloadItem) {
        if (downloads.removeAll { it.id == item.id }) {
            persistDownloads(context.applicationContext)
        }
    }

    fun clearDownloads(context: Context) {
        downloads.clear()
        persistDownloads(context.applicationContext)
    }

    private fun persistDownloads(appContext: Context) {
        val array = JSONArray()
        downloads.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("fileName", item.fileName)
                    put("sourceUrl", item.sourceUrl)
                    item.contentUri?.let { put("contentUri", it) }
                    item.mimeType?.let { put("mimeType", it) }
                    put("downloadedAt", item.downloadedAt)
                }
            )
        }
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_DOWNLOADS_JSON, array.toString())
            }
    }

    fun goToHome() {
        activeTab?.id?.let { tabLastAccessed[it] = System.currentTimeMillis() }
        activeSession?.takeIf { it.isOpen }?.apply {
            setPriorityHint(GeckoSession.PRIORITY_DEFAULT)
            setActive(false)
        }
        activeTabIndex = -1
        isDesktopMode = false
        isPageAtTop = true
        isRefreshing = false
        closeFindInPage()
        closeAllOverlays()
        appContextRef?.let { persistTabs(it) }
    }

    fun updateSearchQuery(query: String) {
        searchQuery = query
    }

    fun openExternalUrl(context: Context, url: String) {
        val trimmed = url.trim()
        if (trimmed.isEmpty()) return

        val finalUrl = formatInputToUrl(trimmed)
        val appContext = context.applicationContext
        appContextRef = appContext
        val privateTab = isIncognitoMode
        val newTab = BrowserTab(url = finalUrl, isPrivate = privateTab)

        activeTab?.id?.let { tabLastAccessed[it] = System.currentTimeMillis() }
        activeSession?.takeIf { it.isOpen }?.apply {
            setPriorityHint(GeckoSession.PRIORITY_DEFAULT)
            setActive(false)
        }

        evictExcessSessionsIfNeeded(appContext, keepTabId = newTab.id)
        val newSession = createSessionForTab(
            appContext = appContext,
            tabId = newTab.id,
            openImmediately = true,
            isPrivate = privateTab
        )
        newSession.setPriorityHint(GeckoSession.PRIORITY_HIGH)

        sessions[newTab.id] = newSession
        tabLastAccessed[newTab.id] = System.currentTimeMillis()
        tabs.add(newTab)
        activeTabIndex = tabs.lastIndex
        isDesktopMode = false
        isPageAtTop = true
        isRefreshing = false

        newSession.loadUri(finalUrl)
        closeFindInPage()
        closeAllOverlays()
        persistTabs(appContext)
    }

    fun submitSearchOrUrl(context: Context, rawInput: String) {
        val trimmed = rawInput.trim()
        if (trimmed.isEmpty()) return

        val finalUrl = formatInputToUrl(trimmed)
        val currentSession = activeSession

        if (searchMode == SearchMode.EDIT_ACTIVE_TAB && currentSession != null) {
            activeTab?.id?.let { tabLastAccessed[it] = System.currentTimeMillis() }
            currentSession.loadUri(finalUrl)
            closeSearch()
            return
        }

        openExternalUrl(context, finalUrl)
    }

    fun selectTab(index: Int) {
        if (index !in tabs.indices) return
        val appContext = appContextRef ?: return
        val now = System.currentTimeMillis()
        activeTab?.id?.let { tabLastAccessed[it] = now }

        if (index == activeTabIndex) {
            val tab = tabs[index]
            tabLastAccessed[tab.id] = now
            ensureSessionForTab(appContext, tab, loadIfNoState = true)
            isTabSwitcherOpen = false
            return
        }

        activeSession?.takeIf { it.isOpen }?.apply {
            setPriorityHint(GeckoSession.PRIORITY_DEFAULT)
            setActive(false)
        }

        activeTabIndex = index
        val targetTab = tabs[index]
        tabLastAccessed[targetTab.id] = now
        val targetSession = ensureSessionForTab(appContext, targetTab, loadIfNoState = true)
        isDesktopMode = targetSession.settings.userAgentMode ==
                GeckoSessionSettings.USER_AGENT_MODE_DESKTOP
        isPageAtTop = true
        isRefreshing = false
        closeFindInPage()
        isTabSwitcherOpen = false
        persistTabs(appContext)
    }

    fun closeTab(index: Int) {
        if (index !in tabs.indices) return
        val removed = tabs.removeAt(index)
        tabLastAccessed.remove(removed.id)
        sessionStates.remove(removed.id)
        sessions.remove(removed.id)?.close()

        activeTabIndex = when {
            tabs.isEmpty() -> {
                isTabSwitcherOpen = false
                -1
            }
            index < activeTabIndex -> activeTabIndex - 1
            index == activeTabIndex -> (activeTabIndex - 1).coerceAtLeast(0)
            else -> activeTabIndex
        }

        val appContext = appContextRef
        activeTab?.let { tab ->
            tabLastAccessed[tab.id] = System.currentTimeMillis()
            if (appContext != null) {
                ensureSessionForTab(appContext, tab, loadIfNoState = true)
            }
        }
        closeFindInPage()
        if (appContext != null) persistTabs(appContext)
    }

    fun closeAllTabs() {
        sessions.values.forEach { it.close() }
        sessions.clear()
        sessionStates.clear()
        tabLastAccessed.clear()
        tabs.clear()
        activeTabIndex = -1
        isDesktopMode = false
        closeFindInPage()
        isTabSwitcherOpen = false
        appContextRef?.let { persistTabs(it) }
    }

    fun goBackInActiveTab() {
        activeSession?.goBack()
    }

    fun reloadActiveTab() {
        val session = activeSession
        if (session != null) {
            isRefreshing = true
            session.reload()
        }
        closeAllOverlays()
    }

    fun setSearchEngine(engine: SearchEngine) {
        selectedEngine = engine
        appContextRef?.let { persistSettings(it) }
    }

    @JvmName("applyThemePalette")
    fun setThemePalette(palette: ClarityThemePalette) {
        themePalette = palette
        appContextRef?.let { persistSettings(it) }
    }

    @JvmName("applyNavigationStyle")
    fun setNavigationStyle(style: NavigationStyleOption) {
        navigationStyle = style
        appContextRef?.let { persistSettings(it) }
    }

    @JvmName("applyUseMaterialYou")
    fun setUseMaterialYou(enabled: Boolean) {
        useMaterialYou = enabled
        appContextRef?.let { persistSettings(it) }
    }

    fun setCustomAccent(argb: Int) {
        customAccentArgb = argb
        appContextRef?.let { persistSettings(it) }
    }

    fun setTrackingProtection(context: Context, strict: Boolean) {
        strictTrackingProtection = strict
        val appContext = context.applicationContext
        GeckoRuntimeHolder.get(appContext).settings.contentBlocking.apply {
            setAntiTracking(
                if (strict) ContentBlocking.AntiTracking.STRICT
                else ContentBlocking.AntiTracking.DEFAULT
            )
            setCookieBehavior(
                ContentBlocking.CookieBehavior.ACCEPT_FIRST_PARTY_AND_ISOLATE_OTHERS
            )
            setStrictSocialTrackingProtection(strict)
        }
        persistSettings(appContext)
    }

    fun clearBrowsingData(context: Context) {
        val appContext = context.applicationContext
        val runtime = GeckoRuntimeHolder.get(appContext)
        runtime.storageController.clearData(StorageController.ClearFlags.ALL)
        sitePermissions.clear()
        persistSitePermissions(appContext)
        clearHistory(appContext)
    }

    private fun persistSettings(appContext: Context) {
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_SEARCH_ENGINE, selectedEngine.name)
                putBoolean(KEY_STRICT_TP, strictTrackingProtection)
                putString(KEY_AUTO_CLOSE_RULE, tabAutoCloseRule.name)
                putString(KEY_THEME_PALETTE, themePalette.name)
                putString(KEY_NAVIGATION_STYLE, navigationStyle.name)
                putBoolean(KEY_USE_MATERIAL_YOU, useMaterialYou)
                putInt(KEY_CUSTOM_ACCENT_ARGB, customAccentArgb)
            }
    }

    private fun persistSitePermissions(appContext: Context) {
        val obj = JSONObject()
        sitePermissions.forEach { (k, v) -> obj.put(k, v) }
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_SITE_PERMS_JSON, obj.toString())
            }
    }

    private fun persistTabs(appContext: Context) {
        val array = JSONArray()
        var persistedIndex = -1
        var currentPersistedPos = 0

        tabs.forEachIndexed { idx, tab ->
            if (!tab.isPrivate) {
                if (idx == activeTabIndex) {
                    persistedIndex = currentPersistedPos
                }
                array.put(
                    JSONObject().apply {
                        put("id", tab.id)
                        put("url", tab.url)
                        put("title", tab.title)
                        put("lastAccessed", tabLastAccessed[tab.id] ?: System.currentTimeMillis())
                        sessionStates[tab.id]?.let { put("sessionState", it) }
                    }
                )
                currentPersistedPos++
            }
        }

        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_TABS_JSON, array.toString())
                putInt(KEY_ACTIVE_TAB_INDEX, persistedIndex)
            }
    }

    private fun recordHistoryVisit(appContext: Context, url: String) {
        if (!url.startsWith("http://") && !url.startsWith("https://")) return

        val now = System.currentTimeMillis()
        val latest = history.firstOrNull()
        if (latest != null && latest.url == url) {
            history[0] = latest.copy(visitedAt = now)
        } else {
            history.add(0, HistoryItem(url = url, title = "", visitedAt = now))
            if (history.size > MAX_HISTORY_ITEMS) {
                history.removeAt(history.lastIndex)
            }
        }
        persistHistory(appContext)
    }

    private fun updateLatestHistoryTitle(appContext: Context, url: String, title: String) {
        val idx = history.indexOfFirst { it.url == url }
        if (idx != -1 && history[idx].title != title) {
            history[idx] = history[idx].copy(title = title)
            persistHistory(appContext)
        }
    }

    private fun persistHistory(appContext: Context) {
        val array = JSONArray()
        history.forEach { item ->
            array.put(
                JSONObject().apply {
                    put("id", item.id)
                    put("url", item.url)
                    put("title", item.title)
                    put("visitedAt", item.visitedAt)
                }
            )
        }
        appContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit {
                putString(KEY_HISTORY_JSON, array.toString())
            }
    }

    private fun handleDownloadResponse(appContext: Context, response: WebResponse) {
        val url = response.uri
        val contentDisposition = response.headers["Content-Disposition"]
            ?: response.headers["content-disposition"]
        val mimeType = response.headers["Content-Type"]
            ?: response.headers["content-type"]
        val cookie = response.headers["Cookie"] ?: response.headers["cookie"]
        val userAgent = response.headers["User-Agent"] ?: response.headers["user-agent"]

        runCatching { response.body?.close() }

        if (url.isBlank()) return

        runCatching {
            val fileName = URLUtil.guessFileName(url, contentDisposition, mimeType)
            val request = DownloadManager.Request(url.toUri()).apply {
                if (!mimeType.isNullOrBlank()) setMimeType(mimeType)
                if (!cookie.isNullOrBlank()) addRequestHeader("Cookie", cookie)
                if (!userAgent.isNullOrBlank()) addRequestHeader("User-Agent", userAgent)
                setTitle(fileName)
                setDescription("Downloading via Clarity")
                setNotificationVisibility(
                    DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED
                )
                setDestinationInExternalPublicDir(Environment.DIRECTORY_DOWNLOADS, fileName)
            }
            val dm = appContext.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            val downloadId = dm.enqueue(request)

            downloads.add(
                0,
                DownloadItem(
                    id = downloadId.toString(),
                    fileName = fileName,
                    sourceUrl = url,
                    contentUri = null,
                    mimeType = mimeType
                )
            )
            persistDownloads(appContext)
            Toast.makeText(appContext, "Downloading $fileName", Toast.LENGTH_SHORT).show()
        }.onFailure {
            Toast.makeText(appContext, "Download failed", Toast.LENGTH_SHORT).show()
        }
    }

    private fun createSessionForTab(
        appContext: Context,
        tabId: String,
        openImmediately: Boolean,
        isPrivate: Boolean = false
    ): GeckoSession {
        val runtime = GeckoRuntimeHolder.get(appContext)
        val sessionSettings = GeckoSessionSettings.Builder()
            .useTrackingProtection(true)
            .usePrivateMode(isPrivate)
            .build()

        return GeckoSession(sessionSettings).apply {
            navigationDelegate = object : GeckoSession.NavigationDelegate {
                override fun onLoadRequest(
                    session: GeckoSession,
                    request: GeckoSession.NavigationDelegate.LoadRequest
                ): GeckoResult<AllowOrDeny>? {
                    val openedInApp = ExternalAppRouter.tryOpenInExternalApp(
                        context = appContext,
                        url = request.uri,
                        isUserGesture = request.hasUserGesture
                    )
                    return if (openedInApp) {
                        GeckoResult.deny()
                    } else {
                        GeckoResult.allow()
                    }
                }

                override fun onLocationChange(
                    session: GeckoSession,
                    url: String?,
                    perms: List<GeckoSession.PermissionDelegate.ContentPermission>,
                    hasUserGesture: Boolean
                ) {
                    if (!url.isNullOrBlank() && url != "about:blank") {
                        tabLastAccessed[tabId] = System.currentTimeMillis()
                        updateTab(tabId) { it.copy(url = url) }
                        if (!isPrivate) {
                            recordHistoryVisit(appContext, url)
                            persistTabs(appContext)
                        }
                    }
                }

                override fun onCanGoBack(session: GeckoSession, canGoBack: Boolean) {
                    updateTab(tabId) { it.copy(canGoBack = canGoBack) }
                }

                override fun onNewSession(
                    session: GeckoSession,
                    uri: String
                ): GeckoResult<GeckoSession> {
                    val newTab = BrowserTab(url = uri, isPrivate = isPrivate)
                    evictExcessSessionsIfNeeded(appContext, keepTabId = newTab.id)
                    val newSession = createSessionForTab(
                        appContext = appContext,
                        tabId = newTab.id,
                        openImmediately = false,
                        isPrivate = isPrivate
                    )
                    newSession.setPriorityHint(GeckoSession.PRIORITY_HIGH)
                    activeTab?.id?.let { tabLastAccessed[it] = System.currentTimeMillis() }
                    activeSession?.takeIf { it.isOpen }?.apply {
                        setPriorityHint(GeckoSession.PRIORITY_DEFAULT)
                        setActive(false)
                    }
                    sessions[newTab.id] = newSession
                    tabLastAccessed[newTab.id] = System.currentTimeMillis()
                    tabs.add(newTab)
                    activeTabIndex = tabs.lastIndex
                    if (!isPrivate) persistTabs(appContext)
                    return GeckoResult.fromValue(newSession)
                }
            }

            contentDelegate = object : GeckoSession.ContentDelegate {
                override fun onTitleChange(session: GeckoSession, title: String?) {
                    if (!title.isNullOrBlank()) {
                        updateTab(tabId) { it.copy(title = title) }
                        if (!isPrivate) {
                            val currentUrl = tabs.firstOrNull { it.id == tabId }?.url
                            if (!currentUrl.isNullOrBlank()) {
                                updateLatestHistoryTitle(appContext, currentUrl, title)
                            }
                            persistTabs(appContext)
                        }
                    }
                }

                override fun onFullScreen(session: GeckoSession, fullScreen: Boolean) {
                    if (activeTab?.id == tabId) {
                        isFullscreen = fullScreen
                    }
                }

                override fun onContextMenu(
                    session: GeckoSession,
                    screenX: Int,
                    screenY: Int,
                    element: GeckoSession.ContentDelegate.ContextElement
                ) {
                    if (activeTab?.id != tabId) return
                    val isImage = element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_IMAGE
                    val isVideo = element.type == GeckoSession.ContentDelegate.ContextElement.TYPE_VIDEO
                    val hasMediaUrl = (isImage || isVideo) && !element.srcUri.isNullOrBlank()
                    val hasLinkUrl = !element.linkUri.isNullOrBlank()
                    if (hasMediaUrl || hasLinkUrl) {
                        pendingContextMenu = PendingContextMenu(
                            srcUri = element.srcUri,
                            linkUri = element.linkUri,
                            title = element.altText?.takeIf { it.isNotBlank() } ?: element.title,
                            isImage = isImage,
                            isVideo = isVideo
                        )
                    }
                }

                override fun onExternalResponse(session: GeckoSession, response: WebResponse) {
                    val uri = response.uri
                    val contentType = response.headers["Content-Type"]
                        ?: response.headers["content-type"]
                    val isXpi = uri.substringBefore("?").endsWith(".xpi", ignoreCase = true) ||
                            contentType?.contains("application/x-xpinstall", ignoreCase = true) == true

                    if (isXpi) {
                        runCatching { response.body?.close() }
                        Toast.makeText(appContext, "Installing extension...", Toast.LENGTH_SHORT).show()
                        installExtensionFromUrl(appContext, uri) { _, message ->
                            Toast.makeText(appContext, message, Toast.LENGTH_SHORT).show()
                        }
                    } else {
                        handleDownloadResponse(appContext, response)
                    }
                }

                override fun onCrash(session: GeckoSession) {
                    sessions.remove(tabId)
                    val tab = tabs.firstOrNull { it.id == tabId } ?: return
                    if (activeTab?.id == tabId) {
                        ensureSessionForTab(appContext, tab, loadIfNoState = true)
                    }
                }

                override fun onKill(session: GeckoSession) {
                    sessions.remove(tabId)
                    val tab = tabs.firstOrNull { it.id == tabId } ?: return
                    if (activeTab?.id == tabId) {
                        ensureSessionForTab(appContext, tab, loadIfNoState = true)
                    }
                }
            }

            progressDelegate = object : GeckoSession.ProgressDelegate {
                override fun onProgressChange(session: GeckoSession, progress: Int) {
                    updateTab(tabId) { it.copy(progress = progress) }
                    if (activeTab?.id == tabId && progress >= 100) {
                        isRefreshing = false
                    }
                }

                override fun onSessionStateChange(
                    session: GeckoSession,
                    sessionState: GeckoSession.SessionState
                ) {
                    if (!isPrivate) {
                        sessionStates[tabId] = sessionState.toString()
                    }
                }
            }

            scrollDelegate = object : GeckoSession.ScrollDelegate {
                override fun onScrollChanged(session: GeckoSession, scrollX: Int, scrollY: Int) {
                    if (activeTab?.id == tabId) {
                        isPageAtTop = scrollY <= 0
                    }
                }
            }

            permissionDelegate = object : GeckoSession.PermissionDelegate {
                override fun onAndroidPermissionsRequest(
                    session: GeckoSession,
                    permissions: Array<out String>?,
                    callback: GeckoSession.PermissionDelegate.Callback
                ) {
                    val list = permissions?.toList().orEmpty()
                    if (list.isEmpty()) {
                        callback.grant()
                        return
                    }
                    pendingAndroidPermissions?.callback?.reject()
                    pendingAndroidPermissions = PendingAndroidPermissions(list, callback)
                }

                override fun onContentPermissionRequest(
                    session: GeckoSession,
                    perm: GeckoSession.PermissionDelegate.ContentPermission
                ): GeckoResult<Int> {
                    val host = extractNormalizedHost(perm.uri)
                    val permType = perm.permission

                    if (permType == GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_INAUDIBLE ||
                        permType == GeckoSession.PermissionDelegate.PERMISSION_PERSISTENT_STORAGE ||
                        permType == GeckoSession.PermissionDelegate.PERMISSION_MEDIA_KEY_SYSTEM_ACCESS
                    ) {
                        return GeckoResult.fromValue(
                            GeckoSession.PermissionDelegate.ContentPermission.VALUE_ALLOW
                        )
                    }

                    val key = "${host}_$permType"
                    sitePermissions[key]?.let { storedDecision ->
                        return GeckoResult.fromValue(storedDecision)
                    }

                    val label = when (permType) {
                        GeckoSession.PermissionDelegate.PERMISSION_GEOLOCATION -> "your location"
                        GeckoSession.PermissionDelegate.PERMISSION_DESKTOP_NOTIFICATION -> "notifications"
                        GeckoSession.PermissionDelegate.PERMISSION_AUTOPLAY_AUDIBLE -> "sound autoplay"
                        else -> "site permissions"
                    }

                    val result = GeckoResult<Int>()
                    pendingContentPermission?.result?.complete(
                        GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
                    )
                    pendingContentPermission = PendingContentPermission(
                        host = host.ifBlank { perm.uri },
                        permissionLabel = label,
                        permissionKey = key,
                        result = result
                    )
                    return result
                }

                override fun onMediaPermissionRequest(
                    session: GeckoSession,
                    uri: String,
                    video: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                    audio: Array<out GeckoSession.PermissionDelegate.MediaSource>?,
                    callback: GeckoSession.PermissionDelegate.MediaCallback
                ) {
                    val selectedVideo = video?.firstOrNull()
                    val selectedAudio = audio?.firstOrNull()
                    if (selectedVideo != null || selectedAudio != null) {
                        callback.grant(selectedVideo, selectedAudio)
                    } else {
                        callback.reject()
                    }
                }
            }

            promptDelegate = object : GeckoSession.PromptDelegate {
                @Suppress("UNCHECKED_CAST")
                override fun onLoginSelect(
                    session: GeckoSession,
                    prompt: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSelectOption>
                ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                    val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                    pendingLoginSelect?.let { prev ->
                        prev.result.complete(prev.prompt.dismiss())
                    }
                    val selectOptions =
                        (prompt.options as Array<Autocomplete.LoginSelectOption>).toList()
                    pendingLoginSelect = PendingLoginSelect(
                        prompt = prompt,
                        options = selectOptions,
                        result = result
                    )
                    return result
                }

                @Suppress("UNCHECKED_CAST")
                override fun onLoginSave(
                    session: GeckoSession,
                    prompt: GeckoSession.PromptDelegate.AutocompleteRequest<Autocomplete.LoginSaveOption>
                ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                    val saveOptions = prompt.options as Array<Autocomplete.LoginSaveOption>
                    val option = saveOptions.firstOrNull()
                        ?: return GeckoResult.fromValue(prompt.dismiss())
                    val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                    pendingLoginSave?.let { prev ->
                        prev.result.complete(prev.prompt.dismiss())
                    }
                    pendingLoginSave = PendingLoginSave(
                        prompt = prompt,
                        option = option,
                        result = result
                    )
                    return result
                }

                override fun onFilePrompt(
                    session: GeckoSession,
                    prompt: GeckoSession.PromptDelegate.FilePrompt
                ): GeckoResult<GeckoSession.PromptDelegate.PromptResponse> {
                    val result = GeckoResult<GeckoSession.PromptDelegate.PromptResponse>()
                    pendingFilePrompt?.let { prev ->
                        prev.result.complete(prev.prompt.dismiss())
                    }
                    pendingFilePrompt = PendingFilePrompt(prompt = prompt, result = result)
                    return result
                }
            }

            if (openImmediately) {
                open(runtime)
            }
        }
    }

    private fun updateTab(tabId: String, transform: (BrowserTab) -> BrowserTab) {
        val idx = tabs.indexOfFirst { it.id == tabId }
        if (idx != -1) {
            tabs[idx] = transform(tabs[idx])
        }
    }

    private fun formatInputToUrl(input: String): String {
        val hasScheme = input.startsWith("http://") || input.startsWith("https://")
        val looksLikeDomain = !input.contains(" ") && input.contains(".")
        return when {
            hasScheme -> input
            looksLikeDomain -> "https://$input"
            else -> selectedEngine.searchUrlTemplate.replace("%s", Uri.encode(input))
        }
    }

    override fun onCleared() {
        dismissLoginSelect()
        dismissLoginSave()
        pendingFilePrompt?.let { it.result.complete(it.prompt.dismiss()) }
        pendingFilePrompt = null
        pendingAndroidPermissions?.callback?.reject()
        pendingAndroidPermissions = null
        pendingContentPermission?.result?.complete(
            GeckoSession.PermissionDelegate.ContentPermission.VALUE_DENY
        )
        pendingContentPermission = null
        pendingExtensionInstall?.deny()
        pendingExtensionInstall = null
        pendingContextMenu = null
        appContextRef?.let { persistTabs(it) }
        sessions.values.forEach { it.close() }
        sessions.clear()
        tabLastAccessed.clear()
    }
}