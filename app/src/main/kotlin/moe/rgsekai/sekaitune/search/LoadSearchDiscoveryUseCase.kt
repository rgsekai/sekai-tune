/*
 * Sekai Tune (2026)
 * Â© Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.search

import androidx.compose.runtime.Immutable
import com.google.common.collect.ImmutableList
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import moe.rgsekai.sekaitune.innertube.models.ArtistItem
import moe.rgsekai.sekaitune.innertube.models.SongItem
import moe.rgsekai.sekaitune.innertube.pages.MoodAndGenres
import moe.rgsekai.sekaitune.repository.SearchDiscoveryData
import moe.rgsekai.sekaitune.repository.SearchDiscoveryRepository
import javax.inject.Inject

class LoadSearchDiscoveryUseCase
    @Inject
    constructor(
        private val repository: SearchDiscoveryRepository,
    ) {
        fun observe(): Flow<Result<SearchDiscoveryUiModel>> =
            repository.observeDiscovery().map { result ->
                result.map(::mapToUiModel)
            }

        suspend operator fun invoke(): Result<SearchDiscoveryUiModel> =
            repository.loadDiscovery().map(::mapToUiModel)

        private fun mapToUiModel(data: SearchDiscoveryData): SearchDiscoveryUiModel {
            val chartItems = data.chartSections.flatMap { section -> section.items }

            return SearchDiscoveryUiModel(
                moodAndGenres = ImmutableList.copyOf(data.moodAndGenres),
                suggestedSongs =
                    ImmutableList.copyOf(
                        data
                            .suggestedSongs
                            .distinctBy { item -> item.id }
                            .take(MaxDiscoveryItems),
                    ),
                trendingAlbums =
                    ImmutableList.copyOf(
                        (
                            chartItems.filterIsInstance<AlbumItem>() +
                                data.newReleaseAlbums +
                                data.searchedAlbums
                        ).distinctBy { item -> item.id }.take(MaxDiscoveryItems),
                    ),
                suggestedArtists =
                    ImmutableList.copyOf(
                        data
                            .suggestedArtists
                            .distinctBy { item -> item.id }
                            .take(MaxDiscoveryItems),
                    ),
            )
        }

        private companion object {
            const val MaxDiscoveryItems = 12
        }
    }

@Immutable
data class SearchDiscoveryUiModel(
    val moodAndGenres: ImmutableList<MoodAndGenres.Item>,
    val suggestedSongs: ImmutableList<SongItem>,
    val trendingAlbums: ImmutableList<AlbumItem>,
    val suggestedArtists: ImmutableList<ArtistItem>,
) {
    val isEmpty: Boolean
        get() = moodAndGenres.isEmpty() && suggestedSongs.isEmpty() && trendingAlbums.isEmpty() && suggestedArtists.isEmpty()
}




