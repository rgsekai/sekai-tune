package moe.rgsekai.sekaitune.repository

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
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

        private val _followedArtistReleases = MutableStateFlow<List<AlbumItem>>(emptyList())
        val followedArtistReleases: StateFlow<List<AlbumItem>> = _followedArtistReleases.asStateFlow()

        private val _isFollowedReleasesLoading = MutableStateFlow(false)
        val isFollowedReleasesLoading: StateFlow<Boolean> = _isFollowedReleasesLoading.asStateFlow()

        private var activeFollowedJob: Job? = null

        companion object {
            private const val CACHE_TTL_MILLIS = 60 * 60 * 1000L // 1 hour TTL
            private const val ARTIST_FETCH_CONCURRENCY = 4
            private const val INITIAL_ARTIST_BATCH_SIZE = 4
            private const val SUBSEQUENT_ARTIST_BATCH_SIZE = 6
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
         * Progressively fetches new releases exclusively from artists followed by the user
         * across YouTube, local library, and Spotify (when authenticated).
         * Emits the first few artists' releases quickly, then streams remaining batches
         * into [followedArtistReleases].
         */
        suspend fun getFollowedArtistReleases(forceRefresh: Boolean = false): Result<List<AlbumItem>> =
            withContext(Dispatchers.IO) {
                val now = System.currentTimeMillis()
                val existing = cachedFollowedReleases
                if (!forceRefresh && existing != null && (now - lastFollowedFetchedTimestamp < CACHE_TTL_MILLIS)) {
                    _followedArtistReleases.value = existing
                    _isFollowedReleasesLoading.value = false
                    return@withContext Result.success(existing)
                }

                // If another caller is already loading and not forcing a refresh, wait for it
                val runningJob = activeFollowedJob
                if (!forceRefresh && runningJob != null && runningJob.isActive) {
                    runningJob.join()
                    return@withContext Result.success(_followedArtistReleases.value)
                }

                followedMutex.withLock {
                    val recheckNow = System.currentTimeMillis()
                    val recheckExisting = cachedFollowedReleases
                    if (!forceRefresh && recheckExisting != null && (recheckNow - lastFollowedFetchedTimestamp < CACHE_TTL_MILLIS)) {
                        _followedArtistReleases.value = recheckExisting
                        _isFollowedReleasesLoading.value = false
                        return@withContext Result.success(recheckExisting)
                    }

                    activeFollowedJob = coroutineContext[Job]
                    _isFollowedReleasesLoading.value = true
                    if (forceRefresh) {
                        _followedArtistReleases.value = emptyList()
                    }

                    try {
                        val blockedArtistIds = database.getBlockedArtistIds().toSet()
                        val hideExplicit = context.dataStore.get(HideExplicitKey, false)
                        val hideVideo = context.dataStore.get(HideVideoKey, false)

                        val bookmarkedArtists =
                            database
                                .artistsBookmarkedByCreateDateAsc()
                                .first()
                                .filter { it.artist.blockedAt == null }

                        val seenChannelIds = LinkedHashSet<String>()
                        val ytChannelIds = mutableListOf<String>()
                        val localArtistsToResolve = mutableListOf<String>()

                        for (artist in bookmarkedArtists) {
                            if (artist.artist.isYouTubeArtist) {
                                if (artist.id !in blockedArtistIds && seenChannelIds.add(artist.id)) {
                                    ytChannelIds.add(artist.id)
                                }
                            } else if (artist.artist.isLocal && artist.artist.name.isNotBlank()) {
                                localArtistsToResolve.add(artist.artist.name)
                            }
                        }

                        val accumulated = LinkedHashMap<String, AlbumItem>()
                        val semaphore = Semaphore(ARTIST_FETCH_CONCURRENCY)

                        fun publishBatch(newItems: List<AlbumItem>) {
                            if (newItems.isEmpty()) return
                            val filtered =
                                newItems
                                    .filterExplicit(hideExplicit)
                                    .filterVideo(hideVideo)
                                    .filterBlockedArtists(blockedArtistIds)
                            var changed = false
                            for (item in filtered) {
                                if (!accumulated.containsKey(item.id)) {
                                    accumulated[item.id] = item
                                    changed = true
                                }
                            }
                            if (changed) {
                                val sorted = accumulated.values.sortedByDescending { it.year ?: 0 }
                                _followedArtistReleases.value = sorted
                                cachedFollowedReleases = sorted
                            }
                        }

                        suspend fun fetchInBatches(ids: List<String>) {
                            if (ids.isEmpty()) return
                            // Load a small initial batch first so UI populates immediately
                            val firstBatch = ids.take(INITIAL_ARTIST_BATCH_SIZE)
                            val rest = ids.drop(INITIAL_ARTIST_BATCH_SIZE)
                            val batches = listOf(firstBatch) + rest.chunked(SUBSEQUENT_ARTIST_BATCH_SIZE)

                            for (batch in batches) {
                                val batchItems =
                                    coroutineScope {
                                        batch
                                            .map { channelId ->
                                                async {
                                                    semaphore.withPermit {
                                                        fetchArtistReleases(channelId)
                                                    }
                                                }
                                            }.awaitAll()
                                            .flatten()
                                    }
                                publishBatch(batchItems)
                            }
                        }

                        // 1. Stream YouTube bookmarked artists immediately (fastest, no resolution needed)
                        fetchInBatches(ytChannelIds)

                        // 2. Resolve & stream local followed artists
                        if (localArtistsToResolve.isNotEmpty()) {
                            val resolvedLocalIds =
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
                                        .filter { it !in blockedArtistIds && seenChannelIds.add(it) }
                                }
                            fetchInBatches(resolvedLocalIds)
                        }

                        // 3. Resolve & stream Spotify followed artists in batches when logged in
                        val spotifySession = runCatching { spotifyLibraryRepository.restoreSession() }.getOrNull()
                        if (spotifySession?.isAuthenticated == true) {
                            val spotifyFollowed =
                                spotifyLibraryRepository.followedArtists.value.ifEmpty {
                                    runCatching { spotifyLibraryRepository.refreshFollowedArtists() }
                                        .getOrDefault(emptyList())
                                }
                            if (spotifyFollowed.isNotEmpty()) {
                                for (spBatch in spotifyFollowed.chunked(SUBSEQUENT_ARTIST_BATCH_SIZE)) {
                                    val resolvedBatchIds =
                                        coroutineScope {
                                            spBatch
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
                                                .filter { it !in blockedArtistIds && seenChannelIds.add(it) }
                                        }
                                    fetchInBatches(resolvedBatchIds)
                                }
                            }
                        }

                        val finalResult = accumulated.values.sortedByDescending { it.year ?: 0 }
                        _followedArtistReleases.value = finalResult
                        cachedFollowedReleases = finalResult
                        lastFollowedFetchedTimestamp = System.currentTimeMillis()
                        Result.success(finalResult)
                    } catch (t: Throwable) {
                        val fallback = _followedArtistReleases.value.ifEmpty { existing.orEmpty() }
                        if (fallback.isNotEmpty()) {
                            Result.success(fallback)
                        } else {
                            Result.failure(t)
                        }
                    } finally {
                        _isFollowedReleasesLoading.value = false
                        if (activeFollowedJob == coroutineContext[Job]) {
                            activeFollowedJob = null
                        }
                    }
                }
            }

        private suspend fun fetchArtistReleases(channelId: String): List<AlbumItem> {
            val page = YouTube.artist(channelId).getOrNull() ?: return emptyList()
            val fallbackArtist = Artist(name = page.artist.title, id = page.artist.id)
            return page.sections
                .asSequence()
                .flatMap { section ->
                    val inferredType =
                        when {
                            section.title.contains("single", ignoreCase = true) -> AlbumReleaseType.SINGLE
                            section.title.contains("ep", ignoreCase = true) -> AlbumReleaseType.EP
                            else -> null
                        }
                    section.items
                        .asSequence()
                        .filterIsInstance<AlbumItem>()
                        .map { album ->
                            album.copy(
                                artists = if (album.artists.isNullOrEmpty()) listOf(fallbackArtist) else album.artists,
                                releaseType = inferredType ?: album.releaseType,
                            )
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
