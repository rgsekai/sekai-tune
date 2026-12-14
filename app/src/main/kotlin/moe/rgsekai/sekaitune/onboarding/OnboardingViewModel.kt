/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.onboarding

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.about.GitHubProfile
import moe.rgsekai.sekaitune.about.GitHubStatsRepository
import javax.inject.Inject

@HiltViewModel
class OnboardingViewModel
    @Inject
    constructor(
        observeOnboardingDataUseCase: ObserveOnboardingDataUseCase,
        private val buildOnboardingUiStateUseCase: BuildOnboardingUiStateUseCase,
        private val completeOnboardingUseCase: CompleteOnboardingUseCase,
        private val gitHubStatsRepository: GitHubStatsRepository,
    ) : ViewModel() {
        private val mutableEvents = MutableSharedFlow<OnboardingEvent>(extraBufferCapacity = 1)
        private val gitHubProfileFlow = MutableStateFlow<GitHubProfile?>(null)
        private val starsCountFlow = MutableStateFlow<Int?>(null)
        private val totalDownloadsFlow = MutableStateFlow<Int?>(null)
        private var completionJob: Job? = null

        val events = mutableEvents.asSharedFlow()

        init {
            viewModelScope.launch {
                gitHubStatsRepository.getCachedProfile()?.let { cached ->
                    gitHubProfileFlow.value = cached
                }
                gitHubStatsRepository.fetchProfile()?.let { fresh ->
                    gitHubProfileFlow.value = fresh
                }
            }
            viewModelScope.launch {
                gitHubStatsRepository.getCachedStars()?.let { cached ->
                    starsCountFlow.value = cached
                }
                gitHubStatsRepository.fetchStars()?.let { fresh ->
                    starsCountFlow.value = fresh
                }
            }
            viewModelScope.launch {
                gitHubStatsRepository.getCachedDownloads()?.let { cached ->
                    totalDownloadsFlow.value = cached
                }
                gitHubStatsRepository.fetchTotalDownloads()?.let { fresh ->
                    totalDownloadsFlow.value = fresh
                }
            }
        }

        val screenState: StateFlow<OnboardingScreenState> =
            combine(
                observeOnboardingDataUseCase(),
                gitHubProfileFlow,
                starsCountFlow,
                totalDownloadsFlow,
            ) { data, profile, stars, downloads ->
                val uiState =
                    buildOnboardingUiStateUseCase(data).copy(
                        gitHubProfile = profile,
                        starsCountFormatted = stars?.let(GitHubStatsRepository::formatCompactNumber),
                        totalDownloadsCount = downloads,
                    )
                OnboardingScreenState.Success(uiState) as OnboardingScreenState
            }.catch { emit(OnboardingScreenState.Error(R.string.onboarding_error_generic)) }
                .stateIn(
                    scope = viewModelScope,
                    started = SharingStarted.WhileSubscribed(5_000),
                    initialValue = OnboardingScreenState.Loading,
                )

        fun onOpenUri(url: String) {
            viewModelScope.launch {
                mutableEvents.emit(OnboardingEvent.OpenUri(url))
            }
        }

        fun onSupportClick() {
            viewModelScope.launch {
                completeOnboardingUseCase()
                mutableEvents.emit(OnboardingEvent.NavigateToSupport)
            }
        }

        fun onLoginClick() {
            viewModelScope.launch {
                completeOnboardingUseCase()
                mutableEvents.emit(OnboardingEvent.NavigateToLogin)
            }
        }

        fun complete() {
            if (completionJob?.isActive == true) return

            completionJob =
                viewModelScope.launch {
                    completeOnboardingUseCase()
                    mutableEvents.emit(OnboardingEvent.NavigateToHome)
                }
        }
    }
