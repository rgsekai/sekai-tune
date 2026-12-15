/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.radio

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.LocalPlayerConnection
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.playback.queues.ListQueue
import moe.rgsekai.sekaitune.radio.RadioFilterOption
import moe.rgsekai.sekaitune.radio.RadioSortOrder
import moe.rgsekai.sekaitune.radio.RadioStation
import moe.rgsekai.sekaitune.radio.rememberRadioPlaceholderPainter
import moe.rgsekai.sekaitune.radio.toDomain
import moe.rgsekai.sekaitune.viewmodels.RadioFilterType
import moe.rgsekai.sekaitune.viewmodels.RadioViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun RadioScreen(
    navController: NavController,
    viewModel: RadioViewModel = hiltViewModel(),
) {
    val query by viewModel.query.collectAsStateWithLifecycle()
    val selectedCountry by viewModel.selectedCountry.collectAsStateWithLifecycle()
    val selectedLanguage by viewModel.selectedLanguage.collectAsStateWithLifecycle()
    val selectedGenre by viewModel.selectedGenre.collectAsStateWithLifecycle()
    val selectedSort by viewModel.selectedSort.collectAsStateWithLifecycle()
    val stations by viewModel.stations.collectAsStateWithLifecycle()
    val isLoading by viewModel.isLoading.collectAsStateWithLifecycle()
    val isLoadingMore by viewModel.isLoadingMore.collectAsStateWithLifecycle()
    val hasMore by viewModel.hasMore.collectAsStateWithLifecycle()
    val errorMessage by viewModel.errorMessage.collectAsStateWithLifecycle()
    val favoriteUuids by viewModel.favoriteUuids.collectAsStateWithLifecycle()
    val favorites by viewModel.favorites.collectAsStateWithLifecycle()

    val filterOptions by viewModel.filterOptions.collectAsStateWithLifecycle()
    val isFilterOptionsLoading by viewModel.isFilterOptionsLoading.collectAsStateWithLifecycle()
    val filterOptionsError by viewModel.filterOptionsError.collectAsStateWithLifecycle()

    val playerConnection = LocalPlayerConnection.current
    val coroutineScope = rememberCoroutineScope()
    val listState = rememberLazyListState()

    var activeSheet by remember { mutableStateOf<RadioFilterType?>(null) }

    val isSearching = query.isNotBlank()
    val hasActiveFilter = selectedCountry != null ||
        selectedLanguage != null ||
        selectedGenre != null ||
        selectedSort != RadioSortOrder.POPULAR
    val isFilteredOrSearching = isSearching || hasActiveFilter

    val favoriteStations = remember(favorites) { favorites.map { it.toDomain() } }
    val displayStations = remember(stations, favoriteUuids, isFilteredOrSearching) {
        if (isFilteredOrSearching) stations else stations.filterNot { it.stationUuid in favoriteUuids }
    }

    val shouldLoadMore by remember {
        derivedStateOf {
            val layoutInfo = listState.layoutInfo
            val total = layoutInfo.totalItemsCount
            val lastVisible = layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            total > 0 && lastVisible >= total - 8
        }
    }

    LaunchedEffect(shouldLoadMore, hasMore, isLoading, isLoadingMore) {
        if (shouldLoadMore && hasMore && !isLoading && !isLoadingMore) {
            viewModel.loadMore()
        }
    }

    val playStation: (RadioStation) -> Unit = { station ->
        coroutineScope.launch {
            val mediaItem = viewModel.resolveAndBuildMediaItem(station)
            playerConnection?.playQueue(
                ListQueue(
                    title = station.name,
                    items = listOf(mediaItem),
                ),
            )
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.radio),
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
        contentWindowInsets = LocalPlayerAwareWindowInsets.current,
        containerColor = MaterialTheme.colorScheme.surface,
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(top = paddingValues.calculateTopPadding()),
        ) {
            OutlinedTextField(
                value = query,
                onValueChange = viewModel::onQueryChange,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                placeholder = { Text(stringResource(R.string.radio_search_stations)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    if (query.isNotEmpty()) {
                        IconButton(onClick = { viewModel.onQueryChange("") }) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.clear),
                            )
                        }
                    }
                },
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { viewModel.loadStations() }),
            )

            LazyColumn(
                state = listState,
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(bottom = paddingValues.calculateBottomPadding() + 16.dp),
            ) {
                if (!isSearching && favoriteStations.isNotEmpty()) {
                    item(key = "favorites_header") {
                        Text(
                            text = stringResource(R.string.radio_favorites),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                        )
                    }
                    items(
                        items = favoriteStations,
                        key = { "fav_${it.stationUuid}" },
                    ) { station ->
                        RadioStationRow(
                            station = station,
                            isFavorite = true,
                            onClick = { playStation(station) },
                            onToggleFavorite = { viewModel.toggleFavorite(station) },
                        )
                    }
                }

                item(key = "filter_bar") {
                    RadioFilterBar(
                        selectedCountry = selectedCountry?.name,
                        selectedLanguage = selectedLanguage,
                        selectedGenre = selectedGenre,
                        selectedSort = selectedSort,
                        hasActiveFilter = hasActiveFilter,
                        onOpenFilter = { type ->
                            activeSheet = type
                            viewModel.loadFilterOptions(type)
                        },
                        onClearFilters = viewModel::clearFilters,
                    )
                }

                item(key = "stations_header") {
                    Text(
                        text = if (isFilteredOrSearching) stringResource(R.string.radio_results) else stringResource(R.string.radio_top_stations),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
                    )
                }

                when {
                    isLoading && stations.isEmpty() -> {
                        item(key = "loading") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    }

                    errorMessage != null && stations.isEmpty() -> {
                        item(key = "error") {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(24.dp),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    text = errorMessage ?: stringResource(R.string.radio_failed_to_load),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.error,
                                )
                                Spacer(Modifier.size(12.dp))
                                Button(onClick = viewModel::loadStations) {
                                    Text(stringResource(R.string.retry))
                                }
                            }
                        }
                    }

                    displayStations.isEmpty() -> {
                        item(key = "empty") {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 48.dp),
                                contentAlignment = Alignment.Center,
                            ) {
                                Text(
                                    text = stringResource(R.string.radio_no_stations_found),
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }

                    else -> {
                        items(
                            items = displayStations,
                            key = { it.stationUuid },
                        ) { station ->
                            RadioStationRow(
                                station = station,
                                isFavorite = station.stationUuid in favoriteUuids,
                                onClick = { playStation(station) },
                                onToggleFavorite = { viewModel.toggleFavorite(station) },
                            )
                        }
                        if (isLoadingMore) {
                            item(key = "loading_more") {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 16.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    CircularProgressIndicator(modifier = Modifier.size(24.dp))
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    activeSheet?.let { sheetType ->
        RadioFilterSheet(
            type = sheetType,
            options = filterOptions,
            isLoading = isFilterOptionsLoading,
            errorMessage = filterOptionsError,
            selectedCountry = selectedCountry?.name,
            selectedLanguage = selectedLanguage,
            selectedGenre = selectedGenre,
            selectedSort = selectedSort,
            onRetry = { viewModel.loadFilterOptions(sheetType) },
            onSelectCountry = {
                viewModel.selectCountry(it)
                activeSheet = null
            },
            onSelectLanguage = {
                viewModel.selectLanguage(it.name)
                activeSheet = null
            },
            onSelectGenre = {
                viewModel.selectGenre(it.name)
                activeSheet = null
            },
            onSelectSort = {
                viewModel.selectSort(it)
                activeSheet = null
            },
            onDismiss = { activeSheet = null },
        )
    }
}

@Composable
private fun RadioFilterBar(
    selectedCountry: String?,
    selectedLanguage: String?,
    selectedGenre: String?,
    selectedSort: RadioSortOrder,
    hasActiveFilter: Boolean,
    onOpenFilter: (RadioFilterType) -> Unit,
    onClearFilters: () -> Unit,
) {
    LazyRow(
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        item(key = "chip_country") {
            FilterChip(
                selected = selectedCountry != null,
                onClick = { onOpenFilter(RadioFilterType.COUNTRY) },
                label = { Text(selectedCountry ?: stringResource(R.string.radio_filter_country)) },
            )
        }
        item(key = "chip_language") {
            FilterChip(
                selected = selectedLanguage != null,
                onClick = { onOpenFilter(RadioFilterType.LANGUAGE) },
                label = { Text(selectedLanguage ?: stringResource(R.string.language_label)) },
            )
        }
        item(key = "chip_genre") {
            FilterChip(
                selected = selectedGenre != null,
                onClick = { onOpenFilter(RadioFilterType.GENRE) },
                label = { Text(selectedGenre ?: stringResource(R.string.radio_filter_genre)) },
            )
        }
        item(key = "chip_sort") {
            val isCustomSort = selectedSort != RadioSortOrder.POPULAR
            FilterChip(
                selected = isCustomSort,
                onClick = { onOpenFilter(RadioFilterType.SORT) },
                label = { Text(if (isCustomSort) stringResource(selectedSort.labelRes) else stringResource(R.string.radio_filter_sort)) },
            )
        }
        if (hasActiveFilter) {
            item(key = "chip_clear") {
                FilterChip(
                    selected = false,
                    onClick = onClearFilters,
                    label = { Text(stringResource(R.string.clear)) },
                    colors = FilterChipDefaults.filterChipColors(
                        labelColor = MaterialTheme.colorScheme.error,
                    ),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun RadioFilterSheet(
    type: RadioFilterType,
    options: List<RadioFilterOption>,
    isLoading: Boolean,
    errorMessage: String?,
    selectedCountry: String?,
    selectedLanguage: String?,
    selectedGenre: String?,
    selectedSort: RadioSortOrder,
    onRetry: () -> Unit,
    onSelectCountry: (RadioFilterOption) -> Unit,
    onSelectLanguage: (RadioFilterOption) -> Unit,
    onSelectGenre: (RadioFilterOption) -> Unit,
    onSelectSort: (RadioSortOrder) -> Unit,
    onDismiss: () -> Unit,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var filterQuery by remember(type) { mutableStateOf("") }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(480.dp)
                .padding(horizontal = 16.dp),
        ) {
            Text(
                text = when (type) {
                    RadioFilterType.COUNTRY -> stringResource(R.string.radio_filter_country)
                    RadioFilterType.LANGUAGE -> stringResource(R.string.language_label)
                    RadioFilterType.GENRE -> stringResource(R.string.radio_filter_genre)
                    RadioFilterType.SORT -> stringResource(R.string.radio_filter_sort)
                },
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(bottom = 8.dp),
            )

            OutlinedTextField(
                value = filterQuery,
                onValueChange = { filterQuery = it },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                placeholder = { Text(stringResource(R.string.search)) },
                singleLine = true,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search),
                        contentDescription = null,
                    )
                },
            )

            if (type == RadioFilterType.SORT) {
                val sortLabels = RadioSortOrder.entries.associateWith { stringResource(it.labelRes) }
                val sortItems = remember(filterQuery, sortLabels) {
                    val q = filterQuery.trim()
                    if (q.isEmpty()) RadioSortOrder.entries else RadioSortOrder.entries.filter {
                        sortLabels.getValue(it).contains(q, ignoreCase = true)
                    }
                }
                LazyColumn(modifier = Modifier.fillMaxSize()) {
                    items(sortItems, key = { it.name }) { sort ->
                        val selected = sort == selectedSort
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onSelectSort(sort) }
                                .padding(vertical = 12.dp, horizontal = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = sortLabels.getValue(sort),
                                style = MaterialTheme.typography.bodyLarge,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f),
                            )
                        }
                    }
                }
            } else {
                when {
                    isLoading -> {
                        Box(
                            modifier = Modifier.fillMaxSize(),
                            contentAlignment = Alignment.Center,
                        ) {
                            CircularProgressIndicator()
                        }
                    }

                    errorMessage != null -> {
                        Column(
                            modifier = Modifier.fillMaxSize(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                        ) {
                            Text(
                                text = errorMessage,
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.error,
                            )
                            Spacer(Modifier.height(12.dp))
                            Button(onClick = onRetry) {
                                Text(stringResource(R.string.retry))
                            }
                        }
                    }

                    else -> {
                        val filtered = remember(options, filterQuery) {
                            val q = filterQuery.trim()
                            if (q.isEmpty()) options else options.filter {
                                it.name.contains(q, ignoreCase = true)
                            }
                        }
                        LazyColumn(modifier = Modifier.fillMaxSize()) {
                            items(filtered, key = { "${it.name}_${it.code.orEmpty()}" }) { option ->
                                val isSelected = when (type) {
                                    RadioFilterType.COUNTRY -> option.name == selectedCountry
                                    RadioFilterType.LANGUAGE -> option.name == selectedLanguage
                                    RadioFilterType.GENRE -> option.name == selectedGenre
                                    RadioFilterType.SORT -> false
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clickable {
                                            when (type) {
                                                RadioFilterType.COUNTRY -> onSelectCountry(option)
                                                RadioFilterType.LANGUAGE -> onSelectLanguage(option)
                                                RadioFilterType.GENRE -> onSelectGenre(option)
                                                RadioFilterType.SORT -> {}
                                            }
                                        }
                                        .padding(vertical = 12.dp, horizontal = 4.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                ) {
                                    Text(
                                        text = option.name,
                                        style = MaterialTheme.typography.bodyLarge,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (isSelected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.weight(1f),
                                    )
                                    Text(
                                        text = option.stationCount.toString(),
                                        style = MaterialTheme.typography.bodySmall,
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

@Composable
private fun RadioStationRow(
    station: RadioStation,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleFavorite: () -> Unit,
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        val placeholderPainter = rememberRadioPlaceholderPainter(station.name)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp)),
            contentAlignment = Alignment.Center,
        ) {
            AsyncImage(
                model = station.favicon?.takeIf { it.isNotBlank() },
                contentDescription = station.name,
                placeholder = placeholderPainter,
                error = placeholderPainter,
                fallback = placeholderPainter,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )
        }

        Spacer(Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = station.name,
                style = MaterialTheme.typography.bodyLarge,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
            val shortCountry = remember(station.country) {
                station.country
                    ?.trim()
                    ?.replaceFirst(Regex("^The\\s+", RegexOption.IGNORE_CASE), "")
                    ?.takeIf { it.isNotEmpty() }
            }
            if (shortCountry != null || station.bitrate > 0) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    if (shortCountry != null) {
                        Text(
                            text = shortCountry,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false),
                        )
                    }
                    if (station.bitrate > 0) {
                        Text(
                            text = if (shortCountry != null) {
                                stringResource(R.string.radio_bitrate_with_country, station.bitrate)
                            } else {
                                stringResource(R.string.radio_bitrate, station.bitrate)
                            },
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            softWrap = false,
                        )
                    }
                }
            }
        }

        IconButton(onClick = onToggleFavorite) {
            Icon(
                painter = painterResource(if (isFavorite) R.drawable.favorite else R.drawable.favorite_border),
                contentDescription = stringResource(if (isFavorite) R.string.radio_remove_favorite else R.string.radio_add_favorite),
                tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}
