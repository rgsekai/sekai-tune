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
import kotlinx.coroutines.async
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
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
) {
    val totalReleases: Int
        get() = albums.size + singles.size + eps.size

    val isEmpty: Boolean
        get() = totalReleases == 0 && followedArtistReleases.isEmpty()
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

        init {
            load(forceRefresh = false)
        }

        fun retry() {
            load(forceRefresh = true)
        }

        private fun load(forceRefresh: Boolean) {
            viewModelScope.launch(Dispatchers.IO) {
                if (_uiState.value !is NewReleaseUiState.Success) {
                    _uiState.value = NewReleaseUiState.Loading
                }
                val followedDeferred = async {
                    newReleaseRepository.getFollowedArtistReleases(forceRefresh = forceRefresh)
                }
                val releasesResult = newReleaseRepository.getNewReleases(forceRefresh = forceRefresh)

                releasesResult
                    .onSuccess { content ->
                        val followed = followedDeferred.getCompletedOrNull() ?: emptyList()
                        val merged = content.copy(followedArtistReleases = followed)
                        _uiState.value =
                            if (merged.isEmpty) {
                                NewReleaseUiState.Empty
                            } else {
                                NewReleaseUiState.Success(merged)
                            }
                    }
                    .onFailure { t ->
                        reportException(t)
                        val followed = followedDeferred.await().getOrNull().orEmpty()
                        if (followed.isNotEmpty()) {
                            _uiState.value =
                                NewReleaseUiState.Success(
                                    NewReleaseContent(
                                        albums = emptyList(),
                                        singles = emptyList(),
                                        eps = emptyList(),
                                        followedArtistReleases = followed,
                                    ),
                                )
                        } else if (_uiState.value !is NewReleaseUiState.Success) {
                            _uiState.value = NewReleaseUiState.Error
                        }
                    }

                // If followedDeferred wasn't finished when releasesResult succeeded, update once it completes
                followedDeferred.await().onSuccess { followed ->
                    val current = (_uiState.value as? NewReleaseUiState.Success)?.content ?: return@onSuccess
                    if (current.followedArtistReleases != followed) {
                        val updated = current.copy(followedArtistReleases = followed)
                        _uiState.value =
                            if (updated.isEmpty) {
                                NewReleaseUiState.Empty
                            } else {
                                NewReleaseUiState.Success(updated)
                            }
                    }
                }
            }
        }

        @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
        private fun <T> kotlinx.coroutines.Deferred<Result<T>>.getCompletedOrNull(): T? =
            if (isCompleted && !isCancelled) runCatching { getCompleted().getOrNull() }.getOrNull() else null
    }
