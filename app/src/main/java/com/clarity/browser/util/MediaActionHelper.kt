package com.clarity.browser.util

import android.content.ClipData
import android.content.ClipboardManager
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.util.Base64
import android.webkit.MimeTypeMap
import androidx.core.content.FileProvider
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.io.OutputStream
import java.net.HttpURLConnection
import java.net.URL

object MediaActionHelper {

    private const val MOBILE_USER_AGENT =
        "Mozilla/5.0 (Android 14; Mobile; rv:130.0) Gecko/130.0 Firefox/130.0"

    private class CachedMedia(
        val contentUri: Uri,
        val mimeType: String
    )

    suspend fun downloadToGallery(
        context: Context,
        mediaUrl: String,
        isVideo: Boolean,
        refererUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (mediaUrl.startsWith("blob:")) {
                error("Streamed/blob media can't be saved directly")
            }

            val resolver = context.contentResolver
            val collection = if (isVideo) {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            } else {
                MediaStore.Images.Media.EXTERNAL_CONTENT_URI
            }

            fetchAndStream(mediaUrl, isVideo, refererUrl) { mimeType, extension, writeTo ->
                val fileName = "Clarity_${System.currentTimeMillis()}.$extension"
                val values = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        val dir = if (isVideo) Environment.DIRECTORY_MOVIES else Environment.DIRECTORY_PICTURES
                        put(MediaStore.MediaColumns.RELATIVE_PATH, "$dir/Clarity")
                        put(MediaStore.MediaColumns.IS_PENDING, 1)
                    }
                }

                val uri = resolver.insert(collection, values)
                    ?: error("Could not create gallery entry")

                try {
                    resolver.openOutputStream(uri)?.use { out ->
                        writeTo(out)
                    } ?: error("Could not open output stream")

                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        values.clear()
                        values.put(MediaStore.MediaColumns.IS_PENDING, 0)
                        resolver.update(uri, values, null, null)
                    }
                } catch (e: Exception) {
                    resolver.delete(uri, null, null)
                    throw e
                }
            }

            if (isVideo) "Video saved to Movies/Clarity" else "Image saved to Pictures/Clarity"
        }
    }

    suspend fun copyMediaToClipboard(
        context: Context,
        mediaUrl: String,
        isVideo: Boolean,
        refererUrl: String? = null
    ): Result<String> = withContext(Dispatchers.IO) {
        runCatching {
            if (mediaUrl.startsWith("blob:")) {
                error("Streamed/blob media can't be copied as a file")
            }
            val cached = downloadToShareCache(context, mediaUrl, isVideo, refererUrl)

            withContext(Dispatchers.Main) {
                val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                clipboard.setPrimaryClip(
                    ClipData.newUri(
                        context.contentResolver,
                        if (isVideo) "Clarity Video" else "Clarity Image",
                        cached.contentUri
                    )
                )
            }
            if (isVideo) "Video copied to clipboard" else "Image copied to clipboard"
        }
    }

    suspend fun shareMedia(
        context: Context,
        mediaUrl: String,
        isVideo: Boolean,
        refererUrl: String? = null
    ): Result<Unit> = withContext(Dispatchers.IO) {
        runCatching {
            if (mediaUrl.startsWith("blob:")) {
                error("Streamed/blob media can't be shared directly")
            }
            val cached = downloadToShareCache(context, mediaUrl, isVideo, refererUrl)

            withContext(Dispatchers.Main) {
                val shareIntent = Intent(Intent.ACTION_SEND).apply {
                    type = cached.mimeType
                    putExtra(Intent.EXTRA_STREAM, cached.contentUri)
                    clipData = ClipData.newUri(context.contentResolver, "Clarity Media", cached.contentUri)
                    addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                }
                val chooser = Intent.createChooser(
                    shareIntent,
                    if (isVideo) "Share video" else "Share image"
                ).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                context.startActivity(chooser)
            }
        }
    }

    fun copyText(context: Context, label: String, text: String) {
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
    }

    private fun downloadToShareCache(
        context: Context,
        mediaUrl: String,
        isVideo: Boolean,
        refererUrl: String?
    ): CachedMedia {
        val dir = File(context.cacheDir, "shared_media").apply { mkdirs() }
        dir.listFiles()?.sortedByDescending { it.lastModified() }?.drop(6)?.forEach { it.delete() }

        lateinit var result: CachedMedia
        fetchAndStream(mediaUrl, isVideo, refererUrl) { mimeType, extension, writeTo ->
            val file = File(dir, "media_${System.currentTimeMillis()}.$extension")
            file.outputStream().use { out -> writeTo(out) }
            val contentUri = FileProvider.getUriForFile(
                context,
                "${context.packageName}.fileprovider",
                file
            )
            result = CachedMedia(contentUri = contentUri, mimeType = mimeType)
        }
        return result
    }

    private fun fetchAndStream(
        mediaUrl: String,
        isVideo: Boolean,
        refererUrl: String?,
        consumer: (mimeType: String, extension: String, writeTo: (OutputStream) -> Unit) -> Unit
    ) {
        if (mediaUrl.startsWith("data:")) {
            val commaIdx = mediaUrl.indexOf(',')
            require(commaIdx > 0) { "Invalid data URI" }
            val header = mediaUrl.substring(5, commaIdx)
            val mime = header.substringBefore(';').ifBlank { if (isVideo) "video/mp4" else "image/png" }
            val payload = mediaUrl.substring(commaIdx + 1)
            val bytes = if (header.contains(";base64", ignoreCase = true)) {
                Base64.decode(payload, Base64.DEFAULT)
            } else {
                Uri.decode(payload).toByteArray()
            }
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(mime)
                ?: if (isVideo) "mp4" else "png"
            consumer(mime, ext) { out -> out.write(bytes) }
            return
        }

        val conn = (URL(mediaUrl).openConnection() as HttpURLConnection).apply {
            connectTimeout = 15_000
            readTimeout = 30_000
            instanceFollowRedirects = true
            setRequestProperty("User-Agent", MOBILE_USER_AGENT)
            setRequestProperty("Accept", "*/*")
            if (!refererUrl.isNullOrBlank()) {
                setRequestProperty("Referer", refererUrl)
            }
        }

        try {
            val code = conn.responseCode
            require(code in 200..299) { "HTTP $code while fetching media" }

            val rawMime = conn.contentType?.substringBefore(';')?.trim().orEmpty()
            val cleanUrl = mediaUrl.substringBefore('?').substringBefore('#')
            val urlExt = MimeTypeMap.getFileExtensionFromUrl(cleanUrl).lowercase()
            val guessedMime = rawMime.takeIf { it.isNotBlank() && it != "application/octet-stream" }
                ?: MimeTypeMap.getSingleton().getMimeTypeFromExtension(urlExt)
                ?: if (isVideo) "video/mp4" else "image/jpeg"
            val ext = MimeTypeMap.getSingleton().getExtensionFromMimeType(guessedMime)
                ?: urlExt.ifBlank { if (isVideo) "mp4" else "jpg" }

            conn.inputStream.use { input ->
                consumer(guessedMime, ext) { out ->
                    input.copyTo(out, bufferSize = 16 * 1024)
                }
            }
        } finally {
            conn.disconnect()
        }
    }
}