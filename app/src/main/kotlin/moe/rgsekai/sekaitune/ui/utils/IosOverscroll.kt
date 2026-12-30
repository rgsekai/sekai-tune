/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Adapted from Convx / BitChord IosOverscroll.kt (GPL-3.0)
 */

package moe.rgsekai.sekaitune.ui.utils

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animate
import androidx.compose.animation.core.spring
import androidx.compose.foundation.OverscrollEffect
import androidx.compose.foundation.OverscrollFactory
import androidx.compose.runtime.Composable
import androidx.compose.runtime.MutableFloatState
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.layout.Measurable
import androidx.compose.ui.layout.MeasureResult
import androidx.compose.ui.layout.MeasureScope
import androidx.compose.ui.node.DelegatableNode
import androidx.compose.ui.node.LayoutModifierNode
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Velocity
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.launch
import kotlin.math.abs
import kotlin.math.sign

private const val RUBBER_BAND_CONSTANT = 0.55f
private const val FALLBACK_CONTAINER_PX = 2_000f
private const val MAX_BOUNCE_VELOCITY = 10_000f
private const val HIGH_VELOCITY_THRESHOLD = 5_000f
private const val NORMAL_BOUNCE_STIFFNESS = 247f
private const val FAST_BOUNCE_STIFFNESS = 130f

private fun rubberBand(
    rawDistance: Float,
    containerPx: Float,
): Float {
    val dimension = containerPx.takeIf { it > 0f } ?: FALLBACK_CONTAINER_PX
    val distance = abs(rawDistance)
    val banded =
        (1f - 1f / (distance * RUBBER_BAND_CONSTANT / dimension + 1f)) *
            dimension / RUBBER_BAND_CONSTANT
    return banded * sign(rawDistance)
}

private class IosOverscrollEffect : OverscrollEffect {
    private val rawPullX = mutableFloatStateOf(0f)
    private val rawPullY = mutableFloatStateOf(0f)
    private var containerWidthPx = 0f
    private var containerHeightPx = 0f
    private var settleJobs: List<Job> = emptyList()

    override val isInProgress: Boolean
        get() = rawPullX.floatValue != 0f || rawPullY.floatValue != 0f

    override fun applyToScroll(
        delta: Offset,
        source: NestedScrollSource,
        performScroll: (Offset) -> Offset,
    ): Offset {
        if (source == NestedScrollSource.UserInput) stopSettling()

        val paidX = payDown(rawPullX, delta.x)
        val paidY = payDown(rawPullY, delta.y)
        val remaining = Offset(delta.x - paidX, delta.y - paidY)
        val consumed = performScroll(remaining)
        val leftover = remaining - consumed

        var stretchedX = 0f
        var stretchedY = 0f
        if (source == NestedScrollSource.UserInput) {
            if (leftover.x != 0f) {
                rawPullX.floatValue += leftover.x
                stretchedX = leftover.x
            }
            if (leftover.y != 0f) {
                rawPullY.floatValue += leftover.y
                stretchedY = leftover.y
            }
        }
        return Offset(consumed.x + paidX + stretchedX, consumed.y + paidY + stretchedY)
    }

    override suspend fun applyToFling(
        velocity: Velocity,
        performFling: suspend (Velocity) -> Velocity,
    ) {
        val consumed = performFling(velocity)
        val leftover = velocity - consumed
        stopSettling()
        if (!isInProgress && leftover == Velocity.Zero) return

        coroutineScope {
            val jobs =
                listOf(
                    launch { settle(rawPullX, leftover.x) },
                    launch { settle(rawPullY, leftover.y) },
                )
            settleJobs = jobs
            jobs.forEach { it.join() }
            if (settleJobs === jobs) settleJobs = emptyList()
        }
    }

    private fun stopSettling() {
        if (settleJobs.isEmpty()) return
        settleJobs.forEach { it.cancel() }
        settleJobs = emptyList()
    }

    private fun payDown(
        pull: MutableFloatState,
        delta: Float,
    ): Float {
        val current = pull.floatValue
        if (current == 0f || delta == 0f || sign(current) == sign(delta)) return 0f
        val target = current + delta
        val next = if (sign(target) != sign(current)) 0f else target
        pull.floatValue = next
        return next - current
    }

    private suspend fun settle(
        pull: MutableFloatState,
        leftoverVelocity: Float,
    ) {
        if (pull.floatValue == 0f && leftoverVelocity == 0f) return
        val velocity = leftoverVelocity.coerceIn(-MAX_BOUNCE_VELOCITY, MAX_BOUNCE_VELOCITY)
        val job = currentCoroutineContext()[Job]
        animate(
            initialValue = pull.floatValue,
            targetValue = 0f,
            initialVelocity = velocity,
            animationSpec =
                spring(
                    dampingRatio = Spring.DampingRatioNoBouncy,
                    stiffness =
                        if (abs(velocity) > HIGH_VELOCITY_THRESHOLD) {
                            FAST_BOUNCE_STIFFNESS
                        } else {
                            NORMAL_BOUNCE_STIFFNESS
                        },
                ),
        ) { value, _ ->
            if (job?.isActive != false) pull.floatValue = value
        }
    }

    override val node: DelegatableNode =
        IosOverscrollNode(
            offsetX = { rubberBand(rawPullX.floatValue, containerWidthPx) },
            offsetY = { rubberBand(rawPullY.floatValue, containerHeightPx) },
            onMeasured = { width, height ->
                containerWidthPx = width
                containerHeightPx = height
            },
        )
}

private class IosOverscrollNode(
    private val offsetX: () -> Float,
    private val offsetY: () -> Float,
    private val onMeasured: (Float, Float) -> Unit,
) : Modifier.Node(),
    LayoutModifierNode {
    override fun MeasureScope.measure(
        measurable: Measurable,
        constraints: Constraints,
    ): MeasureResult {
        val placeable = measurable.measure(constraints)
        onMeasured(
            (if (constraints.hasBoundedWidth) constraints.maxWidth else placeable.width).toFloat(),
            (if (constraints.hasBoundedHeight) constraints.maxHeight else placeable.height).toFloat(),
        )
        return layout(placeable.width, placeable.height) {
            placeable.placeWithLayer(0, 0) {
                translationX = offsetX()
                translationY = offsetY()
            }
        }
    }
}

private class IosOverscrollFactory(
    private val density: Density,
    private val scope: CoroutineScope,
) : OverscrollFactory {
    override fun createOverscrollEffect(): OverscrollEffect = IosOverscrollEffect()

    override fun equals(other: Any?): Boolean =
        other is IosOverscrollFactory && other.density == density && other.scope === scope

    override fun hashCode(): Int = 31 * density.hashCode() + scope.hashCode()
}

/** Provides iOS-style rubber-band overscroll to every descendant scroll container. */
@Composable
fun rememberIosOverscrollFactory(): OverscrollFactory {
    val density = LocalDensity.current
    val scope = rememberCoroutineScope()
    return remember(density, scope) { IosOverscrollFactory(density, scope) }
}
