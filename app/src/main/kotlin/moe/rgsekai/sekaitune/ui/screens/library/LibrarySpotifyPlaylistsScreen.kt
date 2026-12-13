/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.library

import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.ShowSpotifyFollowArtistKey
import moe.rgsekai.sekaitune.constants.ShowSpotifyPlaylistsKey
import moe.rgsekai.sekaitune.spotify.SPOTIFY_LIKED_SONGS_ID
import moe.rgsekai.sekaitune.spotify.SpotifyArtistResolver
import moe.rgsekai.sekaitune.spotify.SpotifyLibraryViewModel
import moe.rgsekai.sekaitune.spotify.YtmArtistResolution
import moe.rgsekai.sekaitune.spotify.models.SpotifyImage
import moe.rgsekai.sekaitune.spotify.models.SpotifyPlaylist
import moe.rgsekai.sekaitune.spotify.models.SpotifyPlaylistOwner
import moe.rgsekai.sekaitune.spotify.models.SpotifyPlaylistTracksRef
import moe.rgsekai.sekaitune.ui.component.ExpressivePullToRefreshBox
import moe.rgsekai.sekaitune.ui.component.SpotifyLibraryArtistListItem
import moe.rgsekai.sekaitune.ui.component.SpotifyLibraryPlaylistListItem
import moe.rgsekai.sekaitune.utils.rememberPreference

private enum class SpotifySection {
    PLAYLISTS,
    ARTISTS,
}

@Composable
fun LibrarySpotifyPlaylistsScreen(
    navController: NavController,
    viewModel: SpotifyLibraryViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val coroutineScope = rememberCoroutineScope()
    val (showSpotifyPlaylists) = rememberPreference(ShowSpotifyPlaylistsKey, defaultValue = false)
    val (showSpotifyFollowArtist) = rememberPreference(ShowSpotifyFollowArtistKey, defaultValue = true)

    val playlists by viewModel.playlists.collectAsStateWithLifecycle()
    val followedArtists by viewModel.followedArtists.collectAsStateWithLifecycle()
    val isRefreshing by viewModel.isRefreshing.collectAsStateWithLifecycle()
    val likedSongsCount by viewModel.likedSongsCount.collectAsStateWithLifecycle()

    val likedSongsPlaylist =
        remember(likedSongsCount, context) {
            SpotifyPlaylist(
                id = SPOTIFY_LIKED_SONGS_ID,
                name = context.getString(R.string.spotify_liked_songs),
                description = context.getString(R.string.spotify_liked_songs_desc),
                images =
                    listOf(
                        SpotifyImage(
                            url = "android.resource://${context.packageName}/${R.drawable.spotify_liked_songs}",
                        ),
                    ),
                tracks = SpotifyPlaylistTracksRef(total = likedSongsCount),
                owner = SpotifyPlaylistOwner(displayName = context.getString(R.string.spotify_account)),
            )
        }

    var selectedSection by rememberSaveable {
        mutableStateOf(
            if (showSpotifyPlaylists) SpotifySection.PLAYLISTS else SpotifySection.ARTISTS,
        )
    }

    var resolvingArtistId by remember { mutableStateOf<String?>(null) }

    val activeSection =
        when {
            showSpotifyPlaylists && showSpotifyFollowArtist -> selectedSection
            showSpotifyPlaylists -> SpotifySection.PLAYLISTS
            showSpotifyFollowArtist -> SpotifySection.ARTISTS
            else -> SpotifySection.PLAYLISTS
        }

    val playerAwareBottomPadding =
        LocalPlayerAwareWindowInsets.current
            .only(WindowInsetsSides.Bottom)
            .asPaddingValues()
            .calculateBottomPadding() + 12.dp

    ExpressivePullToRefreshBox(
        isRefreshing = isRefreshing,
        onRefresh = {
            if (activeSection == SpotifySection.PLAYLISTS) {
                viewModel.refreshPlaylists()
            } else {
                viewModel.refreshFollowedArtists()
            }
        },
        modifier = Modifier.fillMaxSize(),
    ) {
        LazyColumn(
            state = rememberLazyListState(),
            contentPadding =
                PaddingValues(
                    start = 16.dp,
                    end = 16.dp,
                    top = 8.dp,
                    bottom = playerAwareBottomPadding,
                ),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier.fillMaxSize(),
        ) {
            item(key = "spotify_bento_header", contentType = "spotify_header") {
                SpotifyBentoHeaderCard(
                    playlistsCount = playlists.size,
                    artistsCount = followedArtists.size,
                    showPlaylistsTab = showSpotifyPlaylists,
                    showArtistsTab = showSpotifyFollowArtist,
                    activeSection = activeSection,
                    onSelectSection = { selectedSection = it },
                )
            }

            if (activeSection == SpotifySection.PLAYLISTS) {
                item(key = "spotify_liked_songs", contentType = "spotify_playlist") {
                    SpotifyLikedSongsBentoCard(
                        trackCount = likedSongsCount,
                        onClick = { navController.navigate("spotify_playlist/${likedSongsPlaylist.id}") },
                    )
                }

                if (playlists.isEmpty()) {
                    item(key = "spotify_empty_playlists", contentType = "spotify_empty") {
                        Text(
                            text = stringResource(R.string.spotify_no_sources),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 16.dp),
                        )
                    }
                }

                items(
                    items = playlists,
                    key = { playlist -> playlist.id },
                    contentType = { "spotify_playlist" },
                ) { playlist ->
                    SpotifyLibraryPlaylistListItem(
                        playlist = playlist,
                        navController = navController,
                    )
                }
            } else {
                    if (followedArtists.isEmpty()) {
                        item(key = "spotify_empty_artists", contentType = "spotify_empty") {
                            Text(
                                text = stringResource(R.string.spotify_no_artists),
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.7f),
                                modifier = Modifier.padding(vertical = 16.dp),
                            )
                        }
                    }

                    items(
                        items = followedArtists,
                        key = { artist -> artist.id },
                        contentType = { "spotify_artist" },
                    ) { artist ->
                        SpotifyLibraryArtistListItem(
                            artist = artist,
                            isResolving = resolvingArtistId == artist.id,
                            onClick = {
                                if (resolvingArtistId != null) return@SpotifyLibraryArtistListItem
                                resolvingArtistId = artist.id
                                coroutineScope.launch {
                                    val resolution =
                                        SpotifyArtistResolver.resolveSpotifyToYtmArtist(
                                            spotifyArtistId = artist.id,
                                            spotifyArtistName = artist.name,
                                        )
                                    resolvingArtistId = null
                                    when (resolution) {
                                        is YtmArtistResolution.Matched -> {
                                            navController.navigate("artist/${resolution.channelId}")
                                        }
                                        YtmArtistResolution.NoMatch -> {
                                            Toast.makeText(
                                                context,
                                                context.getString(R.string.spotify_artist_not_found_on_ytm),
                                                Toast.LENGTH_SHORT,
                                            ).show()
                                        }
                                    }
                                }
                            },
                            onUnfollow = {
                                viewModel.unfollowArtist(artist.id)
                            },
                        )
                    }
                }
            }
        }
    }

@Composable
private fun SpotifyBentoHeaderCard(
    playlistsCount: Int,
    artistsCount: Int,
    showPlaylistsTab: Boolean,
    showArtistsTab: Boolean,
    activeSection: SpotifySection,
    onSelectSection: (SpotifySection) -> Unit,
) {
    val darkInk = Color(0xFF111315)
    val mutedDarkInk = Color(0xFF3E4A42)
    val cardShape = remember { RoundedCornerShape(24.dp) }

    Surface(
        shape = cardShape,
        color = Color(0xFFD5F2E1),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(14.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(
                    painter = painterResource(R.drawable.spotify_icon),
                    contentDescription = null,
                    tint = Color.Unspecified,
                    modifier = Modifier.size(34.dp),
                )
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = stringResource(R.string.spotify_filter),
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = darkInk,
                    )
                    Text(
                        text = stringResource(R.string.spotify_playlists),
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedDarkInk,
                    )
                }
            }

            if (showPlaylistsTab && showArtistsTab) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(IntrinsicSize.Max),
                ) {
                    SpotifyBentoTabTile(
                        label = stringResource(R.string.spotify_playlists_tab),
                        count = playlistsCount,
                        selected = activeSection == SpotifySection.PLAYLISTS,
                        onClick = { onSelectSection(SpotifySection.PLAYLISTS) },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    )
                    SpotifyBentoTabTile(
                        label = stringResource(R.string.spotify_artists_tab),
                        count = artistsCount,
                        selected = activeSection == SpotifySection.ARTISTS,
                        onClick = { onSelectSection(SpotifySection.ARTISTS) },
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyBentoTabTile(
    label: String,
    count: Int,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val darkInk = Color(0xFF111315)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(18.dp),
        color = if (selected) darkInk else darkInk.copy(alpha = 0.08f),
        contentColor = if (selected) Color.White else darkInk,
        modifier = modifier,
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 10.dp),
        ) {
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            )
            Text(
                text = count.toString(),
                style = MaterialTheme.typography.labelLarge,
                fontWeight = FontWeight.Bold,
            )
        }
    }
}

@Composable
private fun SpotifyLikedSongsBentoCard(
    trackCount: Int?,
    onClick: () -> Unit,
) {
    val darkInk = Color(0xFF111315)
    val mutedDarkInk = Color(0xFF4A5056)

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFF6D6DF),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(14.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = darkInk,
                contentColor = Color.White,
                modifier = Modifier.size(40.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.favorite),
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.liked_songs),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold,
                    color = darkInk,
                )
                Text(
                    text =
                        if (trackCount != null && trackCount > 0) {
                            "$trackCount ${stringResource(R.string.tracks_label)}"
                        } else {
                            stringResource(R.string.spotify_playlists)
                        },
                    style = MaterialTheme.typography.bodySmall,
                    color = mutedDarkInk,
                )
            }

            Surface(
                shape = CircleShape,
                color = darkInk,
                contentColor = Color.White,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.play),
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun SpotifyPillTab(
    text: String,
    isSelected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val backgroundColor =
        if (isSelected) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.5f)
        }
    val contentColor =
        if (isSelected) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onSurfaceVariant
        }

    Box(
        modifier =
            modifier
                .clip(CircleShape)
                .background(backgroundColor)
                .clickable(onClick = onClick)
                .padding(horizontal = 16.dp, vertical = 8.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium.copy(fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium),
            color = contentColor,
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SpotifyPlaylistsScreen(navController: NavController) {
    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.spotify_playlists),
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(onClick = navController::navigateUp) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                ),
            )
        },
        containerColor = MaterialTheme.colorScheme.surface,
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues),
        ) {
            LibrarySpotifyPlaylistsScreen(navController = navController)
        }
    }
}

