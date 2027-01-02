/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.canvas

import kotlinx.serialization.Serializable

@Serializable
enum class CanvasSource {
    BETTER_LYRICS,
    APPLE_MUSIC,
    TIDAL,
    SPOTIFY,
    YOUTUBE_VIDEO,
    ALL;

    fun accepts(provider: CanvasSource?): Boolean =
        provider != null && provider != ALL && (this == ALL || this == provider)

    companion object {
        val DEFAULT_PRIORITY_ORDER: List<CanvasSource> = listOf(
            SPOTIFY,
            YOUTUBE_VIDEO,
            BETTER_LYRICS,
            APPLE_MUSIC,
            TIDAL,
        )

        fun fromPreference(value: String?): CanvasSource =
            if (value == "BOTH") ALL else entries.firstOrNull { it.name == value } ?: ALL

        fun parsePriorityOrder(raw: String?): List<CanvasSource> {
            if (raw.isNullOrBlank()) return DEFAULT_PRIORITY_ORDER
            val parsed = raw
                .split(',')
                .mapNotNull { token -> entries.firstOrNull { it.name == token.trim() } }
                .filter { it != ALL }
                .distinct()
            val missing = DEFAULT_PRIORITY_ORDER.filter { it !in parsed }
            return parsed + missing
        }

        fun serializePriorityOrder(order: List<CanvasSource>): String =
            order.filter { it != ALL }.distinct().joinToString(",") { it.name }
    }
}
