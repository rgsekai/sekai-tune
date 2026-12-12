/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.wave

import android.graphics.Bitmap
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.input.pointer.util.addPointerInputChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.Layout
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.SuccessResult
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.canvas.ProceduralCanvasStyle
import moe.rgsekai.sekaitune.canvas.models.CanvasArtwork
import moe.rgsekai.sekaitune.constants.CanvasAudioReactiveKey
import moe.rgsekai.sekaitune.constants.CanvasProceduralFallbackKey
import moe.rgsekai.sekaitune.constants.CanvasProceduralStyleKey
import moe.rgsekai.sekaitune.constants.LyricsMode
import moe.rgsekai.sekaitune.constants.LyricsModeKey
import moe.rgsekai.sekaitune.constants.SekaiTuneCanvasKey
import moe.rgsekai.sekaitune.constants.SyncLikesToSpotifyKey
import moe.rgsekai.sekaitune.db.entities.LyricsEntity
import moe.rgsekai.sekaitune.lyrics.LyricsEntry
import moe.rgsekai.sekaitune.lyrics.LyricsUtils
import moe.rgsekai.sekaitune.playback.PlayerConnection
import moe.rgsekai.sekaitune.ui.component.BottomSheetState
import moe.rgsekai.sekaitune.ui.component.PlayerSliderTrack
import moe.rgsekai.sekaitune.ui.player.CanvasArtworkPlayer
import moe.rgsekai.sekaitune.ui.player.CanvasRenderMode
import moe.rgsekai.sekaitune.ui.player.LyricsContent
import moe.rgsekai.sekaitune.ui.player.SongVideo
import moe.rgsekai.sekaitune.ui.player.YouTubeVideoBackground
import moe.rgsekai.sekaitune.ui.player.resolveProceduralRenderMode
import moe.rgsekai.sekaitune.ui.player.flagship.FollowPicture
import moe.rgsekai.sekaitune.ui.player.flagship.ToneAccent
import moe.rgsekai.sekaitune.ui.player.flagship.ToneDeep
import moe.rgsekai.sekaitune.ui.player.flagship.rememberAmbientColors
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import moe.rgsekai.sekaitune.ui.theme.PlayerBackgroundColorUtils
import moe.rgsekai.sekaitune.utils.makeTimeString
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference
import kotlin.math.abs
import kotlin.math.roundToInt

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WavePlayerContent(
    data: PlayerPreviewData,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
    onLikeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onShuffleClick: () -> Unit,
    onRepeatClick: () -> Unit,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
    albumName: String? = null,
    artistId: String? = null,
    isRadio: Boolean = false,
    shuffleModeEnabled: Boolean = false,
    repeatMode: Int = Player.REPEAT_MODE_OFF,
    onSliderValueChange: ((Long) -> Unit)? = null,
    onSliderValueChangeFinished: (() -> Unit)? = null,
    playerConnection: PlayerConnection? = null,
    lyricsSyncOffset: Int = 0,
    songVideo: SongVideo? = null,
    canvasArtwork: CanvasArtwork? = null,
    isPlayerExpanded: Boolean = true,
    queueSheetState: BottomSheetState? = null,
    isPreview: Boolean = false,
) {
    val context = LocalContext.current
    val syncLikesToSpotify by rememberPreference(SyncLikesToSpotifyKey, false)
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    val sekaTuneCanvasEnabled by rememberPreference(SekaiTuneCanvasKey, true)
    val canvasProceduralFallback by rememberPreference(CanvasProceduralFallbackKey, false)
    val canvasProceduralStyle by rememberEnumPreference(CanvasProceduralStyleKey, ProceduralCanvasStyle.KAWARP)
    val canvasAudioReactive by rememberPreference(CanvasAudioReactiveKey, false)
    val audioSessionId = playerConnection?.localPlayer?.audioSessionId ?: 0
    val artworkUrl = (data.artworkModel as? String)?.takeIf { it.isNotBlank() }

    val canvasPrimary = canvasArtwork?.animatedVertical?.takeIf { it.isNotBlank() }
    val canvasFallback = canvasArtwork?.videoUrlVertical?.takeIf { it.isNotBlank() }
    val hasCanvas = !canvasPrimary.isNullOrBlank() || !canvasFallback.isNullOrBlank()

    val proceduralBitmap by produceState<Bitmap?>(null, artworkUrl, sekaTuneCanvasEnabled, hasCanvas, canvasProceduralFallback, isPreview) {
        if (isPreview || !sekaTuneCanvasEnabled || !canvasProceduralFallback || hasCanvas || artworkUrl.isNullOrBlank()) {
            value = null
            return@produceState
        }
        withContext(Dispatchers.IO) {
            try {
                val request = ImageRequest.Builder(context)
                    .data(artworkUrl)
                    .allowHardware(false)
                    .build()
                val result = context.imageLoader.execute(request)
                if (result is SuccessResult) {
                    value = result.image.toBitmap()
                }
            } catch (_: Exception) {
                value = null
            }
        }
    }

    val canvasRenderMode = remember(
        sekaTuneCanvasEnabled,
        hasCanvas,
        canvasProceduralFallback,
        canvasProceduralStyle,
        canvasAudioReactive,
        audioSessionId,
        canvasPrimary,
        canvasFallback,
        proceduralBitmap,
        context,
    ) {
        when {
            !sekaTuneCanvasEnabled -> CanvasRenderMode.None
            hasCanvas -> CanvasRenderMode.Video(
                primaryUrl = canvasPrimary ?: canvasFallback!!,
                fallbackUrl = canvasFallback,
            )
            canvasProceduralFallback && proceduralBitmap != null -> resolveProceduralRenderMode(
                context = context,
                bitmap = proceduralBitmap,
                style = canvasProceduralStyle,
                audioSessionId = audioSessionId,
                audioReactive = canvasAudioReactive,
            )
            else -> CanvasRenderMode.None
        }
    }
    val hasLiveContent = !isPreview && (songVideo != null || canvasRenderMode !is CanvasRenderMode.None)
    val shouldPlayLive = data.isPlaying && isPlayerExpanded && !isPreview
    val liveSourceKey = songVideo?.videoId ?: canvasPrimary ?: canvasFallback ?: if (proceduralBitmap != null) artworkUrl.orEmpty() else ""
    var isLiveReady by remember(liveSourceKey) { mutableStateOf(false) }
    val liveAlpha by animateFloatAsState(
        targetValue = if (isLiveReady && hasLiveContent) 1f else 0f,
        animationSpec = tween(durationMillis = 350),
        label = "waveLiveAlpha",
    )

    val ambientColors = rememberAmbientColors()
    if (!isPreview || artworkUrl != null) {
        FollowPicture(ambientColors, artworkUrl)
    }

    val rawAccent = if (isPreview && artworkUrl == null) {
        data.accentColor
    } else {
        ambientColors.tone(ToneAccent)
    }
    val rawDeep = if (isPreview && artworkUrl == null) {
        data.surfaceColor
    } else {
        ambientColors.tone(ToneDeep)
    }

    // Derive readable, rich dark-tinted palette from album art
    val bgTop = PlayerBackgroundColorUtils.ensureComfortableColor(
        rawDeep,
        minBrightness = 0.16f,
        maxBrightness = 0.34f,
        minSaturation = 0.25f,
    )
    val bgMid = lerp(bgTop, Color(0xFF101014), 0.35f)
    val bgBottom = lerp(bgTop, Color(0xFF0A0A0D), 0.72f)
    val cardColor = lerp(bgTop, rawAccent, 0.24f).copy(alpha = 0.72f)
    val cardBorderColor = Color.White.copy(alpha = 0.08f)
    val waveAccent = PlayerBackgroundColorUtils.ensureComfortableColor(
        rawAccent,
        minBrightness = 0.48f,
        maxBrightness = 0.85f,
        minSaturation = 0.35f,
    )

    val foreground = Color.White
    val secondaryForeground = Color.White.copy(alpha = 0.65f)

    // Synced lyrics (current line + next line)
    val currentLyricsEntity by playerConnection?.currentLyrics?.collectAsStateWithLifecycle(initialValue = null)
        ?: remember { mutableStateOf(null) }
    val currentTrackId = playerConnection?.mediaMetadata?.value?.id
    val lyricsText = remember(currentLyricsEntity, currentTrackId) {
        currentLyricsEntity?.takeIf { currentTrackId == null || it.id == currentTrackId }?.lyrics
    }
    val hasLyrics = !lyricsText.isNullOrBlank() && lyricsText != LyricsEntity.LYRICS_NOT_FOUND

    val parsedLyrics = remember(lyricsText, data.durationMs) {
        if (!lyricsText.isNullOrBlank() && lyricsText != LyricsEntity.LYRICS_NOT_FOUND) {
            val parsed = when {
                LyricsUtils.isTtml(lyricsText) ->
                    LyricsUtils.parseTtml(lyricsText, (data.durationMs / 1000L).toInt())
                LyricsUtils.isLineSyncedLrc(lyricsText) ->
                    LyricsUtils.parseLyrics(lyricsText)
                else -> emptyList()
            }
            parsed.filter { !it.isBackground && it.text.isNotBlank() && it != LyricsEntry.HEAD_LYRICS_ENTRY }
        } else {
            emptyList()
        }
    }

    val (currentLyric, nextLyric) = remember(parsedLyrics, data.progressMs, lyricsSyncOffset, isRadio, isPreview, data.lyricLine) {
        when {
            isRadio -> "" to ""
            parsedLyrics.isNotEmpty() -> {
                val effectivePos = data.progressMs + lyricsSyncOffset.toLong()
                val idx = LyricsUtils.findCurrentLineIndex(parsedLyrics, effectivePos, 300L)
                val curr = parsedLyrics.getOrNull(idx)?.text.orEmpty()
                val next = parsedLyrics.getOrNull(idx + 1)?.text.orEmpty()
                curr to next
            }
            isPreview && data.lyricLine.isNotBlank() -> data.lyricLine to ""
            else -> "" to ""
        }
    }

    val statusTop = if (isPreview) 12.dp else 0.dp
    val navBottom = if (isPreview) 8.dp else WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(bgTop, bgMid, bgBottom),
                ),
            ),
    ) {
        val isLandscape = maxWidth > maxHeight

        if (isLandscape) {
            AudioWaveVisualizer(
                waveColor = waveAccent,
                isPlaying = data.isPlaying,
                isPlayerExpanded = isPlayerExpanded,
                isPreview = isPreview,
                bottomFadeColor = bgBottom,
                modifier = Modifier
                    .fillMaxWidth()
                    .fillMaxHeight(0.58f)
                    .align(Alignment.BottomCenter),
            )

            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + 8.dp, bottom = navBottom + 8.dp, start = 24.dp, end = 24.dp),
                horizontalArrangement = Arrangement.spacedBy(24.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier
                        .weight(0.45f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    WaveArtworkCard(
                        data = data,
                        isRadio = isRadio,
                        cardColor = cardColor,
                        borderColor = cardBorderColor,
                        foreground = foreground,
                        secondaryForeground = secondaryForeground,
                        songVideo = songVideo,
                        canvasRenderMode = canvasRenderMode,
                        hasLiveContent = hasLiveContent,
                        shouldPlayLive = shouldPlayLive,
                        liveAlpha = liveAlpha,
                        onLiveReadyChange = { isLiveReady = it },
                        modifier = Modifier
                            .weight(1f, fill = false)
                            .widthIn(max = 320.dp),
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(0.55f)
                        .fillMaxHeight(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.SpaceEvenly,
                ) {
                    if (!isPreview && playerConnection != null && !isRadio) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(110.dp)
                                .tapToOpenLyrics(enabled = hasLyrics, onOpenLyrics = onOpenLyrics),
                        ) {
                            LyricsContent(
                                lyricsMode = lyricsMode,
                                sliderPositionProvider = { null },
                                lyricsSyncOffset = lyricsSyncOffset,
                                textColor = foreground,
                                compactMode = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }
                    } else {
                        WaveLyricsBlock(
                            currentLine = currentLyric,
                            nextLine = nextLyric,
                            foreground = foreground,
                        )
                    }
                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WaveProgressBlock(
                            data = data,
                            isRadio = isRadio,
                            waveColor = waveAccent,
                            foreground = foreground,
                            secondaryForeground = secondaryForeground,
                            isPreview = isPreview,
                            onSliderValueChange = onSliderValueChange,
                            onSliderValueChangeFinished = onSliderValueChangeFinished,
                        )
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .swipeUpToOpenQueue(
                                    enabled = !isPreview,
                                    queueSheetState = queueSheetState,
                                    onOpenQueue = onOpenQueue,
                                ),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            WaveTransportRow(
                                isPlaying = data.isPlaying,
                                isLiked = data.isLiked,
                                syncLikesToSpotify = syncLikesToSpotify,
                                foreground = foreground,
                                accentColor = waveAccent,
                                onMenuClick = onMenuClick,
                                onPreviousClick = onPreviousClick,
                                onPlayPauseClick = onPlayPauseClick,
                                onNextClick = onNextClick,
                                onLikeClick = onLikeClick,
                            )
                            WaveBottomBar(
                                foreground = foreground,
                                onOpenQueue = onOpenQueue,
                            )
                        }
                    }
                }
            }
        } else {
            // Portrait z-order:
            //   0f: Album card + lyrics (behind wave)
            //   1f: AudioWaveVisualizer (in front of lyrics, non-interactive)
            //   2f: Progress bar, timestamps, controls, and bottom drag handle (on top of wave)
            Layout(
                modifier = Modifier.fillMaxSize(),
                content = {
                    // Child 0: Card + layout placeholder for lyrics top position
                    Column(
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        WaveArtworkCard(
                            data = data,
                            isRadio = isRadio,
                            cardColor = cardColor,
                            borderColor = cardBorderColor,
                            foreground = foreground,
                            secondaryForeground = secondaryForeground,
                            songVideo = songVideo,
                            canvasRenderMode = canvasRenderMode,
                            hasLiveContent = hasLiveContent,
                            shouldPlayLive = shouldPlayLive,
                            liveAlpha = liveAlpha,
                            onLiveReadyChange = { isLiveReady = it },
                            modifier = Modifier
                                .weight(1f, fill = false)
                                .fillMaxWidth(),
                        )

                        Spacer(Modifier.height(22.dp))

                        Spacer(Modifier.height(48.dp))
                    }

                    // Child 1: Wave layer (non-interactive, drawn over lyrics and under controls)
                    AudioWaveVisualizer(
                        waveColor = waveAccent,
                        isPlaying = data.isPlaying,
                        isPlayerExpanded = isPlayerExpanded,
                        isPreview = isPreview,
                        bottomFadeColor = bgBottom,
                        modifier = Modifier.fillMaxSize(),
                    )

                    // Child 2: Progress bar + timestamps + controls
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 6.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        WaveProgressBlock(
                            data = data,
                            isRadio = isRadio,
                            waveColor = waveAccent,
                            foreground = foreground,
                            secondaryForeground = secondaryForeground,
                            isPreview = isPreview,
                            onSliderValueChange = onSliderValueChange,
                            onSliderValueChangeFinished = onSliderValueChangeFinished,
                        )

                        Spacer(Modifier.height(10.dp))

                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .swipeUpToOpenQueue(
                                    enabled = !isPreview,
                                    queueSheetState = queueSheetState,
                                    onOpenQueue = onOpenQueue,
                                ),
                        ) {
                            WaveTransportRow(
                                isPlaying = data.isPlaying,
                                isLiked = data.isLiked,
                                syncLikesToSpotify = syncLikesToSpotify,
                                foreground = foreground,
                                accentColor = waveAccent,
                                onMenuClick = onMenuClick,
                                onPreviousClick = onPreviousClick,
                                onPlayPauseClick = onPlayPauseClick,
                                onNextClick = onNextClick,
                                onLikeClick = onLikeClick,
                            )
                        }
                    }

                    // Child 3: Swipe-up drag handle raised above bottom navigation area
                    WaveBottomBar(
                        foreground = foreground,
                        onOpenQueue = onOpenQueue,
                        modifier = Modifier
                            .padding(bottom = 38.dp)
                            .graphicsLayer {
                                val progress = (queueSheetState?.progress ?: 0f).coerceIn(0f, 1f)
                                alpha = (1f - progress * 4f).coerceIn(0f, 1f)
                                translationY = -progress * 48.dp.toPx()
                            }
                            .swipeUpToOpenQueue(
                                enabled = !isPreview,
                                queueSheetState = queueSheetState,
                                onOpenQueue = onOpenQueue,
                            ),
                    )

                    // Child 4: Synced lyrics area extending downward under the wave (zIndex 0f, display-only)
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .tapToOpenLyrics(enabled = !isPreview && !isRadio && hasLyrics, onOpenLyrics = onOpenLyrics),
                    ) {
                        if (!isPreview && playerConnection != null && !isRadio) {
                            LyricsContent(
                                lyricsMode = lyricsMode,
                                sliderPositionProvider = { null },
                                lyricsSyncOffset = lyricsSyncOffset,
                                textColor = foreground,
                                compactMode = true,
                                modifier = Modifier.fillMaxSize(),
                            )
                        } else {
                            WaveLyricsBlock(
                                currentLine = currentLyric,
                                nextLine = nextLyric,
                                foreground = foreground,
                            )
                        }
                    }

                    // Child 5: Swipe-up catch zone covering all empty space below the progress bar down to the bottom edge
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .swipeUpToOpenQueue(
                                enabled = !isPreview,
                                queueSheetState = queueSheetState,
                                onOpenQueue = onOpenQueue,
                            ),
                    )
                },
            ) { measurables, constraints ->
                val topPadPx = (statusTop + 6.dp).roundToPx()
                val bottomPadPx = (navBottom + 6.dp).roundToPx()
                val horizPadPx = 16.dp.roundToPx()
                val lyricsHorizPadPx = 6.dp.roundToPx()
                val lyricsPlaceholderPx = 48.dp.roundToPx()
                val spacer6Px = 6.dp.roundToPx()
                val spacer20Px = 20.dp.roundToPx()

                val availW = (constraints.maxWidth - horizPadPx * 2).coerceAtLeast(0)
                val availH = (constraints.maxHeight - topPadPx - bottomPadPx).coerceAtLeast(0)

                val bottomControlsPlaceable = measurables[2].measure(
                    Constraints(maxWidth = availW, maxHeight = availH),
                )
                val maxTopH = (availH - bottomControlsPlaceable.height - spacer6Px - spacer20Px).coerceAtLeast(0)
                val topContentPlaceable = measurables[0].measure(
                    Constraints(maxWidth = availW, maxHeight = maxTopH),
                )

                val waveH = (constraints.maxHeight * 0.41f).roundToInt().coerceAtLeast(0)
                val wavePlaceable = measurables[1].measure(
                    Constraints.fixed(width = constraints.maxWidth, height = waveH),
                )
                val bottomBarPlaceable = measurables[3].measure(
                    Constraints(maxWidth = constraints.maxWidth, maxHeight = constraints.maxHeight),
                )

                val totalContentH = topContentPlaceable.height + spacer6Px + bottomControlsPlaceable.height + spacer20Px
                val startY = topPadPx + ((availH - totalContentH) / 2).coerceAtLeast(0)
                val cardY = (startY - 24.dp.roundToPx()).coerceAtLeast(topPadPx + 8.dp.roundToPx())
                val lyricsTopY = cardY + topContentPlaceable.height - lyricsPlaceholderPx - 10.dp.roundToPx()
                val lyricsW = (availW - lyricsHorizPadPx * 2).coerceAtLeast(0)
                val lyricsH = (constraints.maxHeight - lyricsTopY - bottomPadPx).coerceAtLeast(lyricsPlaceholderPx)
                val lyricsPlaceable = measurables[4].measure(
                    Constraints.fixed(width = lyricsW, height = lyricsH),
                )
                val bottomSwipeTopY = (startY + topContentPlaceable.height + spacer6Px + 92.dp.roundToPx())
                    .coerceAtMost(constraints.maxHeight)
                val bottomSwipeH = (constraints.maxHeight - bottomSwipeTopY).coerceAtLeast(0)
                val bottomSwipePlaceable = measurables[5].measure(
                    Constraints.fixed(width = constraints.maxWidth, height = bottomSwipeH),
                )

                layout(constraints.maxWidth, constraints.maxHeight) {
                    topContentPlaceable.placeRelative(
                        x = horizPadPx,
                        y = cardY,
                        zIndex = 0f,
                    )
                    lyricsPlaceable.placeRelative(
                        x = horizPadPx + lyricsHorizPadPx,
                        y = lyricsTopY,
                        zIndex = 0f,
                    )
                    wavePlaceable.placeRelative(
                        x = 0,
                        y = constraints.maxHeight - waveH,
                        zIndex = 1f,
                    )
                    bottomSwipePlaceable.placeRelative(
                        x = 0,
                        y = bottomSwipeTopY,
                        zIndex = 1.5f,
                    )
                    bottomControlsPlaceable.placeRelative(
                        x = horizPadPx,
                        y = startY + topContentPlaceable.height + spacer6Px,
                        zIndex = 2f,
                    )
                    bottomBarPlaceable.placeRelative(
                        x = 0,
                        y = constraints.maxHeight - bottomBarPlaceable.height,
                        zIndex = 2f,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveArtworkCard(
    data: PlayerPreviewData,
    isRadio: Boolean,
    cardColor: Color,
    borderColor: Color,
    foreground: Color,
    secondaryForeground: Color,
    songVideo: SongVideo? = null,
    canvasRenderMode: CanvasRenderMode = CanvasRenderMode.None,
    hasLiveContent: Boolean = false,
    shouldPlayLive: Boolean = false,
    liveAlpha: Float = 0f,
    onLiveReadyChange: (Boolean) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val cardShape = RoundedCornerShape(24.dp)
    val cardFillBrush = Brush.verticalGradient(
        0.0f to cardColor.copy(alpha = 0f),
        0.18f to cardColor.copy(alpha = cardColor.alpha * 0.28f),
        0.38f to cardColor.copy(alpha = cardColor.alpha * 0.75f),
        0.55f to cardColor,
        1.0f to cardColor,
    )
    val cardBorderBrush = Brush.verticalGradient(
        0.0f to borderColor.copy(alpha = 0f),
        0.25f to borderColor.copy(alpha = 0f),
        0.62f to borderColor,
        1.0f to borderColor,
    )

    Column(
        modifier = modifier
            .clip(cardShape)
            .background(cardFillBrush)
            .border(1.dp, cardBorderBrush, cardShape)
            .padding(12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp)),
        ) {
            AsyncImage(
                model = data.artworkModel,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize(),
            )

            if (hasLiveContent) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer { alpha = liveAlpha },
                ) {
                    if (songVideo != null) {
                        YouTubeVideoBackground(
                            video = songVideo,
                            isPlaying = shouldPlayLive,
                            onShowingChange = onLiveReadyChange,
                            modifier = Modifier.fillMaxSize(),
                        )
                    } else if (canvasRenderMode !is CanvasRenderMode.None) {
                        CanvasArtworkPlayer(
                            renderMode = canvasRenderMode,
                            isPlaying = shouldPlayLive,
                            resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                            onReady = { onLiveReadyChange(true) },
                            modifier = Modifier.fillMaxSize(),
                        )
                    }
                }
            }
        }

        Spacer(Modifier.height(14.dp))

        Text(
            text = data.title,
            color = foreground,
            style = MaterialTheme.typography.titleMedium,
            fontSize = 18.sp,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(),
        )

        Spacer(Modifier.height(2.dp))

        Text(
            text = data.artist,
            color = secondaryForeground,
            style = MaterialTheme.typography.bodySmall,
            fontSize = 13.sp,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier.fillMaxWidth(),
        )
    }
}

@Composable
private fun WaveLyricsBlock(
    currentLine: String,
    nextLine: String,
    foreground: Color,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        contentAlignment = Alignment.Center,
    ) {
        AnimatedVisibility(
            visible = currentLine.isNotBlank(),
            enter = fadeIn(tween(250)),
            exit = fadeOut(tween(200)),
            modifier = Modifier.fillMaxWidth(),
        ) {
            AnimatedContent(
                targetState = currentLine to nextLine,
                transitionSpec = {
                    val enter = slideInVertically(animationSpec = tween(250)) { it / 3 } + fadeIn(animationSpec = tween(250))
                    val exit = slideOutVertically(animationSpec = tween(250)) { -it / 3 } + fadeOut(animationSpec = tween(200))
                    enter togetherWith exit
                },
                label = "waveLyricsTransition",
            ) { (curr, next) ->
                Column(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center,
                ) {
                    Text(
                        text = curr,
                        color = foreground.copy(alpha = 0.95f),
                        style = MaterialTheme.typography.bodyMedium,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center,
                    )
                    if (next.isNotBlank()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = next,
                            color = foreground.copy(alpha = 0.42f),
                            style = MaterialTheme.typography.bodySmall,
                            fontSize = 13.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center,
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaveProgressBlock(
    data: PlayerPreviewData,
    isRadio: Boolean,
    waveColor: Color,
    foreground: Color,
    secondaryForeground: Color,
    isPreview: Boolean,
    onSliderValueChange: ((Long) -> Unit)?,
    onSliderValueChangeFinished: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(92.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.BottomCenter)
                .padding(bottom = 2.dp),
        ) {
            if (isRadio) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = foreground.copy(alpha = 0.16f),
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    Text(
                        text = "LIVE",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = FontWeight.Bold,
                        color = foreground,
                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp),
                    )
                }
            } else {
                val safeDuration = if (data.durationMs <= 0L || data.durationMs == C.TIME_UNSET) 0f else data.durationMs.toFloat()
                val safeValue = data.progressMs.toFloat().coerceIn(0f, safeDuration.coerceAtLeast(0f))
                val interactionSource = remember { MutableInteractionSource() }

                val sliderColors = SliderDefaults.colors(
                    activeTrackColor = lerp(waveColor, Color.White, 0.35f),
                    inactiveTrackColor = foreground.copy(alpha = 0.24f),
                    thumbColor = Color.White,
                )

                Slider(
                    value = safeValue,
                    valueRange = 0f..safeDuration.coerceAtLeast(1f),
                    onValueChange = { onSliderValueChange?.invoke(it.toLong()) },
                    onValueChangeFinished = { onSliderValueChangeFinished?.invoke() },
                    enabled = safeDuration > 0f && !isPreview,
                    interactionSource = interactionSource,
                    colors = sliderColors,
                    thumb = {
                        Box(
                            modifier = Modifier
                                .size(12.dp)
                                .clip(CircleShape)
                                .background(Color.White),
                        )
                    },
                    track = { sliderState ->
                        PlayerSliderTrack(
                            sliderState = sliderState,
                            colors = sliderColors,
                            trackHeight = 4.dp,
                            isBuffering = false,
                        )
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp),
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = makeTimeString(data.progressMs),
                        color = secondaryForeground,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                    )
                    Text(
                        text = if (data.durationMs > 0L) makeTimeString(data.durationMs) else "0:00",
                        color = secondaryForeground,
                        style = MaterialTheme.typography.labelSmall,
                        fontSize = 11.sp,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveTransportRow(
    isPlaying: Boolean,
    isLiked: Boolean,
    syncLikesToSpotify: Boolean,
    foreground: Color,
    accentColor: Color,
    onMenuClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onLikeClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onMenuClick) {
            Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = stringResource(R.string.more_options),
                tint = foreground.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
        }

        IconButton(onClick = onPreviousClick) {
            Icon(
                painter = painterResource(R.drawable.skip_previous),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(30.dp),
            )
        }

        IconButton(
            onClick = onPlayPauseClick,
            modifier = Modifier.size(56.dp),
        ) {
            Icon(
                painter = painterResource(if (isPlaying) R.drawable.pause else R.drawable.play),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(36.dp),
            )
        }

        IconButton(onClick = onNextClick) {
            Icon(
                painter = painterResource(R.drawable.skip_next),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(30.dp),
            )
        }

        IconButton(onClick = onLikeClick, modifier = Modifier.size(38.dp)) {
            val likeIcon = if (syncLikesToSpotify) {
                if (isLiked) R.drawable.check else R.drawable.add
            } else {
                if (isLiked) R.drawable.favorite else R.drawable.favorite_border
            }
            Icon(
                painter = painterResource(likeIcon),
                contentDescription = null,
                tint = if (isLiked) lerp(accentColor, Color.White, 0.35f) else foreground.copy(alpha = 0.85f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun WaveBottomBar(
    foreground: Color,
    onOpenQueue: () -> Unit,
    onOpenLyrics: () -> Unit = {},
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier = Modifier
                .clip(CircleShape)
                .clickable(onClick = onOpenQueue)
                .padding(horizontal = 24.dp, vertical = 6.dp),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .width(36.dp)
                    .height(4.dp)
                    .clip(CircleShape)
                    .background(foreground.copy(alpha = 0.35f)),
            )
        }
    }
}

@Composable
private fun Modifier.tapToOpenLyrics(
    enabled: Boolean,
    onOpenLyrics: () -> Unit,
): Modifier {
    if (!enabled) return this
    val touchSlop = LocalViewConfiguration.current.touchSlop
    return pointerInput(onOpenLyrics, touchSlop) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
            var totalDx = 0f
            var totalDy = 0f
            var movedPastSlop = false

            while (true) {
                val event = awaitPointerEvent(PointerEventPass.Initial)
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y
                if (abs(totalDx) > touchSlop || abs(totalDy) > touchSlop) {
                    movedPastSlop = true
                    break
                }
                if (!change.pressed) {
                    if (!movedPastSlop) {
                        onOpenLyrics()
                    }
                    break
                }
            }
        }
    }
}

@Composable
private fun Modifier.swipeUpToOpenQueue(
    enabled: Boolean,
    queueSheetState: BottomSheetState?,
    onOpenQueue: () -> Unit,
): Modifier {
    if (!enabled) return this
    val touchSlop = LocalViewConfiguration.current.touchSlop
    return pointerInput(queueSheetState, onOpenQueue, touchSlop) {
        val velocityTracker = VelocityTracker()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            velocityTracker.resetTracking()
            velocityTracker.addPointerInputChange(down)
            var totalDx = 0f
            var totalDy = 0f
            var lockedHorizontal = false
            var lockedVertical = false
            var triggeredFallback = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) {
                    if (lockedVertical && queueSheetState != null) {
                        val velocity = -velocityTracker.calculateVelocity().y
                        velocityTracker.resetTracking()
                        queueSheetState.performFling(velocity, null)
                    } else {
                        velocityTracker.resetTracking()
                    }
                    break
                }

                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y

                if (!lockedVertical && !lockedHorizontal) {
                    if (abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                        lockedHorizontal = true
                    } else if (totalDy > touchSlop && abs(totalDy) > abs(totalDx)) {
                        // Downward drag while queue is closed belongs to player collapse
                        break
                    } else if (totalDy < -touchSlop && abs(totalDy) > abs(totalDx) * 1.25f) {
                        lockedVertical = true
                        if (queueSheetState != null) {
                            velocityTracker.addPointerInputChange(change)
                            change.consume()
                            queueSheetState.dispatchRawDelta(delta.y)
                        } else if (!triggeredFallback) {
                            triggeredFallback = true
                            change.consume()
                            onOpenQueue()
                            break
                        }
                    }
                } else if (lockedVertical) {
                    if (queueSheetState != null) {
                        velocityTracker.addPointerInputChange(change)
                        change.consume()
                        queueSheetState.dispatchRawDelta(delta.y)
                    }
                }
            }
        }
    }
}
