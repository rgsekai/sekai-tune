/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.lyrics

import android.content.Context
import android.util.Log
import android.util.LruCache
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Deferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.async
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.selects.select
import kotlinx.coroutines.supervisorScope
import moe.rgsekai.sekaitune.constants.EnableEmbeddedLyricsKey
import moe.rgsekai.sekaitune.constants.LyricsProviderOrderKey
import moe.rgsekai.sekaitune.constants.PreferredLyricsProvider
import moe.rgsekai.sekaitune.constants.deserializeLyricsProviderOrder
import moe.rgsekai.sekaitune.db.entities.LyricsEntity.Companion.LYRICS_NOT_FOUND
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.utils.GlobalLog
import moe.rgsekai.sekaitune.utils.NetworkConnectivityObserver
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.get
import moe.rgsekai.sekaitune.utils.isLocalMediaId
import moe.rgsekai.sekaitune.utils.reportException
import javax.inject.Inject

class LyricsHelper
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val networkConnectivity: NetworkConnectivityObserver,
    ) {
        private val baseProviders =
            listOf(
                BetterLyricsProvider,
                BiniLyricsProvider,
                LrcRedLyricsProvider,
                YouLyPlusLyricsProvider,
                LrcLibLyricsProvider,
                KuGouLyricsProvider,
                SimpMusicLyricsProvider,
                UnisonLyricsProvider,
                PaxsenixAppleMusicLyricsProvider,
                PaxsenixNeteaseLyricsProvider,
                PaxsenixSpotifyLyricsProvider,
                PaxsenixMusixmatchLyricsProvider,
                PaxsenixYouTubeLyricsProvider,
                YouTubeSubtitleLyricsProvider,
                YouTubeLyricsProvider,
            )

        private val cache = LruCache<String, List<LyricsResult>>(MAX_CACHE_SIZE)
        private val singleLyricsCache = LruCache<String, String>(MAX_CACHE_SIZE)
        private var currentLyricsJob: Job? = null

        suspend fun getLyrics(
            mediaMetadata: MediaMetadata,
            preferredProviderOnly: Boolean = false,
        ): String {
            val cacheKey = mediaMetadata.lyricsCacheKey
            singleLyricsCache.get(cacheKey)?.let { lyrics ->
                GlobalLog.append(Log.DEBUG, "LyricsHelper", "Found lyrics in cache for ${mediaMetadata.title}")
                return lyrics
            }

            val cached = cache.get(cacheKey)?.firstOrNull()
            if (cached != null) {
                GlobalLog.append(Log.DEBUG, "LyricsHelper", "Found lyrics in cache for ${mediaMetadata.title}")
                return cached.lyrics
            }

            GlobalLog.append(
                Log.DEBUG,
                "LyricsHelper",
                "Fetching lyrics for ${mediaMetadata.title} (Artist: ${mediaMetadata.artists.joinToString {
                    it.name
                }}, Album: ${mediaMetadata.album?.title})",
            )

            val embeddedFallback =
                if ((context.dataStore[EnableEmbeddedLyricsKey] ?: true) && mediaMetadata.id.isLocalMediaId()) {
                    EmbeddedLyrics.forUri(context, mediaMetadata.id)?.let { embedded ->
                        if (EmbeddedLyrics.isSynced(embedded)) {
                            GlobalLog.append(Log.DEBUG, "LyricsHelper", "Using synced embedded lyrics for ${mediaMetadata.title}")
                            singleLyricsCache.put(cacheKey, embedded)
                            return embedded
                        }
                        embedded
                    }
                } else {
                    null
                }

            val isNetworkAvailable =
                try {
                    networkConnectivity.isCurrentlyConnected()
                } catch (e: Exception) {
                    true
                }

            if (!isNetworkAvailable) {
                if (embeddedFallback != null) {
                    GlobalLog.append(Log.DEBUG, "LyricsHelper", "Offline; using plain embedded lyrics for ${mediaMetadata.title}")
                    singleLyricsCache.put(cacheKey, embeddedFallback)
                    return embeddedFallback
                }
                GlobalLog.append(Log.WARN, "LyricsHelper", "Network unavailable, aborting lyrics fetch")
                return LYRICS_NOT_FOUND
            }

            val ordered = orderedProviders().filter { it.isEnabled(context) }
            val providers = if (preferredProviderOnly) ordered.take(1) else ordered
            val lyrics = fetchPriorityLyrics(providers, mediaMetadata)
            val resolved =
                if (isMeaningfulLyrics(lyrics)) {
                    lyrics
                } else {
                    embeddedFallback ?: lyrics
                }
            if (isMeaningfulLyrics(resolved)) {
                singleLyricsCache.put(cacheKey, resolved)
            }

            return resolved
        }

        suspend fun getAllLyrics(
            mediaId: String,
            songTitle: String,
            songArtists: String,
            songAlbum: String?,
            duration: Int,
            callback: (LyricsResult) -> Unit,
        ) {
            currentLyricsJob?.cancel()

            val cacheKey = lyricsCacheKey(songTitle, songArtists)
            cache.get(cacheKey)?.let { results ->
                results.forEach {
                    callback(it)
                }
                return
            }

            val allResult = mutableListOf<LyricsResult>()
            if ((context.dataStore[EnableEmbeddedLyricsKey] ?: true) && mediaId.isLocalMediaId()) {
                EmbeddedLyrics.forUri(context, mediaId)?.let { embedded ->
                    val normalized = LyricsUtils.lyricsOrNotFound(embedded)
                    if (normalized != LYRICS_NOT_FOUND) {
                        val result = LyricsResult("Embedded", normalized)
                        allResult += result
                        callback(result)
                    }
                }
            }

            val isNetworkAvailable =
                try {
                    networkConnectivity.isCurrentlyConnected()
                } catch (e: Exception) {
                    true
                }

            if (!isNetworkAvailable) {
                if (allResult.isNotEmpty()) {
                    cache.put(cacheKey, allResult)
                }
                return
            }

            val providers = orderedProviders()
            val effectiveMediaId = moe.rgsekai.sekaitune.playback.MusicService.getMatchedCatalogId(mediaId) ?: mediaId
            currentLyricsJob =
                CoroutineScope(SupervisorJob() + Dispatchers.IO).async {
                    providers.forEach { provider ->
                        if (!provider.isEnabled(context)) return@forEach

                        try {
                            provider.getAllLyrics(effectiveMediaId, songTitle, songArtists, songAlbum, duration) lyricsCallback@{ lyrics ->
                                val normalizedLyrics = LyricsUtils.lyricsOrNotFound(lyrics)
                                if (normalizedLyrics == LYRICS_NOT_FOUND) return@lyricsCallback
                                val result = LyricsResult(provider.name, normalizedLyrics)
                                allResult += result
                                callback(result)
                            }
                        } catch (e: Exception) {
                            reportException(e)
                        }
                    }
                    cache.put(cacheKey, allResult)
                }

            currentLyricsJob?.join()
        }

        private suspend fun fetchPriorityLyrics(
            providers: List<LyricsProvider>,
            mediaMetadata: MediaMetadata,
        ): String {
            if (providers.isEmpty()) return LYRICS_NOT_FOUND

            val artist = mediaMetadata.artists.joinToString { it.name }
            fetchProviderLyrics(providers.first(), mediaMetadata, artist)?.let { lyrics ->
                return lyrics
            }

            return fetchFirstMeaningfulLyrics(providers.drop(1), mediaMetadata, artist)
        }

        private suspend fun fetchFirstMeaningfulLyrics(
            providers: List<LyricsProvider>,
            mediaMetadata: MediaMetadata,
            artist: String,
        ): String =
            supervisorScope {
                val requests =
                    providers
                        .map { provider ->
                            async(Dispatchers.IO) {
                                fetchProviderLyrics(provider, mediaMetadata, artist)
                            }
                        }

                if (requests.isEmpty()) return@supervisorScope LYRICS_NOT_FOUND

                val pending = requests.toMutableSet()
                while (pending.isNotEmpty()) {
                    val (request, lyrics) =
                        select<Pair<Deferred<String?>, String?>> {
                            pending.forEach { deferred ->
                                deferred.onAwait { result -> deferred to result }
                            }
                        }
                    pending.remove(request)
                    if (lyrics != null) {
                        pending.forEach { it.cancel() }
                        return@supervisorScope lyrics
                    }
                }

                LYRICS_NOT_FOUND
            }

        private suspend fun fetchProviderLyrics(
            provider: LyricsProvider,
            mediaMetadata: MediaMetadata,
            artist: String,
        ): String? =
            try {
                val targetId = mediaMetadata.matchedCatalogId ?: mediaMetadata.id
                provider
                    .getLyrics(
                        targetId,
                        mediaMetadata.title,
                        artist,
                        mediaMetadata.album?.title,
                        mediaMetadata.duration,
                    ).fold(
                        onSuccess = { lyrics ->
                            LyricsUtils.lyricsOrNotFound(lyrics).takeIf { it != LYRICS_NOT_FOUND }
                        },
                        onFailure = {
                            reportException(it)
                            null
                        },
                    )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                reportException(e)
                null
            }

        private suspend fun orderedProviders(): List<LyricsProvider> {
            val orderStr = context.dataStore.data.first()[LyricsProviderOrderKey]
            val orderedEnums = deserializeLyricsProviderOrder(orderStr)
            val providerMap: Map<PreferredLyricsProvider, LyricsProvider> =
                mapOf(
                    PreferredLyricsProvider.LRCLIB to LrcLibLyricsProvider,
                    PreferredLyricsProvider.KUGOU to KuGouLyricsProvider,
                    PreferredLyricsProvider.BETTER_LYRICS to BetterLyricsProvider,
                    PreferredLyricsProvider.BINI_LYRICS to BiniLyricsProvider,
                    PreferredLyricsProvider.LRC_RED to LrcRedLyricsProvider,
                    PreferredLyricsProvider.YOULY_PLUS to YouLyPlusLyricsProvider,
                    PreferredLyricsProvider.SIMPMUSIC to SimpMusicLyricsProvider,
                    PreferredLyricsProvider.PAXSENIX_APPLE_MUSIC to PaxsenixAppleMusicLyricsProvider,
                    PreferredLyricsProvider.PAXSENIX_NETEASE to PaxsenixNeteaseLyricsProvider,
                    PreferredLyricsProvider.PAXSENIX_SPOTIFY to PaxsenixSpotifyLyricsProvider,
                    PreferredLyricsProvider.PAXSENIX_MUSIXMATCH to PaxsenixMusixmatchLyricsProvider,
                    PreferredLyricsProvider.PAXSENIX_YOUTUBE to PaxsenixYouTubeLyricsProvider,
                    PreferredLyricsProvider.UNISON to UnisonLyricsProvider,
                )
            val userOrdered = orderedEnums.mapNotNull { providerMap[it] }
            val rest = baseProviders.filterNot { it in userOrdered }
            return userOrdered + rest
        }

        private fun isMeaningfulLyrics(lyrics: String): Boolean = LyricsUtils.hasMeaningfulLyricsContent(lyrics)

        fun cancelCurrentLyricsJob() {
            currentLyricsJob?.cancel()
            currentLyricsJob = null
        }

        fun clearCache() {
            cache.evictAll()
            singleLyricsCache.evictAll()
        }

        private val MediaMetadata.lyricsCacheKey: String
            get() =
                lyricsCacheKey(
                    title = title,
                    artists = artists.joinToString { it.name },
                )

        private fun lyricsCacheKey(
            title: String,
            artists: String,
        ): String = "$artists-$title".replace(" ", "")

        companion object {
            private const val MAX_CACHE_SIZE = 16
        }
    }

data class LyricsResult(
    val providerName: String,
    val lyrics: String,
)




