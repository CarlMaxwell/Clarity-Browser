package com.clarity.browser.util

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.clarity.browser.ui.theme.ClarityType
import org.mozilla.geckoview.GeckoResult
import org.mozilla.geckoview.WebExtension
import org.mozilla.geckoview.WebExtensionController
import java.io.File

@Immutable
data class PendingExtensionInstall(
    val id: String,
    val name: String,
    val version: String,
    val permissions: List<String>,
    val origins: List<String>,
    val dataCollectionPermissions: List<String>,
    private val result: GeckoResult<WebExtension.PermissionPromptResponse>
) {
    fun approve(allowPrivateBrowsing: Boolean, allowDataCollection: Boolean) {
        result.complete(
            WebExtension.PermissionPromptResponse(
                true,
                allowPrivateBrowsing,
                allowDataCollection
            )
        )
    }

    fun deny() {
        result.complete(
            WebExtension.PermissionPromptResponse(false, false, false)
        )
    }
}

object ExtensionSecurity {

    private const val CONFIG_FILE_NAME = "clarity-geckoview-config.yaml"

    /**
     * Writes the GeckoView runtime YAML config that blocks unsigned .xpi installs
     * and ensures Android WebAuthn / FIDO2 is enabled.
     * Pass the returned path into GeckoRuntimeSettings.Builder().configFilePath(...).
     */
    fun ensureGeckoConfigYaml(context: Context): String {
        val file = File(context.filesDir, CONFIG_FILE_NAME)
        val yaml = buildString {
            appendLine("prefs:")
            appendLine("  xpinstall.signatures.required: true")
            appendLine("  security.webauth.webauthn_enable_android_fido2: true")
        }
        val existing = runCatching { if (file.exists()) file.readText() else null }.getOrNull()
        if (existing != yaml) {
            runCatching { file.writeText(yaml) }
        }
        return file.absolutePath
    }

    /**
     * Creates a GeckoView 162 PromptDelegate that surfaces a real user confirmation dialog
     * instead of auto-approving add-on installs.
     */
    fun createPromptDelegate(
        onInstallPrompt: (PendingExtensionInstall) -> Unit
    ): WebExtensionController.PromptDelegate = object : WebExtensionController.PromptDelegate {
        override fun onInstallPromptRequest(
            extension: WebExtension,
            permissions: Array<out String>,
            origins: Array<out String>,
            dataCollectionPermissions: Array<out String>
        ): GeckoResult<WebExtension.PermissionPromptResponse> {
            val result = GeckoResult<WebExtension.PermissionPromptResponse>()
            val meta = extension.metaData
            val pending = PendingExtensionInstall(
                id = extension.id,
                name = meta.name.orEmpty().ifBlank { extension.id },
                version = meta.version.orEmpty(),
                permissions = permissions.filter { it.isNotBlank() }.distinct(),
                origins = origins.filter { it.isNotBlank() }.distinct(),
                dataCollectionPermissions = dataCollectionPermissions
                    .filter { it.isNotBlank() && it != "none" }
                    .distinct(),
                result = result
            )
            onInstallPrompt(pending)
            return result
        }
    }

    internal fun formatPermissionLabel(raw: String): String = when (raw) {
        "<all_urls>", "*://*/*", "http://*/*", "https://*/*" -> "Access your data for all websites"
        "tabs" -> "Access browser tabs"
        "activeTab" -> "Access the current tab when activated"
        "storage", "unlimitedStorage" -> "Store extension data locally"
        "cookies" -> "Read and modify cookies"
        "webRequest", "webRequestBlocking" -> "Inspect and modify network requests"
        "history" -> "Read browsing history"
        "bookmarks" -> "Read and modify bookmarks"
        "downloads" -> "Manage downloads"
        "clipboardRead" -> "Read data from the clipboard"
        "clipboardWrite" -> "Write data to the clipboard"
        "notifications" -> "Display notifications"
        "nativeMessaging" -> "Exchange messages with other apps"
        "privacy" -> "Read and modify privacy settings"
        else -> raw
    }
}

@Composable
fun ExtensionInstallDialog(
    request: PendingExtensionInstall,
    onDismissed: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var allowIncognito by remember(request) { mutableStateOf(false) }
    var allowDataCollection by remember(request) { mutableStateOf(false) }

    val formattedPermissions = remember(request) {
        (request.permissions + request.origins)
            .map { ExtensionSecurity.formatPermissionLabel(it) }
            .distinct()
    }

    Dialog(
        onDismissRequest = {
            request.deny()
            onDismissed()
        }
    ) {
        Surface(
            shape = RoundedCornerShape(28.dp),
            color = colors.surfaceContainerHigh,
            tonalElevation = 6.dp,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp)
            ) {
                Text(
                    text = "install ${request.name.lowercase()}?",
                    style = ClarityType.Title2,
                    color = colors.onSurface
                )
                if (request.version.isNotBlank()) {
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = "version ${request.version}",
                        style = ClarityType.Caption,
                        color = colors.onSurfaceVariant
                    )
                }

                Spacer(Modifier.height(14.dp))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 200.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .verticalScroll(rememberScrollState())
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    if (formattedPermissions.isEmpty()) {
                        Text(
                            text = "This extension does not request additional site permissions.",
                            style = ClarityType.Caption,
                            color = colors.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "requested permissions",
                            style = ClarityType.Caption.copy(fontWeight = FontWeight.SemiBold),
                            color = colors.onSurfaceVariant
                        )
                        formattedPermissions.forEach { perm ->
                            Text(
                                text = "• $perm",
                                style = ClarityType.Caption,
                                color = colors.onSurface
                            )
                        }
                    }
                }

                Spacer(Modifier.height(12.dp))

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .padding(horizontal = 14.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "allow in incognito",
                        style = ClarityType.Body,
                        color = colors.onSurface,
                        modifier = Modifier.weight(1f)
                    )
                    Switch(
                        checked = allowIncognito,
                        onCheckedChange = { allowIncognito = it }
                    )
                }

                if (request.dataCollectionPermissions.isNotEmpty()) {
                    Spacer(Modifier.height(8.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(16.dp))
                            .background(colors.surfaceContainer)
                            .padding(horizontal = 14.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "optional data collection",
                                style = ClarityType.Body,
                                color = colors.onSurface
                            )
                            Text(
                                text = request.dataCollectionPermissions.joinToString(", "),
                                style = ClarityType.Caption,
                                color = colors.onSurfaceVariant
                            )
                        }
                        Spacer(Modifier.width(8.dp))
                        Switch(
                            checked = allowDataCollection,
                            onCheckedChange = { allowDataCollection = it }
                        )
                    }
                }

                Spacer(Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    TextButton(
                        onClick = {
                            request.deny()
                            onDismissed()
                        }
                    ) {
                        Text(
                            text = "cancel",
                            style = ClarityType.Body,
                            color = colors.onSurfaceVariant
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Button(
                        onClick = {
                            request.approve(
                                allowPrivateBrowsing = allowIncognito,
                                allowDataCollection = allowDataCollection
                            )
                            onDismissed()
                        },
                        shape = CircleShape,
                        colors = ButtonDefaults.buttonColors(
                            containerColor = colors.primary,
                            contentColor = colors.onPrimary
                        )
                    ) {
                        Text(
                            text = "install",
                            style = ClarityType.Body.copy(fontWeight = FontWeight.SemiBold)
                        )
                    }
                }
            }
        }
    }
}

