/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.playback.queues

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.db.entities.Album
import moe.rgsekai.sekaitune.db.entities.Artist
import moe.rgsekai.sekaitune.db.entities.LocalItem
import moe.rgsekai.sekaitune.db.entities.Playlist
import moe.rgsekai.sekaitune.db.entities.Song
import moe.rgsekai.sekaitune.extensions.toMediaItem
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import moe.rgsekai.sekaitune.innertube.models.ArtistItem
import moe.rgsekai.sekaitune.innertube.models.PlaylistItem
import moe.rgsekai.sekaitune.innertube.models.SongItem
import moe.rgsekai.sekaitune.innertube.models.YTItem
import moe.rgsekai.sekaitune.models.toMediaMetadata
import kotlin.random.Random

object HomeShuffleQueueResolver {
    suspend fun loadLocalShuffleItems(database: MusicDatabase): List<LocalItem> =
        withContext(Dispatchers.IO) {
            val quickPicks =
                database
                    .quickPicks(20)
                    .first()
                    .filter { song -> song.artists.none { it.blockedAt != null } }
                    .ifEmpty {
                        database.recentSongs(limit = 60).first().filter { song ->
                            song.artists.none { it.blockedAt != null }
                        }
                    }.ifEmpty {
                        database.sampleSongs(limit = 50).first().filter { song ->
                            song.artists.none { it.blockedAt != null }
                        }
                    }
            val forgotten =
                database
                    .forgottenFavorites()
                    .first()
                    .filter { song -> song.artists.none { it.blockedAt != null } }
            (quickPicks + forgotten).distinctBy { it.id }
        }

    suspend fun resolveQueue(
        database: MusicDatabase,
        localItems: List<LocalItem>,
        ytItems: List<YTItem>,
    ): Queue? {
        val useLocalSource =
            when {
                localItems.isNotEmpty() && ytItems.isNotEmpty() -> Random.nextFloat() < 0.5f
                localItems.isNotEmpty() -> true
                else -> false
            }

        return if (useLocalSource) {
            when (val luckyItem = localItems.random()) {
                is Song -> {
                    if (luckyItem.song.isLocal) {
                        ListQueue(items = listOf(luckyItem.toMediaItem()))
                    } else {
                        YouTubeQueue.radio(luckyItem.toMediaMetadata())
                    }
                }

                is Album -> {
                    val albumWithSongs =
                        withContext(Dispatchers.IO) {
                            database.albumWithSongs(luckyItem.id).first()
                        }
                    albumWithSongs?.let { LocalAlbumRadio(it) }
                }

                is Artist -> null
                is Playlist -> null
            }
        } else if (ytItems.isNotEmpty()) {
            when (val luckyItem = ytItems.random()) {
                is SongItem -> YouTubeQueue.radio(luckyItem.toMediaMetadata())
                is AlbumItem -> YouTubeAlbumRadio(luckyItem.playlistId)
                is ArtistItem -> luckyItem.radioEndpoint?.let { YouTubeQueue(it) }
                is PlaylistItem -> luckyItem.playEndpoint?.let { YouTubeQueue.playlist(it) }
            }
        } else {
            null
        }
    }
}
