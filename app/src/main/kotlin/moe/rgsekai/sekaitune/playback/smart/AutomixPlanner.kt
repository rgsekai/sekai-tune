/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 */

package moe.rgsekai.sekaitune.playback.smart

import kotlin.math.abs
import kotlin.math.max
import kotlin.math.min
import kotlin.math.roundToInt

/**
 * Transition style for the Automix blend.
 */
enum class AutomixStyle {
    STANDARD_FADE,
    BASS_SWAP,
    GAPLESS
}

/**
 * Concrete transition plan for a pair of tracks.
 * Independent of ExoPlayer rendering.
 */
data class AutomixPlan(
    val transitionStartMs: Long,
    val transitionEndMs: Long,
    val fadeDurationMs: Long,
    val cueInMs: Long = 0L,
    val incomingPlaybackRate: Float = 1.0f,
    val style: AutomixStyle = AutomixStyle.STANDARD_FADE,
    val bassSwap: Boolean = false,
    val bassSwapFraction: Float = 0.5f,
    val reason: String = "default"
)

object AutomixPlanner {
    const val MIN_AUTOMIX_TRACK_DURATION_MS = 15_000L
    const val MAX_AUTOMIX_FADE_DURATION_MS = 12_000L
    const val DEFAULT_CUE_IN_MAX_MS = 2_000L
    const val GUARD_END_MS = 150L
    private const val MIN_GRID_CONFIDENCE = 0.35f
    private const val MAX_TEMPO_DELTA = 0.06f // +-6%

    /**
     * Compute a concrete transition plan for the active outgoing track into the incoming target.
     * Respects Sekai Tune's [configuredFadeDurationMs] while aligning bars, downbeats,
     * audible boundaries, and optional beat-matched tempo when track analysis is available.
     */
    fun planTransition(
        outgoingDurationMs: Long,
        configuredFadeDurationMs: Long,
        incomingDurationMs: Long = 0L,
        isAutomixEnabled: Boolean = false,
        requestedStyle: AutomixStyle = AutomixStyle.BASS_SWAP,
        cueInOffsetMs: Long = 0L,
        outroOffsetMs: Long = 0L,
        outgoingAnalysis: TrackMixAnalysis? = null,
        incomingAnalysis: TrackMixAnalysis? = null,
        tempoMatchEnabled: Boolean = true,
    ): AutomixPlan {
        if (!isAutomixEnabled || outgoingDurationMs <= 0L) {
            val endMs = max(0L, outgoingDurationMs - GUARD_END_MS)
            val fadeMs = min(configuredFadeDurationMs, endMs)
            return AutomixPlan(
                transitionStartMs = max(0L, endMs - fadeMs),
                transitionEndMs = endMs,
                fadeDurationMs = fadeMs,
                cueInMs = 0L,
                incomingPlaybackRate = 1.0f,
                style = AutomixStyle.STANDARD_FADE,
                bassSwap = false,
                reason = "legacy-or-disabled"
            )
        }

        val resolvedOutro = max(outroOffsetMs, outgoingAnalysis?.outroOffsetMs ?: 0L)
        val safeOutro = resolvedOutro.coerceIn(0L, outgoingDurationMs / 4)
        val rawMixAnchorMs = max(0L, outgoingDurationMs - GUARD_END_MS - safeOutro)

        val resolvedIntro = max(cueInOffsetMs, incomingAnalysis?.introCueMs ?: 0L)
        val maxCueLimit = if (incomingAnalysis?.headGrid != null) 6_000L else DEFAULT_CUE_IN_MAX_MS
        var effectiveCueIn = resolvedIntro.coerceIn(0L, maxCueLimit)

        if (requestedStyle == AutomixStyle.GAPLESS) {
            return AutomixPlan(
                transitionStartMs = rawMixAnchorMs,
                transitionEndMs = rawMixAnchorMs,
                fadeDurationMs = 0L,
                cueInMs = effectiveCueIn,
                incomingPlaybackRate = 1.0f,
                style = AutomixStyle.GAPLESS,
                bassSwap = false,
                bassSwapFraction = 0.5f,
                reason = "automix-gapless"
            )
        }

        val baseFadeMs = configuredFadeDurationMs
            .coerceIn(500L, MAX_AUTOMIX_FADE_DURATION_MS)
            .coerceAtMost(rawMixAnchorMs)

        val outGrid = outgoingAnalysis?.tailGrid?.takeIf { it.confidence >= MIN_GRID_CONFIDENCE }
        val inGrid = incomingAnalysis?.headGrid?.takeIf { it.confidence >= MIN_GRID_CONFIDENCE }

        var transitionEndMs = rawMixAnchorMs
        var effectiveFadeMs = baseFadeMs
        var incomingRate = 1.0f
        var reason = "automix-planned"

        if (outGrid != null && outGrid.barMs > 0.0) {
            // Snap transitionEndMs to an outgoing downbeat at or before rawMixAnchorMs
            val snappedEnd = outGrid.downbeatAtOrBefore(rawMixAnchorMs.toDouble()).toLong()
            if (snappedEnd in (rawMixAnchorMs - outGrid.barMs.toLong() * 2)..rawMixAnchorMs && snappedEnd > 1_000L) {
                transitionEndMs = snappedEnd
            }

            // Snap fade duration to whole bars closest to the user's configured duration
            val barCount = (baseFadeMs / outGrid.barMs).roundToInt().coerceIn(1, 16)
            val barAlignedFade = (barCount * outGrid.barMs).toLong()
                .coerceIn(1_000L, MAX_AUTOMIX_FADE_DURATION_MS)
                .coerceAtMost(transitionEndMs)
            if (abs(barAlignedFade - baseFadeMs) <= outGrid.barMs.toLong()) {
                effectiveFadeMs = barAlignedFade
            }
            reason = "automix-beat-grid"
        }

        if (inGrid != null && inGrid.barMs > 0.0) {
            val snappedCue = inGrid.downbeatAtOrAfter(effectiveCueIn.toDouble()).toLong()
            if (snappedCue in 0L..maxCueLimit) {
                effectiveCueIn = snappedCue
            }
        }

        if (tempoMatchEnabled && outGrid != null && inGrid != null && inGrid.bpm > 0.0) {
            incomingRate = computeTempoMatchRate(outGrid.bpm, inGrid.bpm)
            if (incomingRate != 1.0f) {
                reason = "automix-beat-matched"
            }
        }

        val transitionStartMs = max(0L, transitionEndMs - effectiveFadeMs)
        val useBassSwap = requestedStyle == AutomixStyle.BASS_SWAP

        return AutomixPlan(
            transitionStartMs = transitionStartMs,
            transitionEndMs = transitionEndMs,
            fadeDurationMs = effectiveFadeMs,
            cueInMs = effectiveCueIn,
            incomingPlaybackRate = incomingRate,
            style = requestedStyle,
            bassSwap = useBassSwap,
            bassSwapFraction = 0.5f,
            reason = reason
        )
    }

    internal fun computeTempoMatchRate(outBpm: Double, inBpm: Double): Float {
        if (outBpm <= 0.0 || inBpm <= 0.0) return 1.0f
        val candidates = listOf(outBpm / inBpm, (outBpm * 2.0) / inBpm, outBpm / (inBpm * 2.0))
        val best = candidates.minByOrNull { abs(it - 1.0) } ?: return 1.0f
        return if (abs(best - 1.0) <= MAX_TEMPO_DELTA) {
            best.toFloat().coerceIn(1f - MAX_TEMPO_DELTA, 1f + MAX_TEMPO_DELTA)
        } else {
            1.0f
        }
    }
}
