/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.backup

import android.content.Context
import android.net.Uri
import androidx.datastore.preferences.core.edit
import androidx.documentfile.provider.DocumentFile
import androidx.work.CoroutineWorker
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import dagger.hilt.EntryPoint
import dagger.hilt.InstallIn
import dagger.hilt.android.EntryPointAccessors
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AutoBackupEnabledKey
import moe.rgsekai.sekaitune.constants.AutoBackupFolderUriKey
import moe.rgsekai.sekaitune.constants.AutoBackupIntervalDaysKey
import moe.rgsekai.sekaitune.constants.AutoBackupLastTimestampKey
import moe.rgsekai.sekaitune.constants.AutoBackupOverwriteKey
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.reportException
import moe.rgsekai.sekaitune.viewmodels.BackupCategory
import moe.rgsekai.sekaitune.viewmodels.BackupRestoreViewModel
import timber.log.Timber
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.concurrent.TimeUnit

val AUTO_BACKUP_INTERVAL_CAPS: List<Int> = listOf(0, 1, 3, 5, 10, 15, 20, 30)
const val DEFAULT_AUTO_BACKUP_INTERVAL_DAYS: Int = 5

fun normalizeAutoBackupIntervalDays(days: Int): Int =
    if (days in AUTO_BACKUP_INTERVAL_CAPS) days else DEFAULT_AUTO_BACKUP_INTERVAL_DAYS

@EntryPoint
@InstallIn(SingletonComponent::class)
interface AutoBackupEntryPoint {
    fun database(): MusicDatabase
}

object AutoBackupScheduler {
    private const val WORK_NAME = "sekai_tune_auto_backup"
    private const val LAUNCH_WORK_NAME = "sekai_tune_auto_backup_on_launch"

    fun sync(
        context: Context,
        enabled: Boolean,
        folderUri: String,
        intervalDays: Int,
        resetSchedule: Boolean,
    ) {
        val workManager = WorkManager.getInstance(context.applicationContext)
        val normalizedDays = normalizeAutoBackupIntervalDays(intervalDays)
        if (!enabled || folderUri.isBlank() || normalizedDays == 0) {
            workManager.cancelUniqueWork(WORK_NAME)
            return
        }
        val request =
            PeriodicWorkRequestBuilder<AutoBackupWorker>(
                normalizedDays.toLong(),
                TimeUnit.DAYS,
            ).build()
        val policy =
            if (resetSchedule) {
                ExistingPeriodicWorkPolicy.UPDATE
            } else {
                ExistingPeriodicWorkPolicy.KEEP
            }
        workManager.enqueueUniquePeriodicWork(WORK_NAME, policy, request)
    }

    suspend fun syncFromPreferences(context: Context) {
        val prefs = context.applicationContext.dataStore.data.first()
        val enabled = prefs[AutoBackupEnabledKey] ?: false
        val folderUri = prefs[AutoBackupFolderUriKey].orEmpty()
        val intervalDays =
            normalizeAutoBackupIntervalDays(
                prefs[AutoBackupIntervalDaysKey] ?: DEFAULT_AUTO_BACKUP_INTERVAL_DAYS,
            )
        sync(
            context = context,
            enabled = enabled,
            folderUri = folderUri,
            intervalDays = intervalDays,
            resetSchedule = false,
        )
        if (enabled && folderUri.isNotBlank() && intervalDays == 0) {
            WorkManager.getInstance(context.applicationContext).enqueueUniqueWork(
                LAUNCH_WORK_NAME,
                ExistingWorkPolicy.KEEP,
                OneTimeWorkRequestBuilder<AutoBackupWorker>().build(),
            )
        }
    }
}

class AutoBackupWorker(
    context: Context,
    params: WorkerParameters,
) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result =
        withContext(Dispatchers.IO) {
            val prefs = applicationContext.dataStore.data.first()
            val enabled = prefs[AutoBackupEnabledKey] ?: false
            val folderUriStr = prefs[AutoBackupFolderUriKey].orEmpty()
            val overwrite = prefs[AutoBackupOverwriteKey] ?: false
            if (!enabled || folderUriStr.isBlank()) {
                return@withContext Result.success()
            }

            val folderUri =
                runCatching { Uri.parse(folderUriStr) }.getOrNull()
                    ?: return@withContext Result.failure()
            val folderDoc = DocumentFile.fromTreeUri(applicationContext, folderUri)
            if (folderDoc == null || !folderDoc.canWrite()) {
                Timber.tag(TAG).w("Auto backup folder is unavailable or not writable: %s", folderUriStr)
                return@withContext Result.failure()
            }

            val appName = applicationContext.getString(R.string.app_name)
            val fixedFileName = "${appName}_AutoBackup.backup"
            val tempFileName = "$fixedFileName.tmp"
            val targetName =
                if (overwrite) {
                    folderDoc.findFile(tempFileName)?.delete()
                    tempFileName
                } else {
                    val formatter = DateTimeFormatter.ofPattern("yyyyMMddHHmmss")
                    "${appName}_${LocalDateTime.now().format(formatter)}.backup"
                }
            val targetDoc =
                folderDoc.createFile("application/octet-stream", targetName)
                    ?: run {
                        Timber.tag(TAG).w("Failed to create auto backup file in %s", folderUriStr)
                        return@withContext Result.retry()
                    }

            return@withContext try {
                val entryPoint =
                    EntryPointAccessors.fromApplication(
                        applicationContext,
                        AutoBackupEntryPoint::class.java,
                    )
                BackupRestoreViewModel.performBackupToUri(
                    context = applicationContext,
                    database = entryPoint.database(),
                    uri = targetDoc.uri,
                    categories = BackupCategory.entries.toSet(),
                )
                if (overwrite) {
                    folderDoc.findFile(fixedFileName)?.delete()
                    if (!targetDoc.renameTo(fixedFileName)) {
                        Timber.tag(TAG).w("Failed to rename %s to %s", tempFileName, fixedFileName)
                    }
                }
                applicationContext.dataStore.edit { mutablePrefs ->
                    mutablePrefs[AutoBackupLastTimestampKey] = System.currentTimeMillis()
                }
                Timber.tag(TAG).d("Auto backup completed: %s", if (overwrite) fixedFileName else targetName)
                Result.success()
            } catch (error: Exception) {
                runCatching { targetDoc.delete() }
                reportException(error)
                Timber.tag(TAG).w(error, "Auto backup failed")
                Result.retry()
            }
        }

    private companion object {
        const val TAG = "AutoBackupWorker"
    }
}
