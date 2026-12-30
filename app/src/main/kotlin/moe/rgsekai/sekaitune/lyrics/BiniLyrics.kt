/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.lyrics

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import moe.rgsekai.sekaitune.betterlyrics.TTMLParser
import okhttp3.HttpUrl.Companion.toHttpUrl

/**
 * Apple Music TTML from lyrics-api.binimum.org with ISRC discovery and matching.
 */
object BiniLyrics {
    private const val BASE = "https://lyrics-api.binimum.org/"

    data class Match(
        val isrc: String?,
        val ttml: String,
    )

    suspend fun identify(
        title: String,
        artist: String,
        durationSeconds: Int,
        album: String? = null,
        isrc: String? = null,
    ): Hit? =
        withContext(Dispatchers.IO) {
            val url =
                BASE.toHttpUrl().newBuilder()
                    .apply {
                        if (!isrc.isNullOrBlank()) {
                            addQueryParameter("isrc", isrc)
                        } else {
                            addQueryParameter("track", title)
                            addQueryParameter("artist", artist)
                            if (!album.isNullOrBlank()) addQueryParameter("album", album)
                            if (durationSeconds > 0) addQueryParameter("duration", durationSeconds.toString())
                        }
                    }
                    .build()

            val body = LyricsHttp.get(url.toString()) ?: return@withContext null
            val response =
                runCatching { LyricsHttp.json.decodeFromString<Response>(body) }
                    .getOrNull()
                    ?: return@withContext null
            val results = response.results.orEmpty()
            val durationMs = if (durationSeconds > 0) durationSeconds * 1000L else 0L
            if (!isrc.isNullOrBlank()) {
                results.firstOrNull()
            } else {
                best(results, title, artist, durationMs)
            }
        }

    fun best(
        results: List<Hit>,
        title: String,
        artist: String,
        durationMs: Long,
    ): Hit? {
        val asLrcRed =
            results.map {
                LrcRed.Hit(
                    isrc = it.isrc,
                    title = it.trackName,
                    artist = it.artistName,
                    duration = it.duration?.toDouble(),
                )
            }
        val match = LrcRed.best(asLrcRed, title, artist, durationMs) ?: return null
        return results.firstOrNull { it.isrc == match.isrc }
    }

    suspend fun lyrics(
        title: String,
        artist: String,
        durationSeconds: Int,
        album: String? = null,
        isrc: String? = null,
    ): Result<Match> =
        withContext(Dispatchers.IO) {
            val hit =
                identify(
                    title = title,
                    artist = artist,
                    durationSeconds = durationSeconds,
                    album = album,
                    isrc = isrc,
                ) ?: return@withContext Result.failure(NoSuchElementException("BiniLyrics: no match"))

            val documentUrl =
                hit.lyricsUrl?.takeIf { it.isNotBlank() }
                    ?: return@withContext Result.failure(NoSuchElementException("BiniLyrics: missing lyricsUrl"))
            val ttml =
                LyricsHttp.get(documentUrl, useCache = true)
                    ?: return@withContext Result.failure(NoSuchElementException("BiniLyrics: failed to fetch TTML"))
            if (TTMLParser.parseTTML(ttml).isEmpty()) {
                return@withContext Result.failure(NoSuchElementException("BiniLyrics: empty TTML"))
            }
            Result.success(
                Match(
                    isrc = hit.isrc?.takeIf { it.isNotBlank() },
                    ttml = ttml,
                ),
            )
        }

    @Serializable
    data class Response(
        val total: Int? = null,
        val source: String? = null,
        val results: List<Hit>? = null,
    )

    @Serializable
    data class Hit(
        @SerialName("track_name") val trackName: String? = null,
        @SerialName("artist_name") val artistName: String? = null,
        @SerialName("album_name") val albumName: String? = null,
        val duration: Int? = null,
        val isrc: String? = null,
        @SerialName("timing_type") val timingType: String? = null,
        val lyricsUrl: String? = null,
    )
}
