/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.viewmodels

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import androidx.media3.common.MediaItem
import dagger.hilt.android.lifecycle.HiltViewModel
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
import moe.rgsekai.sekaitune.radio.RadioStation
import javax.inject.Inject

@HiltViewModel
class RadioViewModel @Inject constructor(
    private val api: RadioBrowserApi,
    private val database: MusicDatabase,
) : ViewModel() {

    private val _query = MutableStateFlow("")
    val query: StateFlow<String> = _query.asStateFlow()

    private val _stations = MutableStateFlow<List<RadioStation>>(emptyList())
    val stations: StateFlow<List<RadioStation>> = _stations.asStateFlow()

    private val _isLoading = MutableStateFlow(false)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _errorMessage = MutableStateFlow<String?>(null)
    val errorMessage: StateFlow<String?> = _errorMessage.asStateFlow()

    val favoriteUuids: StateFlow<Set<String>> = database.radioStationDao
        .observeFavoriteUuids()
        .map { it.toSet() }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptySet())

    val favorites: StateFlow<List<RadioStationEntity>> = database.radioStationDao
        .observeFavorites()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000L), emptyList())

    private var fetchJob: Job? = null

    init {
        loadStations()
    }

    fun onQueryChange(newQuery: String) {
        _query.value = newQuery
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            delay(350L)
            loadStationsInternal(newQuery)
        }
    }

    fun loadStations() {
        fetchJob?.cancel()
        fetchJob = viewModelScope.launch {
            loadStationsInternal(_query.value)
        }
    }

    private suspend fun loadStationsInternal(searchQuery: String) {
        _isLoading.value = true
        _errorMessage.value = null
        val trimmed = searchQuery.trim()
        val result = if (trimmed.isEmpty()) {
            api.topStations()
        } else {
            api.search(name = trimmed)
        }
        result
            .onSuccess { list ->
                _stations.value = list
            }
            .onFailure { error ->
                _errorMessage.value = error.localizedMessage ?: "Failed to load radio stations"
            }
        _isLoading.value = false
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
        val resolvedUrl = api.resolveStationUrl(station.stationUuid)
            .getOrNull()
            ?.takeIf { it.isNotBlank() }
            ?: station.streamUrl
        return station.toMediaItem(resolvedUrl)
    }
}
