/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.canvas

data class CanvasRequestPolicy(
    val preferredSource: CanvasSource = CanvasSource.ALL,
    val allowMetered: Boolean = true,
    val allowFallback: Boolean = true,
    val spDc: String? = null,
    val priorityOrder: List<CanvasSource> = CanvasSource.DEFAULT_PRIORITY_ORDER,
)
