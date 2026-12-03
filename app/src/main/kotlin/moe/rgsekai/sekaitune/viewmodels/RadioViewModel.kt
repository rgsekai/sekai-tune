/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.viewmodels

import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.db.entities.RadioStationEntity
import moe.rgsekai.sekaitune.extensions.toMediaItem
import moe.rgsekai.sekaitune.radio.RadioBrowserApi
import moe.rgsekai.sekaitune.radio.RadioFilterOption
import moe.rgsekai.sekaitune.radio.RadioSortOrder
import moe.rgsekai.sekaitune.radio.RadioStation
import javax.inject.Inject

enum class RadioFilterType {
    COUNTRY,
    LANGUAGE,
    GENRE,
    SORT,
}

@HiltViewModel
class RadioViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val api: RadioBrowserApi,
    private val database: MusicDatabase,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _selectedCountry = MutableStateFlow<RadioFilterOption?>(null)
    val selectedCountry: StateFlow<RadioFilterOption?> = _selectedCountry.asStateFlow()

    private val _selectedLanguage = MutableStateFlow<String?>(null)
    val selectedLanguage: StateFlow<String?> = _selectedLanguage.asStateFlow()

    private val _selectedGenre = MutableStateFlow<String?>(null)
    val selectedGenre: StateFlow<String?> = _selectedGenre.asStateFlow()

    private val _selectedSort = MutableStateFlow(RadioSortOrder.POPULAR)
    val selectedSort: StateFlow<RadioSortOrder> = _selectedSort.asStateFlow()

    private val _stations = MutableStateFlow<List<RadioStation>>(emptyList())
    val stations: StateFlow<List<RadioStation>> = _stations.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingMore = MutableStateFlow(false)
    val isLoadingMore: StateFlow<Boolean> = _isLoadingMore.asStateFlow()

    private val _hasMore = MutableStateFlow(true)
    val hasMore: StateFlow<Boolean> = _hasMore.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    private val _filterOptions = MutableStateFlow<List<RadioFilterOption>>(emptyList())
    val filterOptions: StateFlow<List<RadioFilterOption>> = _filterOptions.asStateFlow()

    private val _isFilterOptionsLoading = MutableStateFlow(false)
    val isFilterOptionsLoading: StateFlow<Boolean> = _isFilterOptionsLoading.asStateFlow()

    private val _filterOptionsError = MutableStateFlow<String?>(null)
    val filterOptionsError: StateFlow<String?> = _filterOptionsError.asStateFlow()

    val favoriteUuids: StateFlow<Set<String>> = database.radioStationDao
        .observeFavoriteUuids()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val favorites: StateFlow<List<RadioStationEntity>> = database.radioStationDao
        .observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private var fetchJob: Job? = null
    private var filterJob: Job? = null
    private var currentOffset = 0

    init {
        loadStations()
    }

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            delay(350L)
            loadStationsInternal(reset = true)
        }
    }

    fun selectCountry(option: RadioFilterOption) {
        _selectedCountry.value = if (_selectedCountry.value?.name == option.name) null else option
        loadStations()
    }

    fun selectLanguage(language: String) {
        _selectedLanguage.value = if (_selectedLanguage.value == language) null else language
        loadStations()
    }

    fun selectGenre(genre: String) {
        _selectedGenre.value = if (_selectedGenre.value == genre) null else genre
        loadStations()
    }

    fun selectSort(sort: RadioSortOrder) {
        _selectedSort.value = if (_selectedSort.value == sort && sort != RadioSortOrder.POPULAR) {
            RadioSortOrder.POPULAR
        } else {
            sort
        }
        loadStations()
    }

    fun clearFilters() {
        _selectedCountry.value = null
        _selectedLanguage.value = null
        _selectedGenre.value = null
        _selectedSort.value = RadioSortOrder.POPULAR
        loadStations()
    }

    fun loadFilterOptions(type: RadioFilterType) {
        if (type == RadioFilterType.SORT) return
        filterJob?.cancel()
        filterJob = viewModelScope.launch {
            _isFilterOptionsLoading.value = true
            _filterOptionsError.value = null
            _filterOptions.value = emptyList()
            val result = when (type) {
                RadioFilterType.COUNTRY -> api.getCountries()
                RadioFilterType.LANGUAGE -> api.getLanguages()
                RadioFilterType.GENRE -> api.getTopTags(limit = 100)
                RadioFilterType.SORT -> Result.success(emptyList())
            }
            result
                .onSuccess { _filterOptions.value = it }
                .onFailure { _filterOptionsError.value = it.localizedMessage ?: "Failed to load options" }
            _isFilterOptionsLoading.value = false
        }
    }

    fun loadStations() {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            loadStationsInternal(reset = true)
        }
    }

    fun loadMore() {
        if (_isLoading.value || _isLoadingMore.value || !_hasMore.value) return
        fetchJob = viewModelScope.launch {
            loadStationsInternal(reset = false)
        }
    }

    private suspend fun loadStationsInternal(reset: Boolean) {
        if (reset) {
            currentOffset = 0
            _hasMore.value = true
            _isLoading.value = true
            _errorMessage.value = null
        } else {
            _isLoadingMore.value = true
        }

        val trimmed = _query.value.trim().takeIf { it.isNotEmpty() }
        val country = _selectedCountry.value
        val sort = _selectedSort.value
        val result = api.search(
            name = trimmed,
            country = if (country?.code == null) country?.name else null,
            countryCode = country?.code,
            tag = _selectedGenre.value,
            language = _selectedLanguage.value,
            order = sort.apiOrder,
            reverse = sort.reverse,
            limit = PAGE_SIZE,
            offset = currentOffset,
            hideBroken = true,
        )

        result
            .onSuccess { page ->
                if (reset) {
                    _stations.value = page
                } else {
                    val existingIds = _stations.value.asSequence().map { it.stationUuid }.toHashSet()
                    _stations.value = _stations.value + page.filterNot { it.stationUuid in existingIds }
                }
                currentOffset += page.size
                _hasMore.value = page.size >= PAGE_SIZE
            }
            .onFailure { error ->
                if (reset) {
                    _errorMessage.value = error.localizedMessage ?: "Failed to load radio stations"
                }
            }

        _isLoading.value = false
        _isLoadingMore.value = false
    }

    fun toggleFavorite(station: RadioStation) {
        viewModelScope.launch(Dispatchers.IO) {
            runCatching {
                if (station.stationUuid in favoriteUuids.value) {
                    database.radioStationDao.unfavorite(station.stationUuid)
                } else {
                    database.radioStationDao.favorite(station.toEntity())
                }
            }
        }
    }

    suspend fun resolveAndBuildMediaItem(station: RadioStation): MediaItem {
        val resolveResult = api.resolveStationUrl(station.stationUuid)
        val clickUrl = resolveResult.getOrNull()?.takeIf { it.isNotBlank() }
        val resolvedUrl = clickUrl ?: station.streamUrl
        val resolveInfo = resolveResult.fold(
            onSuccess = { "ok=$it" },
            onFailure = { "error=${it.javaClass.simpleName}:${it.message}" },
        )
        moe.rgsekai.sekaitune.aod.AodLogger.log(
            appContext,
            "playAttempt name='${station.name}' uuid=${station.stationUuid} storedUrl=${station.url} storedUrlResolved=${station.urlResolved} clickResolve=($resolveInfo) finalUrl=$resolvedUrl",
            tag = "RadioPlay",
        )
        return station.toMediaItem(resolvedUrl)
    }

    private companion object {
        const val PAGE_SIZE = 50
    }
}
