package moe.rgsekai.sekaitune.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.constants.HideExplicitKey
import moe.rgsekai.sekaitune.constants.HideVideoKey
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.extensions.filterBlockedArtists
import moe.rgsekai.sekaitune.innertube.YouTube
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import moe.rgsekai.sekaitune.innertube.models.AlbumReleaseType
import moe.rgsekai.sekaitune.innertube.models.Artist
import moe.rgsekai.sekaitune.innertube.models.ArtistItem
import moe.rgsekai.sekaitune.innertube.models.filterExplicit
import moe.rgsekai.sekaitune.innertube.models.filterVideo
import moe.rgsekai.sekaitune.spotify.SpotifyArtistResolver
import moe.rgsekai.sekaitune.spotify.SpotifyLibraryRepository
import moe.rgsekai.sekaitune.spotify.YtmArtistResolution
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.get
import moe.rgsekai.sekaitune.viewmodels.NewReleaseContent
import java.text.Normalizer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class NewReleaseRepository
    @Inject
    constructor(
        @ApplicationContext private val context: Context,
        private val database: MusicDatabase,
        private val spotifyLibraryRepository: SpotifyLibraryRepository,
    ) {
        private val mutex = Mutex()
        private var cachedContent: NewReleaseContent? = null
        private var lastFetchedTimestamp: Long = 0L

        private val followedMutex = Mutex()
        private var cachedFollowedReleases: List<AlbumItem>? = null
        private var lastFollowedFetchedTimestamp: Long = 0L

        companion object {
            private const val CACHE_TTL_MILLIS = 60 * 60 * 1000L // 1 hour TTL
            private const val ARTIST_FETCH_CONCURRENCY = 4
        }

        suspend fun getNewReleases(forceRefresh: Boolean = false): Result<NewReleaseContent> =
            withContext(Dispatchers.IO) {
                mutex.withLock {
                    val now = System.currentTimeMillis()
                    val existing = cachedContent
                    if (!forceRefresh && existing != null && (now - lastFetchedTimestamp < CACHE_TTL_MILLIS)) {
                        return@withContext Result.success(existing)
                    }

                    try {
                        val albums = YouTube.newReleaseAlbums().getOrThrow()
                        val blockedArtistIds = database.getBlockedArtistIds().toSet()
                        val artistRanks: MutableMap<String, Int> = mutableMapOf()
                        val favouriteArtistRanks: MutableMap<String, Int> = mutableMapOf()

                        database.allArtistsByPlayTime().first().let { list ->
                            var favIndex = 0
                            for ((artistsIndex, artist) in list.withIndex()) {
                                artistRanks[artist.id] = artistsIndex
                                if (artist.artist.bookmarkedAt != null) {
                                    favouriteArtistRanks[artist.id] = favIndex
                                    favIndex++
                                }
                            }
                        }

                        val filtered =
                            albums
                                .sortedBy { album ->
                                    val artistIds = album.artists.orEmpty().mapNotNull { it.id }
                                    val firstArtistKey =
                                        artistIds.firstNotNullOfOrNull { artistId ->
                                            favouriteArtistRanks[artistId] ?: artistRanks[artistId]
                                        } ?: Int.MAX_VALUE
                                    firstArtistKey
                                }.filterExplicit(context.dataStore.get(HideExplicitKey, false))
                                .filterVideo(context.dataStore.get(HideVideoKey, false))
                                .filterBlockedArtists(blockedArtistIds)
                                .distinctBy { it.id }

                        val content = filtered.toNewReleaseContent()
                        cachedContent = content
                        lastFetchedTimestamp = now
                        Result.success(content)
                    } catch (t: Throwable) {
                        if (existing != null) {
                            Result.success(existing)
                        } else {
                            Result.failure(t)
                        }
                    }
                }
            }

        private fun List<AlbumItem>.toNewReleaseContent(): NewReleaseContent {
            val albumsList = filter { it.releaseType == AlbumReleaseType.ALBUM }
            val singlesList = filter { it.releaseType == AlbumReleaseType.SINGLE }
            val epsList = filter { it.releaseType == AlbumReleaseType.EP }

            return NewReleaseContent(
                albums = if (albumsList.isEmpty() && singlesList.isEmpty() && epsList.isEmpty()) this else albumsList,
                singles = singlesList,
                eps = epsList,
            )
        }

        /**
         * Fetches new releases exclusively from artists followed by the user
         * across YouTube, local library, and Spotify (when authenticated).
         */
        suspend fun getFollowedArtistReleases(forceRefresh: Boolean = false): Result<List<AlbumItem>> =
            withContext(Dispatchers.IO) {
                followedMutex.withLock {
                    val now = System.currentTimeMillis()
                    val existing = cachedFollowedReleases
                    if (!forceRefresh && existing != null && (now - lastFollowedFetchedTimestamp < CACHE_TTL_MILLIS)) {
                        return@withContext Result.success(existing)
                    }

                    try {
                        val blockedArtistIds = database.getBlockedArtistIds().toSet()
                        val bookmarkedArtists =
                            database
                                .artistsBookmarkedByCreateDateAsc()
                                .first()
                                .filter { it.artist.blockedAt == null }

                        val channelIds = LinkedHashSet<String>()
                        val localArtistsToResolve = mutableListOf<String>()

                        for (artist in bookmarkedArtists) {
                            if (artist.artist.isYouTubeArtist) {
                                channelIds.add(artist.id)
                            } else if (artist.artist.isLocal && artist.artist.name.isNotBlank()) {
                                localArtistsToResolve.add(artist.artist.name)
                            }
                        }

                        val semaphore = Semaphore(ARTIST_FETCH_CONCURRENCY)

                        // Resolve local followed artists to YouTube Music channel IDs by exact normalized name
                        if (localArtistsToResolve.isNotEmpty()) {
                            coroutineScope {
                                localArtistsToResolve
                                    .distinct()
                                    .map { name ->
                                        async {
                                            semaphore.withPermit {
                                                resolveLocalArtistToYtm(name)
                                            }
                                        }
                                    }.awaitAll()
                                    .filterNotNull()
                                    .forEach { channelIds.add(it) }
                            }
                        }

                        // Include Spotify followed artists if user is logged in to Spotify
                        val spotifySession = runCatching { spotifyLibraryRepository.restoreSession() }.getOrNull()
                        if (spotifySession?.isAuthenticated == true) {
                            val spotifyFollowed =
                                spotifyLibraryRepository.followedArtists.value.ifEmpty {
                                    runCatching { spotifyLibraryRepository.refreshFollowedArtists() }
                                        .getOrDefault(emptyList())
                                }
                            if (spotifyFollowed.isNotEmpty()) {
                                coroutineScope {
                                    spotifyFollowed
                                        .map { spArtist ->
                                            async {
                                                semaphore.withPermit {
                                                    when (
                                                        val res =
                                                            SpotifyArtistResolver.resolveSpotifyToYtmArtist(
                                                                spArtist.id,
                                                                spArtist.name,
                                                            )
                                                    ) {
                                                        is YtmArtistResolution.Matched -> res.channelId
                                                        YtmArtistResolution.NoMatch -> null
                                                    }
                                                }
                                            }
                                        }.awaitAll()
                                        .filterNotNull()
                                        .forEach { channelIds.add(it) }
                                }
                            }
                        }

                        val filteredChannelIds = channelIds.filterNot { it in blockedArtistIds }
                        if (filteredChannelIds.isEmpty()) {
                            cachedFollowedReleases = emptyList()
                            lastFollowedFetchedTimestamp = now
                            return@withContext Result.success(emptyList())
                        }

                        val releases =
                            coroutineScope {
                                filteredChannelIds
                                    .map { channelId ->
                                        async {
                                            semaphore.withPermit {
                                                fetchArtistReleases(channelId)
                                            }
                                        }
                                    }.awaitAll()
                                    .flatten()
                            }

                        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                        val hideVideo = context.dataStore.get(HideVideoKey, false)

                        val filtered =
                            releases
                                .filterExplicit(hideExplicit)
                                .filterVideo(hideVideo)
                                .filterBlockedArtists(blockedArtistIds)
                                .distinctBy { it.id }
                                .sortedByDescending { it.year ?: 0 }

                        cachedFollowedReleases = filtered
                        lastFollowedFetchedTimestamp = now
                        Result.success(filtered)
                    } catch (t: Throwable) {
                        if (existing != null) {
                            Result.success(existing)
                        } else {
                            Result.failure(t)
                        }
                    }
                }
            }

        private suspend fun fetchArtistReleases(channelId: String): List<AlbumItem> {
            val page = YouTube.artist(channelId).getOrNull() ?: return emptyList()
            val fallbackArtist = Artist(name = page.artist.title, id = page.artist.id)
            return page.sections
                .asSequence()
                .flatMap { it.items.asSequence() }
                .filterIsInstance<AlbumItem>()
                .map { album ->
                    if (album.artists.isNullOrEmpty()) {
                        album.copy(artists = listOf(fallbackArtist))
                    } else {
                        album
                    }
                }.toList()
        }

        private suspend fun resolveLocalArtistToYtm(name: String): String? {
            val targetNorm = normalizeName(name)
            if (targetNorm.isBlank()) return null
            val result = YouTube.search(name, YouTube.SearchFilter.FILTER_ARTIST).getOrNull() ?: return null
            return result.items
                .filterIsInstance<ArtistItem>()
                .firstOrNull { normalizeName(it.title) == targetNorm }
                ?.id
        }

        private fun normalizeName(input: String): String =
            Normalizer
                .normalize(input, Normalizer.Form.NFKD)
                .replace("\\p{M}+".toRegex(), "")
                .lowercase()
                .replace("[^\\p{L}\\p{N}]".toRegex(), "")
    }
