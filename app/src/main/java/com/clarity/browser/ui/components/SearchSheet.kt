package com.clarity.browser.ui.components

import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.NorthWest
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.clarity.browser.state.SearchEngine
import com.clarity.browser.ui.theme.ClarityDimens
import com.clarity.browser.ui.theme.ClarityMotion
import com.clarity.browser.ui.theme.ClarityType
import com.clarity.browser.ui.theme.animateToInterruptible
import com.clarity.browser.ui.theme.rememberReducedMotion
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONArray
import java.net.HttpURLConnection
import java.net.URL
import kotlin.time.Duration.Companion.milliseconds

@Composable
fun SearchOverlay(
    query: String,
    isEditingActiveTab: Boolean,
    searchEngine: SearchEngine,
    onQueryChange: (String) -> Unit,
    onSubmit: (String) -> Unit,
    onReload: () -> Unit,
    onDismiss: () -> Unit
) {
    val focusRequester = remember { FocusRequester() }
    val scope = rememberCoroutineScope()
    val reducedMotion = rememberReducedMotion()
    val latestOnDismiss by rememberUpdatedState(onDismiss)

    val sheetProgress = remember { Animatable(0f) }
    var sheetHeightPx by remember { mutableFloatStateOf(400f) }
    var dismissJob by remember { mutableStateOf<Job?>(null) }
    var suggestions by remember { mutableStateOf<List<String>>(emptyList()) }

    fun dismissAnimated(initialVelocity: Float = sheetProgress.velocity) {
        if (dismissJob?.isActive == true) return
        dismissJob = scope.launch {
            sheetProgress.animateToInterruptible(
                targetValue = 0f,
                reducedMotion = reducedMotion,
                animationSpec = ClarityMotion.SpatialSnappy,
                initialVelocity = initialVelocity
            )
            latestOnDismiss()
        }
    }

    BackHandler(onBack = { dismissAnimated() })

    LaunchedEffect(reducedMotion) {
        focusRequester.requestFocus()
        sheetProgress.animateToInterruptible(
            targetValue = 1f,
            reducedMotion = reducedMotion,
            animationSpec = ClarityMotion.SpatialSheet
        )
    }

    LaunchedEffect(query, searchEngine) {
        val trimmed = query.trim()
        if (trimmed.length < 2 || trimmed.startsWith("http://") || trimmed.startsWith("https://")) {
            suggestions = emptyList()
            return@LaunchedEffect
        }
        delay(160.milliseconds)
        suggestions = fetchSearchSuggestions(trimmed, searchEngine)
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .imePadding(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    alpha = sheetProgress.value.coerceIn(0f, 1f) * 0.45f
                }
                .background(Color.Black)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { dismissAnimated() }
                )
        )

        Surface(
            shape = RoundedCornerShape(
                topStart = ClarityDimens.GroupedOuterRadius,
                topEnd = ClarityDimens.GroupedOuterRadius
            ),
            color = MaterialTheme.colorScheme.surfaceContainerHigh,
            tonalElevation = 6.dp,
            shadowElevation = 16.dp,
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
                            val travel = sheetHeightPx.coerceAtLeast(200f)
                            localProgress = (localProgress - dragAmount / travel).coerceIn(0f, 1.03f)
                            val target = localProgress
                            scope.launch { sheetProgress.snapTo(target) }
                        },
                        onDragEnd = {
                            val vy = velocityTracker.calculateVelocity().y
                            val travel = sheetHeightPx.coerceAtLeast(200f)
                            val progressVelocity = -vy / travel
                            if (localProgress < 0.70f || vy > 1000f) {
                                dismissAnimated(initialVelocity = progressVelocity)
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
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = {}
                )
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .animateContentSize(animationSpec = ClarityMotion.effectsDefault())
                    .padding(top = 10.dp, bottom = 12.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(36.dp)
                        .height(4.dp)
                        .background(
                            color = MaterialTheme.colorScheme.outlineVariant,
                            shape = CircleShape
                        )
                )

                if (suggestions.isNotEmpty()) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp)
                    ) {
                        suggestions.take(5).forEach { suggestion ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable { onSubmit(suggestion) }
                                    .padding(
                                        horizontal = ClarityDimens.ScreenHorizontalPadding,
                                        vertical = 11.dp
                                    ),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(18.dp)
                                )
                                Text(
                                    text = suggestion,
                                    style = ClarityType.Body,
                                    color = MaterialTheme.colorScheme.onSurface,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f)
                                )
                                IconButton(
                                    onClick = { onQueryChange(suggestion) },
                                    modifier = Modifier.size(28.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.NorthWest,
                                        contentDescription = "Fill suggestion",
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            }
                        }
                    }

                    HorizontalDivider(
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f),
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 58.dp)
                        .padding(horizontal = 14.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.primaryContainer,
                        contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(38.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = Icons.Rounded.Search,
                                contentDescription = null,
                                modifier = Modifier.size(20.dp)
                            )
                        }
                    }

                    Box(modifier = Modifier.weight(1f)) {
                        if (query.isEmpty()) {
                            Text(
                                text = "Search ${searchEngine.label} or enter URL",
                                style = ClarityType.Body,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        BasicTextField(
                            value = query,
                            onValueChange = onQueryChange,
                            singleLine = true,
                            textStyle = ClarityType.Body.copy(
                                color = MaterialTheme.colorScheme.onSurface
                            ),
                            cursorBrush = SolidColor(MaterialTheme.colorScheme.primary),
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Go),
                            keyboardActions = KeyboardActions(onGo = { onSubmit(query) }),
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(focusRequester)
                        )
                    }

                    if (query.isNotEmpty()) {
                        IconButton(
                            onClick = { onQueryChange("") },
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Clear",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }

                    if (isEditingActiveTab) {
                        IconButton(
                            onClick = onReload,
                            modifier = Modifier.size(34.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Reload",
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private suspend fun fetchSearchSuggestions(
    query: String,
    engine: SearchEngine
): List<String> = withContext(Dispatchers.IO) {
    val encoded = Uri.encode(query)
    val endpoint = when (engine) {
        SearchEngine.GOOGLE ->
            "https://suggestqueries.google.com/complete/search?client=firefox&q=$encoded"
        SearchEngine.DUCKDUCKGO ->
            "https://duckduckgo.com/ac/?q=$encoded&type=list"
        SearchEngine.BRAVE ->
            "https://search.brave.com/api/suggest?q=$encoded"
        SearchEngine.STARTPAGE ->
            "https://www.startpage.com/osuggestions?q=$encoded"
    }

    runCatching {
        val connection = (URL(endpoint).openConnection() as HttpURLConnection).apply {
            connectTimeout = 2500
            readTimeout = 2500
            setRequestProperty("User-Agent", "Mozilla/5.0")
        }
        try {
            if (connection.responseCode != HttpURLConnection.HTTP_OK) return@runCatching emptyList()
            val body = connection.inputStream.bufferedReader().use { it.readText() }
            val root = JSONArray(body)
            val items = root.optJSONArray(1) ?: return@runCatching emptyList()
            List(items.length()) { idx -> items.optString(idx) }.filter { it.isNotBlank() }
        } finally {
            connection.disconnect()
        }
    }.getOrDefault(emptyList())
}