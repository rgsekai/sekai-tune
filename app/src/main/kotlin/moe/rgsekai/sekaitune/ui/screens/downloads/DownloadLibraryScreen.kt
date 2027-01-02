/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package moe.rgsekai.sekaitune.ui.screens.downloads

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.calculateEndPadding
import androidx.compose.foundation.layout.calculateStartPadding
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearWavyProgressIndicator
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.LocalDownloadUtil
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.LocalPlayerConnection
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.download.DeviceAudioExporter
import moe.rgsekai.sekaitune.download.DeviceExportResult
import moe.rgsekai.sekaitune.download.DuplicateExportPolicy
import moe.rgsekai.sekaitune.downloads.DownloadEntryUiModel
import moe.rgsekai.sekaitune.downloads.DownloadMediaType
import moe.rgsekai.sekaitune.downloads.DownloadSectionUiModel
import moe.rgsekai.sekaitune.extensions.toMediaItem
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.playback.queues.ListQueue
import moe.rgsekai.sekaitune.ui.component.EmptyPlaceholder
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.ui.utils.formatFileSize
import moe.rgsekai.sekaitune.utils.makeTimeString
import moe.rgsekai.sekaitune.viewmodels.DownloadLibraryEvent
import moe.rgsekai.sekaitune.viewmodels.DownloadLibraryScreenState
import moe.rgsekai.sekaitune.viewmodels.DownloadLibraryTab
import moe.rgsekai.sekaitune.viewmodels.DownloadLibraryViewModel
import moe.rgsekai.sekaitune.viewmodels.DownloadRemovalConfirmation
import moe.rgsekai.sekaitune.viewmodels.DownloadStorageType

@Composable
fun DownloadLibraryScreen(
    navController: NavController,
    viewModel: DownloadLibraryViewModel = hiltViewModel(),
) {
    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val playerConnection = LocalPlayerConnection.current
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(viewModel, playerConnection) {
        viewModel.events.collect { event ->
            when (event) {
                is DownloadLibraryEvent.Message -> {
                    snackbarHostState.showSnackbar(navController.context.getString(event.messageRes))
                }

                is DownloadLibraryEvent.Navigate -> {
                    navController.navigate(event.route)
                }

                is DownloadLibraryEvent.PlaySong -> {
                    playerConnection?.playQueue(
                        ListQueue(
                            title = event.metadata.title,
                            items = event.queue.map { metadata -> metadata.toMediaItem() },
                            startIndex = event.startIndex,
                        ),
                    )
                }
            }
        }
    }

    DownloadLibraryScreenContent(
        state = state,
        snackbarHostState = snackbarHostState,
        onBack = navController::navigateUp,
        onBackToMain = navController::backToMain,
        onActivateSearch = viewModel::activateSearch,
        onCloseSearch = viewModel::closeSearch,
        onSubmitSearch = viewModel::submitSearch,
        onQueryChange = viewModel::updateQuery,
        onClearQuery = viewModel::clearQuery,
        onStorageSelected = viewModel::selectStorage,
        onTabSelected = viewModel::selectTab,
        onOpenEntry = viewModel::open,
        onPauseEntry = viewModel::pause,
        onResumeEntry = viewModel::resume,
        onRemoveEntry = viewModel::remove,
        onRequestRemoveEntry = viewModel::requestRemove,
        onPauseSection = viewModel::pause,
        onResumeSection = viewModel::resume,
        onRetryFailedSection = viewModel::retryFailed,
        onRemoveSection = viewModel::remove,
        onRequestRemoveSection = viewModel::requestRemove,
        onConfirmRemove = viewModel::confirmRemove,
        onDismissRemoveConfirmation = viewModel::dismissRemoveConfirmation,
    )
}

@Composable
private fun DownloadLibraryScreenContent(
    state: DownloadLibraryScreenState,
    snackbarHostState: SnackbarHostState,
    onBack: () -> Unit,
    onBackToMain: () -> Unit,
    onActivateSearch: () -> Unit,
    onCloseSearch: () -> Unit,
    onSubmitSearch: () -> Unit,
    onQueryChange: (String) -> Unit,
    onClearQuery: () -> Unit,
    onStorageSelected: (DownloadStorageType) -> Unit,
    onTabSelected: (DownloadLibraryTab) -> Unit,
    onOpenEntry: (DownloadEntryUiModel) -> Unit,
    onPauseEntry: (DownloadEntryUiModel) -> Unit,
    onResumeEntry: (DownloadEntryUiModel) -> Unit,
    onRemoveEntry: (DownloadEntryUiModel) -> Unit,
    onRequestRemoveEntry: (DownloadEntryUiModel) -> Unit,
    onPauseSection: (DownloadSectionUiModel) -> Unit,
    onResumeSection: (DownloadSectionUiModel) -> Unit,
    onRetryFailedSection: (DownloadSectionUiModel) -> Unit,
    onRemoveSection: (DownloadSectionUiModel) -> Unit,
    onRequestRemoveSection: (DownloadSectionUiModel) -> Unit,
    onConfirmRemove: () -> Unit,
    onDismissRemoveConfirmation: () -> Unit,
) {
    var pendingRetrySection by remember { mutableStateOf<DownloadSectionUiModel?>(null) }
    var isExporting by remember { mutableStateOf(false) }
    var exportProgress by remember { mutableStateOf(0 to 0) }
    var duplicatePromptData by remember { mutableStateOf<Pair<List<MediaMetadata>, Int>?>(null) }
    val selectedStorage = state.selectedStorage
    val selectedTab = state.selectedTab()
    val query = state.query()
    val isSearchActive = state.isSearchActive()
    val tabs = remember { DownloadLibraryTab.entries }
    val pagerState = rememberPagerState(initialPage = tabs.indexOf(selectedTab), pageCount = { tabs.size })
    val scope = rememberCoroutineScope()
    val context = LocalContext.current
    val downloadUtil = LocalDownloadUtil.current
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    suspend fun runBatchExport(
        songs: List<MediaMetadata>,
        policy: DuplicateExportPolicy,
    ) {
        if (songs.isEmpty()) return
        isExporting = true
        exportProgress = 0 to songs.size
        var exportedCount = 0
        var skippedCount = 0
        withContext(Dispatchers.IO) {
            songs.forEachIndexed { index, song ->
                withContext(Dispatchers.Main) {
                    exportProgress = (index + 1) to songs.size
                }
                val artistName = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
                val result =
                    DeviceAudioExporter.exportFromDownloadCache(
                        context = context,
                        downloadCache = downloadUtil.downloadCache,
                        songId = song.id,
                        songTitle = song.title,
                        songArtist = artistName,
                        thumbnailUrl = song.thumbnailUrl,
                        duplicatePolicy = policy,
                    )
                when (result) {
                    DeviceExportResult.Success -> exportedCount++
                    DeviceExportResult.Skipped -> skippedCount++
                    else -> Unit
                }
            }
        }
        isExporting = false
        val summary =
            if (skippedCount > 0) {
                context.getString(R.string.download_export_result_summary_with_skipped, exportedCount, skippedCount)
            } else {
                context.getString(R.string.download_export_result_summary, exportedCount)
            }
        snackbarHostState.showSnackbar(summary)
    }

    fun startExportFlow() {
        if (isExporting) return
        val downloadedSections = (state as? DownloadLibraryScreenState.Success)?.library?.downloadedSections.orEmpty()
        val songs = collectDownloadedSongs(downloadedSections)
        if (songs.isEmpty()) return
        scope.launch {
            val existingCount =
                withContext(Dispatchers.IO) {
                    songs.count { song ->
                        val artistName = song.artists.joinToString(", ") { it.name }.ifBlank { "Unknown Artist" }
                        DeviceAudioExporter.isExportedToDevice(context, song.title, artistName)
                    }
                }
            if (existingCount > 0) {
                duplicatePromptData = songs to existingCount
            } else {
                runBatchExport(songs, DuplicateExportPolicy.OVERWRITE)
            }
        }
    }

    BackHandler(enabled = isSearchActive, onBack = onCloseSearch)

    LaunchedEffect(selectedTab) {
        val targetPage = tabs.indexOf(selectedTab)
        if (pagerState.currentPage != targetPage) pagerState.animateScrollToPage(targetPage)
    }
    LaunchedEffect(pagerState) {
        snapshotFlow { pagerState.currentPage }
            .distinctUntilChanged()
            .collect { page -> onTabSelected(tabs[page]) }
    }

    Scaffold(
        modifier = Modifier.fillMaxSize().nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        topBar = {
            AnimatedContent(
                targetState = isSearchActive,
                transitionSpec = {
                    fadeIn(spring(stiffness = Spring.StiffnessMediumLow)) togetherWith
                        fadeOut(spring(stiffness = Spring.StiffnessMediumLow))
                },
                label = "downloadLibraryTopBar",
            ) { searching ->
                if (searching) {
                    SearchBar(
                        inputField = {
                            SearchBarDefaults.InputField(
                                query = query,
                                onQueryChange = onQueryChange,
                                onSearch = { onSubmitSearch() },
                                expanded = false,
                                onExpandedChange = {},
                                placeholder = { Text(stringResource(R.string.search_downloads)) },
                                leadingIcon = {
                                    IconButton(onClick = onCloseSearch) {
                                        Icon(
                                            painter = painterResource(R.drawable.arrow_back),
                                            contentDescription = stringResource(R.string.back_button_desc),
                                        )
                                    }
                                },
                                trailingIcon =
                                    if (query.isNotEmpty()) {
                                        {
                                            IconButton(onClick = onClearQuery) {
                                                Icon(
                                                    painter = painterResource(R.drawable.close),
                                                    contentDescription = stringResource(R.string.close),
                                                )
                                            }
                                        }
                                    } else {
                                        null
                                    },
                            )
                        },
                        expanded = false,
                        onExpandedChange = {},
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                        content = {},
                    )
                } else {
                    val downloadedCount =
                        (state as? DownloadLibraryScreenState.Success)
                            ?.library
                            ?.downloadedSections
                            ?.sumOf { it.entries.size }
                            ?: 0
                    val progressCount =
                        (state as? DownloadLibraryScreenState.Success)
                            ?.library
                            ?.progressSections
                            ?.sumOf { it.entries.size }
                            ?: 0

                    Column {
                        TopAppBar(
                            title = {
                                Text(
                                    text = stringResource(R.string.offline_shortcut),
                                    fontWeight = FontWeight.Bold,
                                )
                            },
                            navigationIcon = {
                                IconButton(
                                    onClick = onBack,
                                    modifier = Modifier.combinedClickable(
                                        onClick = onBack,
                                        onLongClick = onBackToMain,
                                    ),
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.arrow_back),
                                        contentDescription = stringResource(R.string.back_button_desc),
                                    )
                                }
                            },
                            actions = {
                                IconButton(onClick = onActivateSearch) {
                                    Icon(
                                        painter = painterResource(R.drawable.search),
                                        contentDescription = stringResource(R.string.search),
                                    )
                                }
                            },
                            colors =
                                TopAppBarDefaults.topAppBarColors(
                                    containerColor = MaterialTheme.colorScheme.surface,
                                    scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                                ),
                            scrollBehavior = scrollBehavior,
                        )
                        DownloadBentoManagementCard(
                            selectedStorage = selectedStorage,
                            onStorageSelected = onStorageSelected,
                            tabs = tabs,
                            selectedTabIndex = pagerState.currentPage,
                            downloadedCount = downloadedCount,
                            progressCount = progressCount,
                            isExporting = isExporting,
                            exportProgress = exportProgress,
                            onExportClick = ::startExportFlow,
                            onSelectTab = { index ->
                                scope.launch {
                                    pagerState.animateScrollToPage(index)
                                }
                            },
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                }
            }
        },
        snackbarHost = { SnackbarHost(snackbarHostState) },
    ) { innerPadding ->
        when (state) {
            is DownloadLibraryScreenState.Loading -> {
                DownloadPager(
                    pagerState = pagerState,
                    selectedStorage = selectedStorage,
                    query = query,
                    downloadedSections = emptyList(),
                    progressSections = emptyList(),
                    contentPadding = innerPadding,
                    onOpenEntry = onOpenEntry,
                    onPauseEntry = onPauseEntry,
                    onResumeEntry = onResumeEntry,
                    onRemoveEntry = onRemoveEntry,
                    onRequestRemoveEntry = onRequestRemoveEntry,
                    onPauseSection = onPauseSection,
                    onResumeSection = onResumeSection,
                    onRequestRetryFailedSection = { pendingRetrySection = it },
                    onRemoveSection = onRemoveSection,
                    onRequestRemoveSection = onRequestRemoveSection,
                )
            }

            is DownloadLibraryScreenState.Error -> {
                EmptyPlaceholder(
                    icon = R.drawable.error,
                    text = stringResource(state.messageRes),
                    modifier = Modifier.padding(innerPadding),
                )
            }

            is DownloadLibraryScreenState.Empty -> {
                DownloadPager(
                    pagerState = pagerState,
                    selectedStorage = selectedStorage,
                    query = query,
                    downloadedSections = emptyList(),
                    progressSections = emptyList(),
                    contentPadding = innerPadding,
                    onOpenEntry = onOpenEntry,
                    onPauseEntry = onPauseEntry,
                    onResumeEntry = onResumeEntry,
                    onRemoveEntry = onRemoveEntry,
                    onRequestRemoveEntry = onRequestRemoveEntry,
                    onPauseSection = onPauseSection,
                    onResumeSection = onResumeSection,
                    onRequestRetryFailedSection = { pendingRetrySection = it },
                    onRemoveSection = onRemoveSection,
                    onRequestRemoveSection = onRequestRemoveSection,
                )
            }

            is DownloadLibraryScreenState.Success -> {
                DownloadPager(
                    pagerState = pagerState,
                    selectedStorage = selectedStorage,
                    query = query,
                    downloadedSections = state.library.downloadedSections,
                    progressSections = state.library.progressSections,
                    contentPadding = innerPadding,
                    onOpenEntry = onOpenEntry,
                    onPauseEntry = onPauseEntry,
                    onResumeEntry = onResumeEntry,
                    onRemoveEntry = onRemoveEntry,
                    onRequestRemoveEntry = onRequestRemoveEntry,
                    onPauseSection = onPauseSection,
                    onResumeSection = onResumeSection,
                    onRequestRetryFailedSection = { pendingRetrySection = it },
                    onRemoveSection = onRemoveSection,
                    onRequestRemoveSection = onRequestRemoveSection,
                )
            }
        }
    }

    val pendingRemoval = state.pendingRemoval
    if (pendingRemoval != null) {
        moe.rgsekai.sekaitune.ui.component.DefaultDialog(
            onDismiss = onDismissRemoveConfirmation,
            title = { Text(stringResource(R.string.remove_download)) },
            buttons = {
                TextButton(onClick = onDismissRemoveConfirmation) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(onClick = onConfirmRemove) {
                    Text(stringResource(R.string.delete))
                }
            },
        ) {
            Text(stringResource(pendingRemoval.confirmationMessageRes()))
        }
    }

    val retrySection = pendingRetrySection
    if (retrySection != null) {
        moe.rgsekai.sekaitune.ui.component.DefaultDialog(
            onDismiss = { pendingRetrySection = null },
            title = { Text(stringResource(R.string.download_retry_failed_title)) },
            buttons = {
                TextButton(onClick = { pendingRetrySection = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = {
                        onRetryFailedSection(retrySection)
                        pendingRetrySection = null
                    },
                ) {
                    Text(stringResource(R.string.retry))
                }
            },
        ) {
            val count = retrySection.failedCount
            Text(pluralStringResource(R.plurals.download_retry_failed_message, count, count))
        }
    }

    val promptData = duplicatePromptData
    if (promptData != null) {
        val (songsToExport, existingCount) = promptData
        moe.rgsekai.sekaitune.ui.component.DefaultDialog(
            onDismiss = { duplicatePromptData = null },
            title = { Text(stringResource(R.string.download_export_duplicates_title)) },
            buttons = {
                TextButton(onClick = { duplicatePromptData = null }) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        ) {
            Text(
                stringResource(
                    R.string.download_export_duplicates_message,
                    existingCount,
                    songsToExport.size,
                ),
            )
            Spacer(modifier = Modifier.height(12.dp))
            Column(modifier = Modifier.fillMaxWidth()) {
                TextButton(
                    onClick = {
                        duplicatePromptData = null
                        scope.launch { runBatchExport(songsToExport, DuplicateExportPolicy.KEEP_BOTH) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.download_export_duplicate_keep_both))
                }
                TextButton(
                    onClick = {
                        duplicatePromptData = null
                        scope.launch { runBatchExport(songsToExport, DuplicateExportPolicy.SKIP) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.download_export_duplicate_skip))
                }
                TextButton(
                    onClick = {
                        duplicatePromptData = null
                        scope.launch { runBatchExport(songsToExport, DuplicateExportPolicy.OVERWRITE) }
                    },
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Text(stringResource(R.string.download_export_duplicate_overwrite))
                }
            }
        }
    }
}

private fun collectDownloadedSongs(sections: List<DownloadSectionUiModel>): List<MediaMetadata> {
    val seen = LinkedHashMap<String, MediaMetadata>()
    fun visit(entry: DownloadEntryUiModel) {
        entry.playbackMetadata?.let { meta ->
            if (!seen.containsKey(meta.id)) {
                seen[meta.id] = meta
            }
        }
        entry.children.forEach(::visit)
    }
    sections.forEach { section -> section.entries.forEach(::visit) }
    return seen.values.toList()
}

@Composable
private fun DownloadBentoManagementCard(
    selectedStorage: DownloadStorageType,
    onStorageSelected: (DownloadStorageType) -> Unit,
    tabs: List<DownloadLibraryTab>,
    selectedTabIndex: Int,
    downloadedCount: Int,
    progressCount: Int,
    isExporting: Boolean,
    exportProgress: Pair<Int, Int>,
    onExportClick: () -> Unit,
    onSelectTab: (Int) -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val darkInk = Color(0xFF111315)

    Surface(
        shape = RoundedCornerShape(24.dp),
        color = Color(0xFFD5F2E1),
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(10.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(12.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .height(IntrinsicSize.Max),
            ) {
                tabs.forEachIndexed { index, tab ->
                    val selected = selectedTabIndex == index
                    val isDownloaded = tab == DownloadLibraryTab.DOWNLOADED
                    val count = if (isDownloaded) downloadedCount else progressCount
                    Surface(
                        onClick = {
                            if (!selected) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onSelectTab(index)
                            }
                        },
                        shape = RoundedCornerShape(18.dp),
                        color = if (selected) darkInk else darkInk.copy(alpha = 0.08f),
                        contentColor = if (selected) Color.White else darkInk,
                        modifier =
                            Modifier
                                .weight(1f)
                                .fillMaxHeight(),
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier =
                                Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 12.dp, vertical = 10.dp),
                        ) {
                            Icon(
                                painter =
                                    painterResource(
                                        if (isDownloaded) R.drawable.offline else R.drawable.download,
                                    ),
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text =
                                    stringResource(
                                        if (isDownloaded) R.string.filter_downloaded else R.string.download_in_progress,
                                    ),
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.weight(1f),
                            )
                            Text(
                                text = count.toString(),
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                            )
                        }
                    }
                }
            }
            if (downloadedCount > 0) {
                Surface(
                    onClick = {
                        if (!isExporting) {
                            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onExportClick()
                        }
                    },
                    shape = RoundedCornerShape(18.dp),
                    color = darkInk.copy(alpha = 0.08f),
                    contentColor = darkInk,
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.Center,
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 12.dp, vertical = 10.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.download),
                            contentDescription = null,
                            modifier = Modifier.size(18.dp),
                        )
                        Spacer(modifier = Modifier.size(8.dp))
                        Text(
                            text =
                                if (isExporting) {
                                    stringResource(
                                        R.string.download_exporting_progress,
                                        exportProgress.first,
                                        exportProgress.second,
                                    )
                                } else {
                                    stringResource(R.string.download_export_to_device)
                                },
                            style = MaterialTheme.typography.labelLarge,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun DownloadPager(
    pagerState: PagerState,
    selectedStorage: DownloadStorageType,
    query: String,
    downloadedSections: List<DownloadSectionUiModel>,
    progressSections: List<DownloadSectionUiModel>,
    contentPadding: PaddingValues,
    onOpenEntry: (DownloadEntryUiModel) -> Unit,
    onPauseEntry: (DownloadEntryUiModel) -> Unit,
    onResumeEntry: (DownloadEntryUiModel) -> Unit,
    onRemoveEntry: (DownloadEntryUiModel) -> Unit,
    onRequestRemoveEntry: (DownloadEntryUiModel) -> Unit,
    onPauseSection: (DownloadSectionUiModel) -> Unit,
    onResumeSection: (DownloadSectionUiModel) -> Unit,
    onRequestRetryFailedSection: (DownloadSectionUiModel) -> Unit,
    onRemoveSection: (DownloadSectionUiModel) -> Unit,
    onRequestRemoveSection: (DownloadSectionUiModel) -> Unit,
) {
    HorizontalPager(
        state = pagerState,
        modifier = Modifier.fillMaxSize(),
        verticalAlignment = Alignment.Top,
    ) { page ->
        val inProgress = page == DownloadLibraryTab.PROGRESS.ordinal
        DownloadSections(
            sections = if (inProgress) progressSections else downloadedSections,
            selectedStorage = selectedStorage,
            inProgress = inProgress,
            query = query,
            contentPadding = contentPadding,
            onOpenEntry = onOpenEntry,
            onPauseEntry = onPauseEntry,
            onResumeEntry = onResumeEntry,
            onRemoveEntry = onRemoveEntry,
            onRequestRemoveEntry = onRequestRemoveEntry,
            onPauseSection = onPauseSection,
            onResumeSection = onResumeSection,
            onRequestRetryFailedSection = onRequestRetryFailedSection,
            onRemoveSection = onRemoveSection,
            onRequestRemoveSection = onRequestRemoveSection,
        )
    }
}

@Composable
private fun DownloadSections(
    sections: List<DownloadSectionUiModel>,
    selectedStorage: DownloadStorageType,
    inProgress: Boolean,
    query: String,
    contentPadding: PaddingValues,
    onOpenEntry: (DownloadEntryUiModel) -> Unit,
    onPauseEntry: (DownloadEntryUiModel) -> Unit,
    onResumeEntry: (DownloadEntryUiModel) -> Unit,
    onRemoveEntry: (DownloadEntryUiModel) -> Unit,
    onRequestRemoveEntry: (DownloadEntryUiModel) -> Unit,
    onPauseSection: (DownloadSectionUiModel) -> Unit,
    onResumeSection: (DownloadSectionUiModel) -> Unit,
    onRequestRetryFailedSection: (DownloadSectionUiModel) -> Unit,
    onRemoveSection: (DownloadSectionUiModel) -> Unit,
    onRequestRemoveSection: (DownloadSectionUiModel) -> Unit,
) {
    var expandedItemIds by remember { mutableStateOf(emptySet<String>()) }
    if (sections.isEmpty()) {
        EmptyPlaceholder(
            icon =
                if (query.isNotBlank()) {
                    R.drawable.search
                } else if (inProgress) {
                    R.drawable.download
                } else {
                    R.drawable.offline
                },
            text =
                stringResource(
                    if (query.isNotBlank()) {
                        R.string.no_matching_downloads
                    } else if (inProgress) {
                        R.string.no_downloads_in_progress
                    } else {
                        R.string.no_downloads
                    },
                ),
            modifier = Modifier.padding(contentPadding),
        )
        return
    }

    val layoutDirection = LocalLayoutDirection.current
    val playerPadding = LocalPlayerAwareWindowInsets.current.asPaddingValues()
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        horizontalAlignment = Alignment.CenterHorizontally,
        contentPadding =
            PaddingValues(
                start = contentPadding.calculateStartPadding(layoutDirection) + 16.dp,
                top = contentPadding.calculateTopPadding() + 16.dp,
                end = contentPadding.calculateEndPadding(layoutDirection) + 16.dp,
                bottom = playerPadding.calculateBottomPadding() + 24.dp,
            ),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        sections.forEach { section ->
            item(
                key = "header:${section.mediaType}",
                contentType = CONTENT_TYPE_SECTION_HEADER,
            ) {
                val pauseAction = remember(section, onPauseSection) { { onPauseSection(section) } }
                val resumeAction = remember(section, onResumeSection) { { onResumeSection(section) } }
                val retryFailedAction = remember(section, onRequestRetryFailedSection) { { onRequestRetryFailedSection(section) } }
                val removeAction = remember(section, onRequestRemoveSection) { { onRequestRemoveSection(section) } }
                DownloadSectionHeader(
                    section = section,
                    selectedStorage = selectedStorage,
                    inProgress = inProgress,
                    onPause = pauseAction,
                    onResume = resumeAction,
                    onRetryFailed = retryFailedAction,
                    onRemove = removeAction,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
            section.entries.forEach { entry ->
                item(
                    key = entry.id,
                    contentType = CONTENT_TYPE_DOWNLOAD_ENTRY,
                ) {
                    val isExpanded = expandedItemIds.contains(entry.id)
                    val openAction = remember(entry, onOpenEntry) { { onOpenEntry(entry) } }
                    val pauseAction = remember(entry, onPauseEntry) { { onPauseEntry(entry) } }
                    val resumeAction = remember(entry, onResumeEntry) { { onResumeEntry(entry) } }
                    val removeAction = remember(entry, onRequestRemoveEntry) { { onRequestRemoveEntry(entry) } }
                    val toggleExpandAction =
                        remember(entry.id) {
                            {
                                expandedItemIds =
                                    if (expandedItemIds.contains(entry.id)) {
                                        expandedItemIds - entry.id
                                    } else {
                                        expandedItemIds + entry.id
                                    }
                            }
                        }

                    DownloadEntry(
                        entry = entry,
                        selectedStorage = selectedStorage,
                        inProgress = inProgress,
                        onOpen = openAction,
                        onPause = pauseAction,
                        onResume = resumeAction,
                        onRemove = removeAction,
                        modifier = Modifier.fillMaxWidth(),
                        isExpanded = isExpanded,
                        onExpandToggle = toggleExpandAction,
                        onRemoveChild = onRequestRemoveEntry,
                    )
                }
            }
        }
    }
}

@Composable
private fun DownloadSectionHeader(
    section: DownloadSectionUiModel,
    selectedStorage: DownloadStorageType,
    inProgress: Boolean,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRetryFailed: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = stringResource(section.mediaType.titleRes()),
                    style = MaterialTheme.typography.titleLarge,
                    fontWeight = FontWeight.SemiBold,
                )
            },
            supportingContent = {
                Text(
                    text =
                        if (inProgress) {
                            stringResource(
                                R.string.download_progress_summary,
                                section.percent,
                                formatFileSize(section.speedBytesPerSecond),
                            )
                        } else {
                            section.countText()
                        },
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            leadingContent = {
                Surface(
                    modifier = Modifier.size(52.dp),
                    shape = MaterialTheme.shapes.medium,
                    color = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.primary,
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            painter = painterResource(section.mediaType.iconRes()),
                            contentDescription = null,
                            modifier = Modifier.size(26.dp),
                        )
                    }
                }
            },
            trailingContent = {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    if (inProgress && selectedStorage == DownloadStorageType.DEVICE && section.hasFailed) {
                        PrimaryFilledIconButton(
                            icon = R.drawable.sync,
                            contentDescription = stringResource(R.string.retry),
                            onClick = onRetryFailed,
                        )
                    }
                    if (inProgress) {
                        PrimaryFilledIconButton(
                            icon = if (section.paused) R.drawable.play else R.drawable.pause,
                            contentDescription =
                                stringResource(
                                    if (section.paused) R.string.resume_download else R.string.pause_download,
                                ),
                            onClick = if (section.paused) onResume else onPause,
                        )
                    }
                    PrimaryFilledIconButton(
                        icon = if (inProgress) R.drawable.close else R.drawable.delete,
                        contentDescription =
                            stringResource(if (inProgress) R.string.cancel_download else R.string.remove_download),
                        onClick = onRemove,
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainer),
        )
    }
}

@Composable
private fun DownloadEntry(
    entry: DownloadEntryUiModel,
    selectedStorage: DownloadStorageType,
    inProgress: Boolean,
    onOpen: () -> Unit,
    onPause: () -> Unit,
    onResume: () -> Unit,
    onRemove: () -> Unit,
    modifier: Modifier = Modifier,
    isExpanded: Boolean = false,
    onExpandToggle: () -> Unit = {},
    onRemoveChild: (DownloadEntryUiModel) -> Unit = {},
) {
    Card(
        onClick = if (inProgress || entry.children.isEmpty()) onOpen else onExpandToggle,
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
    ) {
        ListItem(
            headlineContent = {
                Text(
                    text = entry.title,
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            },
            supportingContent = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    entry.supportingText?.let { supportingText ->
                        Text(
                            text = supportingText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                    if (inProgress) {
                        if (entry.failed) {
                            Text(
                                text = stringResource(R.string.download_failed_state),
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(
                                text = stringResource(R.string.download_progress_percent, entry.percent),
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (selectedStorage == DownloadStorageType.IN_APP) {
                                Text(
                                    text = stringResource(R.string.download_speed, formatFileSize(entry.speedBytesPerSecond)),
                                    style = MaterialTheme.typography.labelMedium,
                                )
                            }
                        }
                        LinearWavyProgressIndicator(
                            progress = { entry.progress },
                            modifier = Modifier.fillMaxWidth(),
                            amplitude = { if (entry.paused) 0f else 1f },
                        )
                    } else if (entry.destinationRoute != null || entry.totalCount > 1) {
                        Text(
                            text = pluralStringResource(R.plurals.n_song, entry.totalCount, entry.totalCount),
                            style = MaterialTheme.typography.bodySmall,
                        )
                    }
                }
            },
            leadingContent = {
                AsyncImage(
                    model = entry.thumbnailUrl,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    placeholder = painterResource(entry.placeholderIcon()),
                    error = painterResource(entry.placeholderIcon()),
                    modifier = Modifier.size(64.dp).clip(MaterialTheme.shapes.medium),
                )
            },
            trailingContent = {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (!inProgress) {
                        if (entry.children.isNotEmpty()) {
                            IconButton(onClick = onExpandToggle) {
                                Icon(
                                    painter = painterResource(
                                        if (isExpanded) R.drawable.expand_less else R.drawable.expand_more,
                                    ),
                                    contentDescription = null,
                                )
                            }
                        }
                        entry.durationSeconds?.let { durationSeconds ->
                            Surface(
                                shape = MaterialTheme.shapes.extraLarge,
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            ) {
                                Text(
                                    text = makeTimeString(durationSeconds * 1_000L),
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                )
                            }
                        }
                    } else {
                        if (entry.failed) {
                            PrimaryFilledIconButton(
                                icon = R.drawable.sync,
                                contentDescription = stringResource(R.string.retry),
                                onClick = onResume,
                            )
                        } else {
                            PrimaryFilledIconButton(
                                icon = if (entry.paused) R.drawable.play else R.drawable.pause,
                                contentDescription =
                                    stringResource(
                                        if (entry.paused) R.string.resume_download else R.string.pause_download,
                                    ),
                                onClick = if (entry.paused) onResume else onPause,
                            )
                        }
                    }
                    PrimaryFilledIconButton(
                        icon = if (inProgress) R.drawable.close else R.drawable.delete,
                        contentDescription =
                            stringResource(if (inProgress) R.string.cancel_download else R.string.remove_download),
                        onClick = onRemove,
                    )
                }
            },
            colors = ListItemDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerLow),
        )
        if (isExpanded && entry.children.isNotEmpty()) {
            HorizontalDivider(
                modifier = Modifier.padding(horizontal = 16.dp),
                color = MaterialTheme.colorScheme.outlineVariant,
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 8.dp, vertical = 8.dp),
            ) {
                entry.children.forEach { child ->
                    ListItem(
                        headlineContent = {
                            Text(
                                text = child.title,
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        },
                        supportingContent = child.supportingText?.let { supportingText ->
                            {
                                Text(
                                    text = supportingText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                        },
                        leadingContent = {
                            AsyncImage(
                                model = child.thumbnailUrl,
                                contentDescription = null,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.size(48.dp).clip(MaterialTheme.shapes.small),
                            )
                        },
                        trailingContent = {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                child.durationSeconds?.let { durationSeconds ->
                                    Text(
                                        text = makeTimeString(durationSeconds * 1_000L),
                                        style = MaterialTheme.typography.labelMedium,
                                        modifier = Modifier.padding(end = 8.dp),
                                    )
                                }
                                PrimaryFilledIconButton(
                                    icon = R.drawable.delete,
                                    contentDescription = stringResource(R.string.remove_download),
                                    onClick = { onRemoveChild(child) },
                                )
                            }
                        },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryFilledIconButton(
    icon: Int,
    contentDescription: String,
    onClick: () -> Unit,
) {
    FilledIconButton(
        onClick = onClick,
        shapes = IconButtonDefaults.shapes(),
        colors =
            IconButtonDefaults.filledIconButtonColors(
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
            ),
    ) {
        Icon(
            painter = painterResource(icon),
            contentDescription = contentDescription,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DownloadSectionUiModel.countText(): String =
    when (mediaType) {
        DownloadMediaType.PLAYLIST -> pluralStringResource(R.plurals.n_playlist, entries.size, entries.size)
        DownloadMediaType.ALBUM -> pluralStringResource(R.plurals.n_album, entries.size, entries.size)
        DownloadMediaType.SONG -> pluralStringResource(R.plurals.n_song, entries.size, entries.size)
    }

private fun DownloadMediaType.titleRes(): Int =
    when (this) {
        DownloadMediaType.PLAYLIST -> R.string.playlists
        DownloadMediaType.ALBUM -> R.string.albums
        DownloadMediaType.SONG -> R.string.songs
    }

private fun DownloadMediaType.iconRes(): Int =
    when (this) {
        DownloadMediaType.PLAYLIST -> R.drawable.queue_music
        DownloadMediaType.ALBUM -> R.drawable.album
        DownloadMediaType.SONG -> R.drawable.music_note
    }

private fun DownloadEntryUiModel.placeholderIcon(): Int =
    when {
        destinationRoute?.startsWith("album/") == true -> R.drawable.album
        destinationRoute != null -> R.drawable.queue_music
        else -> R.drawable.music_note
    }

private fun DownloadLibraryScreenState.selectedTab(): DownloadLibraryTab =
    when (this) {
        is DownloadLibraryScreenState.Loading -> selectedTab
        is DownloadLibraryScreenState.Success -> selectedTab
        is DownloadLibraryScreenState.Empty -> selectedTab
        is DownloadLibraryScreenState.Error -> selectedTab
    }

private fun DownloadLibraryScreenState.query(): String =
    when (this) {
        is DownloadLibraryScreenState.Loading -> query
        is DownloadLibraryScreenState.Success -> query
        is DownloadLibraryScreenState.Empty -> query
        is DownloadLibraryScreenState.Error -> query
    }

private fun DownloadLibraryScreenState.isSearchActive(): Boolean =
    when (this) {
        is DownloadLibraryScreenState.Loading -> isSearchActive
        is DownloadLibraryScreenState.Success -> isSearchActive
        is DownloadLibraryScreenState.Empty -> isSearchActive
        is DownloadLibraryScreenState.Error -> isSearchActive
    }

private fun DownloadRemovalConfirmation.confirmationMessageRes(): Int =
    when (this) {
        is DownloadRemovalConfirmation.Entry -> R.string.remove_download_confirm
        is DownloadRemovalConfirmation.Section -> R.string.remove_download_section_confirm
    }

private const val CONTENT_TYPE_SECTION_HEADER = "download_section_header"
private const val CONTENT_TYPE_DOWNLOAD_ENTRY = "download_entry"
private const val CONTENT_TYPE_SECTION_SPACER = "download_section_spacer"

@Composable
fun UploadProgressView(
    viewModel: moe.rgsekai.sekaitune.viewmodels.AutoPlaylistViewModel,
    modifier: Modifier = Modifier,
) {
    val uploadProgress by viewModel.uploadProgress.collectAsStateWithLifecycle()

    if (uploadProgress.isEmpty()) {
        EmptyPlaceholder(
            icon = R.drawable.cloud_upload,
            text = stringResource(R.string.no_uploads),
            modifier = modifier,
        )
    } else {
        LazyColumn(
            modifier = modifier.fillMaxSize(),
        ) {
            items(
                items = uploadProgress,
                key = { it.uri.toString() },
            ) { item ->
                ListItem(
                    headlineContent = { Text(item.filename) },
                    supportingContent = {
                        Text(
                            when (item.state) {
                                moe.rgsekai.sekaitune.viewmodels.UploadState.Queued -> "Queued"
                                moe.rgsekai.sekaitune.viewmodels.UploadState.Uploading -> "Uploading ${(item.progress * 100).toInt()}%"
                                moe.rgsekai.sekaitune.viewmodels.UploadState.Paused -> "Paused"
                                moe.rgsekai.sekaitune.viewmodels.UploadState.Success -> "Uploaded"
                                moe.rgsekai.sekaitune.viewmodels.UploadState.Failed -> item.errorMessage ?: "Failed"
                            },
                        )
                    },
                    leadingContent = {
                        Icon(
                            painter = painterResource(R.drawable.cloud_upload),
                            contentDescription = null,
                        )
                    },
                )
            }
        }
    }
}

