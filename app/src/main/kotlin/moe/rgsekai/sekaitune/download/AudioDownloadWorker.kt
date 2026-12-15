package moe.rgsekai.sekaitune.download

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.work.CoroutineWorker
import androidx.work.ForegroundInfo
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.R
import timber.log.Timber

class AudioDownloadWorker(
    private val context: Context,
    workerParams: WorkerParameters
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val taggedSongId = tags.firstOrNull { it.startsWith("song_id:") }?.removePrefix("song_id:")
        val taggedTitle = tags.firstOrNull { it.startsWith("title:") }?.removePrefix("title:")
        val taggedArtist = tags.firstOrNull { it.startsWith("artist:") }?.removePrefix("artist:")

        val songId = taggedSongId ?: inputData.getString("SONG_ID") ?: return@withContext Result.failure()
        val songTitle = taggedTitle ?: inputData.getString("SONG_TITLE") ?: applicationContext.getString(R.string.download_unknown_title)
        val songArtist = taggedArtist ?: inputData.getString("SONG_ARTIST") ?: applicationContext.getString(R.string.download_unknown_artist)
        val currentSongNumber = inputData.getInt("CURRENT_SONG_NUMBER", 1)
        val totalSongs = inputData.getInt("TOTAL_SONGS", 1)

        val pausedStore = PausedDeviceDownloadStore(applicationContext)
        val notificationManager = applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "sekai_tune_downloads"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, applicationContext.getString(R.string.download_channel_name), NotificationManager.IMPORTANCE_LOW)
            notificationManager.createNotificationChannel(channel)
        }

        val foregroundNotificationId = SaveToDeviceActionReceiver.getForegroundNotificationId(songId)
        val pausedNotificationId = SaveToDeviceActionReceiver.getPausedNotificationId(songId)
        notificationManager.cancel(pausedNotificationId)

        val pauseIntent = SaveToDeviceActionReceiver.createPausePendingIntent(
            applicationContext,
            songId,
            songTitle,
            songArtist,
            foregroundNotificationId
        )
        val cancelIntent = SaveToDeviceActionReceiver.createCancelPendingIntent(
            applicationContext,
            songId,
            foregroundNotificationId
        )

        val notificationTitle = if (totalSongs > 1) {
            applicationContext.getString(R.string.download_notification_title_numbered, currentSongNumber, totalSongs, songTitle)
        } else {
            applicationContext.getString(R.string.download_notification_title, songTitle)
        }

        val notificationBuilder = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(notificationTitle)
            .setContentText(applicationContext.getString(R.string.download_resolving_stream))
            .setSmallIcon(R.drawable.download)
            .setOngoing(true)
            .setProgress(100, 0, true)
            .addAction(R.drawable.pause, applicationContext.getString(R.string.pause), pauseIntent)
            .addAction(R.drawable.close, applicationContext.getString(R.string.cancel), cancelIntent)

        val foregroundInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                foregroundNotificationId,
                notificationBuilder.build(),
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC
            )
        } else {
            ForegroundInfo(foregroundNotificationId, notificationBuilder.build())
        }

        try {
            setForeground(foregroundInfo)
        } catch (e: Exception) {
            Timber.w(e, "Foreground service blocked by system, running silently.")
        }

        val result = DeviceAudioExporter.exportSong(
            context = applicationContext,
            songId = songId,
            songTitle = songTitle,
            songArtist = songArtist,
            pausedStore = pausedStore,
            isStopped = { isStopped },
            onStageChanged = { stage, progress, statusText ->
                val indeterminate = stage == "resolving" || stage == "artwork" || stage == "tagging"
                notificationBuilder.setProgress(if (indeterminate) 0 else 100, progress, indeterminate)
                notificationBuilder.setContentText(statusText)
                try { notificationManager.notify(foregroundNotificationId, notificationBuilder.build()) } catch (_: Exception) {}

                setProgressAsync(
                    androidx.work.workDataOf(
                        "PROGRESS" to progress,
                        "STAGE" to stage,
                        "SONG_ID" to songId,
                        "SONG_TITLE" to songTitle,
                        "SONG_ARTIST" to songArtist,
                    )
                )
            },
            onDownloadProgress = { percent, bytesWritten, totalBytes, etaSec ->
                notificationBuilder.setProgress(100, percent, false)
                notificationBuilder.setContentText(applicationContext.getString(R.string.download_progress_eta, percent, etaSec))
                try { notificationManager.notify(foregroundNotificationId, notificationBuilder.build()) } catch (_: Exception) {}

                setProgressAsync(
                    androidx.work.workDataOf(
                        "PROGRESS" to percent,
                        "STAGE" to "downloading",
                        "BYTES_WRITTEN" to bytesWritten,
                        "TOTAL_BYTES" to totalBytes,
                        "SONG_ID" to songId,
                        "SONG_TITLE" to songTitle,
                        "SONG_ARTIST" to songArtist,
                    )
                )
            },
        )

        when (result) {
            is DeviceExportResult.Success -> {
                notificationManager.cancel(pausedNotificationId)
                notificationBuilder.setContentText(applicationContext.getString(R.string.device_download_complete))
                notificationBuilder.setProgress(100, 100, false)
                notificationBuilder.setOngoing(false)
                try { notificationManager.notify(foregroundNotificationId, notificationBuilder.build()) } catch (_: Exception) {}
                Result.success()
            }
            is DeviceExportResult.Stopped -> {
                Timber.d("AudioDownloadWorker stopped for songId=$songId")
                Result.failure()
            }
            is DeviceExportResult.Failure -> {
                notificationBuilder.setContentText(applicationContext.getString(R.string.download_failed_with_reason, result.errorMessage))
                notificationBuilder.setProgress(0, 0, false)
                notificationBuilder.setOngoing(false)
                try { notificationManager.notify(foregroundNotificationId, notificationBuilder.build()) } catch (_: Exception) {}
                Result.failure()
            }
        }
    }
}
