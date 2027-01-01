/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import kotlinx.coroutines.flow.first
import moe.rgsekai.sekaitune.MainActivity
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.KnownFollowedReleaseIdsKey
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import java.util.concurrent.TimeUnit

object FollowedReleaseNotificationManager {
    private const val CHANNEL_ID = "followed_artist_releases"
    private const val WORK_NAME = "followed_artist_release_check"
    private const val NOTIFICATION_BASE_ID = 7400
    private const val MAX_NOTIFICATIONS_PER_CHECK = 5

    fun createNotificationChannel(context: Context) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel =
                NotificationChannel(
                    CHANNEL_ID,
                    context.getString(R.string.followed_release_channel_name),
                    NotificationManager.IMPORTANCE_DEFAULT,
                ).apply {
                    description = context.getString(R.string.followed_release_channel_desc)
                }
            context.getSystemService(NotificationManager::class.java)?.createNotificationChannel(channel)
        }
    }

    fun schedulePeriodicCheck(context: Context) {
        createNotificationChannel(context)
        val constraints =
            Constraints
                .Builder()
                .setRequiredNetworkType(NetworkType.CONNECTED)
                .setRequiresBatteryNotLow(true)
                .build()

        val request =
            PeriodicWorkRequestBuilder<FollowedReleaseCheckWorker>(
                6,
                TimeUnit.HOURS,
                30,
                TimeUnit.MINUTES,
            ).setConstraints(constraints)
                .build()

        WorkManager.getInstance(context.applicationContext).enqueueUniquePeriodicWork(
            WORK_NAME,
            ExistingPeriodicWorkPolicy.KEEP,
            request,
        )
    }

    fun cancelPeriodicCheck(context: Context) {
        WorkManager.getInstance(context.applicationContext).cancelUniqueWork(WORK_NAME)
    }

    suspend fun seedKnownReleasesIfEmpty(
        context: Context,
        releaseIds: Collection<String>,
    ) {
        if (releaseIds.isEmpty()) return
        context.dataStore.edit { prefs ->
            val current = prefs[KnownFollowedReleaseIdsKey].orEmpty()
            if (current.isEmpty()) {
                prefs[KnownFollowedReleaseIdsKey] = releaseIds.toSet()
            }
        }
    }

    suspend fun processFetchedReleases(
        context: Context,
        releases: List<AlbumItem>,
    ) {
        if (releases.isEmpty()) return
        val prefs = context.dataStore.data.first()
        val knownIds = prefs[KnownFollowedReleaseIdsKey].orEmpty()
        val currentIds = releases.mapTo(HashSet()) { it.id }

        if (knownIds.isEmpty()) {
            context.dataStore.edit { it[KnownFollowedReleaseIdsKey] = currentIds }
            return
        }

        val newReleases = releases.filter { it.id !in knownIds }
        if (newReleases.isEmpty()) return

        context.dataStore.edit { it[KnownFollowedReleaseIdsKey] = knownIds + currentIds }

        newReleases.take(MAX_NOTIFICATIONS_PER_CHECK).forEachIndexed { index, album ->
            showNewReleaseNotification(context, album, index)
        }
    }

    fun showNewReleaseNotification(
        context: Context,
        album: AlbumItem,
        offset: Int = 0,
    ) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
            PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        createNotificationChannel(context)
        val notificationManager =
            context.getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager ?: return

        val intent =
            Intent(context, MainActivity::class.java).apply {
                action = MainActivity.ACTION_OPEN_ALBUM
                data = Uri.parse("sekaitune://album/${album.id}")
                putExtra(MainActivity.EXTRA_ALBUM_ID, album.id)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }

        val pendingIntent =
            PendingIntent.getActivity(
                context,
                album.id.hashCode(),
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )

        val artistName =
            album.artists
                ?.joinToString(", ") { it.name }
                ?.takeIf { it.isNotBlank() }
                ?: context.getString(R.string.followed_artists_new_releases)

        val title = context.getString(R.string.followed_release_notification_title, artistName)
        val notification =
            NotificationCompat
                .Builder(context, CHANNEL_ID)
                .setSmallIcon(R.drawable.new_release)
                .setContentTitle(title)
                .setContentText(album.title)
                .setAutoCancel(true)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setContentIntent(pendingIntent)
                .build()

        notificationManager.notify(NOTIFICATION_BASE_ID + (album.id.hashCode() and 0x0FFF) + offset, notification)
    }
}
