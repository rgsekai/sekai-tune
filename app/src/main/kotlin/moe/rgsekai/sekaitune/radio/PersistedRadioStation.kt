/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.radio

import android.net.Uri
import android.os.Bundle
import androidx.core.net.toUri
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata.MEDIA_TYPE_MUSIC
import kotlinx.serialization.Serializable
import moe.rgsekai.sekaitune.models.MediaMetadata

@Serializable
data class PersistedRadioStation(
    val stationUuid: String,
    val name: String,
    val url: String,
    val favicon: String? = null,
    val country: String? = null,
    val tags: String? = null,
    val hls: Boolean = false,
) {
    fun toMediaItem(): MediaItem {
        val mediaId = "radio:$stationUuid"
        val subtitle =
            country?.takeIf { it.isNotBlank() }
                ?: tags?.takeIf { it.isNotBlank() }
                ?: "Internet Radio"
        val appMetadata =
            MediaMetadata(
                id = mediaId,
                title = name,
                artists = listOf(MediaMetadata.Artist(id = "", name = subtitle)),
                duration = 0,
                thumbnailUrl = favicon,
            )
        return MediaItem.Builder()
            .setMediaId(mediaId)
            .setUri(url.toUri())
            .setCustomCacheKey(mediaId)
            .setLiveConfiguration(MediaItem.LiveConfiguration.Builder().build())
            .setTag(appMetadata)
            .setMediaMetadata(
                androidx.media3.common.MediaMetadata.Builder()
                    .setTitle(name)
                    .setSubtitle(subtitle)
                    .setArtist(subtitle)
                    .setArtworkUri(
                        favicon?.takeIf { it.isNotBlank() }?.toUri()
                            ?: "radio-placeholder://station?name=${Uri.encode(name)}".toUri(),
                    )
                    .setIsPlayable(true)
                    .setMediaType(MEDIA_TYPE_MUSIC)
                    .setExtras(
                        Bundle().apply {
                            putBoolean("moe.rgsekai.sekaitune.extra.IS_RADIO", true)
                            putString("moe.rgsekai.sekaitune.extra.RADIO_STATION_UUID", stationUuid)
                            putString("moe.rgsekai.sekaitune.extra.RADIO_URL", url)
                            putString("moe.rgsekai.sekaitune.extra.RADIO_URL_RESOLVED", url)
                            putString("moe.rgsekai.sekaitune.extra.RADIO_COUNTRY", country)
                            putString("moe.rgsekai.sekaitune.extra.RADIO_TAGS", tags)
                        },
                    )
                    .build(),
            )
            .build()
    }
}
