package com.clarity.browser.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Link
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.launch

data class PendingContextMenu(
    val srcUri: String?,
    val linkUri: String?,
    val title: String?,
    val isImage: Boolean,
    val isVideo: Boolean

)

@Composable
fun MediaContextMenuSheet(
    menu: PendingContextMenu,
    onDownloadMedia: (url: String, isVideo: Boolean) -> Unit,
    onCopyMedia: (url: String, isVideo: Boolean) -> Unit,
    onShareMedia: (url: String, isVideo: Boolean) -> Unit,
    onCopyLink: (url: String) -> Unit,
    onOpenInNewTab: (url: String) -> Unit,
    onDismiss: () -> Unit
) {
    val scope = rememberCoroutineScope()
    val progress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        progress.animateTo(
            targetValue = 1f,
            animationSpec = spring(dampingRatio = 0.84f, stiffness = Spring.StiffnessMediumLow)
        )
    }

    fun close(after: () -> Unit = onDismiss) {
        scope.launch {
            progress.animateTo(0f, tween(160))
            after()
        }
    }

    val p = progress.value
    val mediaUrl = menu.srcUri
    val label = when {
        menu.isVideo -> "Video"
        menu.isImage -> "Image"
        else -> "Link"
    }

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f * p))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { close() }
                )
        )

        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = MaterialTheme.colorScheme.surfaceContainerLow,
            tonalElevation = 6.dp,
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    translationY = (1f - p) * 600f
                    alpha = p.coerceIn(0f, 1f)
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
                    .padding(horizontal = 20.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .width(38.dp)
                        .height(4.dp)
                        .background(MaterialTheme.colorScheme.outlineVariant, CircleShape)
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = when {
                            menu.isVideo -> Icons.Rounded.PlayCircle
                            menu.isImage -> Icons.Rounded.Image
                            else -> Icons.Rounded.Link
                        },
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = menu.title?.takeIf { it.isNotBlank() } ?: label,
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = mediaUrl ?: menu.linkUri.orEmpty(),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    FilledTonalIconButton(onClick = { close() }) {
                        Icon(Icons.Rounded.Close, contentDescription = "Close")
                    }
                }

                if (!mediaUrl.isNullOrBlank() && (menu.isImage || menu.isVideo)) {
                    ContextActionRow(
                        icon = Icons.Rounded.Download,
                        title = if (menu.isVideo) "Download video" else "Download image",
                        onClick = { close { onDownloadMedia(mediaUrl, menu.isVideo); onDismiss() } }
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.ContentCopy,
                        title = if (menu.isVideo) "Copy video" else "Copy image",
                        onClick = { close { onCopyMedia(mediaUrl, menu.isVideo); onDismiss() } }
                    )
                    ContextActionRow(
                        icon = Icons.Rounded.Share,
                        title = if (menu.isVideo) "Share video" else "Share image",
                        onClick = { close { onShareMedia(mediaUrl, menu.isVideo); onDismiss() } }
                    )
                }

                val targetLink = menu.linkUri ?: mediaUrl
                if (!targetLink.isNullOrBlank()) {
                    ContextActionRow(
                        icon = Icons.Rounded.Link,
                        title = "Copy link address",
                        onClick = { close { onCopyLink(targetLink); onDismiss() } }
                    )
                }

                if (!menu.linkUri.isNullOrBlank()) {
                    ContextActionRow(
                        icon = Icons.Rounded.PlayCircle,
                        title = "Open link in new tab",
                        onClick = { close { onOpenInNewTab(menu.linkUri); onDismiss() } }
                    )
                }
            }
        }
    }
}

@Composable
private fun ContextActionRow(
    icon: ImageVector,
    title: String,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            Icon(icon, contentDescription = null, modifier = Modifier.size(20.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold
            )
        }
    }
}

