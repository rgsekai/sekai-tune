/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.playback

import android.content.Context
import android.net.Uri
import androidx.media3.common.C
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.BaseDataSource
import androidx.media3.datasource.DataSpec
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import okhttp3.Call
import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.Request
import timber.log.Timber
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.io.RandomAccessFile
import java.security.MessageDigest
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger

/**
 * Temporarily downloads the playing remote track into a private disposable file
 * so seeks and weak-network stretches read from local disk without stalling.
 */
@UnstableApi
object SmartTrackBuffer {
    private const val TAG = "SmartTrackBuffer"
    private const val DIR_NAME = "smart_track_buffer"
    private const val CHUNK_BYTES = 512L * 1024L
    private const val MAX_KEPT_TRACKS = 2

    enum class State {
        IDLE,
        BUFFERING,
        PARTIALLY_BUFFERED,
        FULLY_BUFFERED,
        BUFFERING_FAILED,
    }

    data class Status(
        val mediaId: String? = null,
        val state: State = State.IDLE,
        val writtenBytes: Long = 0L,
        val totalBytes: Long = 0L,
    ) {
        val fraction: Float
            get() = if (totalBytes > 0L) (writtenBytes.toFloat() / totalBytes.toFloat()).coerceIn(0f, 1f) else 0f
    }

    internal class Entry(
        val mediaId: String,
        val streamUrl: String,
        val file: File,
    ) {
        @Volatile var writtenBytes: Long = 0L
        @Volatile var totalBytes: Long = 0L
        @Volatile var complete: Boolean = false
        val pins = AtomicInteger(0)
        @Volatile var deleted: Boolean = false
    }

    private val _status = MutableStateFlow(Status())
    val status: StateFlow<Status> = _status.asStateFlow()

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val entries = ConcurrentHashMap<String, Entry>()
    private val insertionOrder = ArrayDeque<String>()

    @Volatile
    private var bufferDir: File? = null

    @Volatile
    private var activeJob: Job? = null

    @Volatile
    private var activeMediaId: String? = null

    fun init(context: Context) {
        val dir = File(context.cacheDir, DIR_NAME)
        if (dir.exists()) {
            dir.listFiles()?.forEach { it.delete() }
        } else {
            dir.mkdirs()
        }
        bufferDir = dir
        entries.clear()
        synchronized(insertionOrder) { insertionOrder.clear() }
        _status.value = Status()
    }

    fun release() {
        activeJob?.cancel()
        activeJob = null
        activeMediaId = null
        val keys = entries.keys.toList()
        for (key in keys) {
            entries.remove(key)?.let(::deleteIfUnpinned)
        }
        synchronized(insertionOrder) { insertionOrder.clear() }
        _status.value = Status()
    }

    fun isEligible(
        mediaId: String?,
        url: String?,
    ): Boolean {
        if (mediaId.isNullOrBlank() || url.isNullOrBlank()) return false
        if (mediaId.startsWith("webdav:") || mediaId.startsWith("addon:") || mediaId.startsWith("radio:")) return false
        val uri = runCatching { Uri.parse(url) }.getOrNull() ?: return false
        val scheme = uri.scheme?.lowercase() ?: return false
        if (scheme != "http" && scheme != "https") return false
        val path = uri.path?.lowercase().orEmpty()
        if (path.endsWith(".m3u8") || path.endsWith(".mpd")) return false
        return true
    }

    fun bufferTrack(
        context: Context,
        mediaId: String,
        streamUrl: String,
        headers: Map<String, String>,
        callFactory: Call.Factory,
    ) {
        if (!isEligible(mediaId, streamUrl)) return
        val dir = bufferDir ?: File(context.cacheDir, DIR_NAME).also {
            it.mkdirs()
            bufferDir = it
        }

        val existing = entries[mediaId]
        if (existing != null && existing.streamUrl == streamUrl && (existing.complete || activeMediaId == mediaId)) {
            return
        }

        activeJob?.cancel()
        activeMediaId = mediaId

        if (existing != null && existing.streamUrl != streamUrl) {
            entries.remove(mediaId)?.let(::deleteIfUnpinned)
        }

        val file = File(dir, "${sha256Short(mediaId)}_${System.currentTimeMillis()}.part")
        val entry = Entry(mediaId = mediaId, streamUrl = streamUrl, file = file)
        entries[mediaId] = entry
        evictOldEntriesLocked(mediaId)

        _status.value = Status(mediaId = mediaId, state = State.BUFFERING, writtenBytes = 0L, totalBytes = 0L)

        activeJob =
            scope.launch {
                try {
                    val clen = streamUrl.toHttpUrlOrNull()?.queryParameter("clen")?.toLongOrNull()?.takeIf { it > 0L }
                    if (clen != null) {
                        entry.totalBytes = clen
                        downloadChunked(entry, headers, callFactory, clen)
                    } else {
                        downloadSingleGet(entry, headers, callFactory)
                    }
                    if (entry.complete) {
                        _status.value =
                            Status(
                                mediaId = mediaId,
                                state = State.FULLY_BUFFERED,
                                writtenBytes = entry.writtenBytes,
                                totalBytes = entry.totalBytes,
                            )
                        Timber.tag(TAG).d("Buffered track %s (%d bytes)", mediaId, entry.writtenBytes)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.tag(TAG).w(e, "SmartBuffer failed for %s", mediaId)
                    _status.value =
                        Status(
                            mediaId = mediaId,
                            state = if (entry.writtenBytes > 0L) State.PARTIALLY_BUFFERED else State.BUFFERING_FAILED,
                            writtenBytes = entry.writtenBytes,
                            totalBytes = entry.totalBytes,
                        )
                }
            }
    }

    internal fun openForDataSpec(
        mediaId: String?,
        dataSpec: DataSpec,
    ): SmartBufferDataSource? {
        if (mediaId.isNullOrBlank()) return null
        val entry = entries[mediaId] ?: return null
        if (!entry.complete || entry.deleted || !entry.file.exists()) return null
        return SmartBufferDataSource(entry)
    }

    private suspend fun CoroutineScope.downloadChunked(
        entry: Entry,
        headers: Map<String, String>,
        callFactory: Call.Factory,
        totalBytes: Long,
    ) {
        var offset = 0L
        FileOutputStream(entry.file, false).use { out ->
            while (isActive && offset < totalBytes) {
                val end = minOf(totalBytes - 1L, offset + CHUNK_BYTES - 1L)
                val reqBuilder =
                    Request.Builder()
                        .url(entry.streamUrl)
                        .header("Range", "bytes=$offset-$end")
                headers.forEach { (k, v) -> reqBuilder.header(k, v) }

                callFactory.newCall(reqBuilder.build()).execute().use { response ->
                    if (!response.isSuccessful && response.code != 206) {
                        throw IOException("HTTP ${response.code}")
                    }
                    if (response.code == 200 && offset > 0L) {
                        throw IOException("Server ignored Range header")
                    }
                    val buffer = ByteArray(16 * 1024)
                    val stream = response.body.byteStream()
                    while (isActive) {
                        val read = stream.read(buffer)
                        if (read <= 0) break
                        out.write(buffer, 0, read)
                        offset += read
                        entry.writtenBytes = offset
                    }
                    out.flush()
                    _status.value =
                        Status(
                            mediaId = entry.mediaId,
                            state = State.BUFFERING,
                            writtenBytes = offset,
                            totalBytes = totalBytes,
                        )
                }
            }
        }
        if (offset >= totalBytes) {
            entry.complete = true
        }
    }

    private suspend fun CoroutineScope.downloadSingleGet(
        entry: Entry,
        headers: Map<String, String>,
        callFactory: Call.Factory,
    ) {
        val reqBuilder = Request.Builder().url(entry.streamUrl)
        headers.forEach { (k, v) -> reqBuilder.header(k, v) }

        callFactory.newCall(reqBuilder.build()).execute().use { response ->
            if (!response.isSuccessful) throw IOException("HTTP ${response.code}")
            val contentLength = response.body.contentLength().takeIf { it > 0L } ?: 0L
            if (contentLength > 0L) entry.totalBytes = contentLength

            var written = 0L
            FileOutputStream(entry.file, false).use { out ->
                val buffer = ByteArray(16 * 1024)
                val stream = response.body.byteStream()
                while (isActive) {
                    val read = stream.read(buffer)
                    if (read <= 0) break
                    out.write(buffer, 0, read)
                    written += read
                    entry.writtenBytes = written
                    if (written % (256L * 1024L) < read) {
                        _status.value =
                            Status(
                                mediaId = entry.mediaId,
                                state = State.BUFFERING,
                                writtenBytes = written,
                                totalBytes = entry.totalBytes,
                            )
                    }
                }
                out.flush()
            }
            if (contentLength <= 0L || written >= contentLength) {
                if (entry.totalBytes <= 0L) entry.totalBytes = written
                entry.complete = written > 0L
            }
        }
    }

    private fun evictOldEntriesLocked(keepKey: String) {
        synchronized(insertionOrder) {
            insertionOrder.remove(keepKey)
            insertionOrder.addLast(keepKey)
            while (insertionOrder.size > MAX_KEPT_TRACKS) {
                val oldest = insertionOrder.removeFirst()
                if (oldest != keepKey) {
                    entries.remove(oldest)?.let(::deleteIfUnpinned)
                }
            }
        }
    }

    internal fun releasePin(entry: Entry) {
        if (entry.pins.decrementAndGet() <= 0 && !entries.containsValue(entry)) {
            deleteIfUnpinned(entry)
        }
    }

    private fun deleteIfUnpinned(entry: Entry) {
        if (entry.pins.get() <= 0 && !entry.deleted) {
            entry.deleted = true
            runCatching { entry.file.delete() }
        }
    }

    private fun sha256Short(value: String): String {
        val digest = MessageDigest.getInstance("SHA-256").digest(value.toByteArray())
        return digest.take(8).joinToString("") { "%02x".format(it) }
    }
}

@UnstableApi
internal class SmartBufferDataSource(
    private val entry: SmartTrackBuffer.Entry,
) : BaseDataSource(false) {
    private var raf: RandomAccessFile? = null
    private var uri: Uri? = null
    private var position: Long = 0L
    private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
    private var opened = false

    override fun open(dataSpec: DataSpec): Long {
        uri = dataSpec.uri
        transferInitializing(dataSpec)
        entry.pins.incrementAndGet()
        try {
            val fileRaf = RandomAccessFile(entry.file, "r")
            val available = if (entry.complete) entry.file.length() else entry.writtenBytes
            val start = dataSpec.position.coerceAtLeast(0L)
            if (start > available) {
                fileRaf.close()
                throw IOException("Requested offset $start beyond buffered prefix $available")
            }
            fileRaf.seek(start)
            raf = fileRaf
            position = start
            val total = if (entry.complete) entry.file.length() else entry.totalBytes.takeIf { it > 0L } ?: available
            bytesRemaining =
                if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                    dataSpec.length
                } else {
                    (total - start).coerceAtLeast(0L)
                }
            opened = true
            transferStarted(dataSpec)
            return bytesRemaining
        } catch (e: Exception) {
            SmartTrackBuffer.releasePin(entry)
            throw if (e is IOException) e else IOException(e)
        }
    }

    override fun read(
        buffer: ByteArray,
        offset: Int,
        length: Int,
    ): Int {
        if (length == 0) return 0
        if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT
        val fileRaf = raf ?: return C.RESULT_END_OF_INPUT

        val availableEnd = if (entry.complete) entry.file.length() else entry.writtenBytes
        val maxReadable = (availableEnd - position).coerceAtLeast(0L)
        if (maxReadable == 0L) {
            return if (entry.complete) C.RESULT_END_OF_INPUT else 0
        }
        val toRead = minOf(length.toLong(), bytesRemaining.takeIf { it >= 0L } ?: Long.MAX_VALUE, maxReadable).toInt()
        val read = fileRaf.read(buffer, offset, toRead)
        if (read <= 0) return C.RESULT_END_OF_INPUT
        position += read
        if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
            bytesRemaining -= read
        }
        bytesTransferred(read)
        return read
    }

    override fun getUri(): Uri? = uri

    override fun close() {
        uri = null
        try {
            raf?.close()
        } finally {
            raf = null
            if (opened) {
                opened = false
                SmartTrackBuffer.releasePin(entry)
                transferEnded()
            }
        }
    }
}
