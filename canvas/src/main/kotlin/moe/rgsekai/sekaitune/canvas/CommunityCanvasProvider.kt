/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.canvas

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.compression.ContentEncoding
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.statement.bodyAsText
import io.ktor.http.isSuccess
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import moe.rgsekai.sekaitune.canvas.models.CanvasArtwork
import java.text.Normalizer
import java.util.Locale

/**
 * Community-curated `song + artist -> looping video` manifest fallback
 * (`https://vivimusicanvas.mkmdevilmi.workers.dev/canvas.json`), cached in memory
 * for 30 minutes to cover back-catalogue tracks without label motion artwork.
 */
object CommunityCanvasProvider {
    private const val TAG = "CommunityCanvas"
    private const val MANIFEST_URL = "https://vivimusicanvas.mkmdevilmi.workers.dev/canvas.json"
    private const val TTL_MS = 30L * 60 * 1000

    private val json =
        Json {
            ignoreUnknownKeys = true
            isLenient = true
        }

    private val client by lazy {
        HttpClient(OkHttp) {
            install(HttpTimeout) {
                connectTimeoutMillis = 3_000
                requestTimeoutMillis = 6_000
                socketTimeoutMillis = 6_000
            }
            install(ContentEncoding) {
                gzip()
                deflate()
            }
            expectSuccess = false
        }
    }

    private data class Entry(
        val song: String,
        val artist: String,
        val album: String,
        val url: String,
    )

    private val manifestMutex = Mutex()

    @Volatile
    private var entries: List<Entry> = emptyList()

    @Volatile
    private var fetchedAtMs: Long = 0L

    suspend fun getCanvas(
        song: String,
        artists: List<String>,
        album: String? = null,
    ): CanvasArtwork? {
        val index = loadManifest().ifEmpty { return null }

        val wantTitle = song.normalizeForMatch()
        val wantArtists = artists.map { it.normalizeForMatch() }.filter { it.isNotBlank() }
        val wantArtist = artists.joinToString(" ").normalizeForMatch()
        val wantAlbum = album?.normalizeForMatch()

        if (wantTitle.isBlank()) return null

        val hit =
            index.firstOrNull { entry ->
                val entrySong = entry.song.normalizeForMatch()
                val credited = entry.artist.normalizeForMatch()
                val listedAlbum = entry.album.normalizeForMatch()

                val titleOk =
                    entrySong.isNotBlank() &&
                        (wantTitle.contains(entrySong) || entrySong.contains(wantTitle))
                val artistOk =
                    credited.isNotBlank() &&
                        (
                            wantArtist.contains(credited) ||
                                credited.contains(wantArtist) ||
                                wantArtists.any { a -> a.contains(credited) || credited.contains(a) }
                        )
                val albumOk =
                    listedAlbum.isBlank() ||
                        wantAlbum.isNullOrBlank() ||
                        listedAlbum == wantAlbum

                titleOk && artistOk && albumOk
            } ?: return null

        CanvasLogger.i(TAG, "Manifest hit for '${hit.song}' by '${hit.artist}'")
        return CanvasArtwork(
            name = hit.song,
            artist = hit.artist,
            albumName = hit.album.takeIf { it.isNotBlank() },
            videoUrl = hit.url,
        )
    }

    private suspend fun loadManifest(): List<Entry> =
        manifestMutex.withLock {
            val now = System.currentTimeMillis()
            if (entries.isNotEmpty() && now - fetchedAtMs < TTL_MS) return entries

            val body =
                runCatching {
                    val response =
                        client.get(MANIFEST_URL) {
                            header("User-Agent", "SekaiTune")
                        }
                    if (response.status.isSuccess()) response.bodyAsText() else null
                }.getOrNull()

            if (body.isNullOrBlank()) {
                fetchedAtMs = now
                return entries
            }

            val parsed =
                runCatching {
                    json.parseToJsonElement(body)
                        .jsonObject["items"]
                        ?.jsonArray
                        ?.mapNotNull { item ->
                            val obj = item.jsonObject
                            Entry(
                                song = obj["song"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                                artist = obj["artist"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                                album = obj["album"]?.jsonPrimitive?.contentOrNull.orEmpty(),
                                url = obj["url"]?.jsonPrimitive?.contentOrNull ?: return@mapNotNull null,
                            )
                        }
                }.getOrNull().orEmpty()

            if (parsed.isNotEmpty()) {
                CanvasLogger.d(TAG, "Manifest loaded ${parsed.size} entries")
                entries = parsed
            }
            fetchedAtMs = now
            entries
        }

    private fun String.normalizeForMatch(): String =
        Normalizer.normalize(this, Normalizer.Form.NFD)
            .replace(COMBINING_MARKS, "")
            .lowercase(Locale.ROOT)
            .map { if (it.isLetterOrDigit()) it else ' ' }
            .joinToString("")
            .replace(WHITESPACE, " ")
            .trim()

    private val COMBINING_MARKS = Regex("""\p{Mn}+""")
    private val WHITESPACE = Regex("""\s+""")
}
