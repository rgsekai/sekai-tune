/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rgsekai.sekaitune.ui.player

import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.database.ContentObserver
import android.graphics.Bitmap
import android.media.AudioManager
import android.media.audiofx.AudioEffect
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import moe.rgsekai.sekaitune.ui.component.backdrop.backdrops.LayerBackdrop
import moe.rgsekai.sekaitune.ui.component.LocalAppBackdrop
import moe.rgsekai.sekaitune.ui.component.PillSlider
import moe.rgsekai.sekaitune.ui.component.backdrop.backdrops.layerBackdrop
import moe.rgsekai.sekaitune.ui.component.backdrop.backdrops.rememberLayerBackdrop
import moe.rgsekai.sekaitune.ui.component.backdrop.drawPlainBackdrop
import moe.rgsekai.sekaitune.ui.component.backdrop.effects.blur
import androidx.compose.ui.graphics.RectangleShape
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.clickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedIconButton
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.graphics.drawable.toBitmap
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player.STATE_BUFFERING
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Player.STATE_READY
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.navigation.NavController
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.LocalDownloadUtil
import moe.rgsekai.sekaitune.LocalPlayerConnection
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.canvas.CanvasRequestPolicy
import moe.rgsekai.sekaitune.canvas.CanvasSource
import moe.rgsekai.sekaitune.canvas.models.CanvasArtwork
import moe.rgsekai.sekaitune.constants.CanvasFallbackKey
import moe.rgsekai.sekaitune.constants.CanvasMeteredKey
import moe.rgsekai.sekaitune.constants.CanvasPriorityOrderKey
import moe.rgsekai.sekaitune.constants.CanvasSourceKey
import moe.rgsekai.sekaitune.constants.CanvasWifiOnlyKey
import moe.rgsekai.sekaitune.constants.SekaiTuneCanvasKey
import moe.rgsekai.sekaitune.constants.AutomixArtTransitionKey
import moe.rgsekai.sekaitune.constants.VideoModeActiveKey
import moe.rgsekai.sekaitune.constants.VideoModeFullScreenKey
import moe.rgsekai.sekaitune.constants.SpotifySpDcKey
import moe.rgsekai.sekaitune.constants.BackdropBlurAmountKey
import moe.rgsekai.sekaitune.constants.BackdropEnabledKey
import moe.rgsekai.sekaitune.constants.BlurRadiusKey
import moe.rgsekai.sekaitune.constants.DarkModeKey
import moe.rgsekai.sekaitune.constants.DisableBlurKey
import moe.rgsekai.sekaitune.constants.EnableHapticFeedbackKey
import moe.rgsekai.sekaitune.constants.MaxCanvasCacheSizeKey
import moe.rgsekai.sekaitune.constants.QueuePeekHeight
import moe.rgsekai.sekaitune.constants.ShowOneLineLyricsKey
import moe.rgsekai.sekaitune.constants.ThemeBackdropMode
import moe.rgsekai.sekaitune.constants.ThemeBackdropModeKey
import moe.rgsekai.sekaitune.constants.ThemeBackdropBlurEnabledKey
import moe.rgsekai.sekaitune.constants.ThemeBackdropBlurStrengthKey
import moe.rgsekai.sekaitune.ui.theme.PlayerBackgroundColorUtils
import moe.rgsekai.sekaitune.constants.ThumbnailCornerRadiusKey
import moe.rgsekai.sekaitune.di.LyricsHelperEntryPoint
import moe.rgsekai.sekaitune.lyrics.LyricsFetchManager
import dagger.hilt.android.EntryPointAccessors
import moe.rgsekai.sekaitune.extensions.metadata
import moe.rgsekai.sekaitune.extensions.togglePlayPause
import moe.rgsekai.sekaitune.extensions.toggleRepeatMode
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.ui.component.BottomSheet
import moe.rgsekai.sekaitune.ui.component.BottomSheetState
import moe.rgsekai.sekaitune.ui.component.LocalBottomSheetPageState
import moe.rgsekai.sekaitune.ui.component.LocalMenuState
import moe.rgsekai.sekaitune.ui.component.rememberBottomSheetState
import moe.rgsekai.sekaitune.ui.menu.EqualizerDialog
import moe.rgsekai.sekaitune.ui.menu.PlayerMenu
import moe.rgsekai.sekaitune.ui.screens.settings.DarkMode
import moe.rgsekai.sekaitune.ui.theme.PlayerColorExtractor
import moe.rgsekai.sekaitune.constants.PlayerDesignStyleKey
import moe.rgsekai.sekaitune.db.entities.codecLabel
import moe.rgsekai.sekaitune.db.entities.formattedBitrate
import moe.rgsekai.sekaitune.ui.player.bento.BentoPlayerContent
import moe.rgsekai.sekaitune.ui.player.flagship.FlagshipPlayerContent
import moe.rgsekai.sekaitune.ui.player.glass.GlassPlayerContent
import moe.rgsekai.sekaitune.ui.player.phonograph.PhonographPlayerContent
import moe.rgsekai.sekaitune.ui.player.poster.PosterPlayerContent
import moe.rgsekai.sekaitune.ui.player.reel.StudioReelPlayerContent
import moe.rgsekai.sekaitune.ui.player.retro.RetroCassettePlayerContent
import moe.rgsekai.sekaitune.ui.player.retro.RetroPlayerContent
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import moe.rgsekai.sekaitune.ui.player.styles.PlayerStyle
import moe.rgsekai.sekaitune.ui.player.wave.WavePlayerContent
import moe.rgsekai.sekaitune.ui.utils.ShowMediaInfo
import moe.rgsekai.sekaitune.ui.utils.highRes
import moe.rgsekai.sekaitune.ui.utils.resize
import moe.rgsekai.sekaitune.utils.ImageBlurUtils
import moe.rgsekai.sekaitune.utils.makeTimeString
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberLowDataModeActive
import moe.rgsekai.sekaitune.utils.rememberPreference
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt
import kotlin.math.roundToLong

private const val SeekbarSettleToleranceMs = 1_500L
private const val V7BackdropMinArtworkSizePx = 1_024
private const val V7BackdropMaxArtworkSizePx = 2_048
private const val V7BackdropBlurDp = 44
private const val V7BackdropBlurScale = 1.18f
private const val V7BackdropArtworkOverscanFactor = 1.15f
private const val V7SharpStagePortraitFraction = 0.62f
private const val V7SharpStageLandscapeFraction = 0.58f
private const val V7BackdropOverlapDp = 72
private const val V7SharpStageBottomScrimStartFraction = 0.40f
private const val V7BackdropFloorBlackStartFraction = 0.88f
private const val V8BackdropArtworkSizePx = 1_024

@Stable
internal class DeviceMusicVolumeController(
    private val audioManager: AudioManager,
) {
    private var minVolume by mutableIntStateOf(readMinVolume())
    private var maxVolume by mutableIntStateOf(readMaxVolume())
    var volumeFraction by mutableFloatStateOf(readVolumeFraction())
        private set

    fun refresh() {
        minVolume = readMinVolume()
        maxVolume = readMaxVolume()
        volumeFraction = readVolumeFraction()
    }

    @JvmName("setDeviceMusicVolumeFraction")
    fun setVolumeFraction(fraction: Float) {
        val safeFraction = fraction.takeIf { it.isFinite() }?.coerceIn(0f, 1f) ?: volumeFraction
        val volumeRange = (maxVolume - minVolume).coerceAtLeast(1)
        val targetVolume =
            (minVolume + (safeFraction * volumeRange).roundToInt())
                .coerceIn(minVolume, maxVolume)

        audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
        refresh()
    }

    private fun readVolumeFraction(): Float {
        val currentVolume = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
        val volumeRange = (maxVolume - minVolume).coerceAtLeast(1)
        return ((currentVolume - minVolume).toFloat() / volumeRange.toFloat()).coerceIn(0f, 1f)
    }

    private fun readMaxVolume(): Int {
        val streamMinVolume = readMinVolume()
        return audioManager
            .getStreamMaxVolume(AudioManager.STREAM_MUSIC)
            .coerceAtLeast(streamMinVolume + 1)
    }

    private fun readMinVolume(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            audioManager.getStreamMinVolume(AudioManager.STREAM_MUSIC)
        } else {
            0
        }
}

@Composable
internal fun rememberDeviceMusicVolumeController(): DeviceMusicVolumeController {
    val context = LocalContext.current
    val audioManager =
        remember(context) {
            context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
        }
    val controller =
        remember(audioManager) {
            DeviceMusicVolumeController(audioManager)
        }

    DisposableEffect(context, controller) {
        val observer =
            object : ContentObserver(Handler(Looper.getMainLooper())) {
                override fun onChange(selfChange: Boolean) {
                    controller.refresh()
                }
            }
        val contentResolver = context.applicationContext.contentResolver
        contentResolver.registerContentObserver(Settings.System.CONTENT_URI, true, observer)
        controller.refresh()
        onDispose {
            contentResolver.unregisterContentObserver(observer)
        }
    }

    return controller
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BottomSheetPlayer(
    state: BottomSheetState,
    navController: NavController,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
    playerBackdrop: LayerBackdrop? = null,
) {
    val context = LocalContext.current
    val menuState = LocalMenuState.current

    val bottomSheetPageState = LocalBottomSheetPageState.current

    val playerConnection = LocalPlayerConnection.current ?: return



    val (disableBlur) = rememberPreference(DisableBlurKey, false)
    val (blurRadius) = rememberPreference(BlurRadiusKey, 48f)
    val (themeBackdropMode) = rememberEnumPreference(ThemeBackdropModeKey, defaultValue = ThemeBackdropMode.GLOW_ANIMATED)
    val (themeBackdropBlurEnabled) = rememberPreference(ThemeBackdropBlurEnabledKey, defaultValue = false)
    val (themeBackdropBlurStrength) = rememberPreference(ThemeBackdropBlurStrengthKey, defaultValue = 60)
    val (showCodecOnPlayer) = rememberPreference(booleanPreferencesKey("show_codec_on_player"), false)
    val (savedPlayerStyleId) = rememberPreference(PlayerDesignStyleKey, defaultValue = PlayerStyle.DEFAULT.id)
    val activePlayerStyle = remember(savedPlayerStyleId) { PlayerStyle.fromPreference(savedPlayerStyleId) }


    val isSystemInDarkTheme = isSystemInDarkTheme()
    val darkTheme by rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val useDarkTheme =
        remember(darkTheme, isSystemInDarkTheme) {
            if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
        }

    val useBlackBackground =
        remember(isSystemInDarkTheme, darkTheme, pureBlack) {
            val useDarkTheme =
                if (darkTheme == DarkMode.AUTO) isSystemInDarkTheme else darkTheme == DarkMode.ON
            useDarkTheme && pureBlack
        }
    val backgroundColor =
        if (useBlackBackground && state.value > state.collapsedBound) {
            val progress =
                ((state.value - state.collapsedBound) / (state.expandedBound - state.collapsedBound))
                    .coerceIn(0f, 1f)
            Color.Black.copy(alpha = progress)
        } else {
            val progress =
                ((state.value - state.collapsedBound) / (state.expandedBound - state.collapsedBound))
                    .coerceIn(0f, 1f)
            MaterialTheme.colorScheme.surfaceContainer.copy(alpha = progress)
        }

    val playbackState by playerConnection.playbackState.collectAsStateWithLifecycle()
    val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    val isRadio = mediaMetadata?.id?.startsWith(moe.rgsekai.sekaitune.extensions.RadioMediaIdPrefix) == true
    val currentSong by playerConnection.currentSong.collectAsStateWithLifecycle(initialValue = null)
    val currentRadioLiked by playerConnection.currentRadioLiked.collectAsStateWithLifecycle()
    val currentSongLiked = if (isRadio) currentRadioLiked else currentSong?.song?.liked == true
    val queueTitle by playerConnection.queueTitle.collectAsStateWithLifecycle()
    val currentFormat by playerConnection.currentFormat.collectAsStateWithLifecycle(initialValue = null)
    val queueWindows by playerConnection.queueWindows.collectAsStateWithLifecycle()
    val currentWindowIndex by playerConnection.currentWindowIndex.collectAsStateWithLifecycle()
    val deviceMusicVolumeController = rememberDeviceMusicVolumeController()
    val onPlayerVolumeChange =
        remember(deviceMusicVolumeController) {
            { volume: Float ->
                deviceMusicVolumeController.setVolumeFraction(volume)
            }
        }

    val repeatMode by playerConnection.repeatMode.collectAsStateWithLifecycle()
    val shuffleModeEnabled by playerConnection.shuffleModeEnabled.collectAsStateWithLifecycle()

    val canSkipPrevious by playerConnection.canSkipPrevious.collectAsStateWithLifecycle()
    val canSkipNext by playerConnection.canSkipNext.collectAsStateWithLifecycle()

    val (thumbnailCornerRadius) = rememberPreference(ThumbnailCornerRadiusKey, defaultValue = 8f)
    val SekaiTuneCanvasEnabled by rememberPreference(SekaiTuneCanvasKey, true)
    val automixArtTransitionEnabled by rememberPreference(AutomixArtTransitionKey, defaultValue = true)
    val automixArtState by playerConnection.automixArtState.collectAsStateWithLifecycle()
    var inlineVideoActive by rememberPreference(VideoModeActiveKey, defaultValue = false)
    val canvasPriorityRaw by rememberPreference(CanvasPriorityOrderKey, "")
    val canvasPriorityOrder = remember(canvasPriorityRaw) { CanvasSource.parsePriorityOrder(canvasPriorityRaw) }
    val ytPriorityIndex = remember(canvasPriorityOrder) { canvasPriorityOrder.indexOf(CanvasSource.YOUTUBE_VIDEO) }
    val beforeYtSources = remember(canvasPriorityOrder, ytPriorityIndex) {
        if (ytPriorityIndex >= 0) canvasPriorityOrder.take(ytPriorityIndex) else canvasPriorityOrder
    }
    val afterYtSources = remember(canvasPriorityOrder, ytPriorityIndex) {
        if (ytPriorityIndex >= 0) canvasPriorityOrder.drop(ytPriorityIndex + 1) else emptyList()
    }
    val canvasMetered by rememberPreference(CanvasMeteredKey, true)
    val canvasWifiOnly by rememberPreference(CanvasWifiOnlyKey, false)
    val canvasFallback by rememberPreference(CanvasFallbackKey, true)
    val spotifySpDc by rememberPreference(SpotifySpDcKey, "")
    val lowDataModeActive = rememberLowDataModeActive()
    val isWifiConnected = moe.rgsekai.sekaitune.utils.rememberIsWifiConnected()
    val (maxCanvasCacheSize, _) =
        rememberPreference(
            key = MaxCanvasCacheSizeKey,
            defaultValue = 256,
        )

    val showOneLineLyrics = true
    val lyricsHelper =
        remember(context) {
            EntryPointAccessors
                .fromApplication(
                    context.applicationContext,
                    LyricsHelperEntryPoint::class.java,
                ).lyricsHelper()
        }

    val lyricsNeeded = (showOneLineLyrics || activePlayerStyle == PlayerStyle.POSTER || activePlayerStyle == PlayerStyle.WAVE) && !isRadio
    LaunchedEffect(mediaMetadata?.id, lyricsNeeded, state.isExpandedOrExpanding) {
        val currentMeta = mediaMetadata ?: return@LaunchedEffect
        if (!lyricsNeeded || !state.isExpandedOrExpanding) return@LaunchedEffect
        LyricsFetchManager.fetchLyricsForSong(
            context = context,
            database = playerConnection.database,
            lyricsHelper = lyricsHelper,
            mediaMetadata = currentMeta,
        )
    }


    LaunchedEffect(maxCanvasCacheSize) {
        CanvasArtworkPlaybackCache.setMaxSize(maxCanvasCacheSize)
    }

    var position by rememberSaveable(mediaMetadata?.id) {
        mutableLongStateOf(playerConnection.player.currentPosition)
    }
    var duration by rememberSaveable(mediaMetadata?.id) {
        mutableLongStateOf(playerConnection.player.duration)
    }
    var lyricsSyncOffset by rememberSaveable(mediaMetadata?.id) {
        mutableIntStateOf(0)
    }
    var sliderPosition by remember(mediaMetadata?.id) {
        mutableStateOf<Long?>(null)
    }
    var isUserSeeking by remember(mediaMetadata?.id) {
        mutableStateOf(false)
    }

    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }

    // Previous background states for smooth transitions
    var previousThumbnailUrl by remember { mutableStateOf<String?>(null) }
    var previousGradientColors by remember { mutableStateOf<List<Color>>(emptyList()) }

    // Cache for gradient colors to prevent re-extraction for same songs
    val gradientColorsCache = remember { mutableMapOf<String, List<Color>>() }

    // Default gradient colors for fallback
    val defaultGradientColors = listOf(MaterialTheme.colorScheme.surface, MaterialTheme.colorScheme.surfaceVariant)
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()

    // Update previous states when media changes
    LaunchedEffect(mediaMetadata?.id) {
        val currentThumbnail = mediaMetadata?.thumbnailUrl
        if (currentThumbnail != previousThumbnailUrl) {
            previousThumbnailUrl = currentThumbnail
            previousGradientColors = gradientColors
        }
    }

    LaunchedEffect(mediaMetadata?.id) {
        val currentMetadata = mediaMetadata
            if (currentMetadata != null && currentMetadata.thumbnailUrl != null) {
                // Check cache first
                val cachedColors = gradientColorsCache[currentMetadata.id]
                if (cachedColors != null) {
                    gradientColors = cachedColors
                } else {
                    val request =
                        ImageRequest
                            .Builder(context)
                            .data(currentMetadata.thumbnailUrl)
                            .memoryCacheKey(currentMetadata.thumbnailUrl)
                            .diskCacheKey(currentMetadata.thumbnailUrl)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                            .allowHardware(false)
                            .build()

                    val result =
                        runCatching {
                            withContext(Dispatchers.IO) {
                                context.imageLoader.execute(request)
                            }
                        }.getOrNull()

                    if (result != null) {
                        val bitmap = result.image?.toBitmap()
                        if (bitmap != null) {
                            val palette =
                                withContext(Dispatchers.Default) {
                                    Palette
                                        .from(bitmap)
                                        .maximumColorCount(PlayerColorExtractor.Config.MAX_COLOR_COUNT)
                                        .resizeBitmapArea(PlayerColorExtractor.Config.BITMAP_AREA)
                                        .generate()
                                }

                            val extractedColors =
                                PlayerColorExtractor.extractGradientColors(
                                    palette = palette,
                                    fallbackColor = fallbackColor,
                                )

                            gradientColorsCache[currentMetadata.id] = extractedColors
                            gradientColors = extractedColors
                        } else {
                            gradientColors = defaultGradientColors
                        }
                    } else {
                        gradientColors = defaultGradientColors
                    }
                }
            } else {
                gradientColors = emptyList()
            }
        }

    val changeBound = state.expandedBound / 3

    val TextBackgroundColor = Color.White
    val icBackgroundColor = Color.Black
    val textButtonColor = Color.White
    val iconButtonColor = Color.Black

    val download by LocalDownloadUtil.current
        .getDownload(mediaMetadata?.id ?: "", mediaMetadata?.matchedCatalogId)
        .collectAsStateWithLifecycle(initialValue = null)

    val sleepTimerEnabled =
        remember(
            playerConnection.service.sleepTimer.triggerTime,
            playerConnection.service.sleepTimer.pauseWhenSongEnd,
        ) {
            playerConnection.service.sleepTimer.isActive
        }

    var sleepTimerTimeLeft by remember {
        mutableLongStateOf(0L)
    }

    LaunchedEffect(sleepTimerEnabled) {
        if (sleepTimerEnabled) {
            while (isActive) {
                sleepTimerTimeLeft =
                    if (playerConnection.service.sleepTimer.pauseWhenSongEnd) {
                        playerConnection.player.duration - playerConnection.player.currentPosition
                    } else {
                        playerConnection.service.sleepTimer.triggerTime - System.currentTimeMillis()
                    }
                delay(1000L)
            }
        }
    }

    var showSleepTimerDialog by remember {
        mutableStateOf(false)
    }

    var sleepTimerValue by remember {
        mutableFloatStateOf(30f)
    }
    if (showSleepTimerDialog) {
        moe.rgsekai.sekaitune.ui.component.DefaultDialog(
            onDismiss = { showSleepTimerDialog = false },
            icon = {
                Icon(
                    painter = painterResource(R.drawable.bedtime),
                    contentDescription = null,
                )
            },
            title = { Text(stringResource(R.string.sleep_timer)) },
            buttons = {
                TextButton(
                    onClick = { showSleepTimerDialog = false },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(android.R.string.cancel))
                }
                TextButton(
                    onClick = {
                        showSleepTimerDialog = false
                        playerConnection.service.sleepTimer.start(sleepTimerValue.roundToInt())
                    },
                    shapes = ButtonDefaults.shapes(),
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text =
                        pluralStringResource(
                            R.plurals.minute,
                            sleepTimerValue.roundToInt(),
                            sleepTimerValue.roundToInt(),
                        ),
                    style = MaterialTheme.typography.bodyLarge,
                )

                PillSlider(
                    value = sleepTimerValue,
                    onValueChange = { sleepTimerValue = it },
                    valueRange = 5f..120f,
                    steps = (120 - 5) / 5 - 1,
                )

                OutlinedIconButton(
                    onClick = {
                        showSleepTimerDialog = false
                        playerConnection.service.sleepTimer.start(-1)
                    },
                ) {
                    Text(stringResource(R.string.end_of_song))
                }
            }
        }
    }

    var showChoosePlaylistDialog by rememberSaveable {
        mutableStateOf(false)
    }

    LaunchedEffect(mediaMetadata?.id, playbackState, isPlaying, state.isExpandedOrExpanding) {
        val startTime = SystemClock.elapsedRealtime()
        if (playbackState == STATE_READY || playbackState == STATE_BUFFERING) {
            val initialPos = playerConnection.player.currentPosition
            val initialDur = playerConnection.player.duration
            position = initialPos
            if (initialDur > 0L && initialDur != C.TIME_UNSET) {
                duration = initialDur
            } else {
                mediaMetadata?.let {
                    val metaDuration = it.duration.toLong() * 1000
                    if (metaDuration > 0) duration = metaDuration
                }
            }
            while (isActive && (isPlaying || playbackState == STATE_BUFFERING)) {
                val isTransitioning = playerConnection.player.currentMediaItem?.mediaId != mediaMetadata?.id
                val currentPlayerPosition = playerConnection.player.currentPosition
                val currentPlayerDuration = playerConnection.player.duration

                if (isTransitioning) {
                    val elapsedSinceStart = SystemClock.elapsedRealtime() - startTime
                    position = elapsedSinceStart
                    mediaMetadata?.let {
                        val metaDuration = it.duration.toLong() * 1000
                        duration = if (metaDuration > 0) metaDuration else 0L
                    }
                } else {
                    position = currentPlayerPosition
                    if (currentPlayerDuration > 0L && currentPlayerDuration != C.TIME_UNSET) {
                        duration = currentPlayerDuration
                    }
                    if (!isUserSeeking) {
                        sliderPosition?.let { targetPosition ->
                            val clampedTargetPosition =
                                when {
                                    currentPlayerDuration > 0L && currentPlayerDuration != C.TIME_UNSET -> {
                                        targetPosition.coerceIn(0L, currentPlayerDuration)
                                    }

                                    else -> {
                                        targetPosition.coerceAtLeast(0L)
                                    }
                                }
                            if (abs(currentPlayerPosition - clampedTargetPosition) <= SeekbarSettleToleranceMs) {
                                sliderPosition = null
                            }
                        }
                    }
                }
                val delayMs = if (!state.isExpandedOrExpanding) 200L else 100L
                delay(delayMs)
            }
        } else if (playbackState == STATE_ENDED) {
            val currentPlayerDuration = playerConnection.player.duration
            if (currentPlayerDuration > 0L && currentPlayerDuration != C.TIME_UNSET) {
                duration = currentPlayerDuration
                position = currentPlayerDuration
            } else {
                mediaMetadata?.let {
                    val metaDuration = it.duration.toLong() * 1000
                    if (metaDuration > 0) {
                        duration = metaDuration
                        position = metaDuration
                    }
                }
            }
        } else {
            mediaMetadata?.let {
                val metaDuration = it.duration.toLong() * 1000
                duration = if (metaDuration > 0) metaDuration else 0L
            }
            val currentPlayerPosition = playerConnection.player.currentPosition
            if (sliderPosition == null && currentPlayerPosition >= 0L) {
                position = currentPlayerPosition
            }
        }
    }

    val dynamicQueuePeekHeight =
        when {
            activePlayerStyle == PlayerStyle.WAVE -> 46.dp
            activePlayerStyle != PlayerStyle.IMMERSIVE -> 0.dp
            showCodecOnPlayer -> 88.dp
            else -> QueuePeekHeight
        }

    val dismissedBound = dynamicQueuePeekHeight + WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()

    val queueSheetState =
        rememberBottomSheetState(
            dismissedBound = dismissedBound,
            expandedBound = state.expandedBound,
            collapsedBound = dismissedBound,
            initialAnchor = 0,
        )

    var isLyricsScreenVisible by rememberSaveable {
        mutableStateOf(false)
    }
    var showEqualizerDialog by rememberSaveable {
        mutableStateOf(false)
    }
    val systemEqualizerLauncher =
        rememberLauncherForActivityResult(
            ActivityResultContracts.StartActivityForResult(),
        ) {}
    if (showEqualizerDialog) {
        EqualizerDialog(
            onDismiss = { showEqualizerDialog = false },
            openSystemEqualizer = {
                val intent =
                    Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL).apply {
                        putExtra(
                            AudioEffect.EXTRA_AUDIO_SESSION,
                            playerConnection.localPlayer.audioSessionId,
                        )
                        putExtra(AudioEffect.EXTRA_PACKAGE_NAME, context.packageName)
                        putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
                    }
                if (intent.resolveActivity(context.packageManager) != null) {
                    systemEqualizerLauncher.launch(intent)
                }
            },
        )
    }
    var isFullScreenVideo by rememberPreference(VideoModeFullScreenKey, defaultValue = false)
    val isInPip = moe.rgsekai.sekaitune.ui.player.video.LocalInPipMode.current
    val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current

    // When leaving PiP:
    // If the activity is stopped/finishing (user clicked 'X' to close PiP), exit full screen video mode
    // so when returning to the app later, it restores the previous player style.
    DisposableEffect(isInPip) {
        onDispose {
            if (isInPip && !lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.STARTED)) {
                isFullScreenVideo = false
            }
        }
    }
    val openQueue =
        remember(state, queueSheetState) {
            {
                isLyricsScreenVisible = false
                if (!state.isExpandedOrExpanding) {
                    state.expandSoft()
                }
                queueSheetState.expandSoft()
            }
        }

    BackHandler(
        enabled =
            isFullScreenVideo ||
                queueSheetState.isExpandedOrExpanding ||
                state.isExpandedOrExpanding,
    ) {
        when {
            isFullScreenVideo -> isFullScreenVideo = false
            isLyricsScreenVisible && state.isExpandedOrExpanding -> isLyricsScreenVisible = false
            queueSheetState.isExpandedOrExpanding -> queueSheetState.collapseSoft()
            state.isExpandedOrExpanding -> state.collapseSoft()
        }
    }

    val focusRequester = remember { FocusRequester() }

    LaunchedEffect(state.isExpanded) {
        if (state.isExpanded) {
            focusRequester.requestFocus()
        }
    }

    BottomSheet(
        state = state,
        modifier =
            modifier
                .focusRequester(focusRequester)
                .focusable()
                .onKeyEvent { keyEvent ->
                    if (keyEvent.type != KeyEventType.KeyDown || state.isCollapsed) return@onKeyEvent false

                    when (keyEvent.key) {
                        Key.DirectionLeft -> {
                            playerConnection.player.seekTo((playerConnection.player.currentPosition - 5000L).coerceAtLeast(0))
                            true
                        }

                        Key.DirectionRight -> {
                            playerConnection.player.seekTo(
                                (playerConnection.player.currentPosition + 5000L).coerceAtMost(playerConnection.player.duration),
                            )
                            true
                        }

                        Key.DirectionUp -> {
                            deviceMusicVolumeController.setVolumeFraction(
                                (deviceMusicVolumeController.volumeFraction + 0.05f).coerceAtMost(1f),
                            )
                            true
                        }

                        Key.DirectionDown -> {
                            deviceMusicVolumeController.setVolumeFraction(
                                (deviceMusicVolumeController.volumeFraction - 0.05f).coerceAtLeast(0f),
                            )
                            true
                        }

                        Key.Spacebar -> {
                            playerConnection.player.togglePlayPause()
                            true
                        }

                        Key.N -> {
                            if (keyEvent.isShiftPressed) {
                                playerConnection.seekToNext()
                                true
                            } else {
                                false
                            }
                        }

                        Key.P -> {
                            if (keyEvent.isShiftPressed) {
                                playerConnection.seekToPrevious()
                                true
                            } else {
                                false
                            }
                        }

                        Key.L -> {
                            playerConnection.toggleLike()
                            true
                        }

                        else -> {
                            false
                        }
                    }
                },
        backgroundColor = run {
            val progress =
                ((state.value - state.collapsedBound) / (state.expandedBound - state.collapsedBound))
                    .coerceIn(0f, 1f)
            val fadeProgress =
                if (progress < 0.2f) {
                    ((0.2f - progress) / 0.2f).coerceIn(0f, 1f)
                } else {
                    0f
                }
            Color.Black.copy(alpha = 1f - fadeProgress)
        },
        onDismiss = {
            playerConnection.service.stopAndClearPlayback(clearPersistentState = true)
        },
        collapsedContent = {
            MiniPlayer(
                positionProvider = { position },
                duration = duration,
                pureBlack = pureBlack,
            )
        },
    ) {
        val onSliderValueChange: (Long) -> Unit = {
            isUserSeeking = true
            sliderPosition = it
        }
        val onSliderValueChangeFinished: () -> Unit = {
            sliderPosition?.let {
                val isTransitioning = playerConnection.player.currentMediaItem?.mediaId != mediaMetadata?.id
                if (isTransitioning) {
                    // During crossfade, we want to seek in the NEXT song (the one UI is showing)
                    // The easiest way is to skip to it and then seek
                    playerConnection.player.seekToNext()
                    playerConnection.player.seekTo(it)
                } else {
                    playerConnection.player.seekTo(it)
                }
                position = it
            }
            isUserSeeking = false
        }
        val seekEnabled = duration > 0L && duration != C.TIME_UNSET
        val updatedOnSliderValueChange by rememberUpdatedState(onSliderValueChange)
        val updatedOnSliderValueChangeFinished by rememberUpdatedState(onSliderValueChangeFinished)

        val nextUpMetadata =
            remember(queueWindows, currentWindowIndex) {
                queueWindows.getOrNull(currentWindowIndex + 1)?.mediaItem?.metadata
            }

        val nextMediaItem =
            remember(queueWindows, currentWindowIndex) {
                queueWindows.getOrNull(currentWindowIndex + 1)?.mediaItem
            }

        val configuration = LocalConfiguration.current
        val density = LocalDensity.current
        val backdropArtworkSizePx =
            remember(
                configuration.screenWidthDp,
                configuration.screenHeightDp,
                density.density,
            ) {
                with(density) {
                    (
                        maxOf(configuration.screenWidthDp, configuration.screenHeightDp).dp.toPx() *
                            V7BackdropArtworkOverscanFactor
                    ).roundToInt()
                        .coerceIn(V7BackdropMinArtworkSizePx, V7BackdropMaxArtworkSizePx)
                }
            }

        val storefront =
            remember {
                val country = Locale.getDefault().country
                if (country.length == 2) country.lowercase(Locale.ROOT) else "us"
            }
        val shouldUseV7Canvas = SekaiTuneCanvasEnabled
        val canvasWifiBlocked = canvasWifiOnly && !isWifiConnected
        val shouldFetchV7Canvas = shouldUseV7Canvas && !canvasWifiBlocked && (canvasMetered || !lowDataModeActive)
        val canvasPolicy = remember(canvasPriorityOrder, canvasMetered, canvasFallback, spotifySpDc) {
            CanvasRequestPolicy(
                preferredSource = CanvasSource.ALL,
                allowMetered = canvasMetered,
                allowFallback = canvasFallback,
                spDc = spotifySpDc.takeIf { it.isNotBlank() },
                priorityOrder = canvasPriorityOrder,
            )
        }

        // Proactively preload the next track's artwork (both live animated video & static),
        // caching to disk & memory so automatic song transitions dissolve instantly with 0ms pop-in and no solid background dip.
        LaunchedEffect(
            nextMediaItem,
            currentWindowIndex,
            backdropArtworkSizePx,
            shouldUseV7Canvas,
            shouldFetchV7Canvas,
            canvasPolicy,
            storefront,
        ) {
            val nextItem = nextMediaItem ?: return@LaunchedEffect
            val meta = nextItem.metadata
            val fallbackUrl = meta?.thumbnailUrl?.highRes()
                ?: nextItem.mediaMetadata.artworkUri?.toString()
                ?: nextItem.mediaId.takeIf { it.isNotBlank() }?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }

            withContext(Dispatchers.IO) {
                var resolvedCanvasForNext: CanvasArtwork? = null
                if (shouldUseV7Canvas && nextItem.mediaId.isNotBlank()) {
                    try {
                        val nextArtist = meta?.artists?.firstOrNull()?.name.orEmpty()
                        val nextTitle = meta?.title.orEmpty().ifBlank { nextItem.mediaMetadata.title?.toString().orEmpty() }
                        resolvedCanvasForNext = resolveCanvasArtworkForPlayback(
                            mediaId = nextItem.mediaId,
                            songTitleRaw = nextTitle,
                            artistNameRaw = nextArtist,
                            albumId = meta?.album?.id,
                            albumTitleRaw = meta?.album?.title,
                            storefront = storefront,
                            requireVertical = true,
                            allowNetwork = shouldFetchV7Canvas,
                            canvasPolicy = canvasPolicy,
                            awaitVideoDownload = true,
                        )
                    } catch (_: Exception) {}
                }

                // If live canvas has a static poster or standard artwork exists, preload image variants
                val staticCanvasUrl = resolvedCanvasForNext?.static?.takeIf { it.isNotBlank() }
                val targetArtworkUrl = staticCanvasUrl ?: fallbackUrl

                if (!targetArtworkUrl.isNullOrBlank()) {
                    val urls = listOfNotNull(
                        targetArtworkUrl,
                        targetArtworkUrl.resize(backdropArtworkSizePx, backdropArtworkSizePx),
                        targetArtworkUrl.highRes(),
                    ).distinct()

                    for (targetUrl in urls) {
                        val request = ImageRequest.Builder(context)
                            .data(targetUrl)
                            .memoryCacheKey(targetUrl)
                            .diskCacheKey(targetUrl)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .build()
                        context.imageLoader.enqueue(request)
                    }

                    val mediaId = nextItem.mediaId
                    if (mediaId.isNotBlank() && !gradientColorsCache.containsKey(mediaId)) {
                        val paletteRequest = ImageRequest.Builder(context)
                            .data(targetArtworkUrl)
                            .memoryCacheKey(targetArtworkUrl)
                            .diskCacheKey(targetArtworkUrl)
                            .memoryCachePolicy(CachePolicy.ENABLED)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                            .allowHardware(false)
                            .build()
                        val result = runCatching { context.imageLoader.execute(paletteRequest) }.getOrNull()
                        val bitmap = result?.image?.toBitmap()
                        if (bitmap != null) {
                            val palette = Palette.from(bitmap)
                                .maximumColorCount(PlayerColorExtractor.Config.MAX_COLOR_COUNT)
                                .resizeBitmapArea(PlayerColorExtractor.Config.BITMAP_AREA)
                                .generate()
                            val extractedColors = PlayerColorExtractor.extractGradientColors(
                                palette = palette,
                                fallbackColor = fallbackColor,
                            )
                            gradientColorsCache[mediaId] = extractedColors
                        }
                    }
                }
            }
        }

        val enrichedMetadata =
            remember(mediaMetadata, currentSong, currentWindowIndex) {
                val fallbackItem = playerConnection.player.currentMediaItem
                val fallbackMeta = fallbackItem?.let { item ->
                    (item.localConfiguration?.tag as? MediaMetadata) ?: MediaMetadata(
                        id = item.mediaId,
                        title = item.mediaMetadata.title?.toString() ?: item.mediaId,
                        artists = listOfNotNull(item.mediaMetadata.artist?.toString()?.let { MediaMetadata.Artist(id = null, name = it) }),
                        album = item.mediaMetadata.albumTitle?.toString()?.let { MediaMetadata.Album(id = "", title = it) },
                        thumbnailUrl = item.mediaMetadata.artworkUri?.toString(),
                        duration = (playerConnection.player.duration.takeIf { it > 0 } ?: 0L).toInt() / 1000,
                    )
                }
                val meta = mediaMetadata ?: fallbackMeta ?: return@remember null
                if (meta.album != null) return@remember meta
                val dbAlbum = currentSong?.album
                val dbAlbumId = currentSong?.song?.albumId
                when {
                    dbAlbum != null -> {
                        meta.copy(
                            album = MediaMetadata.Album(id = dbAlbum.id, title = dbAlbum.title),
                        )
                    }

                    dbAlbumId != null -> {
                        meta.copy(
                            album =
                                MediaMetadata.Album(
                                    id = dbAlbumId,
                                    title = currentSong?.song?.albumName.orEmpty(),
                                ),
                        )
                    }

                    else -> {
                        meta
                    }
                }
            }

        val currentArtworkUrl =
            remember(enrichedMetadata, mediaMetadata, currentSong, currentWindowIndex, queueWindows) {
                enrichedMetadata?.thumbnailUrl
                    ?: mediaMetadata?.thumbnailUrl
                    ?: queueWindows.getOrNull(currentWindowIndex)?.mediaItem?.metadata?.thumbnailUrl
                    ?: queueWindows.getOrNull(currentWindowIndex)?.mediaItem?.mediaMetadata?.artworkUri?.toString()
                    ?: currentSong?.song?.thumbnailUrl
                    ?: playerConnection.player.currentMediaItem?.mediaMetadata?.artworkUri?.toString()
                    ?: (playerConnection.player.currentMediaItem?.mediaId?.takeIf { it.isNotBlank() }?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" })
            }

        var v7CanvasArtwork by remember(mediaMetadata?.id, canvasPriorityOrder) {
            mutableStateOf(
                if (beforeYtSources.isNotEmpty()) {
                    mediaMetadata?.id?.takeIf { it.isNotBlank() }?.let { id ->
                        CanvasArtworkPlaybackCache.get(id, preferCachedOnly = true)
                    }
                } else {
                    null
                }
            )
        }
        var beforeYtPhaseComplete by remember(mediaMetadata?.id, canvasPriorityOrder) {
            mutableStateOf(beforeYtSources.isEmpty())
        }
        var afterYtChecked by remember(mediaMetadata?.id, canvasPriorityOrder) {
            mutableStateOf(false)
        }

        LaunchedEffect(shouldUseV7Canvas, shouldFetchV7Canvas, inlineVideoActive, mediaMetadata?.id, beforeYtSources) {
            val metadata = mediaMetadata
            if (!shouldUseV7Canvas || inlineVideoActive || metadata == null) {
                v7CanvasArtwork = null
                beforeYtPhaseComplete = false
                return@LaunchedEffect
            }
            if (beforeYtSources.isEmpty()) {
                beforeYtPhaseComplete = true
                return@LaunchedEffect
            }

            val artistNameRaw =
                metadata.artists
                    .firstOrNull()
                    ?.name
                    .orEmpty()
            val phase1Policy = CanvasRequestPolicy(
                preferredSource = CanvasSource.ALL,
                allowMetered = canvasMetered,
                allowFallback = ytPriorityIndex < 0 && canvasFallback,
                spDc = spotifySpDc.takeIf { it.isNotBlank() },
                priorityOrder = beforeYtSources,
            )
            try {
                v7CanvasArtwork =
                    resolveCanvasArtworkForPlayback(
                        mediaId = metadata.id,
                        songTitleRaw = metadata.title,
                        artistNameRaw = artistNameRaw,
                        albumId = metadata.album?.id,
                        albumTitleRaw = metadata.album?.title,
                        storefront = storefront,
                        requireVertical = true,
                        allowNetwork = shouldFetchV7Canvas,
                        canvasPolicy = phase1Policy,
                    )
            } finally {
                beforeYtPhaseComplete = true
            }
        }

        val hasAnimatedCanvas = !v7CanvasArtwork?.preferredVerticalAnimationUrl.isNullOrBlank() ||
            !v7CanvasArtwork?.preferredAnimationUrl.isNullOrBlank()
        val ytCanvasEnabled = shouldUseV7Canvas && !canvasWifiBlocked && ytPriorityIndex >= 0 && beforeYtPhaseComplete && !hasAnimatedCanvas

        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .then(
                        if (playerBackdrop != null) {
                            Modifier.layerBackdrop(playerBackdrop)
                        } else {
                            Modifier
                        },
                    ),
        ) {


            val queueBackdropColor = MaterialTheme.colorScheme.surface
            val queueBackdrop =
                rememberLayerBackdrop {
                    drawRect(queueBackdropColor)
                    drawContent()
                }

            val currentMediaMetadata = enrichedMetadata ?: mediaMetadata
            val videoLookupEnabled = (ytCanvasEnabled || inlineVideoActive || isFullScreenVideo) && currentMediaMetadata != null
            val videoLookup = rememberSongVideoLookup(
                mediaId = currentMediaMetadata?.id.orEmpty(),
                title = currentMediaMetadata?.title.orEmpty(),
                artist = currentMediaMetadata?.artists?.joinToString { it.name }.orEmpty(),
                isVideoSong = currentMediaMetadata?.isMusicVideo ?: false,
                enabled = videoLookupEnabled,
            )
            // Phase 3: If YouTube video lookup finished with no video, silently upgrade to live motion from remaining priority sources
            LaunchedEffect(ytCanvasEnabled, videoLookup.searching, videoLookup.video, afterYtSources, mediaMetadata?.id, shouldFetchV7Canvas) {
                val metadata = mediaMetadata ?: return@LaunchedEffect
                if (!ytCanvasEnabled || videoLookup.searching || videoLookup.video != null || afterYtSources.isEmpty() || afterYtChecked) {
                    return@LaunchedEffect
                }
                afterYtChecked = true
                val artistNameRaw = metadata.artists.firstOrNull()?.name.orEmpty()
                val phase3Policy = CanvasRequestPolicy(
                    preferredSource = CanvasSource.ALL,
                    allowMetered = canvasMetered,
                    allowFallback = canvasFallback,
                    spDc = spotifySpDc.takeIf { it.isNotBlank() },
                    priorityOrder = afterYtSources,
                )
                val upgraded = resolveCanvasArtworkForPlayback(
                    mediaId = metadata.id,
                    songTitleRaw = metadata.title,
                    artistNameRaw = artistNameRaw,
                    albumId = metadata.album?.id,
                    albumTitleRaw = metadata.album?.title,
                    storefront = storefront,
                    requireVertical = true,
                    allowNetwork = shouldFetchV7Canvas,
                    canvasPolicy = phase3Policy,
                )
                val upgradedHasMotion = !upgraded?.preferredVerticalAnimationUrl.isNullOrBlank() ||
                    !upgraded?.preferredAnimationUrl.isNullOrBlank()
                if (upgradedHasMotion || (v7CanvasArtwork == null && upgraded != null)) {
                    v7CanvasArtwork = upgraded
                }
            }
            // Suppress the inline backdrop when full screen video mode is active so multiple video surfaces do not conflict
            val ytVideoCanvasSong = if ((ytCanvasEnabled || inlineVideoActive) && !isFullScreenVideo) videoLookup.video else null
            val useYtVideoCanvas = ytCanvasEnabled && videoLookup.video != null

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .layerBackdrop(queueBackdrop),
            ) {
                when (LocalConfiguration.current.orientation) {
                    Configuration.ORIENTATION_LANDSCAPE -> {
                        Box(
                        modifier =
                        Modifier
                        .fillMaxSize(),
                        ) {
                        val currentTrackId = enrichedMetadata?.id ?: mediaMetadata?.id
                        val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                        val v7SwapState =
                        rememberThumbnailSwapState(
                        videoId = currentTrackId,
                        ytmUrl = effectiveThumbnailUrl,
                        lowDataMode = lowDataModeActive,
                        isMusicVideo = enrichedMetadata?.isMusicVideo ?: mediaMetadata?.isMusicVideo ?: false,
                        )
                        V7PlayerBackdrop(
                            trackId = currentTrackId,
                            thumbnailUrl = v7SwapState.displayUrl,
                            canvasStaticUrl = v7CanvasArtwork?.static,
                            canvasPrimaryUrl = v7CanvasArtwork?.animatedVertical,
                            canvasFallbackUrl = v7CanvasArtwork?.videoUrlVertical,
                            songVideo = ytVideoCanvasSong,
                            isPlaying = isPlaying,
                            disableBlur = disableBlur,
                            themeBackdropMode = themeBackdropMode,
                            themeBackdropBlurEnabled = themeBackdropBlurEnabled,
                            themeBackdropBlurStrength = themeBackdropBlurStrength,
                            gradientColors = gradientColors,
                            label = "v7BackdropLandscape",
                        )
                        
                        Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                        modifier =
                        Modifier
                        .align(Alignment.BottomCenter)
                        .padding(bottom = queueSheetState.collapsedBound)
                        .windowInsetsPadding(
                        WindowInsets.systemBars.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom),
                        ).nestedScroll(state.preUpPostDownNestedScrollConnection),
                        ) {
                        enrichedMetadata?.let { metadata ->
                        V8PlayerControlsContent(
                        mediaMetadata = metadata,
                        queueTitle = "",
                        playbackState = playbackState,
                        isPlaying = isPlaying,
                        canSkipPrevious = canSkipPrevious,
                        canSkipNext = canSkipNext,
                        currentSongLiked = currentSongLiked,
                        sliderPosition = sliderPosition,
                        position = position,
                        duration = duration,
                        useYtVideoCanvas = useYtVideoCanvas,
                        inlineVideoActive = inlineVideoActive,
                        hasVideo = (videoLookup.video != null),
                        onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                        onViewFullScreen = { isFullScreenVideo = true },
                        currentFormat = currentFormat,
                        playerConnection = playerConnection,
                        navController = navController,
                        state = state,
                        menuState = menuState,
                        bottomSheetPageState = bottomSheetPageState,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                        landscape = true,
                        lyricsSyncOffset = lyricsSyncOffset,
                        fallbackVideoId = videoLookup.video?.videoId,
                        showOneLineLyrics = showOneLineLyrics && !isRadio,
                        onShowLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                        positionProvider = { position },
                        )
                        }
                        
                        Spacer(Modifier.height(16.dp))
                        }
                        }
                    }

                    else -> {
                        when (activePlayerStyle) {
                            PlayerStyle.FLAGSHIP -> {
                                val currentTrackId = enrichedMetadata?.id ?: mediaMetadata?.id
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"

                                val currentLyricsEntity by playerConnection.currentLyrics.collectAsStateWithLifecycle(initialValue = null)
                                val lyricsText = remember(currentLyricsEntity, currentTrackId) {
                                    currentLyricsEntity?.takeIf { it.id == currentTrackId }?.lyrics
                                }
                                val liveLyric = remember(lyricsText, sliderPosition, position, lyricsSyncOffset, duration) {
                                    if (!lyricsText.isNullOrBlank() && lyricsText != moe.rgsekai.sekaitune.db.entities.LyricsEntity.LYRICS_NOT_FOUND) {
                                        val parsedLines = when {
                                            moe.rgsekai.sekaitune.lyrics.LyricsUtils.isTtml(lyricsText) -> moe.rgsekai.sekaitune.lyrics.LyricsUtils.parseTtml(lyricsText, (duration / 1000L).toInt())
                                            moe.rgsekai.sekaitune.lyrics.LyricsUtils.isLineSyncedLrc(lyricsText) -> moe.rgsekai.sekaitune.lyrics.LyricsUtils.parseLyrics(lyricsText)
                                            else -> emptyList()
                                        }
                                        if (parsedLines.isNotEmpty()) {
                                            val effectivePos = (sliderPosition ?: position) + lyricsSyncOffset.toLong()
                                            val idx = moe.rgsekai.sekaitune.lyrics.LyricsUtils.findCurrentLineIndex(parsedLines, effectivePos, 300L)
                                            if (idx in parsedLines.indices && parsedLines[idx] != moe.rgsekai.sekaitune.lyrics.LyricsEntry.HEAD_LYRICS_ENTRY) {
                                                parsedLines[idx].text
                                            } else ""
                                        } else ""
                                    } else ""
                                }

                                val previewData = PlayerPreviewData(
                                    title = enrichedMetadata?.title ?: mediaMetadata?.title ?: "",
                                    artist = enrichedMetadata?.artists?.joinToString { it.name } ?: mediaMetadata?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = liveLyric,
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )

                                val onMenuClick: () -> Unit = {
                                    mediaMetadata?.let { meta ->
                                        menuState.show {
                                            PlayerMenu(
                                                mediaMetadata = meta,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                hasVideo = (videoLookup.video != null),
                                                useYtVideoCanvas = useYtVideoCanvas,
                                                inlineVideoActive = inlineVideoActive,
                                                onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                onViewFullScreen = { isFullScreenVideo = true },
                                                onShowDetailsDialog = {
                                                    bottomSheetPageState.show {
                                                        ShowMediaInfo(meta.id)
                                                    }
                                                },
                                                onShowComments = {},
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    }
                                }

                                val nextSongTitle = nextUpMetadata?.title ?: nextMediaItem?.mediaMetadata?.title?.toString()
                                val nextSongArtist = nextUpMetadata?.artists?.joinToString { it.name } ?: nextMediaItem?.mediaMetadata?.artist?.toString()
                                val nextArtworkUrl = nextUpMetadata?.thumbnailUrl ?: nextMediaItem?.mediaMetadata?.artworkUri?.toString()

                                FlagshipPlayerContent(
                                    data = previewData,
                                    onMenuClick = onMenuClick,
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onOpenLyrics = { },
                                    onOpenQueue = { },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    nextSongTitle = nextSongTitle,
                                    nextSongArtist = nextSongArtist,
                                    nextArtworkUrl = nextArtworkUrl,
                                    lyricsSyncOffset = lyricsSyncOffset,
                                    playerConnection = playerConnection,
                                    navController = navController,
                                    songVideo = ytVideoCanvasSong,
                                    canvasArtwork = v7CanvasArtwork,
                                    isPlayerExpanded = state.isExpandedOrExpanding,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.POSTER -> {
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = enrichedMetadata?.title ?: mediaMetadata?.title ?: "",
                                    artist = enrichedMetadata?.artists?.joinToString { it.name } ?: mediaMetadata?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )

                                val onMenuClick: () -> Unit = {
                                    mediaMetadata?.let { meta ->
                                        menuState.show {
                                            PlayerMenu(
                                                mediaMetadata = meta,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                hasVideo = (videoLookup.video != null),
                                                useYtVideoCanvas = useYtVideoCanvas,
                                                inlineVideoActive = inlineVideoActive,
                                                onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                onViewFullScreen = { isFullScreenVideo = true },
                                                onShowDetailsDialog = {
                                                    bottomSheetPageState.show {
                                                        ShowMediaInfo(meta.id)
                                                    }
                                                },
                                                onShowComments = {},
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    }
                                }

                                PosterPlayerContent(
                                    data = previewData,
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onMenuClick = onMenuClick,
                                    onSeek = { ms ->
                                        onSliderValueChange?.invoke(ms)
                                        playerConnection.player.seekTo(ms)
                                        onSliderValueChangeFinished?.invoke()
                                    },
                                    playerConnection = playerConnection,
                                    lyricsSyncOffset = lyricsSyncOffset,
                                    onOpenLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                                    onOpenQueue = { },
                                    isPlayerExpanded = state.isExpanded,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.WAVE -> {
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )

                                val onMenuClick: () -> Unit = {
                                    mediaMetadata?.let { meta ->
                                        menuState.show {
                                            PlayerMenu(
                                                mediaMetadata = meta,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                hasVideo = (videoLookup.video != null),
                                                useYtVideoCanvas = useYtVideoCanvas,
                                                inlineVideoActive = inlineVideoActive,
                                                onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                onViewFullScreen = { isFullScreenVideo = true },
                                                onShowDetailsDialog = {
                                                    bottomSheetPageState.show {
                                                        ShowMediaInfo(meta.id)
                                                    }
                                                },
                                                onShowComments = {},
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    }
                                }

                                WavePlayerContent(
                                    data = previewData,
                                    onBackClick = { state.collapseSoft() },
                                    onMenuClick = onMenuClick,
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onShuffleClick = {
                                        playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                                    },
                                    onRepeatClick = {
                                        playerConnection.player.toggleRepeatMode()
                                    },
                                    onOpenQueue = openQueue,
                                    onOpenLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                                    albumName = activeMeta?.album?.title,
                                    artistId = activeMeta?.artists?.firstOrNull()?.id,
                                    isRadio = isRadio,
                                    shuffleModeEnabled = shuffleModeEnabled,
                                    repeatMode = repeatMode,
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    playerConnection = playerConnection,
                                    lyricsSyncOffset = lyricsSyncOffset,
                                    songVideo = ytVideoCanvasSong,
                                    canvasArtwork = v7CanvasArtwork,
                                    isPlayerExpanded = state.isExpandedOrExpanding,
                                    queueSheetState = queueSheetState,
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .padding(bottom = WindowInsets.systemBars.asPaddingValues().calculateBottomPadding()),
                                )
                            }

                            PlayerStyle.GLASS -> {
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )

                                var glassLyricsOpen by remember(activeMeta?.id) { mutableStateOf(false) }

                                val onMenuClick: () -> Unit = {
                                    activeMeta?.let { meta ->
                                        menuState.show {
                                            PlayerMenu(
                                                mediaMetadata = meta,
                                                navController = navController,
                                                playerBottomSheetState = state,
                                                hasVideo = (videoLookup.video != null),
                                                useYtVideoCanvas = useYtVideoCanvas,
                                                inlineVideoActive = inlineVideoActive,
                                                onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                onViewFullScreen = { isFullScreenVideo = true },
                                                onShowDetailsDialog = {
                                                    bottomSheetPageState.show {
                                                        ShowMediaInfo(meta.id)
                                                    }
                                                },
                                                onShowComments = {},
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    }
                                }

                                GlassPlayerContent(
                                    data = previewData,
                                    isLoading = playbackState == androidx.media3.common.Player.STATE_BUFFERING,
                                    canSkipNext = canSkipNext,
                                    lyricsOpen = glassLyricsOpen,
                                    lyricsSyncOffset = lyricsSyncOffset,
                                    songVideo = ytVideoCanvasSong,
                                    canvasArtwork = v7CanvasArtwork,
                                    automixArtState = automixArtState,
                                    automixArtTransitionEnabled = automixArtTransitionEnabled,
                                    isPlayerExpanded = state.isExpandedOrExpanding,
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    onToggleLyrics = { if (!isRadio) glassLyricsOpen = !glassLyricsOpen },
                                    onOpenQueue = { queueSheetState.expandSoft() },
                                    onMenuClick = onMenuClick,
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.RETRO_CASSETTE -> {
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )
                                RetroCassettePlayerContent(
                                    data = previewData,
                                    lyricsOpen = isLyricsScreenVisible,
                                    shuffleEnabled = shuffleModeEnabled,
                                    repeatEnabled = repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF,
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onRewindClick = {
                                        val target = (playerConnection.player.currentPosition - 10_000L).coerceAtLeast(0L)
                                        playerConnection.player.seekTo(target)
                                    },
                                    onFastForwardClick = {
                                        val maxDur = playerConnection.player.duration.coerceAtLeast(0L)
                                        val target = (playerConnection.player.currentPosition + 10_000L).coerceAtMost(maxDur)
                                        playerConnection.player.seekTo(target)
                                    },
                                    onShuffleClick = {
                                        playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                                    },
                                    onRepeatClick = {
                                        playerConnection.player.repeatMode =
                                            if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) {
                                                androidx.media3.common.Player.REPEAT_MODE_ALL
                                            } else {
                                                androidx.media3.common.Player.REPEAT_MODE_OFF
                                            }
                                    },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    onToggleLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                                    onOpenQueue = { queueSheetState.expandSoft() },
                                    onOpenLibrary = {
                                        state.collapseSoft()
                                        navController.navigate("library")
                                    },
                                    onOpenSettings = {
                                        state.collapseSoft()
                                        navController.navigate("settings")
                                    },
                                    onOpenEqualizer = {
                                        showEqualizerDialog = true
                                    },
                                    onArtistClick = {
                                        val artistId = activeMeta?.artists?.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                                        if (artistId != null) {
                                            state.collapseSoft()
                                            navController.navigate("artist/$artistId")
                                        }
                                    },
                                    onMenuClick = {
                                        activeMeta?.let { meta ->
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = meta,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    hasVideo = (videoLookup.video != null),
                                                    useYtVideoCanvas = useYtVideoCanvas,
                                                    inlineVideoActive = inlineVideoActive,
                                                    onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                    onViewFullScreen = { isFullScreenVideo = true },
                                                    onShowDetailsDialog = {
                                                        bottomSheetPageState.show {
                                                            ShowMediaInfo(meta.id)
                                                        }
                                                    },
                                                    onShowComments = {},
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.PHONOGRAPH -> {
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )
                                PhonographPlayerContent(
                                    data = previewData,
                                    lyricsOpen = isLyricsScreenVisible,
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onReplayClick = {
                                        val target = (playerConnection.player.currentPosition - 10_000L).coerceAtLeast(0L)
                                        playerConnection.player.seekTo(target)
                                    },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    onToggleLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                                    onOpenQueue = { queueSheetState.expandSoft() },
                                    onOpenLibrary = {
                                        state.collapseSoft()
                                        navController.navigate("library")
                                    },
                                    onOpenSettings = {
                                        state.collapseSoft()
                                        navController.navigate("settings")
                                    },
                                    onOpenEqualizer = {
                                        showEqualizerDialog = true
                                    },
                                    onArtistClick = {
                                        val artistId = activeMeta?.artists?.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                                        if (artistId != null) {
                                            state.collapseSoft()
                                            navController.navigate("artist/$artistId")
                                        }
                                    },
                                    onMenuClick = {
                                        activeMeta?.let { meta ->
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = meta,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    hasVideo = (videoLookup.video != null),
                                                    useYtVideoCanvas = useYtVideoCanvas,
                                                    inlineVideoActive = inlineVideoActive,
                                                    onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                    onViewFullScreen = { isFullScreenVideo = true },
                                                    onShowDetailsDialog = {
                                                        bottomSheetPageState.show {
                                                            ShowMediaInfo(meta.id)
                                                        }
                                                    },
                                                    onShowComments = {},
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.BENTO -> {
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )

                                BentoPlayerContent(
                                    data = previewData,
                                    lyricsOpen = isLyricsScreenVisible,
                                    shuffleEnabled = shuffleModeEnabled,
                                    repeatEnabled = repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF,
                                    onCollapseClick = { state.collapseSoft() },
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onShuffleClick = {
                                        playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                                    },
                                    onRepeatClick = {
                                        playerConnection.player.repeatMode =
                                            if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) {
                                                androidx.media3.common.Player.REPEAT_MODE_ALL
                                            } else {
                                                androidx.media3.common.Player.REPEAT_MODE_OFF
                                            }
                                    },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    onToggleLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                                    onOpenQueue = { queueSheetState.expandSoft() },
                                    onOpenEqualizer = {
                                        showEqualizerDialog = true
                                    },
                                    onArtistClick = {
                                        val artistId = activeMeta?.artists?.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                                        if (artistId != null) {
                                            state.collapseSoft()
                                            navController.navigate("artist/$artistId")
                                        }
                                    },
                                    onMenuClick = {
                                        activeMeta?.let { meta ->
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = meta,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    hasVideo = (videoLookup.video != null),
                                                    useYtVideoCanvas = useYtVideoCanvas,
                                                    inlineVideoActive = inlineVideoActive,
                                                    onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                    onViewFullScreen = { isFullScreenVideo = true },
                                                    onShowDetailsDialog = {
                                                        bottomSheetPageState.show {
                                                            ShowMediaInfo(meta.id)
                                                        }
                                                    },
                                                    onShowComments = {},
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.RETRO -> {
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )

                                RetroPlayerContent(
                                    data = previewData,
                                    lyricsOpen = isLyricsScreenVisible,
                                    shuffleEnabled = shuffleModeEnabled,
                                    repeatEnabled = repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF,
                                    onCollapseClick = { state.collapseSoft() },
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onShuffleClick = {
                                        playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                                    },
                                    onRepeatClick = {
                                        playerConnection.player.repeatMode =
                                            if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) {
                                                androidx.media3.common.Player.REPEAT_MODE_ALL
                                            } else {
                                                androidx.media3.common.Player.REPEAT_MODE_OFF
                                            }
                                    },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    onToggleLyrics = { if (!isRadio) isLyricsScreenVisible = true },
                                    onOpenQueue = { queueSheetState.expandSoft() },
                                    onOpenEqualizer = {
                                        showEqualizerDialog = true
                                    },
                                    onArtistClick = {
                                        val artistId = activeMeta?.artists?.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                                        if (artistId != null) {
                                            state.collapseSoft()
                                            navController.navigate("artist/$artistId")
                                        }
                                    },
                                    onMenuClick = {
                                        activeMeta?.let { meta ->
                                            menuState.show {
                                                PlayerMenu(
                                                    mediaMetadata = meta,
                                                    navController = navController,
                                                    playerBottomSheetState = state,
                                                    hasVideo = (videoLookup.video != null),
                                                    useYtVideoCanvas = useYtVideoCanvas,
                                                    inlineVideoActive = inlineVideoActive,
                                                    onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                    onViewFullScreen = { isFullScreenVideo = true },
                                                    onShowDetailsDialog = {
                                                        bottomSheetPageState.show {
                                                            ShowMediaInfo(meta.id)
                                                        }
                                                    },
                                                    onShowComments = {},
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.REEL -> {
                                val activeMeta = enrichedMetadata ?: mediaMetadata
                                val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                val formatTag = currentFormat?.let { "${it.codecLabel()} ${it.formattedBitrate()}".trim() } ?: "OPUS"
                                val previewData = PlayerPreviewData(
                                    title = activeMeta?.title ?: "",
                                    artist = activeMeta?.artists?.joinToString { it.name } ?: "",
                                    artworkModel = effectiveThumbnailUrl ?: R.drawable.ic_player_placeholder_art,
                                    durationMs = duration,
                                    progressMs = sliderPosition ?: position,
                                    lyricLine = "",
                                    formatTag = formatTag,
                                    isLiked = currentSongLiked,
                                    isPlaying = isPlaying,
                                )
                                val currentQueuePos = (currentWindowIndex + 1).coerceAtLeast(1)
                                val totalQueueSize = queueWindows.size.coerceAtLeast(1)
                                val playbackParams by playerConnection.playbackParameters.collectAsStateWithLifecycle()
                                var pitchSemitones by remember {
                                    mutableIntStateOf(
                                        (kotlin.math.ln(playbackParams.pitch.toDouble().coerceAtLeast(0.25)) / kotlin.math.ln(2.0) * 12.0)
                                            .toInt()
                                            .coerceIn(-12, 12),
                                    )
                                }
                                var reverbMix by remember {
                                    mutableFloatStateOf(
                                        if (playerConnection.service.audioEffectsService.reverb.enabled) {
                                            playerConnection.service.audioEffectsService.reverb.mix
                                        } else {
                                            0f
                                        },
                                    )
                                }

                                StudioReelPlayerContent(
                                    data = previewData,
                                    shuffleEnabled = shuffleModeEnabled,
                                    repeatEnabled = repeatMode != androidx.media3.common.Player.REPEAT_MODE_OFF,
                                    queuePositionText = "$currentQueuePos/$totalQueueSize",
                                    tempoSpeed = playbackParams.speed,
                                    pitchSemitones = pitchSemitones,
                                    reverbMix = reverbMix,
                                    onTempoChange = { newSpeed ->
                                        playerConnection.player.playbackParameters =
                                            androidx.media3.common.PlaybackParameters(
                                                newSpeed.coerceIn(0.5f, 2f),
                                                playbackParams.pitch,
                                            )
                                    },
                                    onPitchChange = { semitones ->
                                        pitchSemitones = semitones.coerceIn(-12, 12)
                                        val pitchMul = Math.pow(2.0, pitchSemitones / 12.0).toFloat().coerceIn(0.25f, 4f)
                                        playerConnection.player.playbackParameters =
                                            androidx.media3.common.PlaybackParameters(
                                                playbackParams.speed,
                                                pitchMul,
                                            )
                                    },
                                    onReverbChange = { mix ->
                                        reverbMix = mix.coerceIn(0f, 1f)
                                        val currentReverb = playerConnection.service.audioEffectsService.reverb
                                        playerConnection.service.audioEffectsService.reverb = currentReverb.copy(
                                            enabled = reverbMix > 0.01f,
                                            mix = reverbMix,
                                        )
                                    },
                                    onLikeClick = { playerConnection.toggleLike() },
                                    onPreviousClick = { playerConnection.player.seekToPrevious() },
                                    onPlayPauseClick = { playerConnection.player.togglePlayPause() },
                                    onNextClick = { playerConnection.player.seekToNext() },
                                    onRewindClick = {
                                        val target = (playerConnection.player.currentPosition - 10_000L).coerceAtLeast(0L)
                                        playerConnection.player.seekTo(target)
                                    },
                                    onFastForwardClick = {
                                        val maxDur = playerConnection.player.duration.coerceAtLeast(0L)
                                        val target = (playerConnection.player.currentPosition + 10_000L).coerceAtMost(maxDur)
                                        playerConnection.player.seekTo(target)
                                    },
                                    onShuffleClick = {
                                        playerConnection.player.shuffleModeEnabled = !playerConnection.player.shuffleModeEnabled
                                    },
                                    onRepeatClick = {
                                        playerConnection.player.repeatMode =
                                            if (repeatMode == androidx.media3.common.Player.REPEAT_MODE_OFF) {
                                                androidx.media3.common.Player.REPEAT_MODE_ALL
                                            } else {
                                                androidx.media3.common.Player.REPEAT_MODE_OFF
                                            }
                                    },
                                    onSliderValueChange = onSliderValueChange,
                                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                                    onOpenQueue = { queueSheetState.expandSoft() },
                                    onArtistClick = {
                                        val artistId = activeMeta?.artists?.firstOrNull()?.id?.takeIf { it.isNotBlank() }
                                        if (artistId != null) {
                                            state.collapseSoft()
                                            navController.navigate("artist/$artistId")
                                        }
                                    },
                                    modifier = Modifier.fillMaxSize(),
                                )
                            }

                            PlayerStyle.IMMERSIVE -> {
                                Box(
                                    modifier =
                                        Modifier
                                            .fillMaxSize(),
                                ) {
                                    val currentTrackId = enrichedMetadata?.id ?: mediaMetadata?.id
                                    val effectiveThumbnailUrl = currentArtworkUrl ?: v7CanvasArtwork?.static ?: v7CanvasArtwork?.preferredVerticalAnimationUrl
                                    val v7SwapState =
                                        rememberThumbnailSwapState(
                                            videoId = currentTrackId,
                                            ytmUrl = effectiveThumbnailUrl,
                                            lowDataMode = lowDataModeActive,
                                            isMusicVideo = enrichedMetadata?.isMusicVideo ?: mediaMetadata?.isMusicVideo ?: false,
                                        )
                                    V7PlayerBackdrop(
                                        trackId = currentTrackId,
                                        thumbnailUrl = v7SwapState.displayUrl,
                                        canvasStaticUrl = v7CanvasArtwork?.static,
                                        canvasPrimaryUrl = v7CanvasArtwork?.animatedVertical,
                                        canvasFallbackUrl = v7CanvasArtwork?.videoUrlVertical,
                                        songVideo = ytVideoCanvasSong,
                                        isPlaying = isPlaying,
                                        disableBlur = disableBlur,
                                        themeBackdropMode = themeBackdropMode,
                                        themeBackdropBlurEnabled = themeBackdropBlurEnabled,
                                        themeBackdropBlurStrength = themeBackdropBlurStrength,
                                        gradientColors = gradientColors,
                                        automixArtState = automixArtState,
                                        automixArtTransitionEnabled = automixArtTransitionEnabled,
                                        label = "v7BackdropPortrait",
                                    )

                                    Column(
                                        horizontalAlignment = Alignment.CenterHorizontally,
                                        modifier =
                                            Modifier
                                                .align(Alignment.BottomCenter)
                                                .padding(bottom = queueSheetState.collapsedBound)
                                                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Horizontal))
                                                .nestedScroll(state.preUpPostDownNestedScrollConnection),
                                    ) {
                                        enrichedMetadata?.let { metadata ->
                                            V8PlayerControlsContent(
                                                mediaMetadata = metadata,
                                                queueTitle = "",
                                                playbackState = playbackState,
                                                isPlaying = isPlaying,
                                                canSkipPrevious = canSkipPrevious,
                                                canSkipNext = canSkipNext,
                                                currentSongLiked = currentSongLiked,
                                                sliderPosition = sliderPosition,
                                                position = position,
                                                duration = duration,
                                                useYtVideoCanvas = useYtVideoCanvas,
                                                inlineVideoActive = inlineVideoActive,
                                                hasVideo = (videoLookup.video != null),
                                                onToggleInlineVideo = { inlineVideoActive = !inlineVideoActive },
                                                onViewFullScreen = { isFullScreenVideo = true },
                                                currentFormat = currentFormat,
                                                playerConnection = playerConnection,
                                                navController = navController,
                                                state = state,
                                                menuState = menuState,
                                                bottomSheetPageState = bottomSheetPageState,
                                                onSliderValueChange = onSliderValueChange,
                                                onSliderValueChangeFinished = onSliderValueChangeFinished,
                                                lyricsSyncOffset = lyricsSyncOffset,
                                                showOneLineLyrics = showOneLineLyrics,
                                                fallbackVideoId = videoLookup.video?.videoId,
                                                onShowLyrics = { isLyricsScreenVisible = true },
                                                positionProvider = { position },
                                            )
                                        }

                                        Spacer(Modifier.height(24.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            val queueOnBackgroundColor = if (useBlackBackground) Color.White else MaterialTheme.colorScheme.onSurface
            val queueSurfaceColor = if (useBlackBackground) Color.Black else MaterialTheme.colorScheme.surface

            val queueTextButtonColor = queueOnBackgroundColor
            val queueIconButtonColor = queueSurfaceColor

            if (activePlayerStyle != PlayerStyle.FLAGSHIP) {
                CompositionLocalProvider(LocalAppBackdrop provides queueBackdrop) {
                    Queue(
                        state = queueSheetState,
                        playerBottomSheetState = state,
                        navController = navController,
                        backgroundColor =
                            if (useBlackBackground) {
                                Color.Black
                            } else {
                                MaterialTheme.colorScheme.surfaceContainer
                            },
                        onBackgroundColor = queueOnBackgroundColor,
                        TextBackgroundColor = TextBackgroundColor,
                        textButtonColor = textButtonColor,
                        iconButtonColor = iconButtonColor,
                        onShowLyrics = { isLyricsScreenVisible = true },
                        pureBlack = pureBlack,
                    )
                }

                mediaMetadata?.let { metadata ->
                    MikoLyricsTransition(
                        visible = isLyricsScreenVisible,
                        backHandlerEnabled = isLyricsScreenVisible && state.isExpandedOrExpanding,
                        mediaMetadata = metadata,
                        navController = navController,
                        lyricsSyncOffset = lyricsSyncOffset,
                        onLyricsSyncOffsetChange = { lyricsSyncOffset = it },
                        onDismiss = { isLyricsScreenVisible = false },
                        onQueueClick = openQueue,
                        onNavigateToAiSettings = {
                            isLyricsScreenVisible = false
                            state.collapseSoft()
                            navController.navigate("settings/ai_integration")
                        },
                    )
                }
            }

            if (isFullScreenVideo) {
                mediaMetadata?.let { metadata ->
                    moe.rgsekai.sekaitune.ui.player.video.VideoModeScreen(
                        metadata = metadata,
                        artworkUrl = currentArtworkUrl,
                        video = videoLookup.video,
                        searching = videoLookup.searching,
                        lyricsSyncOffset = lyricsSyncOffset,
                        onExitVideoMode = { isFullScreenVideo = false },
                    )
                }
            }
        }
    }
}

@Composable
private fun MikoLyricsTransition(
    visible: Boolean,
    backHandlerEnabled: Boolean,
    mediaMetadata: MediaMetadata,
    navController: NavController,
    lyricsSyncOffset: Int,
    onLyricsSyncOffsetChange: (Int) -> Unit,
    onDismiss: () -> Unit,
    onQueueClick: () -> Unit,
    modifier: Modifier = Modifier,
    onNavigateToAiSettings: (() -> Unit)? = null,
) {
    val progress by animateFloatAsState(
        targetValue = if (visible) 1f else 0f,
        animationSpec =
            spring(
                dampingRatio = 0.82f,
                stiffness = Spring.StiffnessMediumLow,
            ),
        label = "mikoLyricsTransition",
    )

    val boundedProgress = progress.coerceIn(0f, 1f)

    if (visible || boundedProgress > 0.001f) {
        val scaleX = 0.92f + (0.08f * boundedProgress)
        val scaleY = 0.78f + (0.22f * boundedProgress)
        val alpha = (0.2f + (0.8f * boundedProgress)).coerceIn(0f, 1f)
        val cornerRadius = 32.dp * (1f - boundedProgress)

        Box(
            modifier =
                modifier
                    .fillMaxSize()
                    .graphicsLayer { this.alpha = boundedProgress }
                    .background(Color.Black.copy(alpha = 0.24f * boundedProgress)),
        ) {
            Box(
                modifier =
                    Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            transformOrigin = TransformOrigin(0.5f, 1f)
                            this.scaleX = scaleX
                            this.scaleY = scaleY
                            this.alpha = alpha
                            translationY = size.height * 0.16f * (1f - boundedProgress)
                        }.clip(RoundedCornerShape(cornerRadius))
                        .background(MaterialTheme.colorScheme.surface),
            ) {
                LyricsScreen(
                    mediaMetadata = mediaMetadata,
                    onBackClick = onDismiss,
                    navController = navController,
                    lyricsSyncOffset = lyricsSyncOffset,
                    onLyricsSyncOffsetChange = onLyricsSyncOffsetChange,
                    onQueueClick = onQueueClick,
                    onNavigateToAiSettings = onNavigateToAiSettings,
                    backHandlerEnabled = backHandlerEnabled,
                )
            }
        }
    }
}


@Composable
private fun BackdropBlurApi30(
    model: String?,
    blurAmount: Int,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val imageLoader = context.imageLoader

    val blurredBitmap by produceState<Bitmap?>(null, model, blurAmount) {
        if (model == null) return@produceState
        value =
            withContext(Dispatchers.IO) {
                try {
                    val request =
                        ImageRequest
                            .Builder(context)
                            .data(model)
                            .memoryCacheKey(model)
                            .diskCacheKey(model)
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .networkCachePolicy(CachePolicy.ENABLED)
                            .allowHardware(false)
                            .size(500)
                            .build()
                    val result = imageLoader.execute(request)
                    when (result) {
                        is SuccessResult -> {
                            val bitmap = result.image.toBitmap().copy(Bitmap.Config.ARGB_8888, true)
                            val radius = (blurAmount * 25 / 100f).coerceIn(1f, 25f)
                            ImageBlurUtils.blur(bitmap, radius)
                        }

                        else -> {
                            null
                        }
                    }
                } catch (_: Exception) {
                    null
                }
            }
    }

    val loadedBitmap = blurredBitmap
    if (loadedBitmap != null) {
        Image(
            painter = BitmapPainter(loadedBitmap.asImageBitmap()),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    } else {
        AsyncImage(
            model = rememberOfflineArtworkImageRequest(model),
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = modifier,
        )
    }
}

@Composable
private fun V7PlayerBackdrop(
    trackId: String?,
    thumbnailUrl: String?,
    canvasStaticUrl: String?,
    canvasPrimaryUrl: String?,
    canvasFallbackUrl: String?,
    songVideo: SongVideo? = null,
    isPlaying: Boolean,
    disableBlur: Boolean,
    themeBackdropMode: ThemeBackdropMode = ThemeBackdropMode.GLOW_ANIMATED,
    themeBackdropBlurEnabled: Boolean = false,
    themeBackdropBlurStrength: Int = 60,
    gradientColors: List<Color> = emptyList(),
    automixArtState: moe.rgsekai.sekaitune.playback.MusicService.AutomixArtState = moe.rgsekai.sekaitune.playback.MusicService.AutomixArtState(),
    automixArtTransitionEnabled: Boolean = true,
    label: String,
    modifier: Modifier = Modifier,
) {
    val configuration = LocalConfiguration.current
    val context = LocalContext.current
    val density = LocalDensity.current
    val fallbackColor = Color.Black.toArgb()
    val backdropArtworkSizePx =
        remember(
            configuration.screenWidthDp,
            configuration.screenHeightDp,
            density.density,
        ) {
            with(density) {
                (
                    maxOf(configuration.screenWidthDp, configuration.screenHeightDp).dp.toPx() *
                        V7BackdropArtworkOverscanFactor
                ).roundToInt()
                    .coerceIn(V7BackdropMinArtworkSizePx, V7BackdropMaxArtworkSizePx)
            }
        }

    val canvasPrimary = canvasPrimaryUrl?.takeIf { it.isNotBlank() }
    val canvasFallback = canvasFallbackUrl?.takeIf { it.isNotBlank() }
    val canvasStatic = canvasStaticUrl?.takeIf { it.isNotBlank() }
    val coverArtworkUrl = thumbnailUrl?.takeIf { it.isNotBlank() }
    val hasCanvas = !canvasPrimary.isNullOrBlank() || !canvasFallback.isNullOrBlank()
    val SekaiTuneCanvasEnabled by rememberPreference(SekaiTuneCanvasKey, true)
    // When canvas is available, prefer its static image as the sharp-stage placeholder.
    // This prevents the jarring YTM thumbnail → canvas video flash on expand.
    val sharpArtworkUrl = if (hasCanvas) (canvasStatic ?: coverArtworkUrl) else (coverArtworkUrl ?: canvasStatic)
    val backdropArtworkUrl = coverArtworkUrl ?: canvasStatic
    // For palette extraction, use canvas static when canvas is active so the scrim
    val paletteSourceUrl = if (hasCanvas && canvasStatic != null) canvasStatic else backdropArtworkUrl
    var canvasGradientColors by remember(paletteSourceUrl) {
        mutableStateOf<List<Color>>(emptyList())
    }
    var backdropPalette by remember(paletteSourceUrl, fallbackColor) {
        mutableStateOf(V7BackdropPalette.fromColors(emptyList(), fallbackColor))
    }

    val canvasRenderMode =
        remember(SekaiTuneCanvasEnabled, hasCanvas, canvasPrimary, canvasFallback) {
            when {
                !SekaiTuneCanvasEnabled -> CanvasRenderMode.None
                hasCanvas ->
                    CanvasRenderMode.Video(
                        primaryUrl = canvasPrimary ?: canvasFallback!!,
                        fallbackUrl = canvasFallback,
                    )
                else -> CanvasRenderMode.None
            }
        }

    LaunchedEffect(paletteSourceUrl, hasCanvas, fallbackColor) {
        if (paletteSourceUrl == null) {
            backdropPalette = V7BackdropPalette.fromColors(emptyList(), fallbackColor)
            canvasGradientColors = emptyList()
            return@LaunchedEffect
        }

        val request =
            ImageRequest
                .Builder(context)
                .data(paletteSourceUrl)
                .memoryCacheKey(paletteSourceUrl)
                .diskCacheKey(paletteSourceUrl)
                .diskCachePolicy(CachePolicy.ENABLED)
                .networkCachePolicy(CachePolicy.ENABLED)
                .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                .allowHardware(false)
                .build()

        val extractedColors =
            try {
                val image =
                    withContext(Dispatchers.IO) {
                        context.imageLoader.execute(request)
                    }.image
                if (image == null) {
                    null
                } else {
                    withContext(Dispatchers.Default) {
                        val fullBitmap = image.toBitmap()
                        // When canvas is active, extract from the bottom 30% of the static frame.
                        // This gives us the actual colors at the canvas bottom edge, so the scrim
                        // gradient blends seamlessly into the backdrop below.
                        val bitmapForPalette =
                            if (hasCanvas && fullBitmap.height > 4) {
                                val startY = (fullBitmap.height * 0.70f).toInt().coerceAtLeast(0)
                                val cropHeight = (fullBitmap.height - startY).coerceAtLeast(1)
                                android.graphics.Bitmap.createBitmap(fullBitmap, 0, startY, fullBitmap.width, cropHeight)
                            } else {
                                fullBitmap
                            }
                        val palette =
                            Palette
                                .from(bitmapForPalette)
                                .maximumColorCount(PlayerColorExtractor.Config.MAX_COLOR_COUNT)
                                .resizeBitmapArea(PlayerColorExtractor.Config.BITMAP_AREA)
                                .generate()
                        PlayerColorExtractor.extractGradientColors(
                            palette = palette,
                            fallbackColor = fallbackColor,
                        )
                    }
                }
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                null
            }

        val colors = extractedColors.orEmpty()
        canvasGradientColors = colors
        backdropPalette = V7BackdropPalette.fromColors(colors, fallbackColor)
    }

    var readyArtworkUrl by remember { mutableStateOf(sharpArtworkUrl) }
    val imageLoader = remember(context) { context.imageLoader }
    LaunchedEffect(sharpArtworkUrl, backdropArtworkSizePx) {
        if (sharpArtworkUrl.isNullOrBlank()) return@LaunchedEffect
        val targetModel = sharpArtworkUrl.resize(backdropArtworkSizePx, backdropArtworkSizePx)
        val request =
            ImageRequest
                .Builder(context)
                .data(targetModel)
                .memoryCacheKey(targetModel)
                .diskCacheKey(targetModel)
                .memoryCachePolicy(CachePolicy.ENABLED)
                .diskCachePolicy(CachePolicy.ENABLED)
                .build()
        val result = imageLoader.execute(request)
        if (result is SuccessResult) {
            readyArtworkUrl = sharpArtworkUrl
        } else {
            readyArtworkUrl = sharpArtworkUrl
        }
    }

    val backdropState =
        remember(trackId, readyArtworkUrl, canvasPrimary, canvasFallback, songVideo, canvasRenderMode) {
            V7PlayerBackdropState(
                trackId = trackId,
                artworkUrl = readyArtworkUrl,
                canvasPrimaryUrl = canvasPrimary,
                canvasFallbackUrl = canvasFallback,
                songVideo = songVideo,
                canvasRenderMode = canvasRenderMode,
            )
        }
    val shouldApplyBlur = !disableBlur

    BoxWithConstraints(
        modifier =
            modifier
                .fillMaxSize(),
    ) {
        AnimatedContent(
            targetState = backdropState,
            transitionSpec = {
                val isLiveCanvasActive = targetState.canvasRenderMode !is CanvasRenderMode.None ||
                    initialState.canvasRenderMode !is CanvasRenderMode.None ||
                    targetState.songVideo != null || initialState.songVideo != null
                if (isLiveCanvasActive) {
                    (EnterTransition.None togetherWith ExitTransition.None)
                        .apply { targetContentZIndex = 1f }
                } else {
                    (fadeIn(animationSpec = tween(1000, easing = FastOutSlowInEasing)) togetherWith ExitTransition.None)
                        .apply { targetContentZIndex = 1f }
                }
            },
            label = label,
        ) { backdrop ->
            val v7LiveBackdrop = rememberLayerBackdrop()
            val sharpArtworkModel =
                remember(backdrop.artworkUrl, backdropArtworkSizePx) {
                    backdrop.artworkUrl?.resize(backdropArtworkSizePx, backdropArtworkSizePx)
                }
            val sharpArtworkRequest = rememberOfflineArtworkImageRequest(sharpArtworkModel)

            val effectiveColors = remember(gradientColors, canvasGradientColors, backdropPalette) {
                if (canvasGradientColors.isNotEmpty()) {
                    canvasGradientColors
                } else if (gradientColors.isNotEmpty()) {
                    gradientColors
                } else {
                    listOf(backdropPalette.top, backdropPalette.mid, backdropPalette.bottom)
                }
            }

                        Box(
                modifier = Modifier.fillMaxSize(),
            ) {
                // 1. Theme Backdrop: Glow Animated OR Static Color (Disabled when Blur mode is active)
                if (!themeBackdropBlurEnabled) {
                    if (themeBackdropMode == ThemeBackdropMode.GLOW_ANIMATED) {
                        AnimatedContent(
                            targetState = effectiveColors,
                            transitionSpec = {
                                fadeIn(tween(1200)) togetherWith fadeOut(tween(1200))
                            },
                            label = "GlowAnimatedBackdrop",
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val progress = if (isPlaying) {
                                    val infiniteTransition = rememberInfiniteTransition(label = "BackdropGlowAnim")
                                    val p by infiniteTransition.animateFloat(
                                        initialValue = 0f,
                                        targetValue = 1f,
                                        animationSpec = infiniteRepeatable(
                                            animation = tween(22000, easing = LinearEasing),
                                            repeatMode = RepeatMode.Restart,
                                        ),
                                        label = "glowProgress",
                                    )
                                    p
                                } else {
                                    0f
                                }

                                fun rotatedColorAt(index: Int): Color {
                                    val size = colors.size
                                    val idx = index.toFloat() + progress * size
                                    val a = kotlin.math.floor(idx).toInt() % size
                                    val b = (a + 1) % size
                                    val frac = idx - kotlin.math.floor(idx)
                                    return androidx.compose.ui.graphics.lerp(
                                        colors.getOrElse(a) { Color.DarkGray },
                                        colors.getOrElse(b) { Color.DarkGray },
                                        frac,
                                    )
                                }

                                fun oscillate(
                                    min: Float,
                                    max: Float,
                                    phase: Float,
                                    speed: Float = 1f,
                                ): Float {
                                    val v = kotlin.math.sin(2f * kotlin.math.PI.toFloat() * (progress * speed + phase)).toFloat()
                                    return min + (max - min) * ((v + 1f) * 0.5f)
                                }

                                val color1 = rotatedColorAt(0)
                                val color2 = rotatedColorAt(1)
                                val color3 = rotatedColorAt(2)
                                val color4 = rotatedColorAt(3)
                                val color5 = rotatedColorAt(4)
                                val color6 = rotatedColorAt(5)

                                val o1x = oscillate(0.0f, 1.0f, 0.00f, 1.0f)
                                val o1y = oscillate(0.2f, 0.7f, 0.07f, 1.0f)
                                val r1 = oscillate(0.8f, 1.6f, 0.12f, 1.0f)

                                val o2x = oscillate(1.0f, 0.0f, 0.20f, 1.0f)
                                val o2y = oscillate(0.4f, 1.0f, 0.25f, 1.0f)
                                val r2 = oscillate(0.7f, 1.5f, 0.18f, 1.0f)

                                val o3x = oscillate(0.2f, 0.8f, 0.33f, 1.0f)
                                val o3y = oscillate(0.7f, 0.3f, 0.36f, 1.0f)
                                val r3 = oscillate(0.6f, 1.4f, 0.29f, 1.0f)

                                val o4x = oscillate(0.3f, 0.7f, 0.44f, 1.0f)
                                val o4y = oscillate(0.3f, 0.9f, 0.41f, 1.0f)
                                val r4 = oscillate(0.9f, 1.7f, 0.47f, 1.0f)

                                val o5x = oscillate(0.5f, 0.2f, 0.55f, 1.0f)
                                val o5y = oscillate(0.5f, 1.0f, 0.51f, 1.0f)
                                val r5 = oscillate(0.7f, 1.5f, 0.58f, 1.0f)

                                val o6x = oscillate(0.1f, 0.9f, 0.66f, 1.0f)
                                val o6y = oscillate(0.6f, 0.9f, 0.62f, 1.0f)
                                val r6 = oscillate(0.8f, 1.8f, 0.69f, 1.0f)

                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .drawWithContent {
                                            val width = size.width
                                            val height = size.height
                                            val baseColor = Color(0xFF070707)

                                            val brush1 = Brush.radialGradient(
                                                colors = listOf(color1.copy(alpha = 0.85f), color1.copy(alpha = 0.45f), Color.Transparent),
                                                center = Offset(width * o1x, height * o1y),
                                                radius = width * r1,
                                            )
                                            val brush2 = Brush.radialGradient(
                                                colors = listOf(color2.copy(alpha = 0.80f), color2.copy(alpha = 0.40f), Color.Transparent),
                                                center = Offset(width * o2x, height * o2y),
                                                radius = width * r2,
                                            )
                                            val brush3 = Brush.radialGradient(
                                                colors = listOf(color3.copy(alpha = 0.75f), color3.copy(alpha = 0.35f), Color.Transparent),
                                                center = Offset(width * o3x, height * o3y),
                                                radius = width * r3,
                                            )
                                            val brush4 = Brush.radialGradient(
                                                colors = listOf(color4.copy(alpha = 0.70f), color4.copy(alpha = 0.30f), Color.Transparent),
                                                center = Offset(width * o4x, height * o4y),
                                                radius = width * r4,
                                            )
                                            val brush5 = Brush.radialGradient(
                                                colors = listOf(color5.copy(alpha = 0.65f), color5.copy(alpha = 0.25f), Color.Transparent),
                                                center = Offset(width * o5x, height * o5y),
                                                radius = width * r5,
                                            )
                                            val brush6 = Brush.radialGradient(
                                                colors = listOf(color6.copy(alpha = 0.60f), color6.copy(alpha = 0.20f), Color.Transparent),
                                                center = Offset(width * o6x, height * o6y),
                                                radius = width * r6,
                                            )

                                            drawRect(color = baseColor)
                                            drawRect(brush = brush1)
                                            drawRect(brush = brush2)
                                            drawRect(brush = brush3)
                                            drawRect(brush = brush4)
                                            drawRect(brush = brush5)
                                            drawRect(brush = brush6)
                                        },
                                )
                            }
                        }
                    } else {
                        // Static Backdrop Effect (using Color Extraction from album art & comfortable Coloring logic)
                        AnimatedContent(
                            targetState = effectiveColors,
                            transitionSpec = {
                                fadeIn(tween(1000)) togetherWith fadeOut(tween(1000))
                            },
                            label = "StaticColoringBackdrop",
                        ) { colors ->
                            if (colors.isNotEmpty()) {
                                val baseColor = PlayerBackgroundColorUtils.ensureComfortableColor(colors.first(), minBrightness = 0.35f, maxBrightness = 0.75f)
                                val gradientStops = PlayerBackgroundColorUtils.buildColoringStops(baseColor)
                                Box(modifier = Modifier.fillMaxSize()) {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(baseColor),
                                    )
                                    Box(
                                        modifier = Modifier
                                            .fillMaxSize()
                                            .background(Brush.verticalGradient(colorStops = gradientStops)),
                                    )
                                }
                            } else {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .background(Color.Black),
                                )
                            }
                        }
                    }
                }

                // 2. Banner Live Canvas Video or Top Banner Artwork
                val bannerModifier = if (themeBackdropBlurEnabled) {
                    Modifier
                        .fillMaxSize()
                        .layerBackdrop(v7LiveBackdrop)
                } else {
                    Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .fillMaxHeight(0.68f)
                        .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                        .drawWithContent {
                            drawContent()
                            drawRect(
                                brush = Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Black,
                                        0.25f to Color.Black,
                                        0.40f to Color.Black.copy(alpha = 0.94f),
                                        0.55f to Color.Black.copy(alpha = 0.80f),
                                        0.70f to Color.Black.copy(alpha = 0.55f),
                                        0.82f to Color.Black.copy(alpha = 0.30f),
                                        0.92f to Color.Black.copy(alpha = 0.12f),
                                        0.97f to Color.Black.copy(alpha = 0.04f),
                                        1.00f to Color.Transparent,
                                    ),
                                ),
                                blendMode = BlendMode.DstIn,
                            )
                        }
                }
                Box(
                    modifier = bannerModifier,
                ) {
                    var liveVideoShown by remember(backdrop.trackId) { mutableStateOf(false) }
                    val liveCovered by produceState(false, liveVideoShown) {
                        if (liveVideoShown) {
                            delay(450L)
                            value = true
                        } else {
                            value = false
                        }
                    }

                    val isRadioTrack = backdrop.trackId?.startsWith(moe.rgsekai.sekaitune.extensions.RadioMediaIdPrefix) == true
                    val radioPlaceholder = if (isRadioTrack) {
                        moe.rgsekai.sekaitune.radio.rememberRadioPlaceholderPainter(
                            backdrop.trackId.orEmpty(),
                        )
                    } else {
                        null
                    }
                    if ((sharpArtworkModel != null || isRadioTrack) && !liveCovered) {
                        AsyncImage(
                            model = if (isRadioTrack) sharpArtworkModel else sharpArtworkRequest,
                            contentDescription = null,
                            placeholder = radioPlaceholder,
                            error = radioPlaceholder,
                            fallback = radioPlaceholder,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                    if (automixArtTransitionEnabled &&
                        automixArtState.active &&
                        !automixArtState.outgoingArtworkUrl.isNullOrBlank() &&
                        !automixArtState.incomingArtworkUrl.isNullOrBlank() &&
                        !liveCovered
                    ) {
                        val outModel = remember(automixArtState.outgoingArtworkUrl, backdropArtworkSizePx) {
                            automixArtState.outgoingArtworkUrl?.resize(backdropArtworkSizePx, backdropArtworkSizePx)
                        }
                        val inModel = remember(automixArtState.incomingArtworkUrl, backdropArtworkSizePx) {
                            automixArtState.incomingArtworkUrl?.resize(backdropArtworkSizePx, backdropArtworkSizePx)
                        }
                        AsyncImage(
                            model = outModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier.fillMaxSize(),
                        )
                        AsyncImage(
                            model = inModel,
                            contentDescription = null,
                            contentScale = ContentScale.Crop,
                            alignment = Alignment.TopCenter,
                            modifier = Modifier
                                .fillMaxSize()
                                .then(
                                    automixIncomingRevealModifier(
                                        progressProvider = { automixArtState.progress },
                                        generation = automixArtState.generation,
                                        blurEnabled = true,
                                    ),
                                ),
                        )
                    }
                    if (backdrop.songVideo != null) {
                        YouTubeVideoBackground(
                            video = backdrop.songVideo,
                            isPlaying = isPlaying,
                            onShowingChange = { shown -> liveVideoShown = shown },
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (backdrop.canvasRenderMode !is CanvasRenderMode.None) {
                        CanvasArtworkPlayer(
                            renderMode = backdrop.canvasRenderMode,
                            isPlaying = isPlaying,
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }

                // 3. Real-Time Backdrop Blur Overlay (Sampled directly from the single live layer via Liquid Glass logic)
                if (themeBackdropBlurEnabled && themeBackdropBlurStrength > 0) {
                    val blurRadiusPx = with(LocalDensity.current) {
                        (themeBackdropBlurStrength * 0.8f).coerceIn(4f, 80f).dp.toPx()
                    }
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .graphicsLayer(compositingStrategy = CompositingStrategy.Offscreen)
                            .drawWithContent {
                                drawContent()
                                drawRect(
                                    brush = Brush.verticalGradient(
                                        colorStops = arrayOf(
                                            0.00f to Color.Transparent,
                                            0.40f to Color.Transparent,
                                            0.52f to Color.Black.copy(alpha = 0.25f),
                                            0.64f to Color.Black.copy(alpha = 0.65f),
                                            0.76f to Color.Black.copy(alpha = 0.90f),
                                            0.85f to Color.Black,
                                            1.00f to Color.Black,
                                        ),
                                    ),
                                    blendMode = BlendMode.DstIn,
                                )
                            }
                            .drawPlainBackdrop(
                                backdrop = v7LiveBackdrop,
                                shape = { RectangleShape },
                                effects = {
                                    blur(blurRadiusPx)
                                },
                            ),
                    )
                }

                // 4. Subtle scrim overlay: only for Glow/Static to ensure button readability without tinting blur
                if (!themeBackdropBlurEnabled) {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops = arrayOf(
                                        0.00f to Color.Black.copy(alpha = 0.25f),
                                        0.20f to Color.Transparent,
                                        0.60f to Color.Transparent,
                                        0.82f to Color.Black.copy(alpha = 0.20f),
                                        1.00f to Color.Black.copy(alpha = 0.40f),
                                    ),
                                ),
                            ),
                    )
                }
            }
        }
    }
}

@Immutable
private data class V7BackdropPalette(
    val top: Color,
    val mid: Color,
    val bottom: Color,
) {
    companion object {
        fun fromColors(
            colors: List<Color>,
            fallbackColor: Int,
        ): V7BackdropPalette {
            // Only use the FIRST extracted color (dominant hue from the image).
            // PlayerColorExtractor fills colors[1..N] with hue-shifted synthetic variants
            // (e.g. red → green at +120°) which are wrong for a backdrop that should feel
            // coherent. We derive mid/bottom by darkening the same hue instead.
            val dominantColor = colors.firstOrNull()
            val fallback = Color(fallbackColor).v7BackdropTone(valueMin = 0.12f, valueMax = 0.38f)
            val top = dominantColor?.v7BackdropTone(valueMin = 0.20f, valueMax = 0.72f) ?: fallback
            val mid = dominantColor?.v7BackdropTone(valueMin = 0.13f, valueMax = 0.48f) ?: top
            val bottom = dominantColor?.v7BackdropTone(valueMin = 0.08f, valueMax = 0.32f) ?: mid
            return V7BackdropPalette(
                top = top,
                mid = mid,
                bottom = bottom,
            )
        }
    }
}

private fun Color.v7BackdropTone(
    valueMin: Float,
    valueMax: Float,
): Color {
    val hsv = FloatArray(3)
    android.graphics.Color.colorToHSV(toArgb(), hsv)
    hsv[1] =
        if (hsv[1] < 0.12f) {
            hsv[1].coerceAtMost(0.08f)
        } else {
            (hsv[1] * 1.22f).coerceIn(0f, 1f)
        }
    hsv[2] = hsv[2].coerceIn(valueMin, valueMax)
    return Color(android.graphics.Color.HSVToColor(hsv))
}

@Immutable
private data class V7PlayerBackdropState(
    val trackId: String?,
    val artworkUrl: String?,
    val canvasPrimaryUrl: String?,
    val canvasFallbackUrl: String?,
    val songVideo: SongVideo? = null,
    val canvasRenderMode: CanvasRenderMode = CanvasRenderMode.None,
)






