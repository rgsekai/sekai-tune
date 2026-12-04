/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.wave

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.media3.common.MediaItem
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.ArtistSongSortType
import moe.rgsekai.sekaitune.extensions.toMediaItem
import moe.rgsekai.sekaitune.innertube.YouTube
import moe.rgsekai.sekaitune.innertube.models.SongItem
import moe.rgsekai.sekaitune.playback.PlayerConnection
import moe.rgsekai.sekaitune.playback.queues.ListQueue
import moe.rgsekai.sekaitune.utils.makeTimeString

private data class ArtistTrackEntry(
    val id: String,
    val title: String,
    val artist: String,
    val thumbnailUrl: String?,
    val durationMs: Long?,
    val mediaItem: MediaItem,
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MoreFromArtistSheet(
    artistId: String?,
    artistName: String,
    currentSongId: String?,
    playerConnection: PlayerConnection?,
    accentColor: Color,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var isLoading by remember { mutableStateOf(true) }
    var tracks by remember { mutableStateOf<List<ArtistTrackEntry>>(emptyList()) }

    LaunchedEffect(artistId, artistName, currentSongId) {
        isLoading = true
        val loaded = withContext(Dispatchers.IO) {
            val results = mutableListOf<ArtistTrackEntry>()
            val seenIds = HashSet<String>()
            if (currentSongId != null) seenIds.add(currentSongId)

            if (!artistId.isNullOrBlank() && playerConnection != null) {
                runCatching {
                    val localSongs = playerConnection.database
                        .artistSongs(artistId, ArtistSongSortType.CREATE_DATE, true)
                        .first()
                    for (song in localSongs) {
                        if (seenIds.add(song.id)) {
                            results.add(
                                ArtistTrackEntry(
                                    id = song.id,
                                    title = song.title,
                                    artist = song.artists.joinToString { it.name }.ifBlank { artistName },
                                    thumbnailUrl = song.thumbnailUrl,
                                    durationMs = song.song.duration.takeIf { it > 0 }?.let { it * 1000L },
                                    mediaItem = song.toMediaItem(),
                                ),
                            )
                        }
                    }
                }

                runCatching {
                    YouTube.artist(artistId).onSuccess { page ->
                        val onlineSongs = page.sections
                            .flatMap { it.items }
                            .filterIsInstance<SongItem>()
                        for (item in onlineSongs) {
                            if (seenIds.add(item.id)) {
                                results.add(
                                    ArtistTrackEntry(
                                        id = item.id,
                                        title = item.title,
                                        artist = item.artists.joinToString { it.name }.ifBlank { artistName },
                                        thumbnailUrl = item.thumbnail,
                                        durationMs = item.duration?.takeIf { it > 0 }?.let { it * 1000L },
                                        mediaItem = item.toMediaItem(),
                                    ),
                                )
                            }
                        }
                    }
                }
            }
            results
        }
        tracks = loaded
        isLoading = false
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = MaterialTheme.colorScheme.onSurface,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(bottom = 16.dp),
        ) {
            Text(
                text = if (artistName.isNotBlank()) {
                    "${stringResource(R.string.wave_more_from_artist)} • $artistName"
                } else {
                    stringResource(R.string.wave_more_from_artist)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
            )

            when {
                isLoading -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(180.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        CircularProgressIndicator(color = accentColor)
                    }
                }
                tracks.isEmpty() -> {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(140.dp)
                            .padding(horizontal = 24.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(
                            text = stringResource(R.string.wave_no_artist_songs),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                }
                else -> {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxWidth()
                            .heightIn(max = 420.dp),
                    ) {
                        itemsIndexed(tracks, key = { _, item -> item.id }) { index, entry ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable {
                                        playerConnection?.playQueue(
                                            ListQueue(
                                                title = artistName.ifBlank { null },
                                                items = tracks.map { it.mediaItem },
                                                startIndex = index,
                                            ),
                                        )
                                        onDismiss()
                                    }
                                    .padding(horizontal = 20.dp, vertical = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                            ) {
                                AsyncImage(
                                    model = entry.thumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    contentDescription = null,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(48.dp)
                                        .clip(RoundedCornerShape(10.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = entry.title,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = FontWeight.Medium,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    Text(
                                        text = entry.artist,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                                entry.durationMs?.let { dur ->
                                    Spacer(Modifier.width(4.dp))
                                    Text(
                                        text = makeTimeString(dur),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
