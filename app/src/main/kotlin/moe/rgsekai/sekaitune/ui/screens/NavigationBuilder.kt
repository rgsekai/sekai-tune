/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens

import android.net.Uri
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.navigation.NavGraphBuilder
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.composable
import androidx.navigation.navArgument
import moe.rgsekai.sekaitune.BuildConfig
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.musicrecognition.MusicRecognitionRoute
import moe.rgsekai.sekaitune.ui.screens.BrowseScreen
import moe.rgsekai.sekaitune.ui.screens.artist.ArtistAlbumsScreen
import moe.rgsekai.sekaitune.ui.screens.artist.ArtistItemsScreen
import moe.rgsekai.sekaitune.utils.isTvDevice
import moe.rgsekai.sekaitune.ui.screens.artist.ArtistScreen
import moe.rgsekai.sekaitune.ui.screens.artist.ArtistSongsScreen
import moe.rgsekai.sekaitune.ui.screens.devices.DeviceIntegrationSheet
import moe.rgsekai.sekaitune.ui.screens.library.LibraryScreen
import moe.rgsekai.sekaitune.ui.screens.library.LocalSongScreen
import moe.rgsekai.sekaitune.ui.screens.library.SpotifyPlaylistsScreen
import moe.rgsekai.sekaitune.ui.screens.library.WebDavSongScreen
import moe.rgsekai.sekaitune.ui.screens.radio.RadioScreen
import moe.rgsekai.sekaitune.ui.screens.musicrecognition.MusicRecognitionScreen
import moe.rgsekai.sekaitune.ui.screens.playlist.AutoPlaylistScreen
import moe.rgsekai.sekaitune.ui.screens.playlist.CachePlaylistScreen
import moe.rgsekai.sekaitune.ui.screens.playlist.LocalPlaylistScreen
import moe.rgsekai.sekaitune.ui.screens.playlist.OnlinePlaylistScreen
import moe.rgsekai.sekaitune.ui.screens.playlist.SpotifyPlaylistScreen
import moe.rgsekai.sekaitune.ui.screens.playlist.TopPlaylistScreen
import moe.rgsekai.sekaitune.ui.screens.search.OnlineSearchResult
import moe.rgsekai.sekaitune.ui.screens.search.OnlineSearchResultArgument
import moe.rgsekai.sekaitune.ui.screens.search.OnlineSearchResultRoute
import moe.rgsekai.sekaitune.ui.screens.search.OnlineSearchResultRoutePrefix
import moe.rgsekai.sekaitune.ui.screens.search.SearchScreen
import moe.rgsekai.sekaitune.ui.screens.settings.AboutScreen
import moe.rgsekai.sekaitune.ui.screens.settings.AccountSettings
import moe.rgsekai.sekaitune.ui.screens.settings.AdvancedSettings
import moe.rgsekai.sekaitune.ui.screens.ambient.AmbientModeScreen
import moe.rgsekai.sekaitune.ui.screens.settings.AiIntegrationSettings
import moe.rgsekai.sekaitune.ui.screens.settings.AmbientModeSettingsScreen
import moe.rgsekai.sekaitune.ui.screens.settings.AppearanceSettings
import moe.rgsekai.sekaitune.ui.screens.settings.BackupAndRestore
import moe.rgsekai.sekaitune.ui.screens.settings.CanvasSettings
import moe.rgsekai.sekaitune.ui.screens.settings.ChangelogScreen
import moe.rgsekai.sekaitune.ui.screens.settings.ChiperSettings
import moe.rgsekai.sekaitune.ui.screens.settings.ContentSettings
import moe.rgsekai.sekaitune.ui.screens.settings.DebugSettings
import moe.rgsekai.sekaitune.ui.screens.settings.GlassEffectSettings
import moe.rgsekai.sekaitune.ui.screens.settings.HomeAppearanceSettings
import moe.rgsekai.sekaitune.ui.screens.settings.WrappersSettings
import moe.rgsekai.sekaitune.ui.screens.settings.IconScreen
import moe.rgsekai.sekaitune.ui.screens.settings.LockScreenSettings
import moe.rgsekai.sekaitune.ui.screens.settings.NavbarStyleSettings
import moe.rgsekai.sekaitune.ui.screens.settings.IntegrationsScreen
import moe.rgsekai.sekaitune.ui.screens.settings.InternetSettings
import moe.rgsekai.sekaitune.ui.screens.settings.LogcatScreen
import moe.rgsekai.sekaitune.ui.screens.settings.LyricsAnimationSettings
import moe.rgsekai.sekaitune.ui.screens.settings.LyricsSettings
import moe.rgsekai.sekaitune.ui.screens.settings.MusicTogetherScreen
import moe.rgsekai.sekaitune.ui.screens.settings.PlayerSettings
import moe.rgsekai.sekaitune.ui.screens.settings.PoTokenScreen
import moe.rgsekai.sekaitune.ui.screens.settings.PrivacySettings
import moe.rgsekai.sekaitune.ui.screens.settings.ScrobbleSettingsScreen
import moe.rgsekai.sekaitune.ui.screens.settings.SettingsScreen
import moe.rgsekai.sekaitune.ui.screens.settings.StorageSettings
import moe.rgsekai.sekaitune.ui.screens.settings.SupportScreen
import moe.rgsekai.sekaitune.ui.screens.settings.UpdateScreen
import moe.rgsekai.sekaitune.ui.screens.settings.sources.SourcesScreen

@OptIn(ExperimentalMaterial3Api::class)
fun NavGraphBuilder.navigationBuilder(
    navController: NavHostController,
    scrollBehavior: TopAppBarScrollBehavior,
    latestVersionName: () -> String,
    disableAnimations: Boolean = false,
    onClearUpdateBadge: () -> Unit = {},
    onOpenUpdatePrompt: () -> Unit = {},
    onUpdateBadgePositioned: (androidx.compose.ui.geometry.Offset) -> Unit = {},
    homeScrollConnection: NestedScrollConnection? = null,
    searchScrollConnection: NestedScrollConnection? = null,
    homeViewModel: moe.rgsekai.sekaitune.viewmodels.HomeViewModel? = null,
) {
    composable(Screens.Home.route) {
        HomeScreen(
            navController = navController,
            headerScrollConnection = homeScrollConnection,
            viewModel = homeViewModel ?: androidx.hilt.navigation.compose.hiltViewModel(),
            latestVersionName = latestVersionName,
            onOpenUpdatePrompt = onOpenUpdatePrompt,
            onUpdateBadgePositioned = onUpdateBadgePositioned,
        )
    }
    composable(
        Screens.Library.route,
    ) {
        LibraryScreen(navController)
    }
    composable(Screens.Search.route) {
        SearchScreen(
            navController = navController,
            onSearchClick = {
                navController.currentBackStackEntry
                    ?.savedStateHandle
                    ?.set("openSearch", true)
            },
            headerScrollConnection = searchScrollConnection,
        )
    }
    composable("local_songs") {
        LocalSongScreen(navController)
    }
    composable("webdav_songs") {
        WebDavSongScreen(navController)
    }
    composable(Screens.Radio.route) {
        RadioScreen(navController)
    }
    composable("spotify_playlists") {
        SpotifyPlaylistsScreen(navController)
    }
    composable("history") {
        HistoryScreen(navController)
    }
    composable("stats") {
        ReplayStatsScreen(navController)
    }
    composable(MusicRecognitionRoute) {
        MusicRecognitionScreen(navController)
    }
    composable(Screens.MoodAndGenres.route) {
        MoodAndGenresScreen(navController)
    }
    composable("account") {
        AccountScreen(navController, scrollBehavior)
    }
    composable("new_release") {
        NewReleaseScreen(navController)
    }
    composable("new_release/followed") {
        FollowedArtistsNewReleaseScreen(navController)
    }
    composable("charts_screen") {
        ChartsScreen(navController)
    }
    composable(
        route = "browse/{browseId}",
        arguments =
            listOf(
                navArgument("browseId") {
                    type = NavType.StringType
                },
            ),
    ) {
        BrowseScreen(
            navController,
            scrollBehavior,
            it.arguments?.getString("browseId"),
        )
    }
    composable(
        route = OnlineSearchResultRoute,
        arguments =
            listOf(
                navArgument(OnlineSearchResultArgument) {
                    type = NavType.StringType
                },
            ),
        enterTransition = {
            if (disableAnimations) {
                fadeIn(tween(0))
            } else {
                fadeIn(tween(250))
            }
        },
        exitTransition = {
            if (disableAnimations) {
                fadeOut(tween(0))
            } else if (targetState.destination.route?.startsWith(OnlineSearchResultRoutePrefix) == true) {
                fadeOut(tween(200))
            } else {
                fadeOut(tween(200)) + slideOutHorizontally { -it / 2 }
            }
        },
        popEnterTransition = {
            if (disableAnimations) {
                fadeIn(tween(0))
            } else if (initialState.destination.route?.startsWith(OnlineSearchResultRoutePrefix) == true) {
                fadeIn(tween(250))
            } else {
                fadeIn(tween(250)) + slideInHorizontally { -it / 2 }
            }
        },
        popExitTransition = {
            if (disableAnimations) {
                fadeOut(tween(0))
            } else {
                fadeOut(tween(200))
            }
        },
    ) {
        OnlineSearchResult(navController)
    }
    composable(
        route = "album/{albumId}",
        arguments =
            listOf(
                navArgument("albumId") {
                    type = NavType.StringType
                },
            ),
    ) {
        AlbumScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}?name={name}&thumbnail={thumbnail}",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
                navArgument("name") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
                navArgument("thumbnail") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) {
        ArtistScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/songs",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        ArtistSongsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/albums",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        ArtistAlbumsScreen(navController, scrollBehavior)
    }
    composable(
        route = "artist/{artistId}/items?browseId={browseId}&params={params}",
        arguments =
            listOf(
                navArgument("artistId") {
                    type = NavType.StringType
                },
                navArgument("browseId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
    ) {
        ArtistItemsScreen(navController, scrollBehavior)
    }
    composable(
        route = "online_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        OnlinePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "local_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        LocalPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "spotify_playlist/{playlistId}",
        arguments =
            listOf(
                navArgument("playlistId") {
                    type = NavType.StringType
                },
            ),
    ) {
        SpotifyPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "auto_playlist/{playlist}?tab={tab}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
                },
                navArgument("tab") {
                    type = NavType.StringType
                    defaultValue = "downloaded"
                },
            ),
    ) {
        AutoPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "cache_playlist/{playlist}",
        arguments =
            listOf(
                navArgument("playlist") {
                    type = NavType.StringType
                },
            ),
    ) {
        CachePlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "top_playlist/{top}",
        arguments =
            listOf(
                navArgument("top") {
                    type = NavType.StringType
                },
            ),
    ) {
        TopPlaylistScreen(navController, scrollBehavior)
    }
    composable(
        route = "youtube_browse/{browseId}?params={params}",
        arguments =
            listOf(
                navArgument("browseId") {
                    type = NavType.StringType
                    nullable = true
                },
                navArgument("params") {
                    type = NavType.StringType
                    nullable = true
                },
            ),
    ) {
        YouTubeBrowseScreen(navController)
    }
    composable("settings") {
        SettingsScreen(navController, latestVersionName())
    }
    composable("settings/account") {
        AccountSettings(navController, latestVersionName())
    }
    composable("settings/appearance") {
        AppearanceSettings(navController)
    }
    composable("settings/appearance/styles") {
        moe.rgsekai.sekaitune.ui.player.styles.PlayerStylesScreen(navController)
    }
    composable("settings/appearance/liquid_glass") {
        GlassEffectSettings(navController)
    }
    composable("settings/liquid_glass") {
        GlassEffectSettings(navController)
    }
    composable("settings/appearance/ambient_mode") {
        AmbientModeSettingsScreen(navController)
    }
    composable("ambient_mode") {
        AmbientModeScreen(navController)
    }
    composable("settings/appearance/icon") {
        IconScreen(navController)
    }
    composable("settings/appearance/navbar_style") {
        NavbarStyleSettings(navController)
    }
    composable("settings/appearance/home") {
        HomeAppearanceSettings(navController)
    }
    composable("settings/appearance/wrappers") {
        WrappersSettings(navController)
    }
    composable("settings/appearance/lock_screen") {
        LockScreenSettings(navController)
    }
    composable("settings/appearance/lyrics_animations") {
        LyricsAnimationSettings(navController)
    }
    composable("settings/content") {
        ContentSettings(navController)
    }
    composable("settings/lyrics") {
        LyricsSettings(navController)
    }
    composable("settings/sources") {
        SourcesScreen(navController)
    }
    composable("settings/canvas") {
        CanvasSettings(navController)
    }
    composable("settings/internet") {
        InternetSettings(navController)
    }
    composable("settings/player") {
        PlayerSettings(navController)
    }
    composable("settings/audio_effects") {
        moe.rgsekai.sekaitune.ui.screens.audioeffects.AudioEffectsScreen(navController)
    }
    composable("settings/player/chiper") {
        ChiperSettings(navController)
    }
    composable("settings/storage") {
        StorageSettings(navController)
    }
    composable("settings/privacy") {
        PrivacySettings(navController)
    }
    composable("settings/backup_restore") {
        BackupAndRestore(navController)
    }
    composable("settings/ai_integration") {
        AiIntegrationSettings(navController)
    }
    composable("settings/device_integration") {
        DeviceIntegrationSheet(onDismissRequest = { navController.popBackStack() })
    }
    composable("settings/integrations") {
        IntegrationsScreen(navController)
    }
    composable("settings/integrations/lastfm") {
        ScrobbleSettingsScreen(
            navController = navController,
            provider = moe.rgsekai.sekaitune.scrobble.ScrobbleProvider.LASTFM,
        )
    }
    composable("settings/integrations/librefm") {
        ScrobbleSettingsScreen(
            navController = navController,
            provider = moe.rgsekai.sekaitune.scrobble.ScrobbleProvider.LIBREFM,
        )
    }
    composable("settings/integrations/discord") {
        moe.rgsekai.sekaitune.ui.screens.settings.discord.DiscordScreen(
            navController = navController,
        )
    }
    composable("settings/integrations/github") {
        moe.rgsekai.sekaitune.ui.screens.settings.GitHubNowPlayingScreen(
            navController = navController,
        )
    }
    composable("settings/music_together") {
        MusicTogetherScreen(navController)
    }
    composable("settings/buddies") {
        moe.rgsekai.sekaitune.buddy.BuddyListScreen(navController)
    }
    composable("buddies") {
        moe.rgsekai.sekaitune.buddy.BuddyListScreen(navController)
    }
    composable("settings/misc") {
        DebugSettings(navController)
    }
    composable("settings/logcat") {
        LogcatScreen(navController)
    }
    if (BuildConfig.UPDATER_AVAILABLE) {
        composable("settings/update") {
            UpdateScreen(navController, onUpToDate = onClearUpdateBadge)
        }
    }
    composable("settings/changelog") {
        ChangelogScreen(navController)
    }
    composable("settings/about") {
        AboutScreen(navController)
    }
    composable("settings/support") {
        SupportScreen(navController)
    }
    composable("settings/po_token") {
        PoTokenScreen(navController)
    }
    composable("settings/advanced") {
        AdvancedSettings(navController)
    }
    composable("equalizer") {
        moe.rgsekai.sekaitune.ui.screens.equalizer.EqualizerScreen(navController)
    }
    composable(
        route = "$LOGIN_ROUTE?$LOGIN_URL_ARGUMENT={$LOGIN_URL_ARGUMENT}",
        arguments =
            listOf(
                navArgument(LOGIN_URL_ARGUMENT) {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        LoginScreen(
            navController,
            startUrl = backStackEntry.arguments?.getString(LOGIN_URL_ARGUMENT)?.let(Uri::decode),
        )
    }
    composable(Screens.Onboarding.route) {
        val context = LocalContext.current
        val isTv = LocalIsTv.current || context.isTvDevice()
        if (isTv) {
            LaunchedEffect(Unit) {
                navController.navigate(Screens.Home.route) {
                    popUpTo(Screens.Onboarding.route) {
                        inclusive = true
                    }
                }
            }
        } else {
            moe.rgsekai.sekaitune.ui.screens.onboarding.OnboardingRoute(
                onNavigateToSupport = {
                    navController.navigate("settings/support") {
                        popUpTo(Screens.Onboarding.route) {
                            inclusive = true
                        }
                    }
                },
                onNavigateToLogin = {
                    navController.navigate(buildLoginRoute()) {
                        popUpTo(Screens.Onboarding.route) {
                            inclusive = true
                        }
                    }
                },
                onNavigateToHome = {
                    navController.navigate(Screens.Home.route) {
                        popUpTo(Screens.Onboarding.route) {
                            inclusive = true
                        }
                    }
                },
            )
        }
    }
    composable(
        route = "year_in_music?year={year}",
        arguments =
            listOf(
                navArgument("year") {
                    type = NavType.StringType
                    nullable = true
                    defaultValue = null
                },
            ),
    ) { backStackEntry ->
        YearInMusicScreen(
            navController = navController,
            initialYear = backStackEntry.arguments?.getString("year")?.toIntOrNull(),
        )
    }
}




