/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.downloads

import android.app.NotificationManager
import android.content.ContentUris
import android.content.Context
import android.database.ContentObserver
import android.net.Uri
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.MediaStore
import androidx.work.WorkInfo
import androidx.work.WorkManager
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import moe.rgsekai.sekaitune.download.DeviceDownloadQueueStore
import moe.rgsekai.sekaitune.download.PausedDeviceDownload
import moe.rgsekai.sekaitune.download.PausedDeviceDownloadStore
import moe.rgsekai.sekaitune.download.PlaylistDownloadCoordinatorWorker
import moe.rgsekai.sekaitune.download.QueuedDeviceDownload
import moe.rgsekai.sekaitune.download.QueuedDeviceDownloadStatus
import moe.rgsekai.sekaitune.download.SaveToDeviceActionReceiver
import moe.rgsekai.sekaitune.download.TAG_SAVE_TO_DEVICE
import moe.rgsekai.sekaitune.download.enqueueSaveToDeviceBatch
import moe.rgsekai.sekaitune.download.startDownload
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.ui.utils.formatFileSize
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.ConcurrentHashMap
import kotlinx.coroutines.launch
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class DeviceDownloadRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val pausedStore: PausedDeviceDownloadStore,
        private val queueStore: DeviceDownloadQueueStore,
    ) {
        private val workManager = WorkManager.getInstance(context)
        private val dismissedWorkIds = MutableStateFlow<Set<String>>(emptySet())

        private val artworkUriCache = ConcurrentHashMap<String, String>()
        private val noArtworkCache = ConcurrentHashMap.newKeySet<String>()

        fun observeDownloaded(): Flow<List<DownloadEntryUiModel>> =
            callbackFlow {
                val observer =
                    object : ContentObserver(null) {
                        override fun onChange(selfChange: Boolean, uri: Uri?) {
                            launch(Dispatchers.IO) {
                                trySend(queryDeviceDownloads())
                            }
                        }
                    }

                context.contentResolver.registerContentObserver(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    true,
                    observer,
                )

                // Initial emit
                launch(Dispatchers.IO) {
                    trySend(queryDeviceDownloads())
                }

                awaitClose {
                    context.contentResolver.unregisterContentObserver(observer)
                }
            }.flowOn(Dispatchers.IO)

        fun observeInProgress(): Flow<List<DownloadEntryUiModel>> =
            combine(
                workManager.getWorkInfosByTagFlow(TAG_SAVE_TO_DEVICE),
                queueStore.observeQueue(),
                pausedStore.observePaused(),
                dismissedWorkIds,
            ) { workInfos, queuedList, pausedList, dismissed ->
                val activeEntries = workInfos
                    .filter { info ->
                        val sId = info.tags.firstOrNull { it.startsWith("song_id:") }?.removePrefix("song_id:")
                        (info.state == WorkInfo.State.RUNNING ||
                            info.state == WorkInfo.State.ENQUEUED ||
                            info.state == WorkInfo.State.BLOCKED ||
                            info.state == WorkInfo.State.FAILED) &&
                            info.id.toString() !in dismissed &&
                            (sId == null || sId !in dismissed)
                    }
                    .map { info ->
                        val workId = info.id.toString()
                        val progressData = info.progress
                        val percent = progressData.getInt("PROGRESS", 0)
                        val stage = progressData.getString("STAGE") ?: if (info.state == WorkInfo.State.ENQUEUED) "queued" else "running"
                        val songTitle = progressData.getString("SONG_TITLE")
                            ?: info.tags.firstOrNull { it.startsWith("title:") }?.removePrefix("title:")
                            ?: "Exporting song..."
                        val songArtist = progressData.getString("SONG_ARTIST")
                            ?: info.tags.firstOrNull { it.startsWith("artist:") }?.removePrefix("artist:")
                            ?: "Save to Device"
                        val songId = progressData.getString("SONG_ID")
                            ?: info.tags.firstOrNull { it.startsWith("song_id:") }?.removePrefix("song_id:")
                            ?: workId

                        val isFailed = info.state == WorkInfo.State.FAILED
                        val supportingText = when {
                            isFailed -> "$songArtist • Download failed"
                            stage == "queued" -> "$songArtist • Queued"
                            stage == "resolving" -> "$songArtist • Resolving stream..."
                            stage == "downloading" -> "$songArtist • Downloading... $percent%"
                            stage == "artwork" -> "$songArtist • Processing artwork..."
                            stage == "tagging" -> "$songArtist • Tagging and finalizing..."
                            else -> "$songArtist • In Progress"
                        }

                        DownloadEntryUiModel(
                            id = workId,
                            title = songTitle,
                            supportingText = supportingText,
                            thumbnailUrl = null,
                            destinationRoute = null,
                            playbackMetadata = null,
                            durationSeconds = null,
                            songIds = listOf(songId),
                            totalCount = 1,
                            progress = (percent / 100f).coerceIn(0f, 1f),
                            percent = percent,
                            speedBytesPerSecond = 0L,
                            paused = false,
                            failed = isFailed,
                        )
                    }

                val activeSongIds = activeEntries.flatMap { it.songIds }.toMutableSet()

                val queuedEntries = queuedList
                    .filter { item ->
                        !activeSongIds.contains(item.songId) &&
                            item.songId !in dismissed &&
                            "queue_${item.songId}" !in dismissed
                    }
                    .map { item ->
                        activeSongIds.add(item.songId)
                        val isFailed = item.status == QueuedDeviceDownloadStatus.FAILED
                        val supportingText = when {
                            isFailed -> "${item.artist} • Download failed"
                            item.stage == "queued" -> "${item.artist} • Queued"
                            item.stage == "resolving" -> "${item.artist} • Resolving stream..."
                            item.stage == "downloading" -> "${item.artist} • Downloading... ${item.progress}%"
                            item.stage == "artwork" -> "${item.artist} • Processing artwork..."
                            item.stage == "tagging" -> "${item.artist} • Tagging and finalizing..."
                            else -> "${item.artist} • In Progress"
                        }
                        DownloadEntryUiModel(
                            id = "queue_${item.songId}",
                            title = item.title,
                            supportingText = supportingText,
                            thumbnailUrl = null,
                            destinationRoute = null,
                            playbackMetadata = null,
                            durationSeconds = null,
                            songIds = listOf(item.songId),
                            totalCount = 1,
                            progress = (item.progress / 100f).coerceIn(0f, 1f),
                            percent = item.progress,
                            speedBytesPerSecond = 0L,
                            paused = false,
                            failed = isFailed,
                        )
                    }

                val pausedEntries = pausedList
                    .filter { paused -> !activeSongIds.contains(paused.songId) && paused.songId !in dismissed && "paused_${paused.songId}" !in dismissed }
                    .map { paused ->
                        DownloadEntryUiModel(
                            id = "paused_${paused.songId}",
                            title = paused.title,
                            supportingText = "${paused.artist} • Paused",
                            thumbnailUrl = null,
                            destinationRoute = null,
                            playbackMetadata = null,
                            durationSeconds = null,
                            songIds = listOf(paused.songId),
                            totalCount = 1,
                            progress = (paused.progress / 100f).coerceIn(0f, 1f),
                            percent = paused.progress,
                            speedBytesPerSecond = 0L,
                            paused = true,
                            failed = false,
                        )
                    }

                activeEntries + queuedEntries + pausedEntries
            }.flowOn(Dispatchers.IO)

        fun pause(entry: DownloadEntryUiModel) {
            val songId = entry.songIds.firstOrNull()
                ?: entry.id.removePrefix("paused_").removePrefix("queue_")
            val paused = pausedStore.get(songId)
            val artist = paused?.artist
                ?: entry.supportingText?.substringBefore(" •")
                ?: "Unknown Artist"
            val title = paused?.title ?: entry.title

            val runningInBatch = queueStore.getAll().any {
                it.songId == songId && it.status == QueuedDeviceDownloadStatus.RUNNING
            }
            queueStore.remove(songId)

            pausedStore.savePaused(
                songId = songId,
                title = title,
                artist = artist,
                bytesWritten = paused?.bytesWritten ?: 0L,
                totalBytes = paused?.totalBytes ?: 0L,
                progress = entry.percent,
            )
            SaveToDeviceActionReceiver.postPausedNotification(
                context = context,
                songId = songId,
                title = title,
                artist = artist,
                progress = entry.percent,
            )
            if (runningInBatch) {
                workManager.cancelUniqueWork(PlaylistDownloadCoordinatorWorker.UNIQUE_WORK_NAME)
            }
            workManager.cancelAllWorkByTag("song_id:$songId")
            runCatching {
                workManager.cancelWorkById(UUID.fromString(entry.id))
            }
        }

        fun resume(entry: DownloadEntryUiModel) {
            val songId = entry.songIds.firstOrNull()
                ?: entry.id.removePrefix("paused_").removePrefix("queue_")
            dismissedWorkIds.update { it - songId - entry.id - "paused_$songId" - "queue_$songId" }
            val paused = pausedStore.get(songId)
            val title = paused?.title ?: entry.title
            val artist = paused?.artist
                ?: entry.supportingText?.substringBefore(" •")
                ?: "Unknown Artist"

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(SaveToDeviceActionReceiver.getPausedNotificationId(songId))

            pausedStore.remove(songId)
            queueStore.remove(songId)
            startDownload(
                context = context,
                songId = songId,
                title = title,
                artist = artist,
            )
        }

        fun retry(entry: DownloadEntryUiModel) {
            resume(entry)
        }

        fun pauseAll(entries: List<DownloadEntryUiModel>) {
            val targets = entries.filterNot { it.failed }
            if (targets.isEmpty()) return

            workManager.cancelUniqueWork(PlaylistDownloadCoordinatorWorker.UNIQUE_WORK_NAME)
            workManager.cancelAllWorkByTag(TAG_SAVE_TO_DEVICE)

            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(PlaylistDownloadCoordinatorWorker.COORDINATOR_NOTIFICATION_ID)

            val songIds = HashSet<String>(targets.size)
            val pausedItems = ArrayList<PausedDeviceDownload>(targets.size)
            val now = System.currentTimeMillis()
            for (entry in targets) {
                val songId = entry.songIds.firstOrNull()
                    ?: entry.id.removePrefix("paused_").removePrefix("queue_")
                songIds.add(songId)
                val existing = pausedStore.get(songId)
                val artist = existing?.artist
                    ?: entry.supportingText?.substringBefore(" •")
                    ?: "Unknown Artist"
                val title = existing?.title ?: entry.title
                pausedItems.add(
                    PausedDeviceDownload(
                        songId = songId,
                        title = title,
                        artist = artist,
                        bytesWritten = existing?.bytesWritten ?: 0L,
                        totalBytes = existing?.totalBytes ?: 0L,
                        progress = entry.percent,
                        format = existing?.format ?: "mp3",
                        dateModified = now,
                    )
                )
            }
            queueStore.removeAll(songIds)
            pausedStore.saveAllPaused(pausedItems)
        }

        fun resumeAll(entries: List<DownloadEntryUiModel>) {
            val targets = entries.filterNot { it.failed }
            if (targets.isEmpty()) return

            val idsToClear = HashSet<String>(targets.size * 4)
            val songIds = HashSet<String>(targets.size)
            val batchItems = ArrayList<QueuedDeviceDownload>(targets.size)
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

            for (entry in targets) {
                val songId = entry.songIds.firstOrNull()
                    ?: entry.id.removePrefix("paused_").removePrefix("queue_")
                songIds.add(songId)
                idsToClear.add(songId)
                idsToClear.add(entry.id)
                idsToClear.add("paused_$songId")
                idsToClear.add("queue_$songId")

                val paused = pausedStore.get(songId)
                if (paused != null) {
                    notificationManager.cancel(SaveToDeviceActionReceiver.getPausedNotificationId(songId))
                }
                val title = paused?.title ?: entry.title
                val artist = paused?.artist
                    ?: entry.supportingText?.substringBefore(" •")
                    ?: "Unknown Artist"
                batchItems.add(
                    QueuedDeviceDownload(
                        songId = songId,
                        title = title,
                        artist = artist,
                    )
                )
            }

            dismissedWorkIds.update { it - idsToClear }
            pausedStore.removeAll(songIds)
            enqueueSaveToDeviceBatch(context, batchItems)
        }

        fun retryFailed(entries: List<DownloadEntryUiModel>) {
            val failedTargets = entries.filter { it.failed }
            if (failedTargets.isEmpty()) return

            val idsToClear = HashSet<String>(failedTargets.size * 4)
            val songIds = HashSet<String>(failedTargets.size)
            val batchItems = ArrayList<QueuedDeviceDownload>(failedTargets.size)

            for (entry in failedTargets) {
                val songId = entry.songIds.firstOrNull()
                    ?: entry.id.removePrefix("paused_").removePrefix("queue_")
                songIds.add(songId)
                idsToClear.add(songId)
                idsToClear.add(entry.id)
                idsToClear.add("paused_$songId")
                idsToClear.add("queue_$songId")

                val artist = entry.supportingText
                    ?.substringBefore(" •")
                    ?.takeIf { it.isNotBlank() }
                    ?: "Unknown Artist"
                batchItems.add(
                    QueuedDeviceDownload(
                        songId = songId,
                        title = entry.title,
                        artist = artist,
                    )
                )
            }

            dismissedWorkIds.update { it - idsToClear }
            pausedStore.removeAll(songIds)
            enqueueSaveToDeviceBatch(context, batchItems)
        }

        fun cancel(workId: String) {
            dismissedWorkIds.update { it + workId }
            if (workId.startsWith("queue_")) {
                val songId = workId.removePrefix("queue_")
                val runningInBatch = queueStore.getAll().any {
                    it.songId == songId && it.status == QueuedDeviceDownloadStatus.RUNNING
                }
                queueStore.remove(songId)
                if (runningInBatch) {
                    workManager.cancelUniqueWork(PlaylistDownloadCoordinatorWorker.UNIQUE_WORK_NAME)
                }
                return
            }
            runCatching {
                workManager.cancelWorkById(UUID.fromString(workId))
                workManager.pruneWork()
            }
        }

        fun delete(entry: DownloadEntryUiModel) {
            val songId = entry.songIds.firstOrNull()
                ?: entry.id.removePrefix("paused_").removePrefix("queue_")
            dismissedWorkIds.update { it + entry.id + songId + "paused_$songId" + "queue_$songId" }
            val runningInBatch = queueStore.getAll().any {
                it.songId == songId && it.status == QueuedDeviceDownloadStatus.RUNNING
            }
            queueStore.remove(songId)
            if (runningInBatch) {
                workManager.cancelUniqueWork(PlaylistDownloadCoordinatorWorker.UNIQUE_WORK_NAME)
            }
            workManager.cancelAllWorkByTag("song_id:$songId")
            runCatching {
                workManager.cancelWorkById(UUID.fromString(entry.id))
                workManager.pruneWork()
            }
            val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
            notificationManager.cancel(SaveToDeviceActionReceiver.getPausedNotificationId(songId))
            notificationManager.cancel(SaveToDeviceActionReceiver.getForegroundNotificationId(songId))

            pausedStore.remove(songId)
            val partFile = PausedDeviceDownloadStore.getPartFile(context, songId)
            if (partFile.exists()) {
                partFile.delete()
            }

            val uriStr = entry.playbackMetadata?.id ?: entry.id
            if (uriStr.startsWith("content://")) {
                val uri = Uri.parse(uriStr)
                runCatching {
                    context.contentResolver.delete(uri, null, null)
                }
            }
        }

        private fun queryDeviceDownloads(): List<DownloadEntryUiModel> {
            val projection = buildList {
                add(MediaStore.Audio.Media._ID)
                add(MediaStore.Audio.Media.TITLE)
                add(MediaStore.Audio.Media.DISPLAY_NAME)
                add(MediaStore.Audio.Media.ARTIST)
                add(MediaStore.Audio.Media.ALBUM)
                add(MediaStore.Audio.Media.DURATION)
                add(MediaStore.Audio.Media.SIZE)
                add(MediaStore.Audio.Media.MIME_TYPE)
                add(MediaStore.Audio.Media.DATE_MODIFIED)
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add(MediaStore.MediaColumns.RELATIVE_PATH)
                    add(MediaStore.MediaColumns.IS_PENDING)
                } else {
                    add(MediaStore.MediaColumns.DATA)
                }
            }.toTypedArray()

            val selection = buildList {
                add("${MediaStore.Audio.Media.SIZE} > 0")
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    add("${MediaStore.MediaColumns.RELATIVE_PATH} LIKE 'Music/Sekai Tune%'")
                    add("${MediaStore.MediaColumns.IS_PENDING} = 0")
                } else {
                    add("${MediaStore.MediaColumns.DATA} LIKE '%/Music/Sekai Tune/%'")
                }
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    add("is_trashed = 0")
                }
            }.joinToString(" AND ")

            val result = mutableListOf<DownloadEntryUiModel>()

            try {
                context.contentResolver.query(
                    MediaStore.Audio.Media.EXTERNAL_CONTENT_URI,
                    projection,
                    selection,
                    null,
                    "${MediaStore.Audio.Media.DATE_MODIFIED} DESC, ${MediaStore.Audio.Media._ID} DESC",
                )?.use { cursor ->
                    val idIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID)
                    val titleIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE)
                    val displayNameIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DISPLAY_NAME)
                    val artistIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST)
                    val albumIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ALBUM)
                    val durationIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION)
                    val sizeIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.SIZE)
                    val mimeTypeIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.MIME_TYPE)
                    val dateModifiedIndex = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DATE_MODIFIED)

                while (cursor.moveToNext()) {
                    val mediaId = cursor.getLong(idIndex)
                    val contentUri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, mediaId)
                    val title = cursor.getString(titleIndex)?.takeIf(String::isNotBlank)
                        ?: cursor.getString(displayNameIndex)?.substringBeforeLast(".")
                        ?: "Unknown"
                    val artist = cursor.getString(artistIndex)?.takeIf(String::isNotBlank) ?: "Unknown Artist"
                    val album = cursor.getString(albumIndex)?.takeIf(String::isNotBlank) ?: title
                    val durationMs = cursor.getLong(durationIndex)
                    val sizeBytes = cursor.getLong(sizeIndex)
                    val dateModified = cursor.getLong(dateModifiedIndex)
                    val displayName = cursor.getString(displayNameIndex).orEmpty()
                    val mimeType = cursor.getString(mimeTypeIndex).orEmpty()

                    val formatBadge = when {
                        displayName.endsWith(".opus", ignoreCase = true) || mimeType.contains("ogg") || mimeType.contains("opus") -> "OPUS"
                        displayName.endsWith(".flac", ignoreCase = true) || mimeType.contains("flac") -> "FLAC"
                        displayName.endsWith(".m4a", ignoreCase = true) || mimeType.contains("mp4") || mimeType.contains("m4a") || mimeType.contains("aac") -> "M4A"
                        else -> "MP3"
                    }

                    val formattedSize = formatFileSize(sizeBytes)
                    val supportingText = "$artist • $formatBadge • $formattedSize"
                    val artUri = extractArtworkUri(contentUri, dateModified, sizeBytes)

                    val metadata = MediaMetadata(
                        id = contentUri.toString(),
                        title = title,
                        artists = listOf(MediaMetadata.Artist(id = null, name = artist)),
                        duration = (durationMs / 1000).toInt(),
                        thumbnailUrl = artUri,
                        album = MediaMetadata.Album(id = "", title = album),
                        explicit = false,
                        isMusicVideo = false,
                    )

                    result.add(
                        DownloadEntryUiModel(
                            id = contentUri.toString(),
                            title = title,
                            supportingText = supportingText,
                            thumbnailUrl = artUri,
                            destinationRoute = null,
                            playbackMetadata = metadata,
                            durationSeconds = (durationMs / 1000).toInt(),
                            songIds = listOf(contentUri.toString()),
                            totalCount = 1,
                            progress = 1f,
                            percent = 100,
                            speedBytesPerSecond = 0L,
                            paused = false,
                            failed = false,
                        )
                    )
                }
            }
        } catch (e: Exception) {
            Timber.e(e, "Error querying device downloads from MediaStore")
        }

        return result
    }

    private fun extractArtworkUri(contentUri: Uri, dateModified: Long, size: Long): String? {
        val segment = contentUri.lastPathSegment ?: return null
        val cacheKey = "${segment}_${dateModified}_$size"

        val cachedUri = artworkUriCache[cacheKey]
        if (cachedUri != null) return cachedUri
        if (noArtworkCache.contains(cacheKey)) return null

        val dir = java.io.File(context.cacheDir, "device_artwork")
        val jpgFile = java.io.File(dir, "device_art_$cacheKey.jpg")
        if (jpgFile.exists() && jpgFile.length() > 0) {
            val uriStr = Uri.fromFile(jpgFile).toString()
            artworkUriCache[cacheKey] = uriStr
            return uriStr
        }
        val pngFile = java.io.File(dir, "device_art_$cacheKey.png")
        if (pngFile.exists() && pngFile.length() > 0) {
            val uriStr = Uri.fromFile(pngFile).toString()
            artworkUriCache[cacheKey] = uriStr
            return uriStr
        }
        val noneFile = java.io.File(dir, "device_art_$cacheKey.none")
        if (noneFile.exists()) {
            noArtworkCache.add(cacheKey)
            return null
        }

        val retriever = android.media.MediaMetadataRetriever()
        return try {
            retriever.setDataSource(context, contentUri)
            val artworkBytes = retriever.embeddedPicture
            dir.mkdirs()
            if (artworkBytes == null || artworkBytes.isEmpty()) {
                noneFile.createNewFile()
                noArtworkCache.add(cacheKey)
                null
            } else {
                val extension = if (artworkBytes.size > 3 && artworkBytes[0] == 0x89.toByte() && artworkBytes[1] == 0x50.toByte()) "png" else "jpg"
                val file = java.io.File(dir, "device_art_$cacheKey.$extension")
                file.writeBytes(artworkBytes)
                val uriStr = Uri.fromFile(file).toString()
                artworkUriCache[cacheKey] = uriStr
                uriStr
            }
        } catch (e: Exception) {
            null
        } finally {
            runCatching { retriever.release() }
        }
    }
    }
