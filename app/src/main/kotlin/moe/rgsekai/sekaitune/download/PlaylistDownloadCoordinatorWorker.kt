/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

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

/**
 * Single foreground coordinator worker that drains [DeviceDownloadQueueStore] sequentially.
 * Isolates per-song failures so one unavailable/broken track never aborts a large playlist.
 */
class PlaylistDownloadCoordinatorWorker(
    context: Context,
    workerParams: WorkerParameters,
) : CoroutineWorker(context, workerParams) {

    override suspend fun doWork(): Result = withContext(Dispatchers.IO) {
        val queueStore = DeviceDownloadQueueStore(applicationContext)
        val pausedStore = PausedDeviceDownloadStore(applicationContext)
        val notificationManager =
            applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        val channelId = "sekai_tune_downloads"

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(channelId, applicationContext.getString(R.string.download_channel_name), NotificationManager.IMPORTANCE_LOW)
            notificationManager.createNotificationChannel(channel)
        }

        queueStore.resetRunningToQueued()

        val initialPending = queueStore.getAll().count { it.status == QueuedDeviceDownloadStatus.QUEUED }
        if (initialPending == 0) {
            return@withContext Result.success()
        }

        val initialBuilder = NotificationCompat.Builder(applicationContext, channelId)
            .setContentTitle(applicationContext.getString(R.string.download_preparing))
            .setContentText(applicationContext.resources.getQuantityString(R.plurals.download_songs_queued, initialPending, initialPending))
            .setSmallIcon(R.drawable.download)
            .setOngoing(true)
            .setProgress(100, 0, true)

        val foregroundInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ForegroundInfo(
                COORDINATOR_NOTIFICATION_ID,
                initialBuilder.build(),
                android.content.pm.ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC,
            )
        } else {
            ForegroundInfo(COORDINATOR_NOTIFICATION_ID, initialBuilder.build())
        }

        try {
            setForeground(foregroundInfo)
        } catch (e: Exception) {
            Timber.w(e, "Foreground service blocked by system, running batch downloads silently.")
        }

        var completedCount = 0
        var failedCount = 0

        while (!isStopped) {
            val next = queueStore.nextQueued() ?: break
            val remainingQueued = queueStore.getAll().count {
                it.status == QueuedDeviceDownloadStatus.QUEUED || it.status == QueuedDeviceDownloadStatus.RUNNING
            }
            val totalBatch = completedCount + failedCount + remainingQueued
            val currentNumber = completedCount + failedCount + 1

            queueStore.markRunning(next.songId)

            val pauseIntent = SaveToDeviceActionReceiver.createPausePendingIntent(
                applicationContext,
                next.songId,
                next.title,
                next.artist,
                COORDINATOR_NOTIFICATION_ID,
            )
            val cancelIntent = SaveToDeviceActionReceiver.createCancelPendingIntent(
                applicationContext,
                next.songId,
                COORDINATOR_NOTIFICATION_ID,
            )

            val notificationBuilder = NotificationCompat.Builder(applicationContext, channelId)
                .setContentTitle(applicationContext.getString(R.string.download_notification_title_numbered, currentNumber, totalBatch, next.title))
                .setContentText(applicationContext.getString(R.string.download_resolving_stream))
                .setSmallIcon(R.drawable.download)
                .setOngoing(true)
                .setProgress(100, 0, true)
                .addAction(R.drawable.pause, applicationContext.getString(R.string.pause), pauseIntent)
                .addAction(R.drawable.close, applicationContext.getString(R.string.cancel), cancelIntent)

            try {
                notificationManager.notify(COORDINATOR_NOTIFICATION_ID, notificationBuilder.build())
            } catch (_: Exception) {}

            val result = DeviceAudioExporter.exportSong(
                context = applicationContext,
                songId = next.songId,
                songTitle = next.title,
                songArtist = next.artist,
                pausedStore = pausedStore,
                isStopped = { isStopped },
                onStageChanged = { stage, progress, statusText ->
                    queueStore.updateProgress(next.songId, progress, stage)
                    val indeterminate = stage == "resolving" || stage == "artwork" || stage == "tagging"
                    notificationBuilder.setProgress(if (indeterminate) 0 else 100, progress, indeterminate)
                    notificationBuilder.setContentText(statusText)
                    try {
                        notificationManager.notify(COORDINATOR_NOTIFICATION_ID, notificationBuilder.build())
                    } catch (_: Exception) {}
                },
                onDownloadProgress = { percent, _, _, etaSec ->
                    queueStore.updateProgress(next.songId, percent, "downloading")
                    notificationBuilder.setProgress(100, percent, false)
                    notificationBuilder.setContentText(applicationContext.getString(R.string.download_progress_eta, percent, etaSec))
                    try {
                        notificationManager.notify(COORDINATOR_NOTIFICATION_ID, notificationBuilder.build())
                    } catch (_: Exception) {}
                },
            )

            when (result) {
                is DeviceExportResult.Success -> {
                    queueStore.markCompleted(next.songId)
                    completedCount++
                }
                is DeviceExportResult.Stopped -> {
                    // Paused or cancelled externally; remove from active queue so it stays in pausedStore if paused
                    queueStore.remove(next.songId)
                    return@withContext Result.success()
                }
                is DeviceExportResult.Failure -> {
                    Timber.w("Song failed in batch (${next.songId} - ${next.title}): ${result.errorMessage}")
                    queueStore.markFailed(next.songId, result.errorMessage)
                    failedCount++
                }
            }
        }

        if (!isStopped) {
            val summaryTitle = if (failedCount > 0) {
                applicationContext.getString(R.string.download_batch_finished_with_failures, completedCount, failedCount)
            } else {
                applicationContext.getString(R.string.download_batch_complete, completedCount)
            }
            val summaryNotification = NotificationCompat.Builder(applicationContext, channelId)
                .setContentTitle(summaryTitle)
                .setContentText(applicationContext.getString(R.string.download_saved_to_folder))
                .setSmallIcon(R.drawable.download)
                .setOngoing(false)
                .setAutoCancel(true)
                .build()
            try {
                notificationManager.notify(COORDINATOR_NOTIFICATION_ID, summaryNotification)
            } catch (_: Exception) {}
        }

        Result.success()
    }

    companion object {
        const val COORDINATOR_NOTIFICATION_ID = 0x534B54
        const val UNIQUE_WORK_NAME = "Playlist_Sequential_Download"
        const val TAG_PLAYLIST_COORDINATOR = "save_to_device_coordinator"
    }
}
