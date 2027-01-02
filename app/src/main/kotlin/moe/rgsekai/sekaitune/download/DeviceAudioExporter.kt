/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.download

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.net.toUri
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import com.antonkarpenko.ffmpegkit.FFmpegKit
import com.antonkarpenko.ffmpegkit.ReturnCode
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.utils.resize
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

internal enum class DuplicateExportPolicy {
    SKIP,
    OVERWRITE,
    KEEP_BOTH,
}

internal sealed interface DeviceExportResult {
    data object Success : DeviceExportResult
    data object Skipped : DeviceExportResult
    data object Stopped : DeviceExportResult
    data class Failure(val errorMessage: String) : DeviceExportResult
}

/**
 * Shared engine for exporting a single track to Android MediaStore ("Save to Device").
 * Reuses a single OkHttpClient instance and retries transient network/stream failures.
 */
internal object DeviceAudioExporter {

    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .retryOnConnectionFailure(true)
            .build()
    }

    fun exportFromDownloadCacheWithToast(
        context: Context,
        scope: CoroutineScope,
        downloadCache: Cache,
        songId: String,
        alternateId: String? = null,
        songTitle: String,
        songArtist: String,
        thumbnailUrl: String? = null,
    ) {
        val appContext = context.applicationContext
        android.widget.Toast.makeText(
            appContext,
            appContext.getString(R.string.download_exporting_music_folder),
            android.widget.Toast.LENGTH_SHORT,
        ).show()
        scope.launch(Dispatchers.IO) {
            val result = exportFromDownloadCache(
                context = appContext,
                downloadCache = downloadCache,
                songId = songId,
                alternateId = alternateId,
                songTitle = songTitle,
                songArtist = songArtist,
                thumbnailUrl = thumbnailUrl,
            )
            withContext(Dispatchers.Main) {
                val msg = if (result is DeviceExportResult.Success) {
                    appContext.getString(R.string.export_to_device_success)
                } else {
                    appContext.getString(R.string.export_to_device_failed)
                }
                android.widget.Toast.makeText(appContext, msg, android.widget.Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun isExportedToDevice(
        context: Context,
        title: String,
        artist: String,
    ): Boolean {
        val sharedPrefs = context.getSharedPreferences("sekai_tune_prefs", Context.MODE_PRIVATE)
        val userChosenFormat = sharedPrefs.getString("audio_format", "mp3")?.lowercase() ?: "mp3"
        val fileName = buildExportFileName(title, artist, userChosenFormat)
        return findExistingMediaStoreUri(context, fileName) != null
    }

    suspend fun exportFromDownloadCache(
        context: Context,
        downloadCache: Cache,
        songId: String,
        alternateId: String? = null,
        songTitle: String,
        songArtist: String,
        thumbnailUrl: String? = null,
        duplicatePolicy: DuplicateExportPolicy = DuplicateExportPolicy.OVERWRITE,
    ): DeviceExportResult {
        val tempDir = File(context.cacheDir, "downloads").apply {
            if (!exists()) mkdirs()
        }
        val sharedPrefs = context.getSharedPreferences("sekai_tune_prefs", Context.MODE_PRIVATE)
        val userChosenFormat = sharedPrefs.getString("audio_format", "mp3")?.lowercase() ?: "mp3"
        val targetFileName = buildExportFileName(songTitle, songArtist, userChosenFormat)
        if (duplicatePolicy == DuplicateExportPolicy.SKIP && findExistingMediaStoreUri(context, targetFileName) != null) {
            return DeviceExportResult.Skipped
        }

        val candidateKeys = listOfNotNull(songId, alternateId).distinct()
        val cacheKey = candidateKeys.firstOrNull { key ->
            downloadCache.getCachedSpans(key).isNotEmpty()
        } ?: return DeviceExportResult.Failure("Offline track cache not found")

        val safeId = cacheKey.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val tempSourceFile = File(tempDir, "cache_export_$safeId.tmp")
        val tempArtworkFile = File(tempDir, "cache_cover_${safeId}.jpg")
        val croppedCoverFile = File(tempDir, "cache_cover_cropped_${safeId}.jpg")
        val tempOutputFile = File(tempDir, "cache_out_${safeId}.$userChosenFormat")

        return try {
            val cacheDataSource = CacheDataSource.Factory()
                .setCache(downloadCache)
                .setUpstreamDataSourceFactory(null)
                .setCacheWriteDataSinkFactory(null)
                .createDataSource()

            val dataSpec = DataSpec.Builder()
                .setUri("https://youtube.com/watch?v=$cacheKey".toUri())
                .setKey(cacheKey)
                .build()

            try {
                cacheDataSource.open(dataSpec)
                java.io.FileOutputStream(tempSourceFile).use { output ->
                    val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
                    while (true) {
                        val read = cacheDataSource.read(buffer, 0, buffer.size)
                        if (read == androidx.media3.common.C.RESULT_END_OF_INPUT || read <= 0) break
                        output.write(buffer, 0, read)
                    }
                }
            } finally {
                runCatching { cacheDataSource.close() }
            }

            if (!tempSourceFile.exists() || tempSourceFile.length() <= 0L) {
                return DeviceExportResult.Failure("Cached audio stream is empty")
            }

            val hasCroppedCover = !thumbnailUrl.isNullOrBlank() && runCatching {
                val request = Request.Builder().url(thumbnailUrl.resize(1200, 1200)).build()
                val resp = httpClient.newCall(request).execute()
                if (resp.isSuccessful) {
                    resp.body?.byteStream()?.use { input ->
                        tempArtworkFile.outputStream().use { out -> input.copyTo(out) }
                    }
                }
                resp.close()
                tempArtworkFile.exists() && cropSquareAndCompress(tempArtworkFile, croppedCoverFile)
            }.getOrDefault(false)

            val ffmpegCommand = buildFfmpegCommand(
                inputPath = tempSourceFile.absolutePath,
                outputPath = tempOutputFile.absolutePath,
                format = userChosenFormat,
                title = songTitle,
                artist = songArtist,
                album = songTitle,
                coverFile = if (hasCroppedCover) croppedCoverFile else null,
            )

            val session = FFmpegKit.execute(ffmpegCommand)
            val returnCode = session.returnCode
            if (returnCode == null || !ReturnCode.isSuccess(returnCode)) {
                return DeviceExportResult.Failure("FFmpeg export failed")
            }

            if (!tempOutputFile.exists() || tempOutputFile.length() <= 0L) {
                return DeviceExportResult.Failure("Exported audio file is empty")
            }

            exportToMediaStore(
                context = context,
                fileToExport = tempOutputFile,
                title = songTitle,
                artist = songArtist,
                extension = userChosenFormat,
                duplicatePolicy = duplicatePolicy,
            )
            DeviceExportResult.Success
        } catch (e: Exception) {
            Timber.e(e, "Failed to export cached track songId=$songId")
            DeviceExportResult.Failure(e.message ?: "Export failed")
        } finally {
            tempSourceFile.delete()
            tempArtworkFile.delete()
            croppedCoverFile.delete()
            tempOutputFile.delete()
        }
    }

    private fun cropSquareAndCompress(sourceFile: File, outputFile: File, targetSize: Int = 1200): Boolean {
        return runCatching {
            val bitmap = BitmapFactory.decodeFile(sourceFile.absolutePath) ?: return false
            val sourceMinDim = minOf(bitmap.width, bitmap.height)
            val x = (bitmap.width - sourceMinDim) / 2
            val y = (bitmap.height - sourceMinDim) / 2
            val cropped = Bitmap.createBitmap(bitmap, x, y, sourceMinDim, sourceMinDim)

            val finalSize = minOf(sourceMinDim, targetSize)
            val scaled = if (cropped.width != finalSize || cropped.height != finalSize) {
                Bitmap.createScaledBitmap(cropped, finalSize, finalSize, true).also {
                    if (it != cropped) cropped.recycle()
                }
            } else {
                cropped
            }

            outputFile.outputStream().use { out ->
                scaled.compress(Bitmap.CompressFormat.JPEG, 95, out)
                out.flush()
            }
            scaled.recycle()
            bitmap.recycle()
            outputFile.exists() && outputFile.length() > 0L
        }.getOrDefault(false)
    }

    private fun buildMetadataBlockPictureBase64(imageFile: File): String? {
        return runCatching {
            val imageBytes = imageFile.readBytes()
            if (imageBytes.isEmpty()) return null

            val options = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            BitmapFactory.decodeFile(imageFile.absolutePath, options)
            val width = if (options.outWidth > 0) options.outWidth else 1200
            val height = if (options.outHeight > 0) options.outHeight else 1200

            val mime = "image/jpeg"
            val mimeBytes = mime.toByteArray(Charsets.US_ASCII)
            val descriptionBytes = ByteArray(0)

            val buffer = ByteBuffer.allocate(32 + mimeBytes.size + descriptionBytes.size + imageBytes.size)
            buffer.order(ByteOrder.BIG_ENDIAN)

            buffer.putInt(3)
            buffer.putInt(mimeBytes.size)
            buffer.put(mimeBytes)
            buffer.putInt(descriptionBytes.size)
            buffer.put(descriptionBytes)
            buffer.putInt(width)
            buffer.putInt(height)
            buffer.putInt(24)
            buffer.putInt(0)
            buffer.putInt(imageBytes.size)
            buffer.put(imageBytes)

            android.util.Base64.encodeToString(buffer.array(), android.util.Base64.NO_WRAP)
        }.getOrNull()
    }

    private fun buildFfmpegCommand(
        inputPath: String,
        outputPath: String,
        format: String,
        title: String,
        artist: String,
        album: String,
        coverFile: File?,
    ): String {
        val escapedInput = inputPath.ffmpegEscape()
        val escapedOutput = outputPath.ffmpegEscape()
        val titleMeta = title.ffmpegEscape()
        val artistMeta = artist.ffmpegEscape()
        val albumMeta = album.ffmpegEscape()

        if (format.lowercase() == "opus") {
            val metadataBlock = coverFile?.let { buildMetadataBlockPictureBase64(it) }
            val pictureMetaFlag = if (!metadataBlock.isNullOrBlank()) {
                " -metadata METADATA_BLOCK_PICTURE='${metadataBlock.ffmpegEscape()}'"
            } else {
                ""
            }
            return "-y -i '$escapedInput' -c:a libopus -b:a 160k -metadata title='$titleMeta' -metadata artist='$artistMeta' -metadata album='$albumMeta'$pictureMetaFlag '$escapedOutput'"
        }

        val codecArgs = when (format.lowercase()) {
            "flac" -> "-c:a flac"
            "m4a" -> "-c:a aac -b:a 256k"
            else -> "-c:a libmp3lame -b:a 320k -id3v2_version 3"
        }

        return if (coverFile != null && coverFile.exists()) {
            val escapedCover = coverFile.absolutePath.ffmpegEscape()
            "-y -i '$escapedInput' -i '$escapedCover' -map 0:a -map 1:v -c:v mjpeg -disposition:v attached_pic $codecArgs -metadata title='$titleMeta' -metadata artist='$artistMeta' -metadata album='$albumMeta' '$escapedOutput'"
        } else {
            "-y -i '$escapedInput' $codecArgs -metadata title='$titleMeta' -metadata artist='$artistMeta' -metadata album='$albumMeta' '$escapedOutput'"
        }
    }

    private fun String.ffmpegEscape(): String = replace("'", "'\\''")

    private fun buildExportFileName(
        title: String,
        artist: String,
        extension: String,
        suffixIndex: Int? = null,
    ): String {
        val safeTitle = title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val safeArtist = artist.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val suffix = if (suffixIndex != null) " ($suffixIndex)" else ""
        return "$safeTitle - $safeArtist$suffix.$extension"
    }

    private fun findExistingMediaStoreUri(
        context: Context,
        fileName: String,
    ): Uri? {
        val resolver = context.contentResolver
        val audioCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }
        val projection = arrayOf(MediaStore.Audio.Media._ID)
        val (selection, selectionArgs) = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            "${MediaStore.Audio.Media.DISPLAY_NAME} = ? AND ${MediaStore.Audio.Media.RELATIVE_PATH} LIKE ?" to
                arrayOf(fileName, "%${Environment.DIRECTORY_MUSIC}/Sekai Tune%")
        } else {
            "${MediaStore.Audio.Media.DISPLAY_NAME} = ?" to arrayOf(fileName)
        }
        return runCatching {
            resolver.query(audioCollection, projection, selection, selectionArgs, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val id = cursor.getLong(cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID))
                    android.content.ContentUris.withAppendedId(audioCollection, id)
                } else {
                    null
                }
            }
        }.getOrNull()
    }

    private fun exportToMediaStore(
        context: Context,
        fileToExport: File,
        title: String,
        artist: String,
        extension: String,
        duplicatePolicy: DuplicateExportPolicy = DuplicateExportPolicy.OVERWRITE,
    ) {
        val resolver = context.contentResolver
        val audioCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        var fileName = buildExportFileName(title, artist, extension)
        val existingUri = findExistingMediaStoreUri(context, fileName)
        if (existingUri != null) {
            when (duplicatePolicy) {
                DuplicateExportPolicy.SKIP -> return
                DuplicateExportPolicy.OVERWRITE -> {
                    runCatching { resolver.delete(existingUri, null, null) }
                }
                DuplicateExportPolicy.KEEP_BOTH -> {
                    var index = 1
                    var candidate = buildExportFileName(title, artist, extension, index)
                    while (findExistingMediaStoreUri(context, candidate) != null) {
                        index++
                        candidate = buildExportFileName(title, artist, extension, index)
                    }
                    fileName = candidate
                }
            }
        }

        val mimeType = when (extension.lowercase()) {
            "mp3" -> "audio/mpeg"
            "flac" -> "audio/flac"
            "opus" -> "audio/ogg"
            else -> "audio/mp4"
        }

        val songDetails = ContentValues().apply {
            put(MediaStore.Audio.Media.DISPLAY_NAME, fileName)
            put(MediaStore.Audio.Media.MIME_TYPE, mimeType)
            put(MediaStore.Audio.Media.TITLE, title)
            put(MediaStore.Audio.Media.ARTIST, artist)
            put(MediaStore.Audio.Media.ALBUM, title)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                put(MediaStore.Audio.Media.RELATIVE_PATH, "${Environment.DIRECTORY_MUSIC}/Sekai Tune")
                put(MediaStore.Audio.Media.IS_PENDING, 1)
            }
        }

        val finalUri = resolver.insert(audioCollection, songDetails)
        if (finalUri != null) {
            resolver.openOutputStream(finalUri)?.use { outputStream ->
                fileToExport.inputStream().use { inputStream ->
                    inputStream.copyTo(outputStream)
                }
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                songDetails.clear()
                songDetails.put(MediaStore.Audio.Media.IS_PENDING, 0)
                resolver.update(finalUri, songDetails, null, null)
            }
        }
    }
}
