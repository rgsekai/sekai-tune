/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.settings

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import android.widget.Toast
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.playback.stream.PersistentVideoClientCache
import moe.rgsekai.sekaitune.utils.YTPlayerUtils
import moe.rgsekai.sekaitune.constants.ArtistSeparatorsKey
import moe.rgsekai.sekaitune.constants.ArtistSignaturesEnabledKey
import moe.rgsekai.sekaitune.constants.AudioNormalizationKey
import moe.rgsekai.sekaitune.constants.AudioOffload
import moe.rgsekai.sekaitune.constants.AudioQuality
import moe.rgsekai.sekaitune.constants.AudioQualityKey
import moe.rgsekai.sekaitune.constants.AutoDownloadOnLikeKey
import moe.rgsekai.sekaitune.constants.AutoSkipNextOnErrorKey
import moe.rgsekai.sekaitune.constants.AutoStartOnBluetoothKey
import moe.rgsekai.sekaitune.constants.AutomixArtTransitionKey
import moe.rgsekai.sekaitune.constants.AutomixEnabledKey
import moe.rgsekai.sekaitune.constants.AutomixMiniPlayerArtTransitionKey
import moe.rgsekai.sekaitune.constants.AutomixMixAlbumTracksKey
import moe.rgsekai.sekaitune.constants.AutomixStyleKey
import moe.rgsekai.sekaitune.constants.AutomixTempoMatchKey
import moe.rgsekai.sekaitune.constants.SpatialAudioDisableOnPhoneSpeakerKey
import moe.rgsekai.sekaitune.constants.SpatialAudioEnabledKey
import moe.rgsekai.sekaitune.constants.CrossfadeDurationKey
import moe.rgsekai.sekaitune.constants.CrossfadeEnabledKey
import moe.rgsekai.sekaitune.constants.DeviceMutePlaybackRecoveryVolumeKey
import moe.rgsekai.sekaitune.constants.DontRepeatSongsInSessionKey
import moe.rgsekai.sekaitune.constants.ExternalDownloaderEnabledKey
import moe.rgsekai.sekaitune.constants.ExternalDownloaderPackageKey
import moe.rgsekai.sekaitune.constants.FilterAiSongsKey
import moe.rgsekai.sekaitune.constants.HISTORY_DURATION_DEFAULT
import moe.rgsekai.sekaitune.constants.HistoryDuration
import moe.rgsekai.sekaitune.constants.LowDataModeKey
import moe.rgsekai.sekaitune.constants.MaxQualityNetwork
import moe.rgsekai.sekaitune.constants.PauseOnDeviceMuteKey
import moe.rgsekai.sekaitune.constants.PermanentShuffleKey
import moe.rgsekai.sekaitune.constants.PersistentQueueKey
import moe.rgsekai.sekaitune.constants.PlayAlongsideOtherAppsKey
import moe.rgsekai.sekaitune.constants.PlayMaxQualityOnKey
import moe.rgsekai.sekaitune.constants.PlayerStreamClient
import moe.rgsekai.sekaitune.constants.PlayerStreamClientKey
import moe.rgsekai.sekaitune.constants.SkipSilenceKey
import moe.rgsekai.sekaitune.constants.SleepTimerFadeOutDurationSecondsKey
import moe.rgsekai.sekaitune.constants.SleepTimerFadeOutEnabledKey
import moe.rgsekai.sekaitune.constants.SmartTrackBufferingKey
import moe.rgsekai.sekaitune.constants.StopMusicOnTaskClearKey
import moe.rgsekai.sekaitune.constants.WakelockKey
import moe.rgsekai.sekaitune.ui.component.ArtistSeparatorsDialog
import moe.rgsekai.sekaitune.ui.component.CrossfadeSliderPreference
import moe.rgsekai.sekaitune.ui.component.EnumListPreference
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.ListPreference
import moe.rgsekai.sekaitune.ui.component.NumberPickerPreference
import moe.rgsekai.sekaitune.ui.component.PreferenceEntry
import moe.rgsekai.sekaitune.ui.component.PreferenceGroup
import moe.rgsekai.sekaitune.ui.component.SliderPreference
import moe.rgsekai.sekaitune.ui.component.SwitchPreference
import moe.rgsekai.sekaitune.ui.component.TagsManagementDialog
import moe.rgsekai.sekaitune.ui.component.TextFieldDialog
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun PlayerSettings(navController: NavController) {
    val (audioQuality, onAudioQualityChange) =
        rememberEnumPreference(
            AudioQualityKey,
            defaultValue = AudioQuality.MEDIUM,
        )
    val (playMaxQualityOn, onPlayMaxQualityOnChange) =
        rememberEnumPreference(
            PlayMaxQualityOnKey,
            defaultValue = MaxQualityNetwork.WIFI_ONLY,
        )
    val (lowDataMode, onLowDataModeChange) =
        rememberPreference(
            LowDataModeKey,
            defaultValue = true,
        )
    val (persistentQueue, onPersistentQueueChange) =
        rememberPreference(
            PersistentQueueKey,
            defaultValue = true,
        )
    val (permanentShuffle, onPermanentShuffleChange) =
        rememberPreference(
            PermanentShuffleKey,
            defaultValue = false,
        )
    val (playAlongsideOtherApps, onPlayAlongsideOtherAppsChange) =
        rememberPreference(
            PlayAlongsideOtherAppsKey,
            defaultValue = false,
        )
    val (dontRepeatSongsInSession, onDontRepeatSongsInSessionChange) =
        rememberPreference(
            DontRepeatSongsInSessionKey,
            defaultValue = false,
        )
    val (artistSignaturesEnabled, onArtistSignaturesEnabledChange) =
        rememberPreference(
            ArtistSignaturesEnabledKey,
            defaultValue = true,
        )
    val (skipSilence, onSkipSilenceChange) =
        rememberPreference(
            SkipSilenceKey,
            defaultValue = false,
        )
    val (sleepTimerFadeOutEnabled, onSleepTimerFadeOutEnabledChange) =
        rememberPreference(
            SleepTimerFadeOutEnabledKey,
            defaultValue = true,
        )
    val (sleepTimerFadeOutDurationSeconds, onSleepTimerFadeOutDurationSecondsChange) =
        rememberPreference(
            SleepTimerFadeOutDurationSecondsKey,
            defaultValue = 30,
        )
    val (smartTrackBuffering, onSmartTrackBufferingChange) =
        rememberPreference(
            SmartTrackBufferingKey,
            defaultValue = false,
        )
    val (audioNormalization, onAudioNormalizationChange) =
        rememberPreference(
            AudioNormalizationKey,
            defaultValue = true,
        )
    val (audioOffload, onAudioOffloadChange) =
        rememberPreference(
            AudioOffload,
            defaultValue = false,
        )
    val (automixEnabled, onAutomixEnabledChange) =
        rememberPreference(
            AutomixEnabledKey,
            defaultValue = false,
        )
    val (automixStyle, onAutomixStyleChange) =
        rememberEnumPreference(
            AutomixStyleKey,
            defaultValue = moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP,
        )
    val (automixMixAlbumTracks, onAutomixMixAlbumTracksChange) =
        rememberPreference(
            AutomixMixAlbumTracksKey,
            defaultValue = false,
        )
    val (automixTempoMatch, onAutomixTempoMatchChange) =
        rememberPreference(
            AutomixTempoMatchKey,
            defaultValue = true,
        )
    val (automixArtTransition, onAutomixArtTransitionChange) =
        rememberPreference(
            AutomixArtTransitionKey,
            defaultValue = true,
        )
    val (automixMiniPlayerArtTransition, onAutomixMiniPlayerArtTransitionChange) =
        rememberPreference(
            AutomixMiniPlayerArtTransitionKey,
            defaultValue = true,
        )
    val (spatialAudioEnabled, onSpatialAudioEnabledChange) =
        rememberPreference(
            SpatialAudioEnabledKey,
            defaultValue = false,
        )
    val (spatialAudioDisableOnPhoneSpeaker, onSpatialAudioDisableOnPhoneSpeakerChange) =
        rememberPreference(
            SpatialAudioDisableOnPhoneSpeakerKey,
            defaultValue = true,
        )

    val (autoDownloadOnLike, onAutoDownloadOnLikeChange) =
        rememberPreference(
            AutoDownloadOnLikeKey,
            defaultValue = false,
        )
    val (autoSkipNextOnError, onAutoSkipNextOnErrorChange) =
        rememberPreference(
            AutoSkipNextOnErrorKey,
            defaultValue = false,
        )
    val (pauseOnDeviceMute, onPauseOnDeviceMuteChange) =
        rememberPreference(
            PauseOnDeviceMuteKey,
            defaultValue = false,
        )
    val (
        deviceMutePlaybackRecoveryVolume,
        onDeviceMutePlaybackRecoveryVolumeChange,
    ) =
        rememberPreference(
            DeviceMutePlaybackRecoveryVolumeKey,
            defaultValue = 0,
        )
    val (autoStartOnBluetooth, onAutoStartOnBluetoothChange) =
        rememberPreference(
            AutoStartOnBluetoothKey,
            defaultValue = false,
        )
    val (stopMusicOnTaskClear, onStopMusicOnTaskClearChange) =
        rememberPreference(
            StopMusicOnTaskClearKey,
            defaultValue = false,
        )
    val (historyDuration, onHistoryDurationChange) =
        rememberPreference(
            HistoryDuration,
            defaultValue = HISTORY_DURATION_DEFAULT,
        )

    val (crossfadeEnabled, onCrossfadeEnabledChange) =
        rememberPreference(
            CrossfadeEnabledKey,
            defaultValue = true,
        )
    val (crossfadeDurationSeconds, onCrossfadeDurationSecondsChange) =
        rememberPreference(
            CrossfadeDurationKey,
            defaultValue = 3f,
        )

    val (artistSeparators, onArtistSeparatorsChange) =
        rememberPreference(
            ArtistSeparatorsKey,
            defaultValue = ",;/&",
        )
    val (externalDownloaderEnabled, onExternalDownloaderEnabledChange) =
        rememberPreference(
            ExternalDownloaderEnabledKey,
            defaultValue = false,
        )
    val (externalDownloaderPackage, onExternalDownloaderPackageChange) =
        rememberPreference(
            ExternalDownloaderPackageKey,
            defaultValue = "",
        )

    val (wakelockEnabled, onWakelockChange) =
        rememberPreference(
            WakelockKey,
            defaultValue = false,
        )
    val (filterAiSongs, onFilterAiSongsChange) =
        rememberPreference(
            FilterAiSongsKey,
            defaultValue = false,
        )
    var showArtistSeparatorsDialog by remember { mutableStateOf(false) }
    var showTagsManagementDialog by remember { mutableStateOf(false) }
    var showExternalDownloaderPackageDialog by remember { mutableStateOf(false) }

    if (showArtistSeparatorsDialog) {
        ArtistSeparatorsDialog(
            currentSeparators = artistSeparators,
            onDismiss = { showArtistSeparatorsDialog = false },
            onSave = { newSeparators ->
                onArtistSeparatorsChange(newSeparators)
                showArtistSeparatorsDialog = false
            },
        )
    }

    if (showTagsManagementDialog) {
        TagsManagementDialog(
            onDismiss = { showTagsManagementDialog = false },
        )
    }

    if (showExternalDownloaderPackageDialog) {
        TextFieldDialog(
            initialTextFieldValue =
                androidx.compose.ui.text.input
                    .TextFieldValue(externalDownloaderPackage),
            onDone = { pkg ->
                onExternalDownloaderPackageChange(pkg)
                showExternalDownloaderPackageDialog = false
            },
            onDismiss = { showExternalDownloaderPackageDialog = false },
            singleLine = true,
            maxLines = 1,
        )
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.player_and_audio)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        val topPadding = innerPadding.calculateTopPadding()

        Column(
            Modifier
                .padding(top = topPadding)
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()),
        ) {
            PreferenceGroup(title = stringResource(R.string.player_section_audio_streaming)) {
                item {
                    EnumListPreference(
                        title = { Text(stringResource(R.string.audio_quality)) },
                        icon = { Icon(painterResource(R.drawable.graphic_eq), null) },
                        selectedValue = audioQuality,
                        onValueSelected = onAudioQualityChange,
                        valueText = {
                            when (it) {
                                AudioQuality.LOW -> stringResource(R.string.audio_quality_low)
                                AudioQuality.MEDIUM -> stringResource(R.string.audio_quality_medium)
                                AudioQuality.HIGH -> stringResource(R.string.audio_quality_high)
                                AudioQuality.MAX -> stringResource(R.string.audio_quality_max)
                            }
                        },
                        valueDescription = {
                            when (it) {
                                AudioQuality.LOW -> stringResource(R.string.audio_quality_low_desc)
                                AudioQuality.MEDIUM -> stringResource(R.string.audio_quality_medium_desc)
                                AudioQuality.HIGH -> stringResource(R.string.audio_quality_high_desc)
                                AudioQuality.MAX -> stringResource(R.string.audio_quality_max_desc)
                            }
                        },
                    )
                }

                if (audioQuality == AudioQuality.MAX) {
                    item {
                        EnumListPreference(
                            title = { Text(stringResource(R.string.play_max_quality_on)) },
                            icon = { Icon(painterResource(R.drawable.wifi), null) },
                            selectedValue = playMaxQualityOn,
                            onValueSelected = onPlayMaxQualityOnChange,
                            valueText = {
                                when (it) {
                                    MaxQualityNetwork.WIFI_ONLY -> stringResource(R.string.max_quality_network_wifi_only)
                                    MaxQualityNetwork.MOBILE_DATA_ONLY -> stringResource(R.string.max_quality_network_mobile_data_only)
                                    MaxQualityNetwork.WIFI_AND_MOBILE_DATA -> stringResource(R.string.max_quality_network_wifi_and_mobile_data)
                                }
                            },
                        )
                    }
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.sources_title)) },
                        description = stringResource(R.string.sources_subtitle),
                        icon = { Icon(painterResource(R.drawable.sync), null) },
                        onClick = { navController.navigate("settings/sources") },
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.low_data_mode_title)) },
                        description = stringResource(R.string.low_data_mode_description),
                        icon = { Icon(painterResource(R.drawable.android_cell), null) },
                        checked = lowDataMode,
                        onCheckedChange = onLowDataModeChange,
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.mori_cipher_settings_title)) },
                        description = stringResource(R.string.mori_cipher_settings_description),
                        icon = { Icon(painterResource(R.drawable.security), null) },
                        onClick = { navController.navigate("settings/player/chiper") },
                    )
                }

                item {
                    val context = LocalContext.current
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.reset_playback_client_cache_title)) },
                        description = stringResource(R.string.reset_playback_client_cache_desc),
                        icon = { Icon(painterResource(R.drawable.cached), null) },
                        onClick = {
                            PersistentVideoClientCache.clearAll()
                            YTPlayerUtils.clearPlaybackAuthCaches()
                            Toast.makeText(context, R.string.reset_playback_client_cache_done, Toast.LENGTH_SHORT).show()
                        },
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.player_section_sound_effects)) {
                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.audio_crossfade_title)) },
                        description = stringResource(R.string.audio_crossfade_description),
                        icon = { Icon(painterResource(R.drawable.animation), null) },
                        checked = crossfadeEnabled,
                        onCheckedChange = { enabled ->
                            if (enabled) {
                                onAudioOffloadChange(false)
                            }
                            onCrossfadeEnabledChange(enabled)
                        },
                    )
                }

                item {
                    CrossfadeSliderPreference(
                        valueSeconds = crossfadeDurationSeconds,
                        onValueChange = onCrossfadeDurationSecondsChange,
                        isEnabled = crossfadeEnabled,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.automix_title)) },
                        description = stringResource(R.string.automix_description),
                        icon = { Icon(painterResource(R.drawable.auto_awesome), null) },
                        checked = automixEnabled,
                        onCheckedChange = onAutomixEnabledChange,
                        isEnabled = crossfadeEnabled,
                    )
                }

                if (automixEnabled && crossfadeEnabled) {
                    item {
                        EnumListPreference(
                            title = { Text(stringResource(R.string.automix_style_title)) },
                            icon = { Icon(painterResource(R.drawable.tune), null) },
                            selectedValue = automixStyle,
                            onValueSelected = onAutomixStyleChange,
                            valueText = {
                                when (it) {
                                    moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP -> stringResource(R.string.automix_style_bass_swap)
                                    moe.rgsekai.sekaitune.playback.smart.AutomixStyle.STANDARD_FADE -> stringResource(R.string.automix_style_smooth)
                                    moe.rgsekai.sekaitune.playback.smart.AutomixStyle.GAPLESS -> stringResource(R.string.crossfade_gapless_title)
                                }
                            },
                            isEnabled = true,
                        )
                    }
                    item {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.automix_mix_album_tracks_title)) },
                            description = stringResource(R.string.automix_mix_album_tracks_desc),
                            icon = { Icon(painterResource(R.drawable.album), null) },
                            checked = automixMixAlbumTracks,
                            onCheckedChange = onAutomixMixAlbumTracksChange,
                        )
                    }
                    item {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.automix_tempo_match_title)) },
                            description = stringResource(R.string.automix_tempo_match_desc),
                            icon = { Icon(painterResource(R.drawable.speed), null) },
                            checked = automixTempoMatch,
                            onCheckedChange = onAutomixTempoMatchChange,
                        )
                    }
                    item {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.automix_art_transition_title)) },
                            description = stringResource(R.string.automix_art_transition_desc),
                            icon = { Icon(painterResource(R.drawable.image), null) },
                            checked = automixArtTransition,
                            onCheckedChange = onAutomixArtTransitionChange,
                        )
                    }
                    item {
                        SwitchPreference(
                            title = { Text(stringResource(R.string.automix_mini_player_art_transition_title)) },
                            description = stringResource(R.string.automix_mini_player_art_transition_desc),
                            icon = { Icon(painterResource(R.drawable.image), null) },
                            checked = automixMiniPlayerArtTransition,
                            onCheckedChange = onAutomixMiniPlayerArtTransitionChange,
                        )
                    }
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.skip_silence)) },
                        icon = { Icon(painterResource(R.drawable.fast_forward), null) },
                        checked = skipSilence,
                        onCheckedChange = onSkipSilenceChange,
                        isEnabled = !audioOffload,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.sleep_timer_fade_out)) },
                        description = stringResource(R.string.sleep_timer_fade_out_desc, sleepTimerFadeOutDurationSeconds),
                        icon = { Icon(painterResource(R.drawable.bedtime), null) },
                        checked = sleepTimerFadeOutEnabled,
                        onCheckedChange = onSleepTimerFadeOutEnabledChange,
                    )
                }

                if (sleepTimerFadeOutEnabled) {
                    item {
                        ListPreference(
                            title = { Text(stringResource(R.string.sleep_timer_fade_out_duration)) },
                            icon = { Icon(painterResource(R.drawable.timer), null) },
                            selectedValue = sleepTimerFadeOutDurationSeconds,
                            values = listOf(30, 60, 90, 120),
                            valueText = { stringResource(R.string.seconds_short, it) },
                            onValueSelected = onSleepTimerFadeOutDurationSecondsChange,
                        )
                    }
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.smart_track_buffering)) },
                        description = stringResource(R.string.smart_track_buffering_desc),
                        icon = { Icon(painterResource(R.drawable.download), null) },
                        checked = smartTrackBuffering,
                        onCheckedChange = onSmartTrackBufferingChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.audio_normalization)) },
                        icon = { Icon(painterResource(R.drawable.volume_up), null) },
                        checked = audioNormalization,
                        onCheckedChange = onAudioNormalizationChange,
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.audio_effects_title)) },
                        description = stringResource(R.string.audio_effects_desc),
                        icon = { Icon(painterResource(R.drawable.waves), null) },
                        onClick = { navController.navigate("settings/audio_effects") },
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.audio_offload)) },
                        description = stringResource(R.string.audio_offload_desc),
                        icon = { Icon(painterResource(R.drawable.speed), null) },
                        checked = audioOffload,
                        onCheckedChange = { enabled ->
                            onAudioOffloadChange(enabled)
                            if (enabled) {
                                onSkipSilenceChange(false)
                                onCrossfadeEnabledChange(false)
                                onSpatialAudioEnabledChange(false)
                            }
                        },
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.player_section_playback_controls)) {
                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.play_alongside_other_apps)) },
                        description = stringResource(R.string.play_alongside_other_apps_desc),
                        icon = { Icon(painterResource(R.drawable.layers), null) },
                        checked = playAlongsideOtherApps,
                        onCheckedChange = onPlayAlongsideOtherAppsChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.pause_on_device_mute)) },
                        description = stringResource(R.string.pause_on_device_mute_desc),
                        icon = { Icon(painterResource(R.drawable.volume_off), null) },
                        checked = pauseOnDeviceMute,
                        onCheckedChange = onPauseOnDeviceMuteChange,
                    )
                }

                item(visible = pauseOnDeviceMute) {
                    val disabledLabel = stringResource(R.string.device_mute_recovery_volume_disabled)
                    val percentageFormat = stringResource(R.string.percentage_format)
                    val recoveryVolumeText =
                        remember(percentageFormat, disabledLabel) {
                            { value: Int ->
                                if (value == 0) {
                                    disabledLabel
                                } else {
                                    String.format(percentageFormat, value)
                                }
                            }
                        }
                    NumberPickerPreference(
                        title = { Text(stringResource(R.string.device_mute_recovery_volume)) },
                        icon = { Icon(painterResource(R.drawable.volume_up), null) },
                        value = deviceMutePlaybackRecoveryVolume,
                        onValueChange = onDeviceMutePlaybackRecoveryVolumeChange,
                        minValue = 0,
                        maxValue = 100,
                        valueText = recoveryVolumeText,
                        isEnabled = pauseOnDeviceMute,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.auto_start_on_bluetooth)) },
                        description = stringResource(R.string.auto_start_on_bluetooth_desc),
                        icon = { Icon(painterResource(R.drawable.bluetooth), null) },
                        checked = autoStartOnBluetooth,
                        onCheckedChange = onAutoStartOnBluetoothChange,
                    )
                }

                item {
                    SliderPreference(
                        title = { Text(stringResource(R.string.history_duration)) },
                        icon = { Icon(painterResource(R.drawable.history), null) },
                        value = historyDuration,
                        onValueChange = onHistoryDurationChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.auto_skip_next_on_error)) },
                        description = stringResource(R.string.auto_skip_next_on_error_desc),
                        icon = { Icon(painterResource(R.drawable.skip_next), null) },
                        checked = autoSkipNextOnError,
                        onCheckedChange = onAutoSkipNextOnErrorChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.filter_ai_songs_title)) },
                        description = stringResource(R.string.filter_ai_songs_desc),
                        icon = { Icon(painterResource(R.drawable.filter_alt), null) },
                        checked = filterAiSongs,
                        onCheckedChange = onFilterAiSongsChange,
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.player_section_queue)) {
                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.persistent_queue)) },
                        description = stringResource(R.string.persistent_queue_desc),
                        icon = { Icon(painterResource(R.drawable.queue_music), null) },
                        checked = persistentQueue,
                        onCheckedChange = onPersistentQueueChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.permanent_shuffle)) },
                        description = stringResource(R.string.permanent_shuffle_desc),
                        icon = { Icon(painterResource(R.drawable.shuffle), null) },
                        checked = permanentShuffle,
                        onCheckedChange = onPermanentShuffleChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.dont_repeat_songs_in_session_title)) },
                        description = stringResource(R.string.dont_repeat_songs_in_session_desc),
                        icon = { Icon(painterResource(R.drawable.history), null) },
                        checked = dontRepeatSongsInSession,
                        onCheckedChange = onDontRepeatSongsInSessionChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.artist_signatures_title)) },
                        description = stringResource(R.string.artist_signatures_desc),
                        icon = { Icon(painterResource(R.drawable.artist), null) },
                        checked = artistSignaturesEnabled,
                        onCheckedChange = onArtistSignaturesEnabledChange,
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.artist_separators)) },
                        description = artistSeparators.map { "\"$it\"" }.joinToString("  "),
                        icon = { Icon(painterResource(R.drawable.artist), null) },
                        onClick = { showArtistSeparatorsDialog = true },
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.manage_playlist_tags)) },
                        description = stringResource(R.string.manage_playlist_tags_desc),
                        icon = { Icon(painterResource(R.drawable.style), null) },
                        onClick = { showTagsManagementDialog = true },
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.player_section_downloads)) {
                item {
                    val context = LocalContext.current
                    val sharedPrefs = remember {
                        context.getSharedPreferences("sekai_tune_prefs", android.content.Context.MODE_PRIVATE)
                    }
                    var selectedFormat by remember {
                        mutableStateOf(sharedPrefs.getString("audio_format", "mp3") ?: "mp3")
                    }
                    val formats = remember { listOf("mp3", "m4a", "flac", "opus") }

                    ListPreference(
                        title = { Text(stringResource(R.string.download_format)) },
                        icon = { Icon(painterResource(R.drawable.music_note), null) },
                        selectedValue = selectedFormat,
                        values = formats,
                        valueText = { it.uppercase() },
                        onValueSelected = { format ->
                            selectedFormat = format
                            sharedPrefs.edit().putString("audio_format", format).apply()
                        },
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.auto_download_on_like)) },
                        description = stringResource(R.string.auto_download_on_like_desc),
                        icon = { Icon(painterResource(R.drawable.download), null) },
                        checked = autoDownloadOnLike,
                        onCheckedChange = onAutoDownloadOnLikeChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.external_downloader)) },
                        description = stringResource(R.string.external_downloader_desc),
                        icon = { Icon(painterResource(R.drawable.download), null) },
                        checked = externalDownloaderEnabled,
                        onCheckedChange = onExternalDownloaderEnabledChange,
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.external_downloader_package)) },
                        description = externalDownloaderPackage.ifEmpty { stringResource(R.string.external_downloader_package_desc) },
                        icon = { Icon(painterResource(R.drawable.integration), null) },
                        onClick = { showExternalDownloaderPackageDialog = true },
                        isEnabled = externalDownloaderEnabled,
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.player_section_system)) {
                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.stop_music_on_task_clear)) },
                        icon = { Icon(painterResource(R.drawable.clear_all), null) },
                        checked = stopMusicOnTaskClear,
                        onCheckedChange = onStopMusicOnTaskClearChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.wakelock)) },
                        description = stringResource(R.string.wakelock_desc),
                        icon = { Icon(painterResource(R.drawable.bolt), null) },
                        checked = wakelockEnabled,
                        onCheckedChange = onWakelockChange,
                    )
                }
            }

            Spacer(
                Modifier.windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)
                ).padding(bottom = SettingsDimensions.ScreenBottomPadding)
            )
        }
    }
}




