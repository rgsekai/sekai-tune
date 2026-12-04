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
 * Two-layer translucent spline area-graph audio wave driven by [AudioTap] + [SpectrumAnalyzer].
 *
 * - Back layer is taller and softer; front layer is shorter and stronger.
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
    val backTargetBands = remember { FloatArray(BandCount) }
    val backDisplayBands = remember { FloatArray(BandCount) }
    val frontTargetBands = remember { FloatArray(BandCount) }
    val frontDisplayBands = remember { FloatArray(BandCount) }
    val backPath = remember { Path() }
    val frontPath = remember { Path() }
    val pointXs = remember { FloatArray(BandCount + 2) }
    val backYs = remember { FloatArray(BandCount + 2) }
    val frontYs = remember { FloatArray(BandCount + 2) }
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
                            // Map -68 dB .. 0 dB with gentle organic contour so peaks don't flat-top
                            val raw = ((analyzer.levels[i] + 68f) / 68f).coerceIn(0.05f, 0.96f)
                            val contour = 0.85f + 0.15f * sin(phase * 0.9f + i * 1.15f)
                            backTargetBands[i] = (raw * contour).coerceIn(0.06f, 0.96f)

                            val frontIdx = (BandCount - 1 - i)
                            val frontRaw = ((analyzer.levels[frontIdx] + 68f) / 68f).coerceIn(0.05f, 0.92f)
                            val frontContour = 0.82f + 0.18f * sin(phase * 1.1f - i * 0.95f + 1.2f)
                            frontTargetBands[i] = (frontRaw * frontContour).coerceIn(0.05f, 0.92f)
                        }
                    } else {
                        fillIdleTargets(backTargetBands, frontTargetBands, phase, isPlaying)
                    }
                } else if (!shouldTap) {
                    fillIdleTargets(backTargetBands, frontTargetBands, phase, isPlaying)
                }

                // Smooth at 60fps: fast rise, slow fall
                for (i in 0 until BandCount) {
                    val bTarget = backTargetBands[i]
                    val bCurrent = backDisplayBands[i]
                    val bAlpha = if (bTarget > bCurrent) RiseAlpha else FallAlpha
                    backDisplayBands[i] = bCurrent + (bTarget - bCurrent) * bAlpha

                    val fTarget = frontTargetBands[i]
                    val fCurrent = frontDisplayBands[i]
                    val fAlpha = if (fTarget > fCurrent) RiseAlpha else FallAlpha
                    frontDisplayBands[i] = fCurrent + (fTarget - fCurrent) * fAlpha
                }

                frameTick++
            }
        }
    }

    val backTopColor = waveColor.copy(alpha = 0.24f)
    val backMidColor = waveColor.copy(alpha = 0.13f)
    val backBottomColor = waveColor.copy(alpha = 0.02f)
    val frontTopColor = waveColor.copy(alpha = 0.44f)
    val frontMidColor = waveColor.copy(alpha = 0.24f)
    val frontBottomColor = waveColor.copy(alpha = 0.05f)

    Canvas(modifier = modifier) {
        // Read frameTick so Compose invalidates the draw pass without recomposing
        @Suppress("UNUSED_EXPRESSION")
        frameTick

        val w = size.width
        val h = size.height
        if (w <= 0f || h <= 0f) return@Canvas

        val totalPts = BandCount + 2
        pointXs[0] = 0f
        backYs[0] = h * 0.34f
        frontYs[0] = h * 0.44f

        for (i in 0 until BandCount) {
            val frac = (i + 0.5f) / BandCount.toFloat()
            pointXs[i + 1] = w * frac

            val backAmp = backDisplayBands[i].coerceIn(0.04f, 1f)
            backYs[i + 1] = h * (0.38f - backAmp * 0.30f)

            val frontAmp = frontDisplayBands[i].coerceIn(0.04f, 1f)
            frontYs[i + 1] = h * (0.46f - frontAmp * 0.28f)
        }

        pointXs[totalPts - 1] = w
        backYs[totalPts - 1] = h * 0.34f
        frontYs[totalPts - 1] = h * 0.44f

        buildSplineAreaPath(backPath, pointXs, backYs, totalPts, w, h)
        drawPath(
            path = backPath,
            brush = Brush.verticalGradient(
                0f to backTopColor,
                0.55f to backMidColor,
                1f to backBottomColor,
                startY = 0f,
                endY = h,
            ),
        )

        buildSplineAreaPath(frontPath, pointXs, frontYs, totalPts, w, h)
        drawPath(
            path = frontPath,
            brush = Brush.verticalGradient(
                0f to frontTopColor,
                0.55f to frontMidColor,
                1f to frontBottomColor,
                startY = h * 0.14f,
                endY = h,
            ),
        )
    }
}

private fun buildSplineAreaPath(
    path: Path,
    xs: FloatArray,
    ys: FloatArray,
    count: Int,
    width: Float,
    height: Float,
) {
    path.reset()
    path.moveTo(0f, height)
    path.lineTo(xs[0], ys[0])
    for (i in 0 until count - 1) {
        val x0 = xs[i]
        val y0 = ys[i]
        val x1 = xs[i + 1]
        val y1 = ys[i + 1]
        val midX = (x0 + x1) * 0.5f
        path.cubicTo(midX, y0, midX, y1, x1, y1)
    }
    path.lineTo(width, height)
    path.close()
}

private fun fillIdleTargets(
    backOut: FloatArray,
    frontOut: FloatArray,
    phase: Float,
    isPlaying: Boolean,
) {
    val scale = if (isPlaying) 0.36f else 0.16f
    val base = if (isPlaying) 0.22f else 0.10f
    for (i in 0 until BandCount) {
        val b1 = sin(phase + i * 0.85f)
        val b2 = sin(phase * 0.6f - i * 0.45f + PI.toFloat() * 0.25f)
        val bCombined = ((b1 * 0.6f + b2 * 0.4f) + 1f) * 0.5f
        backOut[i] = (base + bCombined * scale).coerceIn(0.06f, 0.78f)

        val f1 = sin(phase * 1.15f - i * 0.75f + 1.4f)
        val f2 = sin(phase * 0.5f + i * 0.55f)
        val fCombined = ((f1 * 0.55f + f2 * 0.45f) + 1f) * 0.5f
        frontOut[i] = (base * 0.9f + fCombined * scale * 0.95f).coerceIn(0.05f, 0.70f)
    }
}
