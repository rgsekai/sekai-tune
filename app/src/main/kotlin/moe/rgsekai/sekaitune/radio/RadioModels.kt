/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.radio

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.db.entities.RadioStationEntity

@Serializable
data class RadioServerDto(
    val name: String,
    val ip: String? = null,
)

@Serializable
data class RadioStationDto(
    val stationuuid: String,
    val name: String = "",
    val url: String = "",
    @SerialName("url_resolved") val urlResolved: String? = null,
    val favicon: String? = null,
    val country: String? = null,
    val countrycode: String? = null,
    val language: String? = null,
    val tags: String? = null,
    val codec: String? = null,
    val bitrate: Int = 0,
    val hls: Int = 0,
    val clickcount: Int = 0,
    val lastcheckok: Int = 1,
)

@Serializable
data class RadioStationClickDto(
    val ok: Boolean = false,
    val message: String? = null,
    val stationuuid: String? = null,
    val name: String? = null,
    val url: String? = null,
)

@Serializable
data class RadioCountryDto(
    val name: String = "",
    @SerialName("iso_3166_1") val iso3166_1: String? = null,
    val stationcount: Int = 0,
)

@Serializable
data class RadioLanguageDto(
    val name: String = "",
    val stationcount: Int = 0,
)

@Serializable
data class RadioTagDto(
    val name: String = "",
    val stationcount: Int = 0,
)

@Immutable
data class RadioFilterOption(
    val name: String,
    val code: String? = null,
    val stationCount: Int = 0,
)

enum class RadioSortOrder(
    @StringRes val labelRes: Int,
    val apiOrder: String,
    val reverse: Boolean,
) {
    POPULAR(R.string.radio_sort_popular, "clickcount", true),
    TRENDING(R.string.radio_sort_trending, "clicktrend", true),
    MOST_VOTED(R.string.radio_sort_most_voted, "votes", true),
    HIGHEST_BITRATE(R.string.radio_sort_highest_bitrate, "bitrate", true),
    NAME_AZ(R.string.radio_sort_name_az, "name", false),
}

@Immutable
data class RadioStation(
    val stationUuid: String,
    val name: String,
    val url: String,
    val urlResolved: String?,
    val favicon: String?,
    val country: String?,
    val tags: String?,
    val codec: String?,
    val bitrate: Int,
    val isHls: Boolean,
    val clickCount: Int,
) {
    val streamUrl: String
        get() = urlResolved?.takeIf { it.isNotBlank() } ?: url

    fun toEntity(addedAt: Long = System.currentTimeMillis()): RadioStationEntity =
        RadioStationEntity(
            stationUuid = stationUuid,
            name = name,
            url = url,
            urlResolved = urlResolved,
            favicon = favicon,
            country = country,
            tags = tags,
            codec = codec,
            bitrate = bitrate,
            hls = isHls,
            addedAt = addedAt,
        )
}

fun RadioStationDto.toDomain(): RadioStation =
    RadioStation(
        stationUuid = stationuuid,
        name = name.trim().ifEmpty { "Unknown Station" },
        url = url.trim(),
        urlResolved = urlResolved?.trim()?.takeIf { it.isNotEmpty() },
        favicon = favicon?.trim()?.takeIf { it.isNotEmpty() },
        country = country?.trim()?.takeIf { it.isNotEmpty() },
        tags = tags?.trim()?.takeIf { it.isNotEmpty() },
        codec = codec?.trim()?.takeIf { it.isNotEmpty() },
        bitrate = bitrate.coerceAtLeast(0),
        isHls = hls == 1,
        clickCount = clickcount.coerceAtLeast(0),
    )

fun RadioStationEntity.toDomain(): RadioStation =
    RadioStation(
        stationUuid = stationUuid,
        name = name,
        url = url,
        urlResolved = urlResolved,
        favicon = favicon,
        country = country,
        tags = tags,
        codec = codec,
        bitrate = bitrate,
        isHls = hls,
        clickCount = 0,
    )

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
    fun toDomain(): RadioStation =
        RadioStation(
            stationUuid = stationUuid,
            name = name,
            url = url,
            urlResolved = null,
            favicon = favicon,
            country = country,
            tags = tags,
            codec = null,
            bitrate = 0,
            isHls = hls,
            clickCount = 0,
        )
}
