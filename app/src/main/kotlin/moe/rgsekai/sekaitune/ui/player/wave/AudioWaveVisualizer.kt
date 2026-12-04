/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.wave

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import kotlinx.coroutines.isActive
import moe.rgsekai.sekaitune.eq.audio.AudioTap
import moe.rgsekai.sekaitune.eq.audio.SpectrumAnalyzer
import kotlin.math.PI
import kotlin.math.sin

private val WaveBands = doubleArrayOf(
    65.0,
    130.0,
    260.0,
    520.0,
    1000.0,
    2000.0,
    4000.0,
    8000.0,
    12000.0,
)

private const val FftIntervalNanos = 33_333_333L // ~30 Hz
private const val BandCount = 9
private const val RiseAlpha = 0.45f
private const val FallAlpha = 0.10f

/**
 * Translucent area-graph audio wave driven by [AudioTap] + [SpectrumAnalyzer].
 *
 * - Listens to [AudioTap] only while [isPlaying] && [isPlayerExpanded] && ![isPreview] && lifecycle is resumed.
 * - Falls back smoothly to a subtle procedural idle wave when [AudioTap.isLive] is false (Cast, paused, buffering).
 * - Pre-allocates [Path] and band arrays in `remember` so zero allocations occur inside [Canvas].
 */
@Composable
fun AudioWaveVisualizer(
    waveColor: Color,
    isPlaying: Boolean,
    isPlayerExpanded: Boolean,
    isPreview: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val lifecycleOwner = LocalLifecycleOwner.current
    var isResumed by remember {
        mutableStateOf(lifecycleOwner.lifecycle.currentState.isAtLeast(Lifecycle.State.RESUMED))
    }

    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> isResumed = true
                Lifecycle.Event.ON_PAUSE, Lifecycle.Event.ON_STOP -> isResumed = false
                else -> Unit
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val shouldTap = isPlaying && isPlayerExpanded && !isPreview && isResumed

    DisposableEffect(shouldTap) {
        if (shouldTap) {
            AudioTap.listen()
        }
        onDispose {
            if (shouldTap) {
                AudioTap.stopListening()
            }
        }
    }

    val analyzer = remember { SpectrumAnalyzer(WaveBands) }
    val targetBands = remember { FloatArray(BandCount) }
    val displayBands = remember { FloatArray(BandCount) }
    val wavePath = remember { Path() }
    val pointXs = remember { FloatArray(BandCount + 2) }
    val pointYs = remember { FloatArray(BandCount + 2) }
    var frameTick by remember { mutableIntStateOf(0) }

    LaunchedEffect(isPlaying, isPlayerExpanded, isPreview, isResumed) {
        if (!isPlayerExpanded && !isPreview) return@LaunchedEffect

        var lastFftNanos = 0L
        var phase = 0f
        var lastNanos = 0L

        while (isActive) {
            withFrameNanos { frameNanos ->
                val dt = if (lastNanos == 0L) 0.016f else ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0f, 0.05f)
                lastNanos = frameNanos
                phase += dt * (if (isPlaying) 2.2f else 0.7f)

                if (shouldTap && frameNanos - lastFftNanos >= FftIntervalNanos) {
                    lastFftNanos = frameNanos
                    val live = analyzer.update()
                    if (live) {
                        for (i in 0 until BandCount) {
                            // Map -72 dB .. -6 dB to 0.05f .. 1.0f
                            val norm = ((analyzer.levels[i] + 72f) / 66f).coerceIn(0.05f, 1f)
                            targetBands[i] = norm
                        }
                    } else {
                        fillIdleTargets(targetBands, phase, isPlaying)
                    }
                } else if (!shouldTap) {
                    fillIdleTargets(targetBands, phase, isPlaying)
                }

                // Smooth at 60fps: fast rise, slow fall
                for (i in 0 until BandCount) {
                    val target = targetBands[i]
                    val current = displayBands[i]
                    val alpha = if (target > current) RiseAlpha else FallAlpha
                    displayBands[i] = current + (target - current) * alpha
                }

                frameTick++
            }
        }
    }

    val topColor = waveColor.copy(alpha = 0.42f)
    val bottomColor = waveColor.copy(alpha = 0.04f)

    Canvas(modifier = modifier) {
        // Read frameTick so Compose invalidates the draw pass without recomposing
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        // Build control points with anchored edges at x = 0 and x = w
        val totalPts = BandCount + 2
        pointXs[0] = 0f
        pointYs[0] = h * 0.88f
        for (i in 0 until BandCount) {
            val frac = (i + 0.5f) / BandCount.toFloat()
            pointXs[i + 1] = w * frac
            val amp = displayBands[i].coerceIn(0.04f, 1f)
            // Keep peaks inside [0.12*h, 0.90*h]
            pointYs[i + 1] = h * (0.92f - amp * 0.78f)
        }
        pointXs[totalPts - 1] = w
        pointYs[totalPts - 1] = h * 0.88f

        wavePath.reset()
        wavePath.moveTo(0f, h)
        wavePath.lineTo(pointXs[0], pointYs[0])

        for (i in 0 until totalPts - 1) {
            val x0 = pointXs[i]
            val y0 = pointYs[i]
            val x1 = pointXs[i + 1]
            val y1 = pointYs[i + 1]
            val midX = (x0 + x1) * 0.5f
            wavePath.cubicTo(midX, y0, midX, y1, x1, y1)
        }

        wavePath.lineTo(w, h)
        wavePath.close()

        drawPath(
            path = wavePath,
            brush = Brush.verticalGradient(
                colors = listOf(topColor, bottomColor),
                startY = 0f,
                endY = h,
            ),
        )
    }
}

private fun fillIdleTargets(out: FloatArray, phase: Float, isPlaying: Boolean) {
    val scale = if (isPlaying) 0.34f else 0.14f
    val base = if (isPlaying) 0.20f else 0.10f
    for (i in 0 until BandCount) {
        val wave1 = sin(phase + i * 0.85f)
        val wave2 = sin(phase * 0.6f - i * 0.45f + PI.toFloat() * 0.25f)
        val combined = ((wave1 * 0.6f + wave2 * 0.4f) + 1f) * 0.5f
        out[i] = (base + combined * scale).coerceIn(0.06f, 0.75f)
    }
}
