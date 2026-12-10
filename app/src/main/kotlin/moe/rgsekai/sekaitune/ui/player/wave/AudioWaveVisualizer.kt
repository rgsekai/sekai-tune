/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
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
import androidx.compose.ui.graphics.lerp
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
private const val RiseAlpha = 0.55f
private const val FallAlpha = 0.16f

/**
 * Single-layer full-width translucent spline area-graph audio wave driven by [AudioTap] + [SpectrumAnalyzer].
 *
 * - Extends edge-to-edge horizontally and fills all the way to the bottom edge.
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
    bottomFadeColor: Color = Color(0xFF0A0A0D),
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
    val pointXs = remember { FloatArray(BandCount) }
    val pointYs = remember { FloatArray(BandCount) }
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
                            val raw = ((analyzer.levels[i] + 56f) / 52f).coerceIn(0.05f, 1.0f)
                            val contour = 0.72f + 0.28f * sin(phase * 0.9f + i * 1.15f)
                            targetBands[i] = (raw * contour).coerceIn(0.06f, 1.0f)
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

    val opaqueWave = waveColor.copy(alpha = 1f)
    val opaqueFade = bottomFadeColor.copy(alpha = 1f)
    val topColor = lerp(opaqueFade, opaqueWave, 0.84f)
    val midColor = lerp(opaqueFade, opaqueWave, 0.50f)
    val bottomColor = lerp(opaqueFade, opaqueWave, 0.14f)

    Canvas(modifier = modifier) {
        // Read frameTick so Compose invalidates the draw pass without recomposing
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        for (i in 0 until BandCount) {
            pointXs[i] = w * (i / (BandCount - 1).toFloat())
            val amp = displayBands[i].coerceIn(0.04f, 1f)
            // Wave line moves between ~0.03*h (just below lyrics) and ~0.34*h (just above progress bar)
            pointYs[i] = h * (0.34f - amp * 0.31f)
        }

        wavePath.reset()
        wavePath.moveTo(0f, h)
        wavePath.lineTo(pointXs[0], pointYs[0])
        for (i in 0 until BandCount - 1) {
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
                0f to topColor,
                0.50f to midColor,
                1f to bottomColor,
                startY = 0f,
                endY = h,
            ),
        )
    }
}

private fun fillIdleTargets(
    out: FloatArray,
    phase: Float,
    isPlaying: Boolean,
) {
    val scale = if (isPlaying) 0.68f else 0.24f
    val base = if (isPlaying) 0.20f else 0.12f
    for (i in 0 until BandCount) {
        val w1 = sin(phase + i * 0.85f)
        val w2 = sin(phase * 0.6f - i * 0.45f + PI.toFloat() * 0.25f)
        val combined = ((w1 * 0.6f + w2 * 0.4f) + 1f) * 0.5f
        out[i] = (base + combined * scale).coerceIn(0.06f, 0.96f)
    }
}
