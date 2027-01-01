/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.utils

import android.content.Context
import androidx.work.CoroutineWorker
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.flow.first
import moe.rgsekai.sekaitune.constants.NotifyFollowedReleasesKey
import moe.rgsekai.sekaitune.repository.NewReleaseRepository

class FollowedReleaseCheckWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    @EntryPoint
    @InstallIn(SingletonComponent::class)
    interface WorkerEntryPoint {
        fun newReleaseRepository(): NewReleaseRepository
    }

    override suspend fun doWork(): Result {
        val enabled = applicationContext.dataStore.data.first()[NotifyFollowedReleasesKey] ?: false
        if (!enabled) return Result.success()

        return try {
            val entryPoint =
                EntryPointAccessors.fromApplication(
                    applicationContext,
                    WorkerEntryPoint::class.java,
                )
            val releases =
                entryPoint
                    .newReleaseRepository()
                    .getFollowedArtistReleases(forceRefresh = true)
                    .getOrNull()
                    .orEmpty()
            FollowedReleaseNotificationManager.processFetchedReleases(applicationContext, releases)
            Result.success()
        } catch (t: Throwable) {
            reportException(t)
            Result.retry()
        }
    }
}
