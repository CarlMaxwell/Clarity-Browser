package com.clarity.browser.ui.components

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.activity.compose.BackHandler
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
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.InsertDriveFile
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.DeleteSweep
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.Download
import androidx.compose.material.icons.rounded.FolderZip
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.MoreVert
import androidx.compose.material.icons.rounded.Movie
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.PictureAsPdf
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import com.clarity.browser.ui.theme.ClarityType
import kotlinx.coroutines.launch

data class DownloadItem(
    val id: String,
    val fileName: String,
    val sourceUrl: String,
    val contentUri: String? = null,
    val mimeType: String? = null,
    val downloadedAt: Long = System.currentTimeMillis()
)

@Composable
fun DownloadsSheet(
    downloads: List<DownloadItem>,
    onDeleteItem: (DownloadItem) -> Unit,
    onClearAll: () -> Unit,
    onDismiss: () -> Unit,
    onOpenItem: ((DownloadItem) -> Unit)? = null,
    onShareItem: ((DownloadItem) -> Unit)? = null
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val sheetProgress = remember { Animatable(0f) }

    LaunchedEffect(Unit) {
        sheetProgress.animateTo(
            targetValue = 1f,
            animationSpec = spring(
                dampingRatio = 0.84f,
                stiffness = Spring.StiffnessMediumLow
            )
        )
    }

    fun animateClose(after: () -> Unit = onDismiss) {
        scope.launch {
            sheetProgress.animateTo(0f, tween(durationMillis = 170))
            after()
        }
    }

    BackHandler { animateClose() }

    val p = sheetProgress.value
    val colors = MaterialTheme.colorScheme

    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.BottomCenter
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.48f * p))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = { animateClose() }
                )
        )

        Surface(
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            color = colors.surfaceContainerLow,
            tonalElevation = 4.dp,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.72f)
                .graphicsLayer {
                    translationY = (1f - p) * 650f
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
                    .fillMaxSize()
                    .navigationBarsPadding()
                    .padding(horizontal = SheetDimens.HorizontalPadding, vertical = 16.dp)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "downloads",
                        color = colors.onSurface,
                        style = ClarityType.Title1
                    )

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        if (downloads.isNotEmpty()) {
                            FilledTonalIconButton(onClick = onClearAll) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteSweep,
                                    contentDescription = "Clear downloads"
                                )
                            }
                        }
                        FilledTonalIconButton(onClick = { animateClose() }) {
                            Icon(
                                imageVector = Icons.Rounded.Close,
                                contentDescription = "Close downloads"
                            )
                        }
                    }
                }

                if (downloads.isEmpty()) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentAlignment = Alignment.Center
                    ) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Download,
                                contentDescription = null,
                                tint = colors.onSurfaceVariant.copy(alpha = 0.6f),
                                modifier = Modifier.size(34.dp)
                            )
                            Text(
                                text = "nothing downloaded yet",
                                color = colors.onSurfaceVariant,
                                style = ClarityType.Body
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier.weight(1f),
                        contentPadding = PaddingValues(bottom = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(SheetDimens.GroupItemGap)
                    ) {
                        itemsIndexed(
                            items = downloads,
                            key = { _, item -> item.id }
                        ) { index, item ->
                            DownloadRow(
                                item = item,
                                shape = segmentedItemShape(index, downloads.size),
                                onOpen = {
                                    if (onOpenItem != null) {
                                        onOpenItem(item)
                                    } else {
                                        openDownloadExternally(context, item)
                                    }
                                },
                                onShare = {
                                    if (onShareItem != null) {
                                        onShareItem(item)
                                    } else {
                                        shareDownloadExternally(context, item)
                                    }
                                },
                                onDelete = { onDeleteItem(item) }
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadRow(
    item: DownloadItem,
    shape: Shape,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onDelete: () -> Unit
) {
    val colors = MaterialTheme.colorScheme
    var menuExpanded by remember { mutableStateOf(false) }
    val fileIcon = remember(item.fileName, item.mimeType) {
        resolveDownloadIcon(item.fileName, item.mimeType)
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(shape)
            .background(colors.surfaceContainer)
            .clickable(onClick = onOpen)
            .padding(start = 14.dp, end = 6.dp, top = 12.dp, bottom = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .background(colors.secondaryContainer),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = fileIcon,
                contentDescription = null,
                tint = colors.onSecondaryContainer,
                modifier = Modifier.size(20.dp)
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.fileName.ifBlank { "downloaded file" },
                color = colors.onSurface,
                style = ClarityType.Heading,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(2.dp))
            Text(
                text = item.sourceUrl,
                color = colors.onSurfaceVariant,
                style = ClarityType.Caption,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    imageVector = Icons.Rounded.MoreVert,
                    contentDescription = "Download options",
                    tint = colors.onSurfaceVariant,
                    modifier = Modifier.size(20.dp)
                )
            }

            DropdownMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                DropdownMenuItem(
                    text = { Text("open", style = ClarityType.Caption) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onOpen()
                    }
                )
                DropdownMenuItem(
                    text = { Text("share", style = ClarityType.Caption) },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.Share,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onShare()
                    }
                )
                DropdownMenuItem(
                    text = {
                        Text(
                            text = "delete",
                            color = colors.error,
                            style = ClarityType.Caption
                        )
                    },
                    leadingIcon = {
                        Icon(
                            imageVector = Icons.Rounded.DeleteOutline,
                            contentDescription = null,
                            tint = colors.error,
                            modifier = Modifier.size(18.dp)
                        )
                    },
                    onClick = {
                        menuExpanded = false
                        onDelete()
                    }
                )
            }
        }
    }
}

private fun resolveDownloadIcon(fileName: String, mimeType: String?): ImageVector {
    val mime = mimeType?.lowercase().orEmpty()
    val ext = fileName.substringAfterLast('.', "").lowercase()
    return when {
        mime.startsWith("image/") || ext in setOf("jpg", "jpeg", "png", "webp", "gif", "heic", "svg") ->
            Icons.Rounded.Image
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "mov", "avi") ->
            Icons.Rounded.Movie
        mime.startsWith("audio/") || ext in setOf("mp3", "wav", "flac", "ogg", "m4a", "aac") ->
            Icons.Rounded.MusicNote
        mime == "application/pdf" || ext == "pdf" ->
            Icons.Rounded.PictureAsPdf
        ext == "apk" || mime == "application/vnd.android.package-archive" ->
            Icons.Rounded.Android
        ext in setOf("zip", "rar", "7z", "tar", "gz", "xpi") ->
            Icons.Rounded.FolderZip
        mime.startsWith("text/") || ext in setOf("txt", "md", "doc", "docx", "csv", "json") ->
            Icons.Rounded.Description
        else -> Icons.AutoMirrored.Rounded.InsertDriveFile
    }
}

private fun resolveDownloadUri(context: Context, item: DownloadItem): Uri? {
    item.contentUri?.let { return runCatching { it.toUri() }.getOrNull() }
    val downloadId = item.id.toLongOrNull() ?: return null
    val dm = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
    return runCatching { dm.getUriForDownloadedFile(downloadId) }.getOrNull()
}

private fun openDownloadExternally(context: Context, item: DownloadItem) {
    val targetUri = resolveDownloadUri(context, item)
    if (targetUri == null) {
        Toast.makeText(context, "file still downloading or unavailable", Toast.LENGTH_SHORT).show()
        return
    }
    val intent = Intent(Intent.ACTION_VIEW).apply {
        setDataAndType(targetUri, item.mimeType ?: "*/*")
        addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK)
    }
    runCatching {
        context.startActivity(intent)
    }.onFailure {
        Toast.makeText(context, "no app found to open this file", Toast.LENGTH_SHORT).show()
    }
}

private fun shareDownloadExternally(context: Context, item: DownloadItem) {
    val targetUri = resolveDownloadUri(context, item)
    val shareIntent = if (targetUri != null) {
        Intent(Intent.ACTION_SEND).apply {
            type = item.mimeType ?: "*/*"
            putExtra(Intent.EXTRA_STREAM, targetUri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
    } else {
        Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, item.sourceUrl)
        }
    }
    runCatching {
        context.startActivity(Intent.createChooser(shareIntent, "share ${item.fileName}"))
    }.onFailure {
        Toast.makeText(context, "unable to share file", Toast.LENGTH_SHORT).show()
    }
}