package com.clarity.browser.ui.components

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateContentSize
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.clarity.browser.state.SavedPasswordItem
import com.clarity.browser.ui.theme.ClarityType
import kotlinx.coroutines.launch

private val ALPHABET_LETTERS = ('A'..'Z').toList()
private val BadgeLetterStyle = ClarityType.Heading.copy(fontWeight = FontWeight.Bold)
private val PasswordValueStyle = ClarityType.Caption.copy(fontWeight = FontWeight.Medium)

@Immutable
private data class IndexedPasswordEntry(
    val item: SavedPasswordItem,
    val host: String,
    val hostLower: String,
    val usernameLower: String,
    val badgeLetter: String,
    val initialChar: Char
)

@Composable
fun PasswordsSheet(
    passwords: List<SavedPasswordItem>,
    onImportFile: (Uri) -> Unit,
    onDeletePassword: (String) -> Unit,
    onClearPasswords: () -> Unit,
    onDismiss: () -> Unit,
    predictiveBackEnabled: Boolean = false,
    originMorphEnabled: Boolean = false,
    originBounds: Rect? = null
) {
    FullscreenPageContainer(
        onDismiss = onDismiss,
        predictiveBackEnabled = predictiveBackEnabled,
        originMorphEnabled = originMorphEnabled,
        originBounds = originBounds,
        // Keep the right edge free for the A–Z scrubber when entries exist
        allowRightEdgeSwipe = passwords.isEmpty()
    ) { requestClose ->
        PasswordsSheetContent(
            passwords = passwords,
            onImportFile = onImportFile,
            onDeletePassword = onDeletePassword,
            onClearPasswords = onClearPasswords,
            onBack = requestClose
        )
    }
}

@Composable
internal fun PasswordsSheetContent(
    passwords: List<SavedPasswordItem>,
    onImportFile: (Uri) -> Unit,
    onDeletePassword: (String) -> Unit,
    onClearPasswords: () -> Unit,
    onBack: () -> Unit,
    bottomBarModifier: Modifier = Modifier
) {
    var filterQuery by remember { mutableStateOf("") }
    var expandedId by remember { mutableStateOf<String?>(null) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()
    val statusTopPadding = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val navBottomPadding = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    val filePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportFile(uri)
        }
    }

    // Parse hosts & sort once when passwords change (never re-runs per keystroke)
    val indexedPasswords = remember(passwords) {
        passwords
            .map { item ->
                val host = extractHost(item.origin)
                val initial = host.firstOrNull()?.uppercaseChar() ?: '?'
                IndexedPasswordEntry(
                    item = item,
                    host = host,
                    hostLower = host.lowercase(),
                    usernameLower = item.username.lowercase(),
                    badgeLetter = initial.toString(),
                    initialChar = initial
                )
            }
            .sortedBy { it.hostLower }
    }

    val filtered = remember(indexedPasswords, filterQuery) {
        val q = filterQuery.trim().lowercase()
        if (q.isEmpty()) {
            indexedPasswords
        } else {
            indexedPasswords.filter {
                it.hostLower.contains(q) ||
                        it.usernameLower.contains(q) ||
                        it.item.origin.contains(q, ignoreCase = true)
            }
        }
    }

    // O(1) lookup table for A–Z scrubber jumps
    val letterIndexMap = remember(filtered) {
        buildMap<Char, Int>(26) {
            filtered.forEachIndexed { index, entry ->
                if (entry.initialChar !in this) {
                    put(entry.initialChar, index)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(
                start = SheetDimens.HorizontalPadding,
                end = if (filtered.isNotEmpty()) 26.dp else SheetDimens.HorizontalPadding,
                top = statusTopPadding + 12.dp,
                bottom = 96.dp + navBottomPadding
            )
        ) {
            item(key = "header") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(modifier = Modifier.weight(1f)) {
                        ExpressiveLowerHeader("passwords")
                    }
                    if (passwords.isNotEmpty()) {
                        FilledTonalIconButton(onClick = onClearPasswords) {
                            Icon(
                                imageVector = Icons.Rounded.DeleteSweep,
                                contentDescription = "Clear all passwords"
                            )
                        }
                    }
                }
            }

            if (filtered.isEmpty()) {
                item(key = "empty") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 48.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Key,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f),
                            modifier = Modifier.size(36.dp)
                        )
                        Text(
                            text = if (passwords.isEmpty()) "no saved passwords yet"
                            else "no matching logins",
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            style = ClarityType.Caption
                        )
                    }
                }
            } else {
                val count = filtered.size
                itemsIndexed(
                    items = filtered,
                    key = { _, entry -> entry.item.id },
                    contentType = { _, _ -> "password_row" }
                ) { index, entry ->
                    PasswordRowCard(
                        entry = entry,
                        shape = segmentedItemShape(index, count),
                        expanded = expandedId == entry.item.id,
                        onToggleExpand = {
                            expandedId = if (expandedId == entry.item.id) null else entry.item.id
                        },
                        onDelete = {
                            if (expandedId == entry.item.id) expandedId = null
                            onDeletePassword(entry.item.id)
                        }
                    )
                    if (index < count - 1) {
                        Spacer(Modifier.height(SheetDimens.GroupItemGap))
                    }
                }
            }
        }

        if (filtered.isNotEmpty()) {
            AlphabetIndexScrubber(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .padding(
                        end = 4.dp,
                        top = statusTopPadding + 84.dp,
                        bottom = 84.dp + navBottomPadding
                    ),
                onLetterSelected = { letter ->
                    val targetIndex = letterIndexMap[letter]
                    if (targetIndex != null) {
                        scope.launch { listState.scrollToItem(targetIndex + 1) }
                    }
                }
            )
        }

        FloatingSheetBottomBar(
            searchQuery = filterQuery,
            placeholder = "search password",
            onSearchQueryChange = { filterQuery = it },
            onBack = onBack,
            trailingAction = {
                Box(
                    modifier = Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary)
                        .clickable { filePicker.launch(arrayOf("*/*")) },
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Import CSV or JSON passwords",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(22.dp)
                    )
                }
            },
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .then(bottomBarModifier)
        )
    }
}

@Composable
private fun PasswordRowCard(
    entry: IndexedPasswordEntry,
    shape: Shape,
    expanded: Boolean,
    onToggleExpand: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var revealed by remember(entry.item.id) { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .animateContentSize()
            .clickable(onClick = onToggleExpand)
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(colors.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entry.badgeLetter,
                    color = colors.primary,
                    style = BadgeLetterStyle
                )
            }

            Spacer(Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.host,
                    color = colors.onSurface,
                    style = ClarityType.Heading,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = entry.item.username.ifBlank { "(no username)" },
                    color = colors.onSurfaceVariant,
                    style = ClarityType.Caption,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            Spacer(Modifier.width(8.dp))

            Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                contentDescription = null,
                tint = colors.onSurfaceVariant,
                modifier = Modifier
                    .size(18.dp)
                    .rotate(if (expanded) 90f else 0f)
            )
        }

        AnimatedVisibility(visible = expanded) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp, start = 52.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Text(
                    text = if (revealed) entry.item.password else "••••••••",
                    color = colors.primary,
                    style = PasswordValueStyle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
                IconButton(
                    onClick = { revealed = !revealed },
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = if (revealed) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = "Toggle password visibility",
                        tint = colors.onSurfaceVariant,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = onDelete,
                    modifier = Modifier.size(34.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.DeleteOutline,
                        contentDescription = "Delete password",
                        tint = colors.error,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

private fun extractHost(origin: String): String =
    runCatching {
        Uri.parse(origin).host?.removePrefix("www.") ?: origin
    }.getOrDefault(origin)

@Composable
private fun AlphabetIndexScrubber(
    modifier: Modifier = Modifier,
    onLetterSelected: (Char) -> Unit
) {
    val columnHeightPx = remember { intArrayOf(1) }
    val latestOnLetterSelected by rememberUpdatedState(onLetterSelected)
    val letterColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.85f)

    fun letterAt(y: Float): Char {
        val index = ((y / columnHeightPx[0].coerceAtLeast(1)) * ALPHABET_LETTERS.size)
            .toInt()
            .coerceIn(0, ALPHABET_LETTERS.lastIndex)
        return ALPHABET_LETTERS[index]
    }

    Column(
        modifier = modifier
            .width(18.dp)
            .onSizeChanged { if (it.height > 0) columnHeightPx[0] = it.height }
            .pointerInput(Unit) {
                detectTapGestures { offset -> latestOnLetterSelected(letterAt(offset.y)) }
            }
            .pointerInput(Unit) {
                var lastLetter: Char? = null
                detectVerticalDragGestures(
                    onDragStart = { lastLetter = null },
                    onVerticalDrag = { change, _ ->
                        change.consume()
                        val letter = letterAt(change.position.y)
                        if (letter != lastLetter) {
                            lastLetter = letter
                            latestOnLetterSelected(letter)
                        }
                    }
                )
            },
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceEvenly
    ) {
        ALPHABET_LETTERS.forEach { letter ->
            Text(
                text = letter.toString(),
                color = letterColor,
                fontSize = 10.sp,
                lineHeight = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}