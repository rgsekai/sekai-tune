/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.playback

import android.os.SystemClock
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlin.time.Duration.Companion.minutes

class SleepTimer(
    private val scope: CoroutineScope,
    val player: Player,
    private val isFadeOutEnabled: () -> Boolean = { true },
    private val fadeOutDurationSeconds: () -> Int = { DEFAULT_FADE_OUT_SECONDS },
    private val onVolumeFactorChanged: (Float) -> Unit = {},
) : Player.Listener {
    private var sleepTimerJob: Job? = null
    var triggerTime by mutableStateOf(-1L)
        private set
    var pauseWhenSongEnd by mutableStateOf(false)
        private set
    val isActive: Boolean
        get() = triggerTime != -1L || pauseWhenSongEnd

    fun start(minute: Int) {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        onVolumeFactorChanged(1f)
        if (minute == -1) {
            pauseWhenSongEnd = true
        } else {
            val totalDurationMs = minute.minutes.inWholeMilliseconds
            val deadlineElapsed = SystemClock.elapsedRealtime() + totalDurationMs
            triggerTime = System.currentTimeMillis() + totalDurationMs
            sleepTimerJob =
                scope.launch {
                    var lastFactor = 1f
                    while (isActive) {
                        val remainingMs = (deadlineElapsed - SystemClock.elapsedRealtime()).coerceAtLeast(0L)
                        if (remainingMs <= 0L) break

                        val fadeEnabled = isFadeOutEnabled()
                        val fadeDurationMs =
                            fadeOutDurationSeconds()
                                .coerceIn(MIN_FADE_OUT_SECONDS, MAX_FADE_OUT_SECONDS) * 1000L

                        val factor =
                            if (fadeEnabled && remainingMs < fadeDurationMs) {
                                (remainingMs.toFloat() / fadeDurationMs.toFloat()).coerceIn(0f, 1f)
                            } else {
                                1f
                            }

                        if (factor != lastFactor) {
                            lastFactor = factor
                            onVolumeFactorChanged(factor)
                        }

                        val stepDelayMs =
                            if (fadeEnabled && remainingMs <= fadeDurationMs) {
                                FADE_STEP_INTERVAL_MS
                            } else {
                                (remainingMs - fadeDurationMs).coerceIn(100L, 1_000L)
                            }
                        delay(stepDelayMs)
                    }

                    player.pause()
                    triggerTime = -1L
                    if (lastFactor != 1f) {
                        onVolumeFactorChanged(1f)
                    }
                }
        }
    }

    fun clear() {
        sleepTimerJob?.cancel()
        sleepTimerJob = null
        pauseWhenSongEnd = false
        triggerTime = -1L
        onVolumeFactorChanged(1f)
    }

    companion object {
        const val MIN_FADE_OUT_SECONDS = 30
        const val MAX_FADE_OUT_SECONDS = 120
        const val DEFAULT_FADE_OUT_SECONDS = 30
        private const val FADE_STEP_INTERVAL_MS = 100L
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (pauseWhenSongEnd) {
            pauseWhenSongEnd = false
            player.pause()
        }
    }

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        if (playbackState == Player.STATE_ENDED && pauseWhenSongEnd) {
            pauseWhenSongEnd = false
            player.pause()
        }
    }
}




