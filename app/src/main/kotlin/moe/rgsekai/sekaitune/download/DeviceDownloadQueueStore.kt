/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.download

import android.content.Context
import android.content.SharedPreferences
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import org.json.JSONArray
import org.json.JSONObject
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean
import javax.inject.Inject
import javax.inject.Singleton

enum class QueuedDeviceDownloadStatus {
    QUEUED,
    RUNNING,
    FAILED,
}

data class QueuedDeviceDownload(
    val songId: String,
    val title: String,
    val artist: String,
    val status: QueuedDeviceDownloadStatus = QueuedDeviceDownloadStatus.QUEUED,
    val progress: Int = 0,
    val stage: String = "queued",
    val errorMessage: String? = null,
    val addedAt: Long = System.currentTimeMillis(),
)

/**
 * Persistent queue for batch "Save to Device" downloads so large playlists do not rely
 * on brittle WorkManager `.then(...)` chains and individual song failures never abort the batch.
 */
@Singleton
class DeviceDownloadQueueStore
    @Inject
    constructor(
        @ApplicationContext context: Context,
    ) {
        private val prefs: SharedPreferences =
            context.getSharedPreferences("device_download_queue_prefs", Context.MODE_PRIVATE)

        init {
            ensureInitialized()
        }

        private fun ensureInitialized() {
            if (isInitialized.compareAndSet(false, true)) {
                _queueFlow.value = readFromPrefs()
            }
        }

        fun observeQueue(): Flow<List<QueuedDeviceDownload>> {
            ensureInitialized()
            return _queueFlow
        }

        fun getAll(): List<QueuedDeviceDownload> {
            ensureInitialized()
            return _queueFlow.value
        }

        @Synchronized
        fun enqueueAll(items: List<QueuedDeviceDownload>): Int {
            if (items.isEmpty()) return 0
            ensureInitialized()
            val current = readFromPrefs().toMutableList()
            val activeIds = current
                .filter { it.status == QueuedDeviceDownloadStatus.QUEUED || it.status == QueuedDeviceDownloadStatus.RUNNING }
                .mapTo(HashSet()) { it.songId }

            var added = 0
            for (item in items) {
                if (item.songId in activeIds) continue
                // Replace any previous FAILED entry for the same songId
                current.removeAll { it.songId == item.songId }
                current.add(
                    item.copy(
                        status = QueuedDeviceDownloadStatus.QUEUED,
                        progress = 0,
                        stage = "queued",
                        errorMessage = null,
                    )
                )
                activeIds.add(item.songId)
                added++
            }
            if (added > 0) {
                persist(current)
                _queueFlow.value = current
            }
            return added
        }

        @Synchronized
        fun resetRunningToQueued() {
            ensureInitialized()
            val current = readFromPrefs()
            var changed = false
            val updated = current.map { item ->
                if (item.status == QueuedDeviceDownloadStatus.RUNNING) {
                    changed = true
                    item.copy(
                        status = QueuedDeviceDownloadStatus.QUEUED,
                        progress = 0,
                        stage = "queued",
                        errorMessage = null,
                    )
                } else {
                    item
                }
            }
            if (changed) {
                persist(updated)
                _queueFlow.value = updated
            }
        }

        @Synchronized
        fun nextQueued(): QueuedDeviceDownload? {
            ensureInitialized()
            return readFromPrefs().firstOrNull { it.status == QueuedDeviceDownloadStatus.QUEUED }
        }

        @Synchronized
        fun markRunning(songId: String) {
            updateItem(songId) {
                it.copy(
                    status = QueuedDeviceDownloadStatus.RUNNING,
                    stage = "resolving",
                    errorMessage = null,
                )
            }
        }

        @Synchronized
        fun updateProgress(songId: String, progress: Int, stage: String) {
            updateItem(songId) {
                if (it.progress == progress && it.stage == stage && it.status == QueuedDeviceDownloadStatus.RUNNING) {
                    return@updateItem it
                }
                it.copy(
                    status = QueuedDeviceDownloadStatus.RUNNING,
                    progress = progress.coerceIn(0, 100),
                    stage = stage,
                )
            }
        }

        @Synchronized
        fun markCompleted(songId: String) {
            remove(songId)
        }

        @Synchronized
        fun markFailed(songId: String, errorMessage: String?) {
            updateItem(songId) {
                it.copy(
                    status = QueuedDeviceDownloadStatus.FAILED,
                    progress = 0,
                    stage = "failed",
                    errorMessage = errorMessage,
                )
            }
        }

        @Synchronized
        fun remove(songId: String) {
            ensureInitialized()
            val current = readFromPrefs().toMutableList()
            if (current.removeAll { it.songId == songId }) {
                persist(current)
                _queueFlow.value = current
            }
        }

        @Synchronized
        fun removeAll(songIds: Set<String>) {
            if (songIds.isEmpty()) return
            ensureInitialized()
            val current = readFromPrefs().toMutableList()
            if (current.removeAll { it.songId in songIds }) {
                persist(current)
                _queueFlow.value = current
            }
        }

        @Synchronized
        fun clearFailed() {
            ensureInitialized()
            val current = readFromPrefs().toMutableList()
            if (current.removeAll { it.status == QueuedDeviceDownloadStatus.FAILED }) {
                persist(current)
                _queueFlow.value = current
            }
        }

        private inline fun updateItem(songId: String, transform: (QueuedDeviceDownload) -> QueuedDeviceDownload) {
            ensureInitialized()
            val current = readFromPrefs().toMutableList()
            val index = current.indexOfFirst { it.songId == songId }
            if (index < 0) return
            val updated = transform(current[index])
            if (updated == current[index]) return
            current[index] = updated
            persist(current)
            _queueFlow.value = current
        }

        private fun readFromPrefs(): List<QueuedDeviceDownload> {
            val jsonStr = prefs.getString(KEY_QUEUE_LIST, null) ?: return emptyList()
            return try {
                val array = JSONArray(jsonStr)
                val list = ArrayList<QueuedDeviceDownload>(array.length())
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    val statusName = obj.optString("status", QueuedDeviceDownloadStatus.QUEUED.name)
                    val status = runCatching { QueuedDeviceDownloadStatus.valueOf(statusName) }
                        .getOrDefault(QueuedDeviceDownloadStatus.QUEUED)
                    list.add(
                        QueuedDeviceDownload(
                            songId = obj.getString("songId"),
                            title = obj.optString("title", "Unknown Title"),
                            artist = obj.optString("artist", "Unknown Artist"),
                            status = status,
                            progress = obj.optInt("progress", 0),
                            stage = obj.optString("stage", "queued"),
                            errorMessage = obj.optString("errorMessage").takeIf { it.isNotEmpty() },
                            addedAt = obj.optLong("addedAt", System.currentTimeMillis()),
                        )
                    )
                }
                list
            } catch (e: Exception) {
                Timber.e(e, "Error parsing device download queue JSON")
                emptyList()
            }
        }

        private fun persist(list: List<QueuedDeviceDownload>) {
            try {
                val array = JSONArray()
                for (item in list) {
                    val obj = JSONObject().apply {
                        put("songId", item.songId)
                        put("title", item.title)
                        put("artist", item.artist)
                        put("status", item.status.name)
                        put("progress", item.progress)
                        put("stage", item.stage)
                        if (!item.errorMessage.isNullOrBlank()) {
                            put("errorMessage", item.errorMessage)
                        }
                        put("addedAt", item.addedAt)
                    }
                    array.put(obj)
                }
                prefs.edit().putString(KEY_QUEUE_LIST, array.toString()).apply()
            } catch (e: Exception) {
                Timber.e(e, "Error persisting device download queue")
            }
        }

        companion object {
            private const val KEY_QUEUE_LIST = "device_download_queue_json"
            private val _queueFlow = MutableStateFlow<List<QueuedDeviceDownload>>(emptyList())
            private val isInitialized = AtomicBoolean(false)
        }
    }
