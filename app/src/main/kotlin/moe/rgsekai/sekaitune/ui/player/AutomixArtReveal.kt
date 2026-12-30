/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 *
 * Adapted from BitChord's AndroidAutoMixReveal & AutoMixArtworkTuning (GPL-3.0).
 */

package moe.rgsekai.sekaitune.ui.player

import android.graphics.BlendMode
import android.graphics.Paint
import android.graphics.RenderEffect as PlatformRenderEffect
import android.graphics.RuntimeShader
import android.graphics.Shader
import android.os.Build
import androidx.annotation.RequiresApi
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.RenderEffect
import androidx.compose.ui.graphics.asComposeRenderEffect
import androidx.compose.ui.graphics.drawscope.drawIntoCanvas
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.nativeCanvas
import androidx.compose.ui.platform.LocalDensity
import moe.rgsekai.sekaitune.LocalAnimationsDisabled
import kotlin.math.roundToInt
import kotlin.random.Random

object AutomixArtworkTuning {
    private const val LINEAR_REVEAL_WEIGHT = 0.25f
    const val BLUR_START_DP = 20f
    const val BLUR_END_PROGRESS = 0.85f
    const val BLUR_RADIUS_STEPS = 64
    const val NOISE_SCALE = 2.6f
    const val NOISE_SOFTNESS = 0.20f
    const val NOISE_LOW = 0.18f
    const val NOISE_HIGH = 0.82f
    const val NOISE_SEED_SPAN = 32f
    const val NOISE_REFERENCES = 3

    fun ease(progress: Float): Float = progress * progress * (3f - 2f * progress)

    fun revealProgress(progress: Float): Float {
        val p = progress.coerceIn(0f, 1f)
        val smooth = ease(p)
        return smooth + (p - smooth) * LINEAR_REVEAL_WEIGHT
    }
}

private var revealFailed = false
private var cachedBlur: AutomixBlurSteps? = null

/**
 * Modifier for the incoming artwork layer during an Automix transition.
 * Uses an AGSL organic mottled dissolve + progressive blur on API 33+,
 * progressive blur + alpha on API 31-32, and smooth alpha fade on older APIs.
 */
@Composable
fun automixIncomingRevealModifier(
    progressProvider: () -> Float,
    generation: Long,
    blurEnabled: Boolean = true,
): Modifier {
    val animationsDisabled = LocalAnimationsDisabled.current
    val eased: () -> Float = { AutomixArtworkTuning.revealProgress(progressProvider()) }
    val plain = Modifier.graphicsLayer { alpha = eased() }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.S || revealFailed || animationsDisabled) {
        return plain
    }

    val blur = if (blurEnabled) {
        val density = LocalDensity.current.density
        remember(density) {
            cachedBlur?.takeIf { it.density == density }
                ?: AutomixBlurSteps(density).also { cachedBlur = it }
        }
    } else {
        null
    }

    if (Build.VERSION.SDK_INT < Build.VERSION_CODES.TIRAMISU) {
        if (blur == null) return plain
        return Modifier.graphicsLayer {
            val e = eased()
            alpha = e
            renderEffect = if (animationsDisabled || revealFailed) null else blur.at(e)
        }
    }

    val mask = remember(generation) { createAutomixMask(generation) } ?: return plain
    val reveal = mask.modifier(eased) { animationsDisabled }
    if (blur == null) return reveal
    return reveal.graphicsLayer {
        renderEffect = if (animationsDisabled || revealFailed) null else blur.at(eased())
    }
}

@RequiresApi(Build.VERSION_CODES.S)
private class AutomixBlurSteps(val density: Float) {
    private val effects = arrayOfNulls<RenderEffect>(AutomixArtworkTuning.BLUR_RADIUS_STEPS + 1)

    fun at(eased: Float): RenderEffect? {
        if (eased <= 0f || eased >= AutomixArtworkTuning.BLUR_END_PROGRESS) return null
        val remaining = 1f - eased / AutomixArtworkTuning.BLUR_END_PROGRESS
        val step = (remaining * remaining * AutomixArtworkTuning.BLUR_RADIUS_STEPS).roundToInt()
        if (step == 0) return null
        return effects[step] ?: runCatching {
            val radius = AutomixArtworkTuning.BLUR_START_DP * density * step / AutomixArtworkTuning.BLUR_RADIUS_STEPS
            PlatformRenderEffect.createBlurEffect(radius, radius, Shader.TileMode.CLAMP)
                .asComposeRenderEffect()
                .also { effects[step] = it }
        }.onFailure { revealFailed = true }.getOrNull()
    }
}

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private fun createAutomixMask(generation: Long): AutomixIncomingMask? =
    runCatching { AutomixIncomingMask(generation) }
        .onFailure { revealFailed = true }
        .getOrNull()

@RequiresApi(Build.VERSION_CODES.TIRAMISU)
private class AutomixIncomingMask(generation: Long) {
    private val mask = RuntimeShader(MOTTLED_MASK).apply {
        val random = Random(generation)
        setFloatUniform(
            "seedOffset",
            random.nextFloat() * AutomixArtworkTuning.NOISE_SEED_SPAN,
            random.nextFloat() * AutomixArtworkTuning.NOISE_SEED_SPAN,
        )
    }
    private val paint = Paint().apply {
        shader = mask
        blendMode = BlendMode.DST_IN
    }
    private var appliedWidth = 0f
    private var appliedHeight = 0f
    private var appliedProgress = -1f

    fun modifier(eased: () -> Float, reducedMotion: () -> Boolean): Modifier = Modifier.drawWithContent {
        val e = eased()
        if (e <= 0f) return@drawWithContent
        if (e >= 1f) {
            drawContent()
            return@drawWithContent
        }
        drawIntoCanvas { composeCanvas ->
            val canvas = composeCanvas.nativeCanvas
            val width = size.width
            val height = size.height
            if (width <= 0f || height <= 0f) return@drawIntoCanvas
            val useMask = !revealFailed && !reducedMotion() && canvas.isHardwareAccelerated && runCatching {
                if (width != appliedWidth || height != appliedHeight) {
                    mask.setFloatUniform("bounds", width, height)
                    appliedWidth = width
                    appliedHeight = height
                }
                if (e != appliedProgress) {
                    mask.setFloatUniform("progress", e)
                    appliedProgress = e
                }
                true
            }.getOrElse {
                revealFailed = true
                false
            }
            val layer = if (useMask) {
                canvas.saveLayer(0f, 0f, width, height, null)
            } else {
                canvas.saveLayerAlpha(0f, 0f, width, height, (e * 255f).roundToInt())
            }
            try {
                drawContent()
                if (useMask) canvas.drawRect(0f, 0f, width, height, paint)
            } finally {
                canvas.restoreToCount(layer)
            }
        }
    }
}

private val MOTTLED_MASK = """
    uniform float2 bounds;
    uniform float progress;
    uniform float2 seedOffset;

    float hashCell(float2 cell) {
        float n = mod(cell.x * 127.0 + cell.y * 197.0, 251.0);
        n = mod(n * (n + 73.0) + cell.x * 97.0 + cell.y * 53.0, 251.0);
        n = mod(n * (n + 37.0) + cell.x * 31.0 + cell.y * 109.0, 251.0);
        return n / 251.0;
    }

    float valueNoise(float2 point) {
        float2 cell = floor(point);
        float2 f = fract(point);
        f = f * f * (3.0 - 2.0 * f);
        return mix(
            mix(hashCell(cell), hashCell(cell + float2(1.0, 0.0)), f.x),
            mix(hashCell(cell + float2(0.0, 1.0)), hashCell(cell + float2(1.0, 1.0)), f.x),
            f.y
        );
    }

    float revealCoverage(float2 xy) {
        float2 point = xy / bounds * ${AutomixArtworkTuning.NOISE_SCALE} + seedOffset;
        float noise = 0.0;
        float weight = 0.5;
        float total = 0.0;
        for (int i = 0; i < ${AutomixArtworkTuning.NOISE_REFERENCES}; ++i) {
            noise += valueNoise(point) * weight;
            total += weight;
            point = point * 2.0 + float2(3.9, 5.1);
            weight *= 0.5;
        }
        float softness = ${AutomixArtworkTuning.NOISE_SOFTNESS};
        float threshold = mix(1.0 + softness, -softness, progress);
        float field = clamp(
            (noise / total - ${AutomixArtworkTuning.NOISE_LOW}) / (${AutomixArtworkTuning.NOISE_HIGH} - ${AutomixArtworkTuning.NOISE_LOW}),
            0.0,
            1.0
        );
        return smoothstep(threshold - softness, threshold + softness, field);
    }

    half4 main(float2 xy) {
        return half4(0.0, 0.0, 0.0, revealCoverage(xy));
    }
""".trimIndent()
