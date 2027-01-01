/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.constants

import androidx.compose.ui.text.font.FontWeight
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import java.time.LocalDateTime
import java.time.ZoneOffset

val DynamicThemeKey = booleanPreferencesKey("dynamicTheme")
val CustomThemeColorKey = stringPreferencesKey("customThemeColor")
val DarkModeKey = stringPreferencesKey("darkMode")
val PureBlackKey = booleanPreferencesKey("pureBlack")
val DisableAnimationsKey = booleanPreferencesKey("disableAnimations")
val AnimationSpeedKey = floatPreferencesKey("animationSpeed")
val ForceHighRefreshRateKey = booleanPreferencesKey("forceHighRefreshRate")
val EnableHapticFeedbackKey = booleanPreferencesKey("enableHapticFeedback")
val UseSystemFontKey = booleanPreferencesKey("useSystemFont")
val FontPreferenceKey = stringPreferencesKey("fontPreference")
val CustomFontUriKey = stringPreferencesKey("customFontUri")
val CustomFontNameKey = stringPreferencesKey("customFontName")
val DefaultOpenTabKey = stringPreferencesKey("defaultOpenTab")
val GridItemsSizeKey = stringPreferencesKey("gridItemSize")
val SwipeToSongKey = booleanPreferencesKey("SwipeToSong")
val ShowOneLineLyricsKey = booleanPreferencesKey("show_one_line_lyrics")
val HidePlayerThumbnailKey = booleanPreferencesKey("hidePlayerThumbnail")
val SekaiTuneCanvasKey = booleanPreferencesKey("SekaiTuneCanvas")
val CanvasSourceKey = stringPreferencesKey("canvas_source")
val CanvasMeteredKey = booleanPreferencesKey("canvas_metered")
val CanvasWifiOnlyKey = booleanPreferencesKey("canvas_wifi_only")
val CanvasFallbackKey = booleanPreferencesKey("canvas_fallback")
val CanvasProceduralFallbackKey = booleanPreferencesKey("canvas_procedural_fallback")
val CanvasProceduralStyleKey = stringPreferencesKey("canvas_procedural_style")
val CanvasAudioReactiveKey = booleanPreferencesKey("canvas_audio_reactive")
val ThumbnailCornerRadiusKey = floatPreferencesKey("thumbnailCornerRadius")
val CropThumbnailToSquareKey = booleanPreferencesKey("cropThumbnailToSquare")
val PlayerDesignStyleKey = stringPreferencesKey("playerDesignStyle")

val AmbientArtScaleKey = floatPreferencesKey("ambientArtScale")
val AmbientCanvasEnabledKey = booleanPreferencesKey("ambientCanvasEnabled")
val AmbientShowProgressBarKey = booleanPreferencesKey("ambientShowProgressBar")
val AmbientShowTitleKey = booleanPreferencesKey("ambientShowTitle")
val AmbientShowArtistKey = booleanPreferencesKey("ambientShowArtist")
val AmbientShowLyricsKey = booleanPreferencesKey("ambientShowLyrics")
val AmbientVolumeGestureEnabledKey = booleanPreferencesKey("ambientVolumeGestureEnabled")
val LockscreenAodEnabledKey = booleanPreferencesKey("lockscreenAodEnabled")
val LockScreenShowWhenPausedKey = booleanPreferencesKey("lockScreenShowWhenPaused")
val LockScreenLargeClockKey = booleanPreferencesKey("lockScreenLargeClock")
val LockScreenAnimatedArtworkKey = booleanPreferencesKey("lockScreenAnimatedArtwork")
val LockScreenTallArtworkKey = booleanPreferencesKey("lockScreenTallArtwork")
val LockScreenQuickActionsKey = booleanPreferencesKey("lockScreenQuickActions")
val LockScreenKeepAwakeKey = booleanPreferencesKey("lockScreenKeepAwake")

val AodThumbnailShapeKey = stringPreferencesKey("aodThumbnailShape")
val AodThumbnailSizeKey = floatPreferencesKey("aodThumbnailSize")
val AodThumbnailShapeRotationKey = intPreferencesKey("aodThumbnailShapeRotation")
val AodShowThumbnailKey = booleanPreferencesKey("aodShowThumbnail")
val AodShowArtistKey = booleanPreferencesKey("aodShowArtist")
val AodShowAlbumKey = booleanPreferencesKey("aodShowAlbum")
val AodShowProgressKey = booleanPreferencesKey("aodShowProgress")
val AodShowTimeLabelsKey = booleanPreferencesKey("aodShowTimeLabels")
val AodShowControlsKey = booleanPreferencesKey("aodShowControls")
val AodShowExitButtonKey = booleanPreferencesKey("aodShowExitButton")
val AodArtworkGlowKey = booleanPreferencesKey("aodArtworkGlow")
val AodBackgroundStyleKey = stringPreferencesKey("aodBackgroundStyle")
val AodAccentStyleKey = stringPreferencesKey("aodAccentStyle")
val AodContentPositionKey = stringPreferencesKey("aodContentPosition")
val AodTextAlignmentKey = stringPreferencesKey("aodTextAlignment")
val AodControlStyleKey = stringPreferencesKey("aodControlStyle")
val AodControlSizeKey = floatPreferencesKey("aodControlSize")
val AodHorizontalPaddingKey = floatPreferencesKey("aodHorizontalPadding")
val AodVerticalSpacingKey = floatPreferencesKey("aodVerticalSpacing")
val AodTitleMaxLinesKey = intPreferencesKey("aodTitleMaxLines")
val AodAmbientIntensityKey = floatPreferencesKey("aodAmbientIntensity")

enum class AodThumbnailShape {
    ROUNDED,
    SQUARE,
    CIRCLE,
    PILL,
    ARCH,
    SLANTED,
    DIAMOND,
    PENTAGON,
    TRIANGLE,
    HEART,
    FLOWER,
    CLOVER_4,
    COOKIE_6,
    COOKIE_9,
    SUNNY,
    SOFT_BURST,
    GHOSTISH,
    PIXEL_CIRCLE,
}

enum class AodBackgroundStyle {
    PURE_BLACK,
    SOFT_RADIAL,
    TONAL_EDGE,
    AMBIENT_GLOW,
}

enum class AodAccentStyle {
    MONOCHROME,
    THEME,
}

enum class AodContentPosition {
    TOP,
    CENTER,
    BOTTOM,
}

enum class AodTextAlignment {
    START,
    CENTER,
    END,
}

enum class AodControlStyle {
    FILLED,
    TONAL,
    MINIMAL,
}

val SeekExtraSeconds = booleanPreferencesKey("seekExtraSeconds")
val DisableBlurKey = booleanPreferencesKey("disableBlur")
val DisableLiveMirrorKey = booleanPreferencesKey("disableLiveMirror")
val BlurRadiusKey = floatPreferencesKey("blurRadius")

// Backdrop blur for detail pages
val BackdropEnabledKey = booleanPreferencesKey("backdropEnabled")
val BackdropBlurAmountKey = intPreferencesKey("backdropBlurAmount")

enum class ThemeBackdropMode {
    GLOW_ANIMATED,
    STATIC,
}

val ThemeBackdropModeKey = stringPreferencesKey("themeBackdropMode")
val ThemeBackdropBlurEnabledKey = booleanPreferencesKey("themeBackdropBlurEnabled")
val ThemeBackdropBlurStrengthKey = intPreferencesKey("themeBackdropBlurStrength")
val MiniPlayerLastAnchorKey = intPreferencesKey("miniPlayerLastAnchor")
val MiniPlayerBackgroundStyleKey = stringPreferencesKey("miniPlayerBackgroundStyle")

enum class NavbarStyle {
    DEFAULT,
    EDGE_TO_EDGE,
    GRADIENT,
}

val NavbarStyleKey = stringPreferencesKey("navbarStyle")

const val SYSTEM_DEFAULT = "SYSTEM_DEFAULT"

enum class AppFontPreference {
    DEFAULT,
    SYSTEM,
    CUSTOM,
}

enum class PlaylistSuggestionSource {
    PLAYLIST_TITLE,
    PLAYLIST_CONTENT,
    BOTH,
}

val AppLanguageKey = stringPreferencesKey("appLanguage")
val ContentLanguageKey = stringPreferencesKey("contentLanguage")
val ContentCountryKey = stringPreferencesKey("contentCountry")
val PlaylistSuggestionSourceKey = stringPreferencesKey("playlistSuggestionSource")
val EnableKugouKey = booleanPreferencesKey("enableKugou")
val EnableLrcLibKey = booleanPreferencesKey("enableLrclib")
val EnableBetterLyricsKey = booleanPreferencesKey("enableBetterLyrics")
val EnableBiniLyricsKey = booleanPreferencesKey("enableBiniLyrics")
val EnableLrcRedKey = booleanPreferencesKey("enableLrcRed")
val EnableEmbeddedLyricsKey = booleanPreferencesKey("enableEmbeddedLyrics")
val EnableYouLyPlusLyricsKey = booleanPreferencesKey("enableYouLyPlusLyrics")
val EnableSimpMusicLyricsKey = booleanPreferencesKey("enableSimpMusicLyrics")
val EnablePaxsenixLyricsKey = booleanPreferencesKey("enablePaxsenixLyrics")
val EnablePaxsenixAppleMusicLyricsKey = booleanPreferencesKey("enablePaxsenixAppleMusicLyrics")
val EnablePaxsenixNeteaseLyricsKey = booleanPreferencesKey("enablePaxsenixNeteaseLyrics")
val EnablePaxsenixSpotifyLyricsKey = booleanPreferencesKey("enablePaxsenixSpotifyLyrics")
val EnablePaxsenixMusixmatchLyricsKey = booleanPreferencesKey("enablePaxsenixMusixmatchLyrics")
val EnablePaxsenixYouTubeLyricsKey = booleanPreferencesKey("enablePaxsenixYouTubeLyrics")
val EnableUnisonLyricsKey = booleanPreferencesKey("enableUnisonLyrics")
val HideExplicitKey = booleanPreferencesKey("hideExplicit")
val HideVideoKey = booleanPreferencesKey("hideVideo")
val FilterAiSongsKey = booleanPreferencesKey("filterAiSongs")
val ProxyEnabledKey = booleanPreferencesKey("proxyEnabled")
val ProxyHostKey = stringPreferencesKey("proxyHost")
val ProxyPortKey = intPreferencesKey("proxyPort")
val ProxyUsernameKey = stringPreferencesKey("proxyUsername")
val ProxyPasswordKey = stringPreferencesKey("proxyPassword")
val ProxyTypeKey = stringPreferencesKey("proxyType")
val EnableDnsOverHttpsKey = booleanPreferencesKey("enableDnsOverHttps")
val DnsOverHttpsProviderKey = stringPreferencesKey("dnsOverHttpsProvider")
val StreamBypassProxyKey = booleanPreferencesKey("streamBypassProxy")
val IpRotationEnabledKey = booleanPreferencesKey("ipRotationEnabled")
val YtmSyncKey = booleanPreferencesKey("ytmSync")
val ForceSyncOnAccountSwitchKey = booleanPreferencesKey("forceSyncOnAccountSwitch")
val SelectedYtmPlaylistsKey = stringPreferencesKey("ytm_selected_playlists")
val LocalSongsMinDurationSecondsKey = intPreferencesKey("local_songs_min_duration_seconds")
val LocalSongsIncludedFoldersKey = stringSetPreferencesKey("local_songs_included_folders")
val LocalSongsExcludedFoldersKey = stringSetPreferencesKey("local_songs_excluded_folders")
val LocalSongsSortTypeKey = stringPreferencesKey("local_songs_sort_type")
val LocalSongsSortDescendingKey = booleanPreferencesKey("local_songs_sort_descending")

val TogetherDisplayNameKey = stringPreferencesKey("together_display_name")
val TogetherClientIdKey = stringPreferencesKey("together_client_id")
val TogetherDefaultPortKey = intPreferencesKey("together_default_port")
val TogetherAllowGuestsToAddTracksKey = booleanPreferencesKey("together_allow_guests_add_tracks")
val TogetherAllowGuestsToControlPlaybackKey = booleanPreferencesKey("together_allow_guests_control_playback")
val TogetherRequireHostApprovalToJoinKey = booleanPreferencesKey("together_require_host_approval_to_join")
val TogetherLastJoinLinkKey = stringPreferencesKey("together_last_join_link")
val TogetherWelcomeShownKey = booleanPreferencesKey("together_welcome_shown")
val DismissedTogetherInviteIdsKey = stringSetPreferencesKey("dismissed_together_invite_ids")


val AiProviderKey = stringPreferencesKey("ai_provider")
val AiCustomEndpointKey = stringPreferencesKey("ai_custom_endpoint")
val AiApiKeyKey = stringPreferencesKey("ai_api_key")
val AiApiValidationStatusKey = stringPreferencesKey("ai_api_validation_status")
val AiSelectedModelKey = stringPreferencesKey("ai_selected_model")
val AiCustomModelKey = stringPreferencesKey("ai_custom_model")

enum class AiProvider {
    CHATGPT,
    GEMINI,
    CLAUDE,
    OPENROUTER,
    CUSTOM,
    NONE,
}

enum class AiApiValidationStatus {
    UNKNOWN,
    SUCCESS,
    FAILED,
}

val AudioQualityKey = stringPreferencesKey("audioQuality")

val NetworkMeteredKey = booleanPreferencesKey("networkMetered")
val LowDataModeKey = NetworkMeteredKey

enum class AudioQuality {
    LOW,
    MEDIUM,
    HIGH,
    MAX;

    companion object {
        val AUTO get() = MEDIUM
        val HIGHEST get() = MAX

        fun fromPreferences(raw: String?): AudioQuality {
            val normalized = raw?.trim()?.uppercase() ?: return MEDIUM
            return when {
                normalized == "LOW" -> LOW
                normalized == "MEDIUM" || normalized == "AUTO" -> MEDIUM
                normalized == "HIGH" -> HIGH
                normalized == "MAX" || normalized == "HIGHEST" || normalized.startsWith("MAX") || normalized.contains("BETA") -> MAX
                else -> MEDIUM
            }
        }
    }
}

val PlayMaxQualityOnKey = stringPreferencesKey("playMaxQualityOn")

enum class MaxQualityNetwork {
    WIFI_ONLY,
    MOBILE_DATA_ONLY,
    WIFI_AND_MOBILE_DATA;

    companion object {
        fun fromPreferences(raw: String?): MaxQualityNetwork = when (raw?.trim()?.uppercase()) {
            "MOBILE_DATA_ONLY", "MOBILE_ONLY" -> MOBILE_DATA_ONLY
            "WIFI_AND_MOBILE_DATA", "BOTH", "ALL" -> WIFI_AND_MOBILE_DATA
            else -> WIFI_ONLY
        }
    }
}

val PlayerStreamClientKey = stringPreferencesKey("playerStreamClient")

enum class PlayerStreamClient {
    ANDROID_VR,
    WEB_REMIX,
    HI_RES_LOSSLESS,
    IOS,
    TVHTML5,
    ANDROID_MUSIC,
}

val PersistentQueueKey = booleanPreferencesKey("persistentQueue")
val ActiveQueueTypeKey = stringPreferencesKey("activeQueueType")
val PermanentShuffleKey = booleanPreferencesKey("permanentShuffle")
val PlayAlongsideOtherAppsKey = booleanPreferencesKey("playAlongsideOtherApps")
val SkipSilenceKey = booleanPreferencesKey("skipSilence")
val SleepTimerFadeOutEnabledKey = booleanPreferencesKey("sleepTimerFadeOutEnabled")
val SleepTimerFadeOutDurationSecondsKey = intPreferencesKey("sleepTimerFadeOutDurationSeconds")
val SmartTrackBufferingKey = booleanPreferencesKey("smartTrackBuffering")
val BouncyOverscrollKey = booleanPreferencesKey("bouncyOverscroll")
val AudioNormalizationKey = booleanPreferencesKey("audioNormalization")
val AudioOffload = booleanPreferencesKey("audioOffload")
val CrossfadeEnabledKey = booleanPreferencesKey("crossfadeEnabled")
val CrossfadeDurationKey = floatPreferencesKey("crossfadeDuration")
val CrossfadeGaplessKey = booleanPreferencesKey("crossfadeGapless")
val AutomixEnabledKey = booleanPreferencesKey("automixEnabled")
val AutomixStyleKey = stringPreferencesKey("automixStyle")
val AutomixMixAlbumTracksKey = booleanPreferencesKey("automixMixAlbumTracks")
val AutomixTempoMatchKey = booleanPreferencesKey("automixTempoMatch")
val AutomixArtTransitionKey = booleanPreferencesKey("automixArtTransition")
val AutomixMiniPlayerArtTransitionKey = booleanPreferencesKey("automixMiniPlayerArtTransition")
val SpatialAudioEnabledKey = booleanPreferencesKey("spatialAudioEnabled")
val SpatialAudioDisableOnPhoneSpeakerKey = booleanPreferencesKey("spatialAudioDisableOnPhoneSpeaker")
val AutoLoadMoreKey = booleanPreferencesKey("autoLoadMore")
val DontRepeatSongsInSessionKey = booleanPreferencesKey("dontRepeatSongsInSession")
val AutoDownloadOnLikeKey = booleanPreferencesKey("autoDownloadOnLike")
val AutoSkipNextOnErrorKey = booleanPreferencesKey("autoSkipNextOnError")
val PauseOnDeviceMuteKey = booleanPreferencesKey("pauseOnDeviceMute")
val DeviceMutePlaybackRecoveryVolumeKey = intPreferencesKey("deviceMutePlaybackRecoveryVolume")
val AutoStartOnBluetoothKey = booleanPreferencesKey("autoStartOnBluetooth")
val StopMusicOnTaskClearKey = booleanPreferencesKey("stopMusicOnTaskClear")
val WakelockKey = booleanPreferencesKey("wakelock")
val ArtistSeparatorsKey = stringPreferencesKey("artistSeparators")
val ArtistSignaturesEnabledKey = booleanPreferencesKey("artistSignaturesEnabled")
val ArtistSignaturesApiUrlKey = stringPreferencesKey("artistSignaturesApiUrl")
val ExternalDownloaderEnabledKey = booleanPreferencesKey("externalDownloaderEnabled")
val ExternalDownloaderPackageKey = stringPreferencesKey("externalDownloaderPackage")
val PlaylistTagsFilterKey = stringPreferencesKey("playlistTagsFilter")
val ShowTagsInLibraryKey = booleanPreferencesKey("showTagsInLibrary")

val EqualizerEnabledKey = booleanPreferencesKey("equalizerEnabled")
val EqualizerBandLevelsMbKey = stringPreferencesKey("equalizerBandLevelsMb")
val EqualizerOutputGainEnabledKey = booleanPreferencesKey("equalizerOutputGainEnabled")
val EqualizerOutputGainMbKey = intPreferencesKey("equalizerOutputGainMb")
val EqualizerBassBoostEnabledKey = booleanPreferencesKey("equalizerBassBoostEnabled")
val EqualizerBassBoostStrengthKey = intPreferencesKey("equalizerBassBoostStrength")
val EqualizerVirtualizerEnabledKey = booleanPreferencesKey("equalizerVirtualizerEnabled")
val EqualizerVirtualizerStrengthKey = intPreferencesKey("equalizerVirtualizerStrength")
val EqualizerSelectedProfileIdKey = stringPreferencesKey("equalizerSelectedProfileId")
val EqualizerCustomProfilesJsonKey = stringPreferencesKey("equalizerCustomProfilesJson")

val MaxImageCacheSizeKey = intPreferencesKey("maxImageCacheSize")
val SmartTrimmerKey = booleanPreferencesKey("smartTrimmer")
val SmartTrimmerPercentKey = intPreferencesKey("smartTrimmerPercent")
val MaxSongCacheSizeKey = intPreferencesKey("maxSongCacheSize")
val MaxCanvasCacheSizeKey = intPreferencesKey("maxCanvasCacheSize")
val StorageFolderIdKey = stringPreferencesKey("storageFolderId")
val StorageFolderTreeUriKey = stringPreferencesKey("storageFolderTreeUri")
val StorageFolderPathKey = stringPreferencesKey("storageFolderPath")
val StorageFolderDisplayNameKey = stringPreferencesKey("storageFolderDisplayName")

val PauseListenHistoryKey = booleanPreferencesKey("pauseListenHistory")
val PauseSearchHistoryKey = booleanPreferencesKey("pauseSearchHistory")
val DisableScreenshotKey = booleanPreferencesKey("disableScreenshot")

val TranslatorContextsKey = stringPreferencesKey("translatorContexts")
val TranslatorTargetLangKey = stringPreferencesKey("translatorTargetLang")
val EnableTranslatorKey = booleanPreferencesKey("enableTranslator")

val ChipSortTypeKey = stringPreferencesKey("chipSortType")
val SongSortTypeKey = stringPreferencesKey("songSortType")
val SongSortDescendingKey = booleanPreferencesKey("songSortDescending")
val PlaylistSongSortTypeKey = stringPreferencesKey("playlistSongSortType")
val PlaylistSongSortDescendingKey = booleanPreferencesKey("playlistSongSortDescending")
val AutoPlaylistSongSortTypeKey = stringPreferencesKey("autoPlaylistSongSortType")
val AutoPlaylistSongSortDescendingKey = booleanPreferencesKey("autoPlaylistSongSortDescending")
val ArtistSortTypeKey = stringPreferencesKey("artistSortType")
val ArtistSortDescendingKey = booleanPreferencesKey("artistSortDescending")
val AlbumSortTypeKey = stringPreferencesKey("albumSortType")
val AlbumSortDescendingKey = booleanPreferencesKey("albumSortDescending")
val PlaylistSortTypeKey = stringPreferencesKey("playlistSortType")
val PlaylistSortDescendingKey = booleanPreferencesKey("playlistSortDescending")
val ArtistSongSortTypeKey = stringPreferencesKey("artistSongSortType")
val ArtistSongSortDescendingKey = booleanPreferencesKey("artistSongSortDescending")
val MixSortTypeKey = stringPreferencesKey("mixSortType")
val MixSortDescendingKey = booleanPreferencesKey("albumSortDescending")

val SongFilterKey = stringPreferencesKey("songFilter")
val ArtistFilterKey = stringPreferencesKey("artistFilter")
val AlbumFilterKey = stringPreferencesKey("albumFilter")

val LastLikeSongSyncKey = longPreferencesKey("last_like_song_sync")
val LastLibSongSyncKey = longPreferencesKey("last_library_song_sync")
val LastAlbumSyncKey = longPreferencesKey("last_album_sync")
val LastArtistSyncKey = longPreferencesKey("last_artist_sync")
val LastPlaylistSyncKey = longPreferencesKey("last_playlist_sync")
val LastFullSyncKey = longPreferencesKey("last_full_sync")

const val SYNC_COOLDOWN = 30 * 60L

val ArtistViewTypeKey = stringPreferencesKey("artistViewType")
val AlbumViewTypeKey = stringPreferencesKey("albumViewType")

enum class HomeLayoutStyle {
    HERO_CARD,
    LIST_GRID,
    BENTO_GRID,
    SHORTCUTS_GRID,
    SPIDER_WEB,
}

val HomeLayoutStyleKey = stringPreferencesKey("homeLayoutStyle")

enum class AppWrapperPreset {
    MODERN,
    BENTO,
    PIXEL,
    RETRO,
    NOTHING,
}

val AppWrapperPresetKey = stringPreferencesKey("appWrapperPreset")

val PlaylistEditLockKey = booleanPreferencesKey("playlistEditLock")
val QuickPicksKey = stringPreferencesKey("discover")

val SpeedDialSongIdsKey = stringPreferencesKey("speedDialSongIds")
val PreferredLyricsProviderKey = stringPreferencesKey("lyricsProvider")
val LyricsProviderOrderKey = stringPreferencesKey("lyricsProviderOrder")
val QueueEditLockKey = booleanPreferencesKey("queueEditLock")

enum class LibraryViewType {
    LIST,
    GRID,
    ;

    fun toggle() =
        when (this) {
            LIST -> GRID
            GRID -> LIST
        }
}

enum class SongFilter {
    LIBRARY,
    LIKED,
    DOWNLOADED,
}

enum class ArtistFilter {
    LIBRARY,
    LIKED,
}

enum class AlbumFilter {
    LIBRARY,
    LIKED,
    DOWNLOADED,
    DOWNLOADED_FULL,
}

enum class SongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class PlaylistSongSortType {
    CUSTOM,
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class AutoPlaylistSongSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    PLAY_TIME,
}

enum class ArtistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    PLAY_TIME,
}

enum class ArtistSongSortType {
    CREATE_DATE,
    NAME,
    PLAY_TIME,
}

enum class AlbumSortType {
    CREATE_DATE,
    NAME,
    ARTIST,
    YEAR,
    SONG_COUNT,
    LENGTH,
    PLAY_TIME,
}

enum class PlaylistSortType {
    CREATE_DATE,
    NAME,
    SONG_COUNT,
    LAST_UPDATED,
    CUSTOM,
}

enum class MixSortType {
    CREATE_DATE,
    NAME,
    LAST_UPDATED,
}

enum class GridItemSize {
    BIG,
    SMALL,
}

enum class MyTopFilter {
    ALL_TIME,
    DAY,
    WEEK,
    MONTH,
    YEAR,
    ;

    fun toTimeMillis(): Long =
        when (this) {
            DAY -> {
                LocalDateTime
                    .now()
                    .minusDays(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()
            }

            WEEK -> {
                LocalDateTime
                    .now()
                    .minusWeeks(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()
            }

            MONTH -> {
                LocalDateTime
                    .now()
                    .minusMonths(1)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()
            }

            YEAR -> {
                LocalDateTime
                    .now()
                    .minusMonths(12)
                    .toInstant(ZoneOffset.UTC)
                    .toEpochMilli()
            }

            ALL_TIME -> {
                0
            }
        }
}

enum class QuickPicks {
    QUICK_PICKS,
    LAST_LISTEN,
    DONT_SHOW,
}

enum class PreferredLyricsProvider {
    BETTER_LYRICS,
    BINI_LYRICS,
    LRC_RED,
    YOULY_PLUS,
    LRCLIB,
    KUGOU,
    SIMPMUSIC,
    UNISON,
    PAXSENIX_APPLE_MUSIC,
    PAXSENIX_NETEASE,
    PAXSENIX_SPOTIFY,
    PAXSENIX_MUSIXMATCH,
    PAXSENIX_YOUTUBE,
}

val DefaultLyricsProviderOrder =
    listOf(
        PreferredLyricsProvider.BETTER_LYRICS,
        PreferredLyricsProvider.BINI_LYRICS,
        PreferredLyricsProvider.LRC_RED,
        PreferredLyricsProvider.YOULY_PLUS,
        PreferredLyricsProvider.LRCLIB,
        PreferredLyricsProvider.KUGOU,
        PreferredLyricsProvider.SIMPMUSIC,
        PreferredLyricsProvider.UNISON,
        PreferredLyricsProvider.PAXSENIX_APPLE_MUSIC,
        PreferredLyricsProvider.PAXSENIX_NETEASE,
        PreferredLyricsProvider.PAXSENIX_SPOTIFY,
        PreferredLyricsProvider.PAXSENIX_MUSIXMATCH,
        PreferredLyricsProvider.PAXSENIX_YOUTUBE,
    )

fun deserializeLyricsProviderOrder(orderStr: String?): List<PreferredLyricsProvider> {
    if (orderStr.isNullOrBlank()) return DefaultLyricsProviderOrder

    val parsed =
        orderStr
            .split(",")
            .mapNotNull { name ->
                PreferredLyricsProvider.entries.find { it.name == name.trim() }
            }.distinct()

    val normalized =
        when {
            parsed.take(3) ==
                listOf(
                    PreferredLyricsProvider.LRCLIB,
                    PreferredLyricsProvider.KUGOU,
                    PreferredLyricsProvider.BETTER_LYRICS,
                )
            -> listOf(PreferredLyricsProvider.BETTER_LYRICS) + parsed.filterNot { it == PreferredLyricsProvider.BETTER_LYRICS }

            else -> parsed
        }

    val result = normalized.toMutableList()
    DefaultLyricsProviderOrder.forEachIndexed { index, provider ->
        if (provider in result) return@forEachIndexed
        val previous = DefaultLyricsProviderOrder.subList(0, index).lastOrNull { it in result }
        val insertAt = previous?.let { result.indexOf(it) + 1 } ?: 0
        result.add(insertAt, provider)
    }
    return result
}



enum class PlayerBackgroundStyle {
    DEFAULT,
    GRADIENT,
    CUSTOM,
    BLUR,
    COLORING,
    BLUR_GRADIENT,
    GLOW,
    GLOW_ANIMATED,
    APPLE_MUSIC,
    LIVE_MESH,
    LIQUID_GLASS,
}

enum class MiniPlayerBackgroundStyle {
    THEME,
    GRADIENT,
    GLOW,
    LIVE_MESH,
    LIQUID_GLASS,
}


val LyricsAnimationStyleKey = stringPreferencesKey("lyricsAnimationStyle")

enum class LyricsAnimationStyle {
    NONE,
    FADE,
    GLOW,
    SLIDE,
    KARAOKE,
    APPLE,
}

val LyricsTextSizeKey = floatPreferencesKey("lyricsTextSize")
val LyricsLineSpacingKey = floatPreferencesKey("lyricsLineSpacing")
val LyricsBoldnessKey = stringPreferencesKey("lyricsBoldness")
val LyricsCustomFontUriKey = stringPreferencesKey("lyricsCustomFontUri")
val LyricsCustomFontNameKey = stringPreferencesKey("lyricsCustomFontName")

enum class LyricsBoldness {
    NORMAL,
    MEDIUM,
    SEMI_BOLD,
    BOLD,
    EXTRA_BOLD,
    BLACK;

    fun toFontWeight(): FontWeight = when (this) {
        NORMAL -> FontWeight.Normal
        MEDIUM -> FontWeight.Medium
        SEMI_BOLD -> FontWeight.SemiBold
        BOLD -> FontWeight.Bold
        EXTRA_BOLD -> FontWeight.ExtraBold
        BLACK -> FontWeight.Black
    }
}
val LyricsLineBlurKey = booleanPreferencesKey("lyricsLineBlur")
val ShowLyricsPlayerControlsKey = booleanPreferencesKey("showLyricsPlayerControls")

val TopSize = stringPreferencesKey("topSize")

const val HISTORY_DURATION_DEFAULT = 30
const val HISTORY_DURATION_MIN = 5
const val HISTORY_DURATION_MAX = 60
val HISTORY_DURATION_RANGE = HISTORY_DURATION_MIN.toFloat()..HISTORY_DURATION_MAX.toFloat()
val HISTORY_DURATION_LEGACY_FLOAT_KEY = floatPreferencesKey("historyDuration")
val HistoryDuration = intPreferencesKey("historyDuration")

val PlayerBackgroundStyleKey = stringPreferencesKey("playerBackgroundStyle")
val ShowLyricsKey = booleanPreferencesKey("showLyrics")
val LyricsTextPositionKey = stringPreferencesKey("lyricsTextPosition")
val LyricsClickKey = booleanPreferencesKey("lyricsClick")
val LyricsScrollKey = booleanPreferencesKey("lyricsScrollKey")
val LyricsRomanizeJapaneseKey = booleanPreferencesKey("lyricsRomanizeJapanese")
val LyricsRomanizeKoreanKey = booleanPreferencesKey("lyricsRomanizeKorean")
val LyricsRomanizeChineseKey = booleanPreferencesKey("lyricsRomanizeChinese")
val LyricsRomanizeHindiKey = booleanPreferencesKey("lyricsRomanizeHindi")
val LyricsRomanizeOtherLanguagesKey = booleanPreferencesKey("lyricsRomanizeOtherLanguages")
val TranslateLyricsKey = booleanPreferencesKey("translateLyrics")
val UseLyricsV2Key = booleanPreferencesKey("useLyricsV2")
val LyricsModeKey = stringPreferencesKey("lyricsMode")

enum class LyricsMode {
    STYLE_1,
    STYLE_2,
    V2,
    ENHANCED,
}

val LyricsMotionStyleKey = stringPreferencesKey("lyricsMotionStyle")

enum class LyricsMotionStyle(
    val displayName: String,
    val description: String,
    val risesWords: Boolean,
    val shaded: Boolean,
) {
    MOTION("Style 1", "Words rise as they're sung, long notes swell, lines cascade", risesWords = true, shaded = true),
    LEGACY("Style 2", "The original wave across the sung letters", risesWords = false, shaded = true),
    BORING("Boring", "Style 1's rise, without the glow", risesWords = true, shaded = false),
    PLAIN("Plain", "Style 2's sweep, without the glow or the wave", risesWords = false, shaded = false);

    val withoutShader: LyricsMotionStyle get() = if (risesWords) BORING else PLAIN
}

val LyricsHighBloomKey = booleanPreferencesKey("lyricsHighBloom")
val LyricsWaveAnimationKey = booleanPreferencesKey("lyricsWaveAnimation")

val LyricsV2BounceFactorKey = floatPreferencesKey("lyricsV2BounceFactor")
val LyricsV2GlowFactorKey = floatPreferencesKey("lyricsV2GlowFactor")
val LyricsV2FillTransitionWidthKey = floatPreferencesKey("lyricsV2FillTransitionWidth")
val LyricsV2LrcBounceEnabledKey = booleanPreferencesKey("lyricsV2LrcBounceEnabled")

// Queue lyrics pre-load settings
val PreloadQueueLyricsEnabledKey = booleanPreferencesKey("preload_queue_lyrics_enabled")
val QueueLyricsPreloadCountKey = intPreferencesKey("queue_lyrics_preload_count")

val PlayerVolumeKey = floatPreferencesKey("playerVolume")
val RepeatModeKey = intPreferencesKey("repeatMode")

val SearchSourceKey = stringPreferencesKey("searchSource")
val SwipeThumbnailKey = booleanPreferencesKey("swipeThumbnail")
val SwipeSensitivityKey = floatPreferencesKey("swipeSensitivity")

enum class SearchSource {
    ONLINE,
    LOCAL,
    ADDONS,
    ;

    fun toggle() =
        when (this) {
            ONLINE -> LOCAL
            LOCAL -> ADDONS
            ADDONS -> ONLINE
        }
}

val VisitorDataKey = stringPreferencesKey("visitorData")
val DataSyncIdKey = stringPreferencesKey("dataSyncId")
val InnerTubeCookieKey = stringPreferencesKey("innerTubeCookie")
val PoTokenKey = stringPreferencesKey("poToken")
val AccountNameKey = stringPreferencesKey("accountName")
val AccountEmailKey = stringPreferencesKey("accountEmail")
val AccountChannelHandleKey = stringPreferencesKey("accountChannelHandle")
val SavedAccountsKey = stringPreferencesKey("savedAccounts")
val UseLoginForBrowse = booleanPreferencesKey("useLoginForBrowse")
val SpotifySpDcKey = stringPreferencesKey("spotify_sp_dc")
val SpotifySpKeyKey = stringPreferencesKey("spotify_sp_key")
val SpotifyAccessTokenKey = stringPreferencesKey("spotify_access_token")
val SpotifyAccessTokenExpiresAtKey = longPreferencesKey("spotify_access_token_expires_at")
val SpotifyAccountNameKey = stringPreferencesKey("spotify_account_name")
val SpotifyAccountAvatarUrlKey = stringPreferencesKey("spotify_account_avatar_url")
val ShowSpotifyPlaylistsKey = booleanPreferencesKey("show_spotify_playlists")
val ShowSpotifyFollowArtistKey = booleanPreferencesKey("show_spotify_follow_artist")
val SyncLikesToSpotifyKey = booleanPreferencesKey("sync_likes_to_spotify")
val SpotifyLibraryPlaylistsCacheKey = stringPreferencesKey("spotify_library_playlists_cache")

val WebClientPoTokenEnabledKey = booleanPreferencesKey("webClientPoTokenEnabled")
val PoTokenGvsKey = stringPreferencesKey("poTokenGvs")
val PoTokenPlayerKey = stringPreferencesKey("poTokenPlayer")
val UseVisitorDataKey = booleanPreferencesKey("useVisitorData")
val PoTokenSourceUrlKey = stringPreferencesKey("poTokenSourceUrl")

val LanguageCodeToName =
    mapOf(
        "en" to "English (US)",
        "en-GB" to "English (UK)",
        "en-NG" to "English (Nigeria)",
        "ja" to "日本語",
        "ko" to "한국어",
        "vi" to "Tiếng Việt",
        "zh" to "中文",
        "zh-CN" to "简体中文",
        "zh-TW" to "繁體中文",
        "fr" to "Français",
        "de" to "Deutsch",
        "es" to "Español",
        "pt" to "Português",
        "pt-BR" to "Português (Brasil)",
        "ru" to "Русский",
        "it" to "Italiano",
        "nl" to "Nederlands",
        "pl" to "Polski",
        "tr" to "Türkçe",
        "ar" to "العربية",
        "hi" to "हिन्दी",
        "th" to "ไทย",
        "id" to "Bahasa Indonesia",
        "ms" to "Bahasa Melayu",
        "uk" to "Українська",
        "cs" to "Čeština",
        "el" to "Ελληνικά",
        "he" to "עברית",
        "hu" to "Magyar",
        "ro" to "Română",
        "fi" to "Suomi",
        "da" to "Dansk",
        "no" to "Norsk",
        "sv" to "Svenska",
        "sk" to "Slovenčina",
        "bg" to "Български",
        "hr" to "Hrvatski",
        "sr" to "Срpsки",
        "lt" to "Lietuvių",
        "lv" to "Latviešu",
        "et" to "Eesti",
        "arz" to "مصري",
        "jv" to "Basa Jawa",
        "ml" to "മലയാളം",
        "sa" to "संस्कृतम्",
        "ta" to "தமிழ்",
        "ur" to "اردو",
    )

val CountryCodeToName =
    mapOf(
        "JP" to "Japan",
        "KR" to "South Korea",
        "US" to "United States",
        "GB" to "United Kingdom",
        "CN" to "China",
        "TW" to "Taiwan",
        "HK" to "Hong Kong",
        "FR" to "France",
        "DE" to "Germany",
        "ES" to "Spain",
        "MX" to "Mexico",
        "BR" to "Brazil",
        "RU" to "Russia",
        "IT" to "Italy",
        "NL" to "Netherlands",
        "PL" to "Poland",
        "TR" to "Turkey",
        "AU" to "Australia",
        "CA" to "Canada",
        "IN" to "India",
        "ID" to "Indonesia",
        "TH" to "Thailand",
        "VN" to "Vietnam",
        "NG" to "Nigeria",
        "PH" to "Philippines",
        "MY" to "Malaysia",
        "SG" to "Singapore",
        "AR" to "Argentina",
        "CL" to "Chile",
        "CO" to "Colombia",
        "PE" to "Peru",
        "ZA" to "South Africa",
        "EG" to "Egypt",
        "SA" to "Saudi Arabia",
        "AE" to "United Arab Emirates",
    )

// App rating / star prompt preferences
val LaunchCountKey = intPreferencesKey("launch_count")
val OnboardingCompletedKey = booleanPreferencesKey("onboarding_completed")
val HasPressedStarKey = booleanPreferencesKey("has_pressed_star")
val RemindAfterKey = intPreferencesKey("remind_after")

// Update settings
val EnableUpdateNotificationKey = booleanPreferencesKey("enableUpdateNotification")
val LastUpdateCheckKey = longPreferencesKey("lastUpdateCheck")
val MoriCipherManualRefreshHistoryKey = stringSetPreferencesKey("moriCipherManualRefreshHistory")
val LastNotifiedVersionKey = stringPreferencesKey("lastNotifiedVersion")
val UpdateDismissedVersionKey = stringPreferencesKey("update_dismissed_version")
val AnnouncementDismissedIdKey = stringPreferencesKey("announcement_dismissed_id")
val PollDismissedIdKey = stringPreferencesKey("poll_dismissed_id")
val PollInstallIdKey = stringPreferencesKey("poll_install_id")

val GitHubContributorsEtagKey = stringPreferencesKey("github_contributors_etag")
val GitHubContributorsJsonKey = stringPreferencesKey("github_contributors_json")
val GitHubContributorsLastCheckedAtKey = longPreferencesKey("github_contributors_last_checked_at")
val GitHubTranslationContributorsJsonKey = stringPreferencesKey("github_translation_contributors_json")
val GitHubTranslationContributorsLastCheckedAtKey = longPreferencesKey("github_translation_contributors_last_checked_at")

val GitHubReleasesEtagKey = stringPreferencesKey("github_releases_etag")
val GitHubReleasesJsonKey = stringPreferencesKey("github_releases_json")
val GitHubReleasesLastCheckedAtKey = longPreferencesKey("github_releases_last_checked_at")
val GitHubReleasesFingerprintKey = stringPreferencesKey("github_releases_fingerprint")
val GitHubTotalDownloadsKey = intPreferencesKey("github_total_downloads")
val GitHubStarsCountKey = intPreferencesKey("github_stars_count")
val GitHubProfileJsonKey = stringPreferencesKey("github_profile_json")

val CleanedUserSettingsUidsKey = stringSetPreferencesKey("cleaned_user_settings_uids")

// Liquid Glass
val LiquidGlassGlobalEnabledKey = booleanPreferencesKey("liquidGlassGlobalEnabled")
val LiquidGlassTextColorKey = intPreferencesKey("liquidGlassTextColor")
val LiquidGlassSurfaceTintColorKey = intPreferencesKey("liquidGlassSurfaceTintColor")
val LiquidGlassSurfaceOpacityKey = floatPreferencesKey("liquidGlassSurfaceOpacity")
val LiquidGlassVibrancyKey = floatPreferencesKey("liquidGlassVibrancy")
val LiquidGlassBlurRadiusKey = floatPreferencesKey("liquidGlassBlurRadius")
val LiquidGlassLensHeightKey = floatPreferencesKey("liquidGlassLensHeight")
val LiquidGlassLensAmountKey = floatPreferencesKey("liquidGlassLensAmount")
val LiquidGlassChromaticAberrationKey = booleanPreferencesKey("liquidGlassChromaticAberration")
val LiquidGlassDepthEffectKey = booleanPreferencesKey("liquidGlassDepthEffect")
val LiquidGlassMiniPlayerEnabledKey = booleanPreferencesKey("liquidGlassMiniPlayerEnabled")
val LiquidGlassNavBarEnabledKey = booleanPreferencesKey("liquidGlassNavBarEnabled")
val LiquidGlassPopupMenuEnabledKey = booleanPreferencesKey("liquidGlassPopupMenuEnabled")
val LiquidGlassDialogEnabledKey = booleanPreferencesKey("liquidGlassDialogEnabled")
val LiquidGlassQueueEnabledKey = booleanPreferencesKey("liquidGlassQueueEnabled")

// Scrobbling (Last.fm & Libre.fm)
val LastFmEnabledKey = booleanPreferencesKey("lastfm_enabled")
val LastFmUsernameKey = stringPreferencesKey("lastfm_username")
val LastFmSessionKey = stringPreferencesKey("lastfm_session_key")
val LastFmScrobbleKey = booleanPreferencesKey("lastfm_scrobble_enabled")
val LastFmNowPlayingKey = booleanPreferencesKey("lastfm_now_playing_enabled")
val LastFmPrimaryArtistOnlyKey = booleanPreferencesKey("lastfm_primary_artist_only")

val LibreFmEnabledKey = booleanPreferencesKey("librefm_enabled")
val LibreFmUsernameKey = stringPreferencesKey("librefm_username")
val LibreFmSessionKey = stringPreferencesKey("librefm_session_key")
val LibreFmScrobbleKey = booleanPreferencesKey("librefm_scrobble_enabled")
val LibreFmNowPlayingKey = booleanPreferencesKey("librefm_now_playing_enabled")
val LibreFmPrimaryArtistOnlyKey = booleanPreferencesKey("librefm_primary_artist_only")
val ScrobbleSendLikesKey = booleanPreferencesKey("scrobble_send_likes")

// Discord Rich Presence
val DiscordAccessTokenKey = stringPreferencesKey("discordAccessToken")
val DiscordRefreshTokenKey = stringPreferencesKey("discordRefreshToken")
val DiscordTokenExpiresAtKey = longPreferencesKey("discordTokenExpiresAt")
val DiscordProfileKey = stringPreferencesKey("discordProfile")
val DiscordLoginStateKey = stringPreferencesKey("discordLoginState")
val DiscordLoginVerifierKey = stringPreferencesKey("discordLoginVerifier")
val EnableDiscordRPCKey = booleanPreferencesKey("discordRPCEnable")
val DiscordActivityTypeKey = stringPreferencesKey("discordActivityType")
val DiscordRefreshSecondsKey = intPreferencesKey("discordPresenceRefreshSeconds")
val DiscordActivityNameKey = stringPreferencesKey("discordPresenceName")
val DiscordDetailsKey = stringPreferencesKey("discordPresenceDetails")
val DiscordStateKey = stringPreferencesKey("discordPresenceState")
val DiscordLargeTextKey = stringPreferencesKey("discordPresenceLargeText")
val DiscordSmallTextKey = stringPreferencesKey("discordPresenceSmallText")
val DiscordLargeImageKey = stringPreferencesKey("discordPresenceLargeImage")
val DiscordSmallImageKey = stringPreferencesKey("discordPresenceSmallImage")
val DiscordSpinSecondsKey = intPreferencesKey("discordPresenceSpinSeconds")
val DiscordSpinFpsKey = intPreferencesKey("discordPresenceSpinFps")
val DiscordButton1TextKey = stringPreferencesKey("discordPresenceButton1Text")
val DiscordButton1TargetKey = stringPreferencesKey("discordPresenceButton1Target")
val DiscordButton2TextKey = stringPreferencesKey("discordPresenceButton2Text")
val DiscordButton2TargetKey = stringPreferencesKey("discordPresenceButton2Target")
val DiscordClearOnPauseKey = booleanPreferencesKey("discordPresenceClearOnPause")
val DiscordStatusKey = stringPreferencesKey("discordPresenceStatus")

enum class VideoQuality(val shortSide: Int) {
    AUTO(0),
    Q2160(2160),
    Q1440(1440),
    Q1080(1080),
    Q720(720),
    Q480(480),
    Q360(360),
    Q240(240),
    Q144(144),
}

val UseYtVideoAsCanvasKey = booleanPreferencesKey("useYtVideoAsCanvas")
val VideoQualityKey = stringPreferencesKey("videoQuality")
val YtVideoBackgroundLyricsSyncKey = booleanPreferencesKey("ytVideoBackgroundLyricsSync")
val VideoModeWholeVideoKey = booleanPreferencesKey("videoModeWholeVideo")










val VideoModeActiveKey = booleanPreferencesKey("videoModeActive")

val FloatingLyricsKey = booleanPreferencesKey("floatingLyrics")
val FloatingLyricsXKey = intPreferencesKey("floatingLyricsX")
val FloatingLyricsYKey = intPreferencesKey("floatingLyricsY")
val VideoModeFullScreenKey = booleanPreferencesKey("videoModeFullScreen")
val CarLyricsKey = booleanPreferencesKey("carLyrics")
val HideVideoSongsKey = booleanPreferencesKey("hideVideoSongs")

// GitHub Profile Now Playing
val GitHubNowPlayingEnabledKey = booleanPreferencesKey("github_now_playing_enabled")
val GitHubNowPlayingUserIdKey = stringPreferencesKey("github_now_playing_user_id")
val GitHubNowPlayingThemeKey = stringPreferencesKey("github_now_playing_theme")
val GitHubNowPlayingCustomEnabledKey = booleanPreferencesKey("github_now_playing_custom_enabled")
val GitHubNowPlayingCustomUrlKey = stringPreferencesKey("github_now_playing_custom_url")
val GitHubNowPlayingCustomApiKeyKey = stringPreferencesKey("github_now_playing_custom_api_key")
val FirebaseGoogleEmailKey = stringPreferencesKey("firebase_google_email")

// Auto Backup
val AutoBackupEnabledKey = booleanPreferencesKey("auto_backup_enabled")
val AutoBackupFolderUriKey = stringPreferencesKey("auto_backup_folder_uri")
val AutoBackupIntervalDaysKey = intPreferencesKey("auto_backup_interval_days")
val AutoBackupOverwriteKey = booleanPreferencesKey("auto_backup_overwrite")
val AutoBackupLastTimestampKey = longPreferencesKey("auto_backup_last_timestamp")

// Followed Artist Release Notifications
val NotifyFollowedReleasesKey = booleanPreferencesKey("notify_followed_releases")
val KnownFollowedReleaseIdsKey = stringSetPreferencesKey("known_followed_release_ids")



