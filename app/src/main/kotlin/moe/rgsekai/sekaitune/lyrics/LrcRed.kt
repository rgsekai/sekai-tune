/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.lyrics

import android.util.LruCache
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import moe.rgsekai.sekaitune.betterlyrics.TTMLParser
import okhttp3.HttpUrl.Companion.toHttpUrl
import okhttp3.OkHttpClient
import okhttp3.Request
import java.text.Normalizer
import java.util.Locale
import java.util.concurrent.TimeUnit
import kotlin.math.abs

internal object LyricsHttp {
    val json =
        Json {
            isLenient = true
            ignoreUnknownKeys = true
            coerceInputValues = true
        }

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(10, TimeUnit.SECONDS)
            .build()
    }

    private val ttmlCache = LruCache<String, String>(32)
    private val isrcCache = LruCache<String, String>(64)

    fun getCachedIsrc(key: String): String? = isrcCache.get(key)

    fun putCachedIsrc(
        key: String,
        isrc: String,
    ) {
        if (isrc.isNotBlank()) {
            isrcCache.put(key, isrc)
        }
    }

    suspend fun get(
        url: String,
        useCache: Boolean = false,
    ): String? =
        withContext(Dispatchers.IO) {
            if (useCache) {
                ttmlCache.get(url)?.let { return@withContext it }
            }
            val request =
                Request.Builder()
                    .url(url)
                    .header("User-Agent", "SekaiTune")
                    .get()
                    .build()
            runCatching {
                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body.string().takeIf { it.isNotBlank() } ?: return@use null
                    if (useCache) {
                        ttmlCache.put(url, body)
                    }
                    body
                }
            }.getOrNull()
        }
}

/**
 * lrc.red — Apple Music TTML (per-syllable and line-synced), filed by ISRC.
 */
object LrcRed {
    private const val BASE = "https://lrc.red/"
    private const val DURATION_TOLERANCE_SECONDS = 3.0
    private val ISRC = Regex("""[A-Z]{2}[A-Z0-9]{3}\d{7}""")

    fun documentUrl(isrc: String): String? =
        isrc.trim().uppercase(Locale.ROOT).takeIf { ISRC.matches(it) }?.let { "${BASE}s/$it.ttml" }

    suspend fun lyrics(
        title: String,
        artist: String,
        durationSeconds: Int,
        isrc: String? = null,
    ): Result<String> =
        withContext(Dispatchers.IO) {
            val durationMs = if (durationSeconds > 0) durationSeconds * 1000L else 0L
            val knownUrl = isrc?.let(::documentUrl)
            if (knownUrl != null) {
                fetchValidTtml(knownUrl)?.let { return@withContext Result.success(it) }
            }

            val hit = search(title, artist, durationMs) ?: return@withContext Result.failure(NoSuchElementException("LrcRed: no match"))
            val foundUrl =
                hit.isrc?.let(::documentUrl)?.takeIf { it != knownUrl }
                    ?: return@withContext Result.failure(NoSuchElementException("LrcRed: no document URL"))
            val ttml =
                fetchValidTtml(foundUrl)
                    ?: return@withContext Result.failure(NoSuchElementException("LrcRed: empty TTML"))
            Result.success(ttml)
        }

    private suspend fun fetchValidTtml(url: String): String? {
        val ttml = LyricsHttp.get(url, useCache = true) ?: return null
        return ttml.takeIf { TTMLParser.parseTTML(it).isNotEmpty() }
    }

    private suspend fun search(
        title: String,
        artist: String,
        durationMs: Long,
    ): Hit? {
        val url =
            "${BASE}search.json".toHttpUrl().newBuilder()
                .addQueryParameter("q", "$title $artist".trim())
                .build()
        val body = LyricsHttp.get(url.toString()) ?: return null
        val hits =
            runCatching { LyricsHttp.json.decodeFromString<Response>(body) }
                .getOrNull()
                ?.hits
                ?: return null
        return best(hits, title, artist, durationMs)
    }

    fun best(
        hits: List<Hit>,
        title: String,
        artist: String,
        durationMs: Long,
    ): Hit? {
        val wantedTitle = coreOf(title)
        val wantedVersion = versionOf(title)
        val wantedArtists = artistsOf(artist)
        val seconds = durationMs / 1000.0

        fun distance(hit: Hit): Double =
            if (durationMs > 0 && hit.duration != null) abs(hit.duration - seconds) else 0.0

        return hits
            .filter { hit ->
                val name = hit.title ?: return@filter false
                hit.isrc?.let(::documentUrl) != null &&
                    coreOf(name) == wantedTitle &&
                    versionOf(name) == wantedVersion &&
                    (wantedArtists.isEmpty() || artistsOf(hit.artist.orEmpty()).any { it in wantedArtists }) &&
                    distance(hit) <= DURATION_TOLERANCE_SECONDS
            }
            .minByOrNull(::distance)
    }

    private fun coreOf(title: String): String =
        normalized(title.replace(BRACKETED, " ").substringBefore(" - "))
            .ifEmpty { normalized(title) }

    private fun versionOf(title: String): Set<String> {
        val extras =
            BRACKETED.findAll(title).joinToString(" ") { it.value } +
                " " + title.substringAfter(" - ", "")
        return normalized(extras).split(' ').filter { it in VERSION_WORDS }.toSet()
    }

    private fun artistsOf(artist: String): Set<String> =
        artist.split(ARTIST_SEPARATORS).map(::normalized).filter { it.isNotEmpty() }.toSet()

    private fun normalized(value: String): String =
        Normalizer.normalize(value, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .map { if (it.isLetterOrDigit()) it else ' ' }
            .joinToString("")
            .replace(WHITESPACE, " ")
            .trim()

    private val BRACKETED = Regex("""[(\[][^)\]]*[)\]]""")
    private val COMBINING_MARKS = Regex("""\p{Mn}+""")
    private val WHITESPACE = Regex("""\s+""")
    private val ARTIST_SEPARATORS =
        Regex(
            """\s*(?:,|&|;|/|\s+and\s+|\s+x\s+|\s+with\s+|\s+feat\.?\s+|\s+ft\.?\s+)\s*""",
            RegexOption.IGNORE_CASE,
        )

    private val VERSION_WORDS =
        setOf(
            "live",
            "remix",
            "remixed",
            "mix",
            "acoustic",
            "unplugged",
            "instrumental",
            "karaoke",
            "cappella",
            "acapella",
            "demo",
            "edit",
            "version",
            "cover",
            "sped",
            "slowed",
            "reverb",
            "nightcore",
            "lofi",
            "orchestral",
            "extended",
        )

    @Serializable
    data class Response(
        val hits: List<Hit>? = null,
        val next: String? = null,
    )

    @Serializable
    data class Hit(
        val isrc: String? = null,
        val title: String? = null,
        val artist: String? = null,
        val album: String? = null,
        val year: Int? = null,
        val duration: Double? = null,
    )
}
