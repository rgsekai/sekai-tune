/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rgsekai.sekaitune.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.core.content.ContextCompat
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import moe.rgsekai.sekaitune.ui.utils.appBarScrollBehavior
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Album
import androidx.compose.material.icons.outlined.LibraryMusic
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.QueueMusic
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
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
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.LocalTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.LocalPlayerConnection
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.GridThumbnailHeight
import moe.rgsekai.sekaitune.constants.NotifyFollowedReleasesKey
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import moe.rgsekai.sekaitune.innertube.models.AlbumReleaseType
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.LocalMenuState
import moe.rgsekai.sekaitune.ui.component.NavigationTitle
import moe.rgsekai.sekaitune.ui.component.YouTubeGridItem
import moe.rgsekai.sekaitune.ui.component.shimmer.GridItemPlaceHolder
import moe.rgsekai.sekaitune.ui.component.shimmer.ShimmerHost
import moe.rgsekai.sekaitune.ui.menu.YouTubeAlbumMenu
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.FollowedReleaseNotificationManager
import moe.rgsekai.sekaitune.utils.rememberPreference
import moe.rgsekai.sekaitune.viewmodels.NewReleaseContent
import moe.rgsekai.sekaitune.viewmodels.NewReleaseUiState
import moe.rgsekai.sekaitune.viewmodels.NewReleaseViewModel

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class)
@Composable
fun NewReleaseScreen(
    navController: NavController,
    viewModel: NewReleaseViewModel = hiltViewModel(),
) {
    val scrollBehavior = appBarScrollBehavior()
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()
    var selectedTab by rememberSaveable { mutableStateOf(NewReleaseTab.All) }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.new_releases),
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
            )
        },
        contentWindowInsets = LocalPlayerAwareWindowInsets.current,
    ) { paddingValues ->
        AnimatedContent(
            targetState = uiState,
            transitionSpec = {
                fadeIn(tween(300)) togetherWith fadeOut(tween(150))
            },
            modifier = Modifier.fillMaxSize(),
            label = "NewReleaseContent",
        ) { state ->
            when (state) {
                NewReleaseUiState.Loading -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                        contentPadding = paddingValues,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(12) {
                            ShimmerHost {
                                GridItemPlaceHolder(fillMaxWidth = true)
                            }
                        }
                    }
                }

                is NewReleaseUiState.Success -> {
                    NewReleaseGridContent(
                        content = state.content,
                        selectedTab = selectedTab,
                        onTabSelected = { selectedTab = it },
                        paddingValues = paddingValues,
                        activeAlbumId = mediaMetadata?.album?.id,
                        isPlaying = isPlaying,
                        coroutineScope = coroutineScope,
                        onReleaseClick = { album -> navController.navigate("album/${album.id}") },
                        onReleaseLongClick = { album ->
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                YouTubeAlbumMenu(
                                    albumItem = album,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                        onFollowedArtistsClick = { navController.navigate("new_release/followed") },
                        onRefresh = viewModel::retry,
                    )
                }

                NewReleaseUiState.Error -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                                .padding(horizontal = 24.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Icon(
                                painter = painterResource(R.drawable.error),
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(48.dp),
                            )
                            Spacer(Modifier.height(16.dp))
                            Text(
                                text = "New releases are temporarily unavailable",
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = "SekaiTune could not load this YouTube Music section. Try again later.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(24.dp))
                            Button(
                                onClick = viewModel::retry,
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }
                }

                NewReleaseUiState.Empty -> {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(paddingValues)
                                .padding(horizontal = 24.dp),
                    ) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = stringResource(R.string.no_results_found),
                                style = MaterialTheme.typography.titleLarge,
                                color = MaterialTheme.colorScheme.onSurface,
                                textAlign = TextAlign.Center,
                            )
                            Spacer(Modifier.height(24.dp))
                            Button(
                                onClick = viewModel::retry,
                                shapes = ButtonDefaults.shapes(),
                            ) {
                                Text(stringResource(R.string.refresh))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Immutable
private enum class NewReleaseTab(
    @StringRes val titleRes: Int,
    val icon: ImageVector,
    val contentType: String,
) {
    All(
        titleRes = R.string.filter_all,
        icon = Icons.Outlined.LibraryMusic,
        contentType = "new_release_all_grid_item",
    ),
    Albums(
        titleRes = R.string.albums,
        icon = Icons.Outlined.Album,
        contentType = "new_release_album_grid_item",
    ),
    Singles(
        titleRes = R.string.singles,
        icon = Icons.Outlined.MusicNote,
        contentType = "new_release_single_grid_item",
    ),
    Ep(
        titleRes = R.string.ep,
        icon = Icons.Outlined.QueueMusic,
        contentType = "new_release_ep_grid_item",
    ),
}

@Immutable
private data class NewReleaseSection(
    val tab: NewReleaseTab,
    val releases: List<AlbumItem>,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewReleaseGridContent(
    content: NewReleaseContent,
    selectedTab: NewReleaseTab,
    onTabSelected: (NewReleaseTab) -> Unit,
    paddingValues: PaddingValues,
    activeAlbumId: String?,
    isPlaying: Boolean,
    coroutineScope: CoroutineScope,
    onReleaseClick: (AlbumItem) -> Unit,
    onReleaseLongClick: (AlbumItem) -> Unit,
    onFollowedArtistsClick: () -> Unit,
    onRefresh: () -> Unit,
) {
    val allSections =
        remember(content) {
            content.releaseSections()
        }
    val releases =
        remember(content, selectedTab) {
            if (selectedTab == NewReleaseTab.All) emptyList() else content.releasesFor(selectedTab)
        }

    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
        contentPadding = paddingValues,
        modifier = Modifier.fillMaxSize(),
    ) {
        item(
            key = "new_release_summary",
            span = { GridItemSpan(maxLineSpan) },
            contentType = "new_release_summary",
        ) {
            NewReleaseSummaryCard(
                content = content,
                selectedTab = selectedTab,
                onTabSelected = onTabSelected,
            )
        }

        if (selectedTab == NewReleaseTab.All) {
            if (content.followedArtistReleases.isNotEmpty() || content.isFollowedLoading) {
                item(
                    key = "new_release_section_header_followed_artists",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "new_release_section_header",
                ) {
                    NavigationTitle(
                        title = stringResource(R.string.followed_artists_new_releases),
                        onClick = onFollowedArtistsClick,
                    )
                }

                item(
                    key = "new_release_section_followed_artists",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "new_release_horizontal_section",
                ) {
                    if (content.followedArtistReleases.isEmpty()) {
                        LazyRow(
                            contentPadding = PaddingValues(horizontal = 16.dp),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            items(4) {
                                ShimmerHost {
                                    GridItemPlaceHolder(fillMaxWidth = false)
                                }
                            }
                        }
                    } else {
                        NewReleaseHorizontalSection(
                            releases = content.followedArtistReleases,
                            contentType = "new_release_followed_artist_item",
                            activeAlbumId = activeAlbumId,
                            isPlaying = isPlaying,
                            coroutineScope = coroutineScope,
                            onReleaseClick = onReleaseClick,
                            onReleaseLongClick = onReleaseLongClick,
                        )
                    }
                }
            }

            allSections.forEach { section ->
                item(
                    key = "new_release_section_header_${section.tab.name}",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "new_release_section_header",
                ) {
                    NewReleaseSectionHeader(
                        title = stringResource(section.tab.titleRes),
                        count = section.releases.size,
                    )
                }

                item(
                    key = "new_release_section_${section.tab.name}",
                    span = { GridItemSpan(maxLineSpan) },
                    contentType = "new_release_horizontal_section",
                ) {
                    NewReleaseHorizontalSection(
                        releases = section.releases,
                        contentType = section.tab.contentType,
                        activeAlbumId = activeAlbumId,
                        isPlaying = isPlaying,
                        coroutineScope = coroutineScope,
                        onReleaseClick = onReleaseClick,
                        onReleaseLongClick = onReleaseLongClick,
                    )
                }
            }
        } else if (releases.isEmpty()) {
            item(
                key = "new_release_empty_${selectedTab.name}",
                span = { GridItemSpan(maxLineSpan) },
                contentType = "new_release_empty",
            ) {
                NewReleaseCategoryEmptyState(onRefresh = onRefresh)
            }
        } else {
            items(
                items = releases,
                key = { it.id },
                contentType = { selectedTab.contentType },
            ) { album ->
                YouTubeGridItem(
                    item = album,
                    isActive = activeAlbumId == album.id,
                    isPlaying = isPlaying,
                    fillMaxWidth = true,
                    coroutineScope = coroutineScope,
                    modifier =
                        Modifier.combinedClickable(
                                onClick = { onReleaseClick(album) },
                                onLongClick = { onReleaseLongClick(album) },
                            ),
                )
            }
        }
    }
}

@Composable
private fun NewReleaseSectionHeader(
    title: String,
    count: Int,
) {
    Column(
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(start = 20.dp, top = 10.dp, end = 20.dp, bottom = 2.dp),
    ) {
        Text(
            text = title,
            style = MaterialTheme.typography.titleLarge,
            fontWeight = FontWeight.Bold,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = count.toString(),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun NewReleaseHorizontalSection(
    releases: List<AlbumItem>,
    contentType: String,
    activeAlbumId: String?,
    isPlaying: Boolean,
    coroutineScope: CoroutineScope,
    onReleaseClick: (AlbumItem) -> Unit,
    onReleaseLongClick: (AlbumItem) -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        items(
            items = releases,
            key = { it.id },
            contentType = { contentType },
        ) { album ->
            YouTubeGridItem(
                item = album,
                isActive = activeAlbumId == album.id,
                isPlaying = isPlaying,
                fillMaxWidth = false,
                coroutineScope = coroutineScope,
                modifier =
                    Modifier.combinedClickable(
                        onClick = { onReleaseClick(album) },
                        onLongClick = { onReleaseLongClick(album) },
                    ),
            )
        }
    }
}

@Composable
private fun NewReleaseSummaryCard(
    content: NewReleaseContent,
    selectedTab: NewReleaseTab,
    onTabSelected: (NewReleaseTab) -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val tileShape = remember { RoundedCornerShape(24.dp) }
    val darkInk = Color(0xFF111315)
    val mutedInk = Color(0xFF4A5056)
    val updatedTimeText =
        remember(content.totalReleases) {
            LocalTime.now().format(DateTimeFormatter.ofPattern("HH:mm", Locale.getDefault()))
        }
    val selectTab: (NewReleaseTab) -> Unit = { tab ->
        haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
        onTabSelected(tab)
    }

    Column(
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 12.dp),
    ) {
        Row(
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(IntrinsicSize.Max),
        ) {
            // Left Bento Tile: Total releases (All)
            val allSelected = selectedTab == NewReleaseTab.All
            Surface(
                onClick = { selectTab(NewReleaseTab.All) },
                shape = tileShape,
                color = Color(0xFFEAF3F1),
                border =
                    if (allSelected) {
                        BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                    } else {
                        null
                    },
                modifier =
                    Modifier
                        .weight(1.12f)
                        .fillMaxHeight(),
            ) {
                Column(
                    verticalArrangement = Arrangement.SpaceBetween,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(16.dp),
                ) {
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.total_releases),
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.Medium,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f),
                        )
                        Spacer(Modifier.width(6.dp))
                        Surface(
                            shape = CircleShape,
                            color = darkInk,
                            contentColor = Color.White,
                        ) {
                            Text(
                                text = stringResource(R.string.filter_all),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.SemiBold,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            )
                        }
                    }

                    Text(
                        text = content.totalReleases.toString(),
                        fontSize = 44.sp,
                        lineHeight = 48.sp,
                        fontWeight = FontWeight.Bold,
                        color = darkInk,
                        modifier = Modifier.padding(vertical = 14.dp),
                    )

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        val total = content.totalReleases.coerceAtLeast(1).toFloat()
                        val albumWeight = (content.albums.size / total).coerceAtLeast(0.08f)
                        val singleWeight = (content.singles.size / total).coerceAtLeast(0.08f)
                        val epWeight = (content.eps.size / total).coerceAtLeast(0.08f)

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .weight(albumWeight)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(darkInk),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .weight(singleWeight)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF7B848C)),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .weight(epWeight)
                                        .height(5.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFFB3BBC2)),
                            )
                        }

                        Text(
                            text = "Updated today · $updatedTimeText",
                            style = MaterialTheme.typography.labelSmall,
                            color = mutedInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            // Right Column: Albums & Singles stacked Bento tiles
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier =
                    Modifier
                        .weight(1f)
                        .fillMaxHeight(),
            ) {
                BentoCategoryTile(
                    title = stringResource(R.string.albums),
                    count = content.albums.size,
                    icon = NewReleaseTab.Albums.icon,
                    containerColor = Color(0xFFC4CFE0),
                    selected = selectedTab == NewReleaseTab.Albums,
                    onClick = { selectTab(NewReleaseTab.Albums) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                )
                BentoCategoryTile(
                    title = stringResource(R.string.singles),
                    count = content.singles.size,
                    icon = NewReleaseTab.Singles.icon,
                    containerColor = Color(0xFFDCC9CE),
                    selected = selectedTab == NewReleaseTab.Singles,
                    onClick = { selectTab(NewReleaseTab.Singles) },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .weight(1f),
                )
            }
        }

        // Bottom Full-Width Banner: EPs & Extended Plays
        val epSelected = selectedTab == NewReleaseTab.Ep
        Surface(
            onClick = { selectTab(NewReleaseTab.Ep) },
            shape = tileShape,
            color = Color(0xFFDDD2B6),
            border =
                if (epSelected) {
                    BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
                } else {
                    null
                },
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
                            imageVector = NewReleaseTab.Ep.icon,
                            contentDescription = stringResource(R.string.ep),
                            modifier = Modifier.size(20.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                    Text(
                        text = "${stringResource(R.string.ep)} & Extended Plays",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = darkInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = "${content.eps.size} fresh multi-track releases",
                        style = MaterialTheme.typography.bodySmall,
                        color = mutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }

                Surface(
                    shape = CircleShape,
                    color = darkInk,
                    contentColor = Color.White,
                ) {
                    Text(
                        text = content.eps.size.toString(),
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                    )
                }
            }
        }
    }
}

@Composable
private fun BentoCategoryTile(
    title: String,
    count: Int,
    icon: ImageVector,
    containerColor: Color,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val darkInk = Color(0xFF111315)
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        border =
            if (selected) {
                BorderStroke(3.dp, MaterialTheme.colorScheme.primary)
            } else {
                null
            },
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(14.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Surface(
                    shape = CircleShape,
                    color = darkInk,
                    contentColor = Color.White,
                    modifier = Modifier.size(34.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = icon,
                            contentDescription = title,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }

                Text(
                    text = count.toString(),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = darkInk,
                )
            }

            Spacer(Modifier.height(10.dp))

            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.SemiBold,
                color = darkInk,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun NewReleaseCategoryEmptyState(onRefresh: () -> Unit) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier =
            Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp, vertical = 56.dp),
    ) {
        Text(
            text = stringResource(R.string.no_releases_found),
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            textAlign = TextAlign.Center,
        )
        Spacer(Modifier.height(24.dp))
        Button(
            onClick = onRefresh,
            shapes = ButtonDefaults.shapes(),
        ) {
            Text(stringResource(R.string.refresh))
        }
    }
}

private fun NewReleaseContent.releasesFor(tab: NewReleaseTab): List<AlbumItem> =
    when (tab) {
        NewReleaseTab.All -> emptyList()
        NewReleaseTab.Albums -> albums
        NewReleaseTab.Singles -> singles
        NewReleaseTab.Ep -> eps
    }

private fun NewReleaseContent.releaseSections(): List<NewReleaseSection> =
    buildList {
        if (albums.isNotEmpty()) {
            add(NewReleaseSection(NewReleaseTab.Albums, albums))
        }
        if (singles.isNotEmpty()) {
            add(NewReleaseSection(NewReleaseTab.Singles, singles))
        }
        if (eps.isNotEmpty()) {
            add(NewReleaseSection(NewReleaseTab.Ep, eps))
        }
    }

private enum class FollowedTimeFilter(
    @StringRes val labelRes: Int,
) {
    All(R.string.filter_all),
    Today(R.string.today),
    Week(R.string.this_week),
    Month(R.string.filter_this_month),
    ThreeMonths(R.string.filter_three_months),
}

private enum class FollowedTypeFilter(
    @StringRes val labelRes: Int,
) {
    All(R.string.filter_all),
    Albums(R.string.albums),
    Singles(R.string.singles),
    Ep(R.string.ep),
}

private enum class FollowedSortOption(
    @StringRes val labelRes: Int,
) {
    NewToOld(R.string.sort_new_to_old),
    OldToNew(R.string.sort_old_to_new),
    TitleAToZ(R.string.sort_a_to_z),
}

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun FollowedArtistsNewReleaseScreen(
    navController: NavController,
    viewModel: NewReleaseViewModel = hiltViewModel(),
) {
    val scrollBehavior = appBarScrollBehavior()
    val context = LocalContext.current
    val menuState = LocalMenuState.current
    val haptic = LocalHapticFeedback.current
    val playerConnection = LocalPlayerConnection.current ?: return
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val coroutineScope = rememberCoroutineScope()

    var showFilterSheet by remember { mutableStateOf(false) }
    var timeFilter by rememberSaveable { mutableStateOf(FollowedTimeFilter.All) }
    var typeFilter by rememberSaveable { mutableStateOf(FollowedTypeFilter.All) }
    var sortOption by rememberSaveable { mutableStateOf(FollowedSortOption.NewToOld) }
    var selectedArtistKey by rememberSaveable { mutableStateOf<String?>(null) }

    val (notifyFollowedReleases, onNotifyFollowedReleasesChange) =
        rememberPreference(NotifyFollowedReleasesKey, defaultValue = false)

    val enableFollowedNotifications: () -> Unit = {
        onNotifyFollowedReleasesChange(true)
        val currentIds =
            (uiState as? NewReleaseUiState.Success)
                ?.content
                ?.followedArtistReleases
                ?.map { it.id }
                .orEmpty()
        coroutineScope.launch {
            FollowedReleaseNotificationManager.seedKnownReleasesIfEmpty(context, currentIds)
        }
        FollowedReleaseNotificationManager.schedulePeriodicCheck(context)
    }

    val notificationPermissionLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                enableFollowedNotifications()
            } else {
                onNotifyFollowedReleasesChange(false)
            }
        }

    val onToggleNotify: (Boolean) -> Unit = { enabled ->
        if (enabled) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                ContextCompat.checkSelfPermission(context, Manifest.permission.POST_NOTIFICATIONS) !=
                PackageManager.PERMISSION_GRANTED
            ) {
                notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            } else {
                enableFollowedNotifications()
            }
        } else {
            onNotifyFollowedReleasesChange(false)
            FollowedReleaseNotificationManager.cancelPeriodicCheck(context)
        }
    }

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.followed_artists_new_releases),
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showFilterSheet = true },
                        onLongClick = {},
                    ) {
                        Icon(
                            painterResource(R.drawable.more_vert),
                            contentDescription = null,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = Color.Transparent,
                        scrolledContainerColor = Color.Transparent,
                    ),
            )
        },
        contentWindowInsets = LocalPlayerAwareWindowInsets.current,
    ) { paddingValues ->
        if (showFilterSheet) {
            val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
            val hasCustomFilters =
                timeFilter != FollowedTimeFilter.All ||
                    typeFilter != FollowedTypeFilter.All ||
                    sortOption != FollowedSortOption.NewToOld ||
                    selectedArtistKey != null

            ModalBottomSheet(
                onDismissRequest = { showFilterSheet = false },
                sheetState = sheetState,
            ) {
                Column(
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp)
                            .padding(bottom = 28.dp),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(
                            text = stringResource(R.string.filter_and_sort),
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                        )
                        if (hasCustomFilters) {
                            TextButton(
                                onClick = {
                                    timeFilter = FollowedTimeFilter.All
                                    typeFilter = FollowedTypeFilter.All
                                    sortOption = FollowedSortOption.NewToOld
                                    selectedArtistKey = null
                                },
                            ) {
                                Text(stringResource(R.string.reset_filters))
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FollowedSheetSectionLabel(stringResource(R.string.filter_time))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FollowedTimeFilter.entries.forEach { option ->
                                FollowedArtistFilterChip(
                                    label = stringResource(option.labelRes),
                                    selected = timeFilter == option,
                                    onClick = { timeFilter = option },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FollowedSheetSectionLabel(stringResource(R.string.filter_type))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FollowedTypeFilter.entries.forEach { option ->
                                FollowedArtistFilterChip(
                                    label = stringResource(option.labelRes),
                                    selected = typeFilter == option,
                                    onClick = { typeFilter = option },
                                )
                            }
                        }
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        FollowedSheetSectionLabel(stringResource(R.string.sort_by_label))
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            FollowedSortOption.entries.forEach { option ->
                                FollowedArtistFilterChip(
                                    label = stringResource(option.labelRes),
                                    selected = sortOption == option,
                                    onClick = { sortOption = option },
                                )
                            }
                        }
                    }

                    HorizontalDivider()

                    Surface(
                        onClick = { onToggleNotify(!notifyFollowedReleases) },
                        shape = RoundedCornerShape(16.dp),
                        color = MaterialTheme.colorScheme.surfaceContainerHigh,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        ) {
                            Checkbox(
                                checked = notifyFollowedReleases,
                                onCheckedChange = onToggleNotify,
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = stringResource(R.string.notify_followed_releases),
                                    style = MaterialTheme.typography.titleSmall,
                                    fontWeight = FontWeight.SemiBold,
                                )
                                Text(
                                    text = stringResource(R.string.notify_followed_releases_desc),
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
        when (val state = uiState) {
            NewReleaseUiState.Loading -> {
                LazyVerticalGrid(
                    columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                    contentPadding = paddingValues,
                    modifier = Modifier.fillMaxSize(),
                ) {
                    items(12) {
                        ShimmerHost {
                            GridItemPlaceHolder(fillMaxWidth = true)
                        }
                    }
                }
            }

            is NewReleaseUiState.Success -> {
                val allFollowed = state.content.followedArtistReleases
                val availableArtists =
                    remember(allFollowed) {
                        allFollowed
                            .flatMap { it.artists.orEmpty() }
                            .filter { it.name.isNotBlank() }
                            .distinctBy { it.id ?: it.name.lowercase() }
                            .map { (it.id ?: it.name.lowercase()) to it.name }
                            .sortedBy { it.second.lowercase() }
                    }
                val recentNewReleaseIds =
                    remember(state.content) {
                        (state.content.albums + state.content.singles + state.content.eps)
                            .mapTo(HashSet()) { it.id }
                    }
                val filteredReleases =
                    remember(allFollowed, recentNewReleaseIds, timeFilter, typeFilter, sortOption, selectedArtistKey) {
                        filterAndSortFollowedReleases(
                            releases = allFollowed,
                            recentNewReleaseIds = recentNewReleaseIds,
                            timeFilter = timeFilter,
                            typeFilter = typeFilter,
                            sortOption = sortOption,
                            selectedArtistKey = selectedArtistKey,
                        )
                    }

                if (allFollowed.isEmpty() && state.content.isFollowedLoading) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                        contentPadding = paddingValues,
                        modifier = Modifier.fillMaxSize(),
                    ) {
                        items(12) {
                            ShimmerHost {
                                GridItemPlaceHolder(fillMaxWidth = true)
                            }
                        }
                    }
                } else if (allFollowed.isEmpty()) {
                    Box(
                        contentAlignment = Alignment.Center,
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                    ) {
                        NewReleaseCategoryEmptyState(onRefresh = viewModel::retry)
                    }
                } else {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .padding(paddingValues),
                    ) {
                        if (state.content.isFollowedLoading) {
                            LinearProgressIndicator(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(2.dp),
                            )
                        }
                        if (availableArtists.isNotEmpty()) {
                            LazyRow(
                                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                item(key = "followed_artist_chip_all") {
                                    FollowedArtistFilterChip(
                                        label = stringResource(R.string.every_artist),
                                        selected = selectedArtistKey == null,
                                        onClick = { selectedArtistKey = null },
                                    )
                                }
                                items(
                                    items = availableArtists,
                                    key = { it.first },
                                ) { (artistKey, artistName) ->
                                    FollowedArtistFilterChip(
                                        label = artistName,
                                        selected = selectedArtistKey == artistKey,
                                        onClick = {
                                            selectedArtistKey = if (selectedArtistKey == artistKey) null else artistKey
                                        },
                                    )
                                }
                            }
                        }

                        if (filteredReleases.isEmpty()) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    modifier = Modifier.padding(horizontal = 24.dp),
                                ) {
                                    Text(
                                        text = stringResource(R.string.no_releases_found),
                                        style = MaterialTheme.typography.titleLarge,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        textAlign = TextAlign.Center,
                                    )
                                    Spacer(Modifier.height(16.dp))
                                    Button(
                                        onClick = {
                                            timeFilter = FollowedTimeFilter.All
                                            typeFilter = FollowedTypeFilter.All
                                            selectedArtistKey = null
                                        },
                                        shapes = ButtonDefaults.shapes(),
                                    ) {
                                        Text(stringResource(R.string.reset_filters))
                                    }
                                }
                            }
                        } else {
                            LazyVerticalGrid(
                                columns = GridCells.Adaptive(minSize = GridThumbnailHeight + 24.dp),
                                modifier = Modifier.fillMaxSize(),
                            ) {
                                items(
                                    items = filteredReleases,
                                    key = { it.id },
                                    contentType = { "new_release_followed_artist_grid_item" },
                                ) { album ->
                                    YouTubeGridItem(
                                        item = album,
                                        isActive = mediaMetadata?.album?.id == album.id,
                                        isPlaying = isPlaying,
                                        fillMaxWidth = true,
                                        coroutineScope = coroutineScope,
                                        modifier =
                                            Modifier.combinedClickable(
                                                onClick = { navController.navigate("album/${album.id}") },
                                                onLongClick = {
                                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                    menuState.show {
                                                        YouTubeAlbumMenu(
                                                            albumItem = album,
                                                            navController = navController,
                                                            onDismiss = menuState::dismiss,
                                                        )
                                                    }
                                                },
                                            ),
                                    )
                                }
                            }
                        }
                    }
                }
            }

            NewReleaseUiState.Empty -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                ) {
                    NewReleaseCategoryEmptyState(onRefresh = viewModel::retry)
                }
            }

            NewReleaseUiState.Error -> {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(paddingValues),
                ) {
                    NewReleaseCategoryEmptyState(onRefresh = viewModel::retry)
                }
            }
        }
    }
}

@Composable
private fun FollowedSheetSectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.primary,
    )
}

@Composable
private fun FollowedArtistFilterChip(
    label: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    Surface(
        onClick = onClick,
        shape = CircleShape,
        color =
            if (selected) {
                MaterialTheme.colorScheme.primaryContainer
            } else {
                MaterialTheme.colorScheme.surfaceContainerHigh
            },
        contentColor =
            if (selected) {
                MaterialTheme.colorScheme.onPrimaryContainer
            } else {
                MaterialTheme.colorScheme.onSurfaceVariant
            },
        border =
            BorderStroke(
                width = if (selected) 1.5.dp else 1.dp,
                color =
                    if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)
                    },
            ),
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge,
            fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 8.dp),
        )
    }
}

private fun filterAndSortFollowedReleases(
    releases: List<AlbumItem>,
    recentNewReleaseIds: Set<String>,
    timeFilter: FollowedTimeFilter,
    typeFilter: FollowedTypeFilter,
    sortOption: FollowedSortOption,
    selectedArtistKey: String?,
): List<AlbumItem> {
    val today = LocalDate.now()
    val currentYear = today.year
    val weekCutoffYear = today.minusWeeks(1).year
    val monthCutoffYear = today.minusMonths(1).year
    val threeMonthsCutoffYear = today.minusMonths(3).year

    val timeFiltered =
        when (timeFilter) {
            FollowedTimeFilter.All -> releases
            FollowedTimeFilter.Today ->
                releases.filter { album ->
                    val releaseYear = album.year
                    album.id in recentNewReleaseIds || (releaseYear != null && releaseYear >= currentYear)
                }
            FollowedTimeFilter.Week ->
                releases.filter { album ->
                    val releaseYear = album.year
                    album.id in recentNewReleaseIds || (releaseYear != null && releaseYear >= weekCutoffYear)
                }
            FollowedTimeFilter.Month ->
                releases.filter { album ->
                    val releaseYear = album.year
                    album.id in recentNewReleaseIds || (releaseYear != null && releaseYear >= monthCutoffYear)
                }
            FollowedTimeFilter.ThreeMonths ->
                releases.filter { album ->
                    val releaseYear = album.year
                    album.id in recentNewReleaseIds || (releaseYear != null && releaseYear >= threeMonthsCutoffYear)
                }
        }

    val typeFiltered =
        when (typeFilter) {
            FollowedTypeFilter.All -> timeFiltered
            FollowedTypeFilter.Albums -> timeFiltered.filter { it.releaseType == AlbumReleaseType.ALBUM }
            FollowedTypeFilter.Singles -> timeFiltered.filter { it.releaseType == AlbumReleaseType.SINGLE }
            FollowedTypeFilter.Ep -> timeFiltered.filter { it.releaseType == AlbumReleaseType.EP }
        }

    val artistFiltered =
        if (selectedArtistKey == null) {
            typeFiltered
        } else {
            typeFiltered.filter { album ->
                album.artists.orEmpty().any { (it.id ?: it.name.lowercase()) == selectedArtistKey }
            }
        }

    return when (sortOption) {
        FollowedSortOption.NewToOld -> artistFiltered.sortedByDescending { it.year ?: 0 }
        FollowedSortOption.OldToNew -> artistFiltered.sortedBy { it.year ?: Int.MAX_VALUE }
        FollowedSortOption.TitleAToZ -> artistFiltered.sortedBy { it.title.lowercase() }
    }
}



