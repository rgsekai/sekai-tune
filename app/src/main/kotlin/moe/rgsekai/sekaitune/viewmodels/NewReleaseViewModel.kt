/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.viewmodels

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import moe.rgsekai.sekaitune.repository.NewReleaseRepository
import moe.rgsekai.sekaitune.utils.reportException
import javax.inject.Inject

@Immutable
data class NewReleaseContent(
    val albums: List<AlbumItem>,
    val singles: List<AlbumItem>,
    val eps: List<AlbumItem>,
    val followedArtistReleases: List<AlbumItem> = emptyList(),
    val isFollowedLoading: Boolean = false,
) {
    val totalReleases: Int
        get() = albums.size + singles.size + eps.size

    val isEmpty: Boolean
        get() = totalReleases == 0 && followedArtistReleases.isEmpty() && !isFollowedLoading
}

sealed interface NewReleaseUiState {
    data object Loading : NewReleaseUiState

    data class Success(
        val content: NewReleaseContent,
    ) : NewReleaseUiState

    data object Empty : NewReleaseUiState

    data object Error : NewReleaseUiState
}

@HiltViewModel
class NewReleaseViewModel
    @Inject
    constructor(
        @ApplicationContext val context: Context,
        private val newReleaseRepository: NewReleaseRepository,
    ) : ViewModel() {
        private val _uiState = MutableStateFlow<NewReleaseUiState>(NewReleaseUiState.Loading)
        val uiState = _uiState.asStateFlow()

        private val baseContent = MutableStateFlow<NewReleaseContent?>(null)

        init {
            observeFollowedReleases()
            load(forceRefresh = false)
        }

        fun retry() {
            load(forceRefresh = true)
        }

        private fun observeFollowedReleases() {
            viewModelScope.launch {
                combine(
                    baseContent,
                    newReleaseRepository.followedArtistReleases,
                    newReleaseRepository.isFollowedReleasesLoading,
                ) { base, followed, isFollowedLoading ->
                    Triple(base, followed, isFollowedLoading)
                }.collect { (base, followed, isFollowedLoading) ->
                    if (base != null) {
                        val merged =
                            base.copy(
                                followedArtistReleases = followed,
                                isFollowedLoading = isFollowedLoading,
                            )
                        _uiState.value =
                            if (merged.isEmpty) {
                                NewReleaseUiState.Empty
                            } else {
                                NewReleaseUiState.Success(merged)
                            }
                    } else if (followed.isNotEmpty()) {
                        _uiState.value =
                            NewReleaseUiState.Success(
                                NewReleaseContent(
                                    albums = emptyList(),
                                    singles = emptyList(),
                                    eps = emptyList(),
                                    followedArtistReleases = followed,
                                    isFollowedLoading = isFollowedLoading,
                                ),
                            )
                    }
                }
            }
        }

        private fun load(forceRefresh: Boolean) {
            if (_uiState.value !is NewReleaseUiState.Success) {
                _uiState.value = NewReleaseUiState.Loading
            }

            // Launch progressive followed-artist loading independently so batches stream immediately
            viewModelScope.launch(Dispatchers.IO) {
                newReleaseRepository
                    .getFollowedArtistReleases(forceRefresh = forceRefresh)
                    .onFailure(::reportException)
            }

            viewModelScope.launch(Dispatchers.IO) {
                newReleaseRepository
                    .getNewReleases(forceRefresh = forceRefresh)
                    .onSuccess { content ->
                        baseContent.value = content
                    }.onFailure { t ->
                        reportException(t)
                        if (baseContent.value == null &&
                            newReleaseRepository.followedArtistReleases.value.isEmpty() &&
                            !newReleaseRepository.isFollowedReleasesLoading.value &&
                            _uiState.value !is NewReleaseUiState.Success
                        ) {
                            _uiState.value = NewReleaseUiState.Error
                        }
                    }
            }
        }
    }
