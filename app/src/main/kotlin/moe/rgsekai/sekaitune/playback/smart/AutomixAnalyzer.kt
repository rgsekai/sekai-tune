/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.playback.smart

import android.content.Context
import android.media.MediaCodec
import android.media.MediaExtractor
import android.media.MediaFormat
import android.net.Uri
import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import timber.log.Timber
import java.nio.ByteOrder
import kotlin.math.ceil
import kotlin.math.floor
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sqrt

/**
 * Constant 4/4 beat and downbeat grid for a track window, in track-relative milliseconds.
 */
data class MixGrid(
    val beatMs: Double,
    val downbeatMs: Double,
    val bpm: Double,
    val confidence: Float,
) {
    val barMs: Double get() = beatMs * BEATS_PER_BAR

    fun downbeatAtOrAfter(timeMs: Double): Double =
        downbeatMs + ceil((timeMs - downbeatMs) / barMs) * barMs

    fun downbeatAtOrBefore(timeMs: Double): Double =
        downbeatMs + floor((timeMs - downbeatMs) / barMs) * barMs

    companion object {
        const val BEATS_PER_BAR = 4
    }
}

data class TrackMixAnalysis(
    val mediaId: String,
    val durationMs: Long,
    val headGrid: MixGrid?,
    val tailGrid: MixGrid?,
    val introCueMs: Long,
    val outroOffsetMs: Long,
    val rmsEnergy: Float,
)

data class PcmWindowAnalysis(
    val grid: MixGrid?,
    val silenceEdgeMs: Long,
    val rmsEnergy: Float,
)

/**
 * Lightweight on-device audio analyzer for Beat-Matched Automix.
 * Decodes head & tail PCM windows with MediaExtractor/MediaCodec and estimates
 * audible boundaries, BPM, beat phase, and 4/4 downbeats without bundling ML models.
 */
object AutomixAnalyzer {
    private const val TAG = "AutomixAnalyzer"
    private const val ANALYSIS_WINDOW_MS = 28_000L
    private const val DECODE_TIMEOUT_MS = 4_000L
    private const val HOP_MS = 20
    private const val MIN_BPM = 68.0
    private const val MAX_BPM = 172.0
    private const val AUDIBLE_RMS_THRESHOLD = 0.008f // ~ -42 dBFS
    private const val MAX_INTRO_TRIM_MS = 4_500L
    private const val MAX_OUTRO_TRIM_MS = 6_000L

    private val cache = LruCache<String, TrackMixAnalysis>(24)

    fun getCached(mediaId: String): TrackMixAnalysis? =
        if (mediaId.isBlank()) null else cache.get(mediaId)

    suspend fun analyze(
        context: Context,
        mediaId: String,
        uri: Uri,
        durationMs: Long,
        headers: Map<String, String> = emptyMap(),
    ): TrackMixAnalysis? {
        if (mediaId.isBlank() || durationMs < AutomixPlanner.MIN_AUTOMIX_TRACK_DURATION_MS) return null
        val scheme = uri.scheme?.lowercase()
        if (scheme != "file" && scheme != "content" && scheme != "android.resource") {
            return null
        }
        cache.get(mediaId)?.let { return it }

        return withContext(Dispatchers.IO) {
            withTimeoutOrNull(DECODE_TIMEOUT_MS) {
                runCatching {
                    val headWindow = decodePcmWindow(
                        context = context,
                        uri = uri,
                        headers = headers,
                        startMs = 0L,
                        maxDurationMs = ANALYSIS_WINDOW_MS.coerceAtMost(durationMs / 2),
                    )
                    val tailStartMs = (durationMs - ANALYSIS_WINDOW_MS).coerceAtLeast(durationMs / 2)
                    val tailWindow = decodePcmWindow(
                        context = context,
                        uri = uri,
                        headers = headers,
                        startMs = tailStartMs,
                        maxDurationMs = (durationMs - tailStartMs).coerceAtLeast(1_000L),
                    )

                    if (headWindow == null && tailWindow == null) return@runCatching null

                    val headAnalysis = headWindow?.let {
                        analyzePcmWindow(
                            samples = it.samples,
                            sampleRate = it.sampleRate,
                            windowStartMs = it.actualStartMs,
                            isHead = true,
                        )
                    }
                    val tailAnalysis = tailWindow?.let {
                        analyzePcmWindow(
                            samples = it.samples,
                            sampleRate = it.sampleRate,
                            windowStartMs = it.actualStartMs,
                            isHead = false,
                        )
                    }

                    val analysis = TrackMixAnalysis(
                        mediaId = mediaId,
                        durationMs = durationMs,
                        headGrid = headAnalysis?.grid,
                        tailGrid = tailAnalysis?.grid,
                        introCueMs = (headAnalysis?.silenceEdgeMs ?: 0L).coerceIn(0L, MAX_INTRO_TRIM_MS),
                        outroOffsetMs = (tailAnalysis?.silenceEdgeMs ?: 0L).coerceIn(0L, MAX_OUTRO_TRIM_MS),
                        rmsEnergy = max(headAnalysis?.rmsEnergy ?: 0f, tailAnalysis?.rmsEnergy ?: 0f),
                    )
                    cache.put(mediaId, analysis)
                    analysis
                }.onFailure { err ->
                    Timber.tag(TAG).d(err, "Automix PCM analysis skipped for %s", mediaId)
                }.getOrNull()
            }
        }
    }

    /**
     * Pure-Kotlin PCM window analyzer: detects audible boundaries and estimates a 4/4 beat grid.
     */
    fun analyzePcmWindow(
        samples: FloatArray,
        sampleRate: Int,
        windowStartMs: Long,
        isHead: Boolean,
    ): PcmWindowAnalysis {
        if (samples.isEmpty() || sampleRate <= 0) {
            return PcmWindowAnalysis(grid = null, silenceEdgeMs = 0L, rmsEnergy = 0f)
        }

        val hopSamples = ((sampleRate * HOP_MS) / 1000).coerceAtLeast(1)
        val numFrames = samples.size / hopSamples
        if (numFrames < 16) {
            return PcmWindowAnalysis(grid = null, silenceEdgeMs = 0L, rmsEnergy = 0f)
        }

        val rmsFrames = FloatArray(numFrames)
        var totalSq = 0.0
        for (f in 0 until numFrames) {
            val base = f * hopSamples
            var sq = 0.0
            for (i in 0 until hopSamples) {
                val s = samples[base + i].toDouble()
                sq += s * s
            }
            totalSq += sq
            rmsFrames[f] = sqrt(sq / hopSamples).toFloat()
        }
        val globalRms = sqrt(totalSq / (numFrames * hopSamples)).toFloat()

        // 1. Audible boundary detection
        val silenceEdgeMs = if (isHead) {
            val firstAudible = rmsFrames.indexOfFirst { it >= AUDIBLE_RMS_THRESHOLD }
            if (firstAudible > 0) (firstAudible * HOP_MS).toLong() else 0L
        } else {
            val lastAudible = rmsFrames.indexOfLast { it >= AUDIBLE_RMS_THRESHOLD }
            if (lastAudible in 0 until numFrames - 1) {
                ((numFrames - 1 - lastAudible) * HOP_MS).toLong()
            } else {
                0L
            }
        }

        // 2. Half-wave rectified energy-flux onset envelope
        val flux = FloatArray(numFrames)
        for (f in 1 until numFrames) {
            val diff = rmsFrames[f] - rmsFrames[f - 1]
            flux[f] = if (diff > 0f) diff else 0f
        }

        val framesPerSec = 1000.0 / HOP_MS
        val minLag = floor((60.0 / MAX_BPM) * framesPerSec).toInt().coerceAtLeast(4)
        val maxLag = ceil((60.0 / MIN_BPM) * framesPerSec).toInt().coerceAtMost(numFrames / 3)
        if (maxLag <= minLag) {
            return PcmWindowAnalysis(grid = null, silenceEdgeMs = silenceEdgeMs, rmsEnergy = globalRms)
        }

        // 3. Autocorrelation over tempo range
        val scores = DoubleArray(maxLag + 1)
        var bestLag = minLag
        var bestScore = 0.0
        var meanScore = 0.0
        var count = 0
        for (lag in minLag..maxLag) {
            var sum = 0.0
            for (i in 0 until numFrames - lag) {
                sum += flux[i] * flux[i + lag]
            }
            val norm = sum / (numFrames - lag)
            scores[lag] = norm
            meanScore += norm
            count++
            if (norm > bestScore) {
                bestScore = norm
                bestLag = lag
            }
        }

        // Prefer musically natural tempo (90-145 BPM) if half/double lag is similarly strong
        val doubleLag = bestLag * 2
        if (doubleLag in minLag..maxLag && scores[doubleLag] >= bestScore * 0.85) {
            val candidateBpm = 60.0 / (doubleLag * HOP_MS / 1000.0)
            if (candidateBpm in 80.0..145.0) {
                bestLag = doubleLag
                bestScore = scores[doubleLag]
            }
        }

        val avg = if (count > 0) meanScore / count else 0.0
        val confidence = if (avg > 1e-9 && bestScore > avg) {
            ((bestScore / avg - 1.0) / 3.0).toFloat().coerceIn(0f, 1f)
        } else {
            0f
        }

        if (confidence < 0.25f) {
            return PcmWindowAnalysis(grid = null, silenceEdgeMs = silenceEdgeMs, rmsEnergy = globalRms)
        }

        val beatMs = bestLag * HOP_MS.toDouble()
        val bpm = 60_000.0 / beatMs

        // 4. Find strongest beat phase within [0, bestLag)
        var bestPhase = 0
        var bestPhaseEnergy = -1.0
        for (phase in 0 until bestLag) {
            var energy = 0.0
            var idx = phase
            while (idx < numFrames) {
                energy += flux[idx]
                idx += bestLag
            }
            if (energy > bestPhaseEnergy) {
                bestPhaseEnergy = energy
                bestPhase = phase
            }
        }

        // 5. Estimate 4/4 downbeat (which of the 4 beats has the strongest onset energy)
        var bestBarOffset = 0
        var bestBarEnergy = -1.0
        for (barOffset in 0 until MixGrid.BEATS_PER_BAR) {
            var energy = 0.0
            var idx = bestPhase + barOffset * bestLag
            while (idx < numFrames) {
                energy += flux[idx]
                idx += bestLag * MixGrid.BEATS_PER_BAR
            }
            if (energy > bestBarEnergy) {
                bestBarEnergy = energy
                bestBarOffset = barOffset
            }
        }

        val downbeatMs = windowStartMs + (bestPhase + bestBarOffset * bestLag) * HOP_MS.toDouble()
        return PcmWindowAnalysis(
            grid = MixGrid(
                beatMs = beatMs,
                downbeatMs = downbeatMs,
                bpm = bpm,
                confidence = confidence,
            ),
            silenceEdgeMs = silenceEdgeMs,
            rmsEnergy = globalRms,
        )
    }

    private data class DecodedPcm(
        val samples: FloatArray,
        val sampleRate: Int,
        val actualStartMs: Long,
    )

    private fun decodePcmWindow(
        context: Context,
        uri: Uri,
        headers: Map<String, String>,
        startMs: Long,
        maxDurationMs: Long,
    ): DecodedPcm? {
        val extractor = MediaExtractor()
        var codec: MediaCodec? = null
        return try {
            extractor.setDataSource(context, uri, headers.ifEmpty { null })
            var audioTrack = -1
            var format: MediaFormat? = null
            for (i in 0 until extractor.trackCount) {
                val trackFormat = extractor.getTrackFormat(i)
                val mime = trackFormat.getString(MediaFormat.KEY_MIME) ?: continue
                if (mime.startsWith("audio/")) {
                    audioTrack = i
                    format = trackFormat
                    break
                }
            }
            if (audioTrack < 0 || format == null) return null

            val mime = format.getString(MediaFormat.KEY_MIME) ?: return null
            val sampleRate = format.getInteger(MediaFormat.KEY_SAMPLE_RATE)
            val channelCount = format.getInteger(MediaFormat.KEY_CHANNEL_COUNT).coerceAtLeast(1)
            extractor.selectTrack(audioTrack)
            if (startMs > 0L) {
                extractor.seekTo(startMs * 1_000L, MediaExtractor.SEEK_TO_CLOSEST_SYNC)
            }
            val actualStartMs = (extractor.sampleTime / 1_000L).coerceAtLeast(0L)

            codec = MediaCodec.createDecoderByType(mime).apply {
                configure(format, null, null, 0)
                start()
            }

            val targetSamples = ((sampleRate * maxDurationMs) / 1000L).toInt().coerceAtLeast(1)
            val out = FloatArray(targetSamples)
            var written = 0
            val info = MediaCodec.BufferInfo()
            var inputDone = false
            var outputDone = false
            val deadlineNs = System.nanoTime() + 2_500_000_000L

            while (!outputDone && written < targetSamples && System.nanoTime() < deadlineNs) {
                if (!inputDone) {
                    val inIdx = codec.dequeueInputBuffer(5_000L)
                    if (inIdx >= 0) {
                        val buf = codec.getInputBuffer(inIdx)
                        if (buf != null) {
                            val size = extractor.readSampleData(buf, 0)
                            if (size < 0) {
                                codec.queueInputBuffer(inIdx, 0, 0, 0L, MediaCodec.BUFFER_FLAG_END_OF_STREAM)
                                inputDone = true
                            } else {
                                val pts = extractor.sampleTime
                                codec.queueInputBuffer(inIdx, 0, size, pts, 0)
                                extractor.advance()
                            }
                        }
                    }
                }

                val outIdx = codec.dequeueOutputBuffer(info, 5_000L)
                if (outIdx >= 0) {
                    val outBuf = codec.getOutputBuffer(outIdx)
                    if (outBuf != null && info.size > 0) {
                        outBuf.position(info.offset)
                        outBuf.limit(info.offset + info.size)
                        val shortBuf = outBuf.order(ByteOrder.LITTLE_ENDIAN).asShortBuffer()
                        val frames = shortBuf.remaining() / channelCount
                        for (f in 0 until frames) {
                            if (written >= targetSamples) break
                            var sum = 0f
                            for (c in 0 until channelCount) {
                                sum += shortBuf.get() / 32768f
                            }
                            out[written++] = sum / channelCount
                        }
                    }
                    codec.releaseOutputBuffer(outIdx, false)
                    if ((info.flags and MediaCodec.BUFFER_FLAG_END_OF_STREAM) != 0) {
                        outputDone = true
                    }
                }
            }

            if (written < sampleRate) null else DecodedPcm(out.copyOf(written), sampleRate, actualStartMs)
        } finally {
            runCatching { codec?.stop() }
            runCatching { codec?.release() }
            runCatching { extractor.release() }
        }
    }
}
