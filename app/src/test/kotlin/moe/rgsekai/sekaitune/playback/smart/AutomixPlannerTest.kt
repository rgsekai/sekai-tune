/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 */

package moe.rgsekai.sekaitune.playback.smart

import androidx.media3.common.Player
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AutomixPlannerTest {

    @Test
    fun planTransition_whenAutomixDisabled_returnsStandardFade() {
        val plan = AutomixPlanner.planTransition(
            outgoingDurationMs = 180_000L,
            configuredFadeDurationMs = 5_000L,
            isAutomixEnabled = false
        )

        assertEquals(0L, plan.cueInMs)
        assertEquals(180_000L - AutomixPlanner.GUARD_END_MS, plan.transitionEndMs)
        assertEquals(5_000L, plan.fadeDurationMs)
        assertEquals(AutomixStyle.STANDARD_FADE, plan.style)
        assertFalse(plan.bassSwap)
    }

    @Test
    fun planTransition_whenAutomixEnabled_calculatesSmartTimings() {
        val plan = AutomixPlanner.planTransition(
            outgoingDurationMs = 200_000L,
            configuredFadeDurationMs = 6_000L,
            isAutomixEnabled = true,
            cueInOffsetMs = 350L
        )

        assertEquals(350L, plan.cueInMs)
        assertEquals(200_000L - AutomixPlanner.GUARD_END_MS, plan.transitionEndMs)
        assertEquals(6_000L, plan.fadeDurationMs)
        assertEquals(plan.transitionEndMs - 6_000L, plan.transitionStartMs)
        assertEquals(AutomixStyle.BASS_SWAP, plan.style)
        assertTrue(plan.bassSwap)
        assertEquals(0.5f, plan.bassSwapFraction, 0.001f)
    }

    @Test
    fun planTransition_withOutroOffset_shiftsAnchorEarly() {
        val plan = AutomixPlanner.planTransition(
            outgoingDurationMs = 240_000L,
            configuredFadeDurationMs = 8_000L,
            isAutomixEnabled = true,
            outroOffsetMs = 3_000L
        )

        val expectedAnchor = 240_000L - AutomixPlanner.GUARD_END_MS - 3_000L
        assertEquals(expectedAnchor, plan.transitionEndMs)
        assertEquals(expectedAnchor - 8_000L, plan.transitionStartMs)
    }

    @Test
    fun automixPolicy_supportedPlayback_returnsTrue() {
        val context = AutomixContext(
            automixEnabled = true,
            crossfadeEnabled = true,
            isTogetherActive = false,
            isCasting = false,
            repeatMode = Player.REPEAT_MODE_ALL,
            currentDurationMs = 180_000L,
            isSameAlbum = false
        )

        assertTrue(AutomixPolicy.isAutomixSupported(context))
    }

    @Test
    fun automixPolicy_gatedConditions_returnFalse() {
        val base = AutomixContext(
            automixEnabled = true,
            crossfadeEnabled = true,
            isTogetherActive = false,
            isCasting = false,
            repeatMode = Player.REPEAT_MODE_ALL,
            currentDurationMs = 180_000L,
            isSameAlbum = false
        )

        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(automixEnabled = false)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(crossfadeEnabled = false)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(isTogetherActive = true)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(isCasting = true)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(repeatMode = Player.REPEAT_MODE_ONE)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(currentDurationMs = 500L)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(currentDurationMs = 10_000L)))
        assertFalse(AutomixPolicy.isAutomixSupported(base.copy(isSameAlbum = true)))
    }

    @Test
    fun planTransition_respectsRequestedStyle() {
        val smoothPlan = AutomixPlanner.planTransition(
            outgoingDurationMs = 200_000L,
            configuredFadeDurationMs = 6_000L,
            isAutomixEnabled = true,
            requestedStyle = AutomixStyle.STANDARD_FADE
        )
        assertEquals(AutomixStyle.STANDARD_FADE, smoothPlan.style)
        assertFalse(smoothPlan.bassSwap)
        assertEquals(6_000L, smoothPlan.fadeDurationMs)

        val gaplessPlan = AutomixPlanner.planTransition(
            outgoingDurationMs = 200_000L,
            configuredFadeDurationMs = 6_000L,
            isAutomixEnabled = true,
            requestedStyle = AutomixStyle.GAPLESS
        )
        assertEquals(AutomixStyle.GAPLESS, gaplessPlan.style)
        assertFalse(gaplessPlan.bassSwap)
        assertEquals(0L, gaplessPlan.fadeDurationMs)
        assertEquals(gaplessPlan.transitionEndMs, gaplessPlan.transitionStartMs)
    }

    @Test
    fun automixPolicy_mixAlbumTracksTrue_allowsSameAlbum() {
        val context = AutomixContext(
            automixEnabled = true,
            crossfadeEnabled = true,
            isTogetherActive = false,
            isCasting = false,
            repeatMode = Player.REPEAT_MODE_ALL,
            currentDurationMs = 180_000L,
            isSameAlbum = true,
            mixAlbumTracks = true,
        )
        assertTrue(AutomixPolicy.isAutomixSupported(context))
    }

    @Test
    fun planTransition_withBeatGrids_alignsDownbeatAndTempo() {
        val outGrid = MixGrid(beatMs = 500.0, downbeatMs = 180_000.0, bpm = 120.0, confidence = 0.85f)
        val inGrid = MixGrid(beatMs = 517.24, downbeatMs = 1_200.0, bpm = 116.0, confidence = 0.85f)

        val outAnalysis = TrackMixAnalysis(
            mediaId = "out",
            durationMs = 200_000L,
            headGrid = null,
            tailGrid = outGrid,
            introCueMs = 0L,
            outroOffsetMs = 1_500L,
            rmsEnergy = 0.2f,
        )
        val inAnalysis = TrackMixAnalysis(
            mediaId = "in",
            durationMs = 210_000L,
            headGrid = inGrid,
            tailGrid = null,
            introCueMs = 800L,
            outroOffsetMs = 0L,
            rmsEnergy = 0.2f,
        )

        val plan = AutomixPlanner.planTransition(
            outgoingDurationMs = 200_000L,
            configuredFadeDurationMs = 8_000L,
            incomingDurationMs = 210_000L,
            isAutomixEnabled = true,
            outgoingAnalysis = outAnalysis,
            incomingAnalysis = inAnalysis,
            tempoMatchEnabled = true,
        )

        assertEquals(8_000L, plan.fadeDurationMs)
        assertEquals(198_000L, plan.transitionEndMs)
        assertEquals(1_200L, plan.cueInMs)
        assertEquals(120f / 116f, plan.incomingPlaybackRate, 0.005f)
        assertEquals("automix-beat-matched", plan.reason)
    }

    @Test
    fun planTransition_tempoOutOfRange_keepsRateOne() {
        val outGrid = MixGrid(beatMs = 500.0, downbeatMs = 180_000.0, bpm = 120.0, confidence = 0.85f)
        val inGrid = MixGrid(beatMs = 666.67, downbeatMs = 500.0, bpm = 90.0, confidence = 0.85f)

        val plan = AutomixPlanner.planTransition(
            outgoingDurationMs = 200_000L,
            configuredFadeDurationMs = 6_000L,
            isAutomixEnabled = true,
            outgoingAnalysis = TrackMixAnalysis("out", 200_000L, null, outGrid, 0L, 0L, 0.2f),
            incomingAnalysis = TrackMixAnalysis("in", 200_000L, inGrid, null, 0L, 0L, 0.2f),
            tempoMatchEnabled = true,
        )

        assertEquals(1.0f, plan.incomingPlaybackRate, 0.0001f)
    }

    @Test
    fun automixAnalyzer_detectsSilenceAndBeatGrid() {
        val sampleRate = 10_000
        val totalSeconds = 12
        val samples = FloatArray(sampleRate * totalSeconds)
        for (beat in 2..22) {
            val startSample = (beat * 0.5 * sampleRate).toInt()
            val len = (0.04 * sampleRate).toInt()
            for (i in 0 until len) {
                if (startSample + i < samples.size) {
                    samples[startSample + i] = if (beat % 4 == 2) 0.8f else 0.4f
                }
            }
        }

        val result = AutomixAnalyzer.analyzePcmWindow(
            samples = samples,
            sampleRate = sampleRate,
            windowStartMs = 0L,
            isHead = true,
        )

        assertTrue(result.silenceEdgeMs >= 900L)
        assertTrue(result.grid != null)
        assertEquals(120.0, result.grid!!.bpm, 6.0)
    }
}
