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
import android.net.ConnectivityManager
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
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AudioQuality
import moe.rgsekai.sekaitune.ui.utils.resize
import moe.rgsekai.sekaitune.utils.YTPlayerUtils
import okhttp3.OkHttpClient
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.IOException
import java.nio.ByteBuffer
import java.nio.ByteOrder
import java.util.concurrent.TimeUnit

internal sealed interface DeviceExportResult {
    data object Success : DeviceExportResult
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

    private const val MAX_ATTEMPTS = 3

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

    suspend fun exportFromDownloadCache(
        context: Context,
        downloadCache: Cache,
        songId: String,
        alternateId: String? = null,
        songTitle: String,
        songArtist: String,
        thumbnailUrl: String? = null,
    ): DeviceExportResult {
        val tempDir = File(context.cacheDir, "downloads").apply {
            if (!exists()) mkdirs()
        }
        val sharedPrefs = context.getSharedPreferences("sekai_tune_prefs", Context.MODE_PRIVATE)
        val userChosenFormat = sharedPrefs.getString("audio_format", "mp3")?.lowercase() ?: "mp3"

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

            exportToMediaStore(context, tempOutputFile, songTitle, songArtist, userChosenFormat)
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

    suspend fun exportSong(
        context: Context,
        songId: String,
        songTitle: String,
        songArtist: String,
        pausedStore: PausedDeviceDownloadStore,
        isStopped: () -> Boolean,
        onStageChanged: suspend (stage: String, progress: Int, statusText: String) -> Unit,
        onDownloadProgress: suspend (percent: Int, bytesWritten: Long, totalBytes: Long, etaSec: Long) -> Unit,
    ): DeviceExportResult {
        val tempDir = File(context.cacheDir, "downloads").apply {
            if (!exists()) mkdirs()
        }
        val sharedPrefs = context.getSharedPreferences("sekai_tune_prefs", Context.MODE_PRIVATE)
        val userChosenFormat = sharedPrefs.getString("audio_format", "mp3")?.lowercase() ?: "mp3"

        var lastError: Exception? = null

        for (attempt in 1..MAX_ATTEMPTS) {
            if (isStopped()) {
                return DeviceExportResult.Stopped
            }

            var tempSourceFile: File? = null
            var tempArtworkFile: File? = null
            var croppedCoverFile: File? = null
            var tempOutputFile: File? = null

            try {
                val connectivityManager =
                    context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                        ?: error("No connectivity manager available")

                onStageChanged("resolving", 0, "Resolving audio stream...")

                val playbackData = YTPlayerUtils.playerResponseForPlayback(
                    videoId = songId,
                    audioQuality = AudioQuality.HIGH,
                    connectivityManager = connectivityManager,
                ).getOrThrow()

                if (isStopped()) {
                    pausedStore.savePaused(
                        songId = songId,
                        title = songTitle,
                        artist = songArtist,
                        bytesWritten = 0L,
                        totalBytes = 0L,
                        progress = 0,
                        format = userChosenFormat,
                    )
                    SaveToDeviceActionReceiver.postPausedNotification(
                        context = context,
                        songId = songId,
                        title = songTitle,
                        artist = songArtist,
                        progress = 0,
                    )
                    return DeviceExportResult.Stopped
                }

                tempSourceFile = PausedDeviceDownloadStore.getPartFile(context, songId)
                tempArtworkFile = File.createTempFile("dl_art_${songId}_", ".jpg", tempDir)
                croppedCoverFile = File.createTempFile("dl_crop_${songId}_", ".jpg", tempDir)
                tempOutputFile = File.createTempFile("dl_out_${songId}_", ".$userChosenFormat", tempDir)

                onStageChanged("downloading", 0, "Downloading audio stream...")

                var lastProgress = -1
                val startTime = System.currentTimeMillis()
                downloadAudioStream(
                    context = context,
                    songId = songId,
                    songTitle = songTitle,
                    songArtist = songArtist,
                    userChosenFormat = userChosenFormat,
                    playbackData = playbackData,
                    destFile = tempSourceFile,
                    pausedStore = pausedStore,
                    isStopped = isStopped,
                ) { percent, bytesWritten, totalBytes ->
                    if (percent != lastProgress) {
                        lastProgress = percent
                        val elapsedSec = (System.currentTimeMillis() - startTime) / 1000.0
                        val bytesPerSec = if (elapsedSec > 0) bytesWritten / elapsedSec else 0.0
                        val remainingBytes = (totalBytes - bytesWritten).coerceAtLeast(0)
                        val etaSec = if (bytesPerSec > 0) (remainingBytes / bytesPerSec).toLong() else 0L
                        onDownloadProgress(percent, bytesWritten, totalBytes, etaSec)
                    }
                }

                if (isStopped()) {
                    return DeviceExportResult.Stopped
                }

                onStageChanged("artwork", 85, "Processing album artwork...")

                val artworkDownloaded = downloadArtwork(playbackData, songId, tempArtworkFile)
                val hasCroppedCover = if (artworkDownloaded) {
                    cropSquareAndCompress(tempArtworkFile, croppedCoverFile, targetSize = 1200)
                } else {
                    false
                }

                if (isStopped()) {
                    val fileSize = tempSourceFile.length()
                    pausedStore.savePaused(
                        songId = songId,
                        title = songTitle,
                        artist = songArtist,
                        bytesWritten = fileSize,
                        totalBytes = fileSize,
                        progress = 85,
                        format = userChosenFormat,
                    )
                    SaveToDeviceActionReceiver.postPausedNotification(
                        context = context,
                        songId = songId,
                        title = songTitle,
                        artist = songArtist,
                        progress = 85,
                    )
                    return DeviceExportResult.Stopped
                }

                onStageChanged("tagging", 95, "Tagging and finalizing audio...")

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
                    error("FFmpeg transcode/tagging failed: ${session.output}")
                }

                if (!tempOutputFile.exists() || tempOutputFile.length() <= 0L) {
                    error("Exported audio file is missing or empty")
                }

                exportToMediaStore(context, tempOutputFile, songTitle, songArtist, userChosenFormat)

                pausedStore.remove(songId)
                return DeviceExportResult.Success
            } catch (e: Exception) {
                if (isStopped()) {
                    Timber.d("DeviceAudioExporter stopped for songId=$songId")
                    return DeviceExportResult.Stopped
                }
                lastError = e
                val retryable = isTransientError(e) && attempt < MAX_ATTEMPTS
                Timber.w(e, "DeviceAudioExporter attempt $attempt/$MAX_ATTEMPTS failed for songId=$songId (retryable=$retryable)")
                if (retryable) {
                    delay(1500L * attempt)
                } else {
                    break
                }
            } finally {
                if (!isStopped()) {
                    // Keep .part file on retryable error so range resume can continue; delete only on success or final failure
                    if (lastError == null) {
                        tempSourceFile?.delete()
                    }
                }
                tempArtworkFile?.delete()
                croppedCoverFile?.delete()
                tempOutputFile?.delete()
            }
        }

        // Clean up .part file if we permanently failed
        PausedDeviceDownloadStore.getPartFile(context, songId).delete()
        return DeviceExportResult.Failure(lastError?.message ?: "Unknown error")
    }

    private fun isTransientError(e: Exception): Boolean {
        if (e is IOException) return true
        val msg = e.message?.lowercase().orEmpty()
        return "http 403" in msg ||
            "http 429" in msg ||
            "http 5" in msg ||
            "incomplete download" in msg ||
            "timeout" in msg ||
            "reset" in msg ||
            "connection" in msg
    }

    private suspend fun downloadAudioStream(
        context: Context,
        songId: String,
        songTitle: String,
        songArtist: String,
        userChosenFormat: String,
        playbackData: YTPlayerUtils.PlaybackData,
        destFile: File,
        pausedStore: PausedDeviceDownloadStore,
        isStopped: () -> Boolean,
        onProgress: suspend (percent: Int, bytesWritten: Long, totalBytes: Long) -> Unit,
    ) {
        val totalLength = playbackData.format.contentLength ?: 10_000_000L
        var startOffset = if (destFile.exists()) destFile.length() else 0L

        if (startOffset >= totalLength && totalLength > 0L) {
            destFile.delete()
            startOffset = 0L
        }

        var streamResponse: okhttp3.Response? = null
        var isAppend = false

        if (startOffset > 0L) {
            val rangedUrl = "${playbackData.streamUrl}&range=$startOffset-$totalLength"
            val request = Request.Builder()
                .url(rangedUrl)
                .addHeader("Range", "bytes=$startOffset-")
                .build()
            val resp = runCatching { httpClient.newCall(request).execute() }.getOrNull()
            if (resp != null && (resp.code == 206 || resp.isSuccessful)) {
                streamResponse = resp
                isAppend = (resp.code == 206)
                if (!isAppend) {
                    destFile.delete()
                    startOffset = 0L
                }
            } else {
                resp?.close()
                Timber.w("Range request failed (HTTP ${resp?.code}), resetting .part file from 0")
                destFile.delete()
                startOffset = 0L
            }
        }

        if (streamResponse == null) {
            val rangedUrl = "${playbackData.streamUrl}&range=0-$totalLength"
            val request = Request.Builder().url(rangedUrl).build()
            val resp = httpClient.newCall(request).execute()
            if (!resp.isSuccessful) {
                resp.close()
                error("Audio stream request failed with HTTP ${resp.code}")
            }
            streamResponse = resp
            isAppend = false
        }

        streamResponse.use { response ->
            val body = response.body ?: error("No response body received from audio stream")
            val effectiveTotalBytes = if (isAppend) {
                val bodyLen = body.contentLength()
                if (bodyLen > 0) startOffset + bodyLen else totalLength
            } else {
                val bodyLen = body.contentLength()
                if (bodyLen > 0) bodyLen else totalLength
            }

            val buffer = ByteArray(DEFAULT_BUFFER_SIZE)
            var bytesWritten = startOffset

            java.io.FileOutputStream(destFile, isAppend).use { output ->
                val input = body.byteStream()
                var read: Int
                while (input.read(buffer).also { read = it } != -1) {
                    if (isStopped()) {
                        output.flush()
                        val percent = if (effectiveTotalBytes > 0) ((bytesWritten * 100) / effectiveTotalBytes).toInt().coerceIn(0, 99) else 0
                        pausedStore.savePaused(
                            songId = songId,
                            title = songTitle,
                            artist = songArtist,
                            bytesWritten = bytesWritten,
                            totalBytes = effectiveTotalBytes,
                            progress = percent,
                            format = userChosenFormat,
                        )
                        Timber.d("DeviceAudioExporter isStopped=true. Paused at bytesWritten=$bytesWritten/$effectiveTotalBytes ($percent%)")
                        SaveToDeviceActionReceiver.postPausedNotification(
                            context = context,
                            songId = songId,
                            title = songTitle,
                            artist = songArtist,
                            progress = percent,
                        )
                        return
                    }
                    output.write(buffer, 0, read)
                    bytesWritten += read
                    val percent = if (effectiveTotalBytes > 0) ((bytesWritten * 100) / effectiveTotalBytes).toInt().coerceIn(0, 99) else 0
                    onProgress(percent, bytesWritten, effectiveTotalBytes)
                }
                output.flush()
            }

            if (isStopped()) return

            if (effectiveTotalBytes > 0 && bytesWritten < effectiveTotalBytes) {
                error("Incomplete download: wrote $bytesWritten of $effectiveTotalBytes bytes")
            }
        }
    }

    private fun downloadArtwork(playbackData: YTPlayerUtils.PlaybackData, songId: String, destFile: File): Boolean {
        val videoThumbnails = playbackData.videoDetails?.thumbnail?.thumbnails
        val bestThumb = videoThumbnails?.maxByOrNull { (it.width ?: 0) * (it.height ?: 0) }?.url

        val candidateUrls = mutableListOf<String>()
        if (!bestThumb.isNullOrBlank()) {
            candidateUrls.add(bestThumb.resize(1200, 1200))
            candidateUrls.add(bestThumb)
        }
        candidateUrls.add("https://i.ytimg.com/vi/$songId/maxresdefault.jpg")
        candidateUrls.add("https://i.ytimg.com/vi/$songId/sddefault.jpg")
        candidateUrls.add("https://i.ytimg.com/vi/$songId/hqdefault.jpg")

        for (url in candidateUrls.distinct()) {
            val downloaded = runCatching {
                httpClient.newCall(Request.Builder().url(url).build()).execute().use { response ->
                    if (!response.isSuccessful) return@use false
                    val body = response.body ?: return@use false
                    body.byteStream().use { input ->
                        destFile.outputStream().use { output ->
                            input.copyTo(output)
                            output.flush()
                        }
                    }
                    destFile.exists() && destFile.length() > 0L
                }
            }.getOrDefault(false)

            if (downloaded) return true
        }
        return false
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

    private fun exportToMediaStore(
        context: Context,
        fileToExport: File,
        title: String,
        artist: String,
        extension: String,
    ) {
        val resolver = context.contentResolver
        val audioCollection = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            MediaStore.Audio.Media.getContentUri(MediaStore.VOLUME_EXTERNAL_PRIMARY)
        } else {
            MediaStore.Audio.Media.EXTERNAL_CONTENT_URI
        }

        val safeTitle = title.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val safeArtist = artist.replace(Regex("[\\\\/:*?\"<>|]"), "_")
        val fileName = "$safeTitle - $safeArtist.$extension"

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
