/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.aod

import android.graphics.RectF
import android.graphics.Typeface
import android.os.Build
import android.text.format.DateFormat
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.basicMarquee
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.GenericShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.FlashlightOff
import androidx.compose.material.icons.rounded.FlashlightOn
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.BlurEffect
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.TileMode
import androidx.compose.ui.graphics.asComposePath
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.painter.Painter
import androidx.compose.ui.graphics.vector.rememberVectorPainter
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChangeIgnoreConsumed
import androidx.compose.ui.input.pointer.util.VelocityTracker
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalFontFamilyResolver
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.Player
import androidx.media3.ui.AspectRatioFrameLayout
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.canvas.CanvasRequestPolicy
import moe.rgsekai.sekaitune.canvas.CanvasSource
import moe.rgsekai.sekaitune.canvas.models.CanvasArtwork
import moe.rgsekai.sekaitune.constants.CanvasFallbackKey
import moe.rgsekai.sekaitune.constants.CanvasMeteredKey
import moe.rgsekai.sekaitune.constants.CanvasPriorityOrderKey
import moe.rgsekai.sekaitune.constants.CanvasSourceKey
import moe.rgsekai.sekaitune.constants.CanvasWifiOnlyKey
import moe.rgsekai.sekaitune.constants.LyricsMode
import moe.rgsekai.sekaitune.constants.LyricsModeKey
import moe.rgsekai.sekaitune.constants.SpotifySpDcKey
import moe.rgsekai.sekaitune.constants.UseYtVideoAsCanvasKey
import moe.rgsekai.sekaitune.extensions.RadioMediaIdPrefix
import moe.rgsekai.sekaitune.extensions.togglePlayPause
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.playback.PlayerConnection
import moe.rgsekai.sekaitune.ui.player.CanvasArtworkPlaybackCache
import moe.rgsekai.sekaitune.ui.player.CanvasArtworkPlayer
import moe.rgsekai.sekaitune.ui.player.CanvasRenderMode
import moe.rgsekai.sekaitune.ui.player.LyricsContent
import moe.rgsekai.sekaitune.ui.player.YouTubeVideoBackground
import moe.rgsekai.sekaitune.ui.player.rememberSongVideoLookup
import moe.rgsekai.sekaitune.ui.player.resolveCanvasArtworkForPlayback
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberLowDataModeActive
import moe.rgsekai.sekaitune.utils.rememberPreference
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale
import kotlin.math.abs
import kotlin.math.ceil

private const val ART_FADE_FRACTION = 0.42f
private const val ART_TOP_FADE_FRACTION = 0.20f
private val LYRICS_FADE_TOP = 96.dp
private val LYRICS_FADE_BOTTOM = 64.dp
private val UNLOCK_DISTANCE = 110.dp
private const val UNLOCK_FLING_DP_S = 900f
private val QUICK_ACTION_SIZE = 52.dp
private val CARD_SHAPE = RoundedCornerShape(30.dp)
private val LARGE_CLOCK_GAP = 10.dp
private const val CLOCK_FEATURES = "case"

private fun artTop(cardTop: Dp, screen: Dp, art: Dp): Dp {
    val centre = if (cardTop > 0.dp) cardTop / 2 else screen / 2
    return (centre - art / 2).coerceIn(0.dp, (screen - art).coerceAtLeast(0.dp))
}

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AodLockscreenScreen(
    playerConnection: PlayerConnection?,
    unlockCancels: Int,
    largeClock: Boolean,
    animatedArtwork: Boolean,
    tallArtwork: Boolean,
    quickActions: Boolean,
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleTorch: () -> Unit,
    onOpenApp: () -> Unit,
    onUnlock: () -> Unit,
) {
    val mediaMetadata by playerConnection?.mediaMetadata?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(null) }
    val isPlaying by playerConnection?.isPlaying?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) }
    val playbackState by playerConnection?.playbackState?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(Player.STATE_IDLE) }
    val currentSong by playerConnection?.currentSong?.collectAsStateWithLifecycle(null)
        ?: remember { mutableStateOf(null) }
    val currentLyricsEntity by playerConnection?.currentLyrics?.collectAsStateWithLifecycle(null)
        ?: remember { mutableStateOf(null) }
    val canSkipPrevious by playerConnection?.canSkipPrevious?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(true) }
    val canSkipNext by playerConnection?.canSkipNext?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(true) }
    val currentRadioLiked by playerConnection?.currentRadioLiked?.collectAsStateWithLifecycle()
        ?: remember { mutableStateOf(false) }

    val isRadio = mediaMetadata?.id?.startsWith(RadioMediaIdPrefix) == true
    val liked = if (isRadio) currentRadioLiked else currentSong?.song?.liked == true
    val isLoading = playbackState == Player.STATE_BUFFERING

    var positionMs by remember { mutableLongStateOf(0L) }
    var durationMs by remember { mutableLongStateOf(0L) }
    LaunchedEffect(playerConnection, mediaMetadata?.id, playbackState, isPlaying) {
        while (isActive) {
            val player = playerConnection?.player
            if (player != null) {
                positionMs = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration
                durationMs = if (dur > 0L) dur else (mediaMetadata?.duration?.toLong()?.times(1000L) ?: 0L)
            }
            delay(if (isPlaying) 250L else 500L)
        }
    }

    val scope = rememberCoroutineScope()
    val density = LocalDensity.current
    val touchSlop = LocalViewConfiguration.current.touchSlop
    val lift = remember { Animatable(0f) }
    val unlockPx = with(density) { UNLOCK_DISTANCE.toPx() }
    var unlocking by remember { mutableStateOf(false) }
    var cardTop by remember { mutableStateOf(0.dp) }
    var lyricsOpen by remember { mutableStateOf(AodLockscreenActivity.lyricsOpen) }

    val toggleLyrics = {
        lyricsOpen = !lyricsOpen
        AodLockscreenActivity.lyricsOpen = lyricsOpen
    }

    BackHandler(enabled = lyricsOpen) {
        lyricsOpen = false
        AodLockscreenActivity.lyricsOpen = false
    }

    LaunchedEffect(unlockCancels) {
        if (unlockCancels == 0) return@LaunchedEffect
        unlocking = false
        lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 380f))
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black)
            .pointerInput(unlockPx) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    if (unlocking) return@awaitEachGesture
                    val velocity = VelocityTracker()
                    velocity.addPosition(down.uptimeMillis, down.position)
                    var dx = 0f
                    var dy = 0f
                    var claimedVertical = false
                    var claimedHorizontal = false
                    while (true) {
                        val event = awaitPointerEvent()
                        val change = event.changes.firstOrNull { it.id == down.id } ?: break
                        if (!change.pressed) break
                        if (!claimedVertical && !claimedHorizontal && change.isConsumed) return@awaitEachGesture
                        val delta = change.positionChangeIgnoreConsumed()
                        dx += delta.x
                        dy += delta.y
                        velocity.addPosition(change.uptimeMillis, change.position)
                        if (!claimedVertical && !claimedHorizontal) {
                            if (-dy > touchSlop && abs(dy) > abs(dx) * 1.2f) {
                                claimedVertical = true
                            } else if (abs(dx) > touchSlop * 1.8f && abs(dx) > abs(dy) * 1.5f) {
                                claimedHorizontal = true
                            }
                        }
                        if (claimedVertical) {
                            change.consume()
                            scope.launch { lift.snapTo(dy.coerceAtMost(0f)) }
                        } else if (claimedHorizontal) {
                            change.consume()
                        }
                    }
                    if (claimedHorizontal) {
                        if (dx < -72f && canSkipNext) {
                            playerConnection?.player?.seekToNextMediaItem()
                        } else if (dx > 72f && canSkipPrevious) {
                            playerConnection?.player?.seekToPreviousMediaItem()
                        }
                        return@awaitEachGesture
                    }
                    if (!claimedVertical) return@awaitEachGesture
                    val flingUp = -velocity.calculateVelocity().y / density.density > UNLOCK_FLING_DP_S
                    if (-lift.value >= unlockPx || flingUp) {
                        unlocking = true
                        scope.launch { lift.animateTo(-size.height * 0.35f, tween(180, easing = FastOutSlowInEasing)) }
                        onUnlock()
                    } else {
                        scope.launch { lift.animateTo(0f, spring(dampingRatio = 0.82f, stiffness = 420f)) }
                    }
                }
            },
    ) {
        val width = maxWidth
        val height = maxHeight
        val heightPx = constraints.maxHeight.toFloat()
        val liftShare = { (-lift.value / (heightPx * 0.35f)).coerceIn(0f, 1f) }
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()

        Box(
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    translationY = lift.value
                    alpha = (1f - liftShare()).coerceIn(0f, 1f)
                },
        ) {
            if (mediaMetadata != null) {
                LockScreenSleeve(
                    metadata = mediaMetadata!!,
                    isPlaying = isPlaying,
                    width = width,
                    height = height,
                    tallArtwork = tallArtwork,
                    animatedArtwork = animatedArtwork,
                    lyricsOpen = lyricsOpen,
                    cardTop = cardTop,
                )

                LockScreenChrome(
                    metadata = mediaMetadata!!,
                    isPlaying = isPlaying,
                    isLoading = isLoading,
                    positionMs = positionMs,
                    durationMs = durationMs,
                    liked = liked,
                    canSkipNext = canSkipNext,
                    lyricsOpen = lyricsOpen,
                    lyricsSyncOffset = currentSong?.song?.lyricsOffset ?: 0,
                    statusTop = statusTop,
                    quickActions = quickActions,
                    torchAvailable = torchAvailable,
                    torchOn = torchOn,
                    onToggleLike = { playerConnection?.toggleLike() },
                    onPrevious = { playerConnection?.player?.seekToPrevious() },
                    onPlayPause = { playerConnection?.player?.togglePlayPause() },
                    onNext = { playerConnection?.player?.seekToNextMediaItem() },
                    onSeek = { target ->
                        positionMs = target
                        playerConnection?.player?.seekTo(target)
                    },
                    onToggleLyrics = toggleLyrics,
                    onToggleTorch = onToggleTorch,
                    onOpenApp = onOpenApp,
                    onCardTop = { cardTop = it },
                )
            } else {
                LockScreenClock(
                    large = largeClock,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = statusTop + 42.dp),
                )
            }
        }

        // Home indicator bar at the very bottom
        Box(
            modifier = Modifier
                .align(Alignment.BottomCenter)
                .padding(bottom = 8.dp)
                .graphicsLayer {
                    translationY = lift.value * 0.4f
                    alpha = (1f - liftShare()).coerceIn(0f, 1f)
                }
                .width(140.dp)
                .height(5.dp)
                .clip(CircleShape)
                .background(Color.White),
        )
    }
}

@Composable
private fun LockScreenSleeve(
    metadata: MediaMetadata,
    isPlaying: Boolean,
    width: Dp,
    height: Dp,
    tallArtwork: Boolean,
    animatedArtwork: Boolean,
    lyricsOpen: Boolean,
    cardTop: Dp,
) {
    val context = LocalContext.current
    val thumbUrl = metadata.thumbnailUrl

    val useYtVideoCanvas by rememberPreference(UseYtVideoAsCanvasKey, false)
    val canvasPriorityRaw by rememberPreference(CanvasPriorityOrderKey, "")
    val canvasPriorityOrder = remember(canvasPriorityRaw) { CanvasSource.parsePriorityOrder(canvasPriorityRaw) }
    val canvasMetered by rememberPreference(CanvasMeteredKey, true)
    val canvasWifiOnly by rememberPreference(CanvasWifiOnlyKey, false)
    val canvasFallback by rememberPreference(CanvasFallbackKey, true)
    val spotifySpDc by rememberPreference(SpotifySpDcKey, "")
    val lowDataModeActive = rememberLowDataModeActive()
    val isWifiConnected = moe.rgsekai.sekaitune.utils.rememberIsWifiConnected()
    val canvasWifiBlocked = canvasWifiOnly && !isWifiConnected

    val storefront = remember {
        val country = Locale.getDefault().country
        if (country.length == 2) country.lowercase(Locale.ROOT) else "us"
    }
    val canvasPolicy = remember(canvasPriorityOrder, canvasMetered, canvasFallback, spotifySpDc) {
        CanvasRequestPolicy(
            preferredSource = CanvasSource.ALL,
            allowMetered = canvasMetered,
            allowFallback = canvasFallback,
            spDc = spotifySpDc.takeIf { it.isNotBlank() },
            priorityOrder = canvasPriorityOrder,
        )
    }

    // YouTube Live Album Art lookup when enabled
    val ytVideoLookup = rememberSongVideoLookup(
        mediaId = metadata.id,
        title = metadata.title,
        artist = metadata.artists.joinToString { it.name },
        isVideoSong = metadata.isMusicVideo,
        enabled = animatedArtwork && useYtVideoCanvas && !canvasWifiBlocked,
    )
    val ytVideo = if (animatedArtwork && useYtVideoCanvas && !canvasWifiBlocked) ytVideoLookup.video else null
    var ytVideoShowing by remember(metadata.id, ytVideo?.videoId) { mutableStateOf(false) }

    // Spotify / Apple / Tidal Canvas resolution when YouTube video canvas is not active
    var canvasArtwork by remember(metadata.id, animatedArtwork, useYtVideoCanvas) {
        mutableStateOf(
            if (animatedArtwork && !useYtVideoCanvas && metadata.id.isNotBlank()) {
                CanvasArtworkPlaybackCache.get(metadata.id, preferCachedOnly = true)
            } else {
                null
            },
        )
    }
    LaunchedEffect(metadata.id, animatedArtwork, useYtVideoCanvas, canvasPolicy, lowDataModeActive, canvasWifiBlocked) {
        if (!animatedArtwork || useYtVideoCanvas || metadata.id.isBlank()) {
            canvasArtwork = null
            return@LaunchedEffect
        }
        canvasArtwork = resolveCanvasArtworkForPlayback(
            mediaId = metadata.id,
            songTitleRaw = metadata.title,
            artistNameRaw = metadata.artists.firstOrNull()?.name.orEmpty(),
            albumId = metadata.album?.id,
            albumTitleRaw = metadata.album?.title,
            storefront = storefront,
            requireVertical = true,
            allowNetwork = !canvasWifiBlocked && (canvasMetered || !lowDataModeActive),
            canvasPolicy = canvasPolicy,
        )
    }

    val videoUrl = (canvasArtwork?.preferredVerticalAnimationUrl ?: canvasArtwork?.preferredAnimationUrl)?.takeIf { it.isNotBlank() }
    val isSpotifyCanvas = !canvasArtwork?.preferredVerticalAnimationUrl.isNullOrBlank() && videoUrl != null
    var clipRendered by remember(videoUrl) { mutableStateOf(false) }
    val liveActive = (ytVideo != null && ytVideoShowing) || (videoUrl != null && clipRendered)
    val stillAlpha by animateFloatAsState(
        targetValue = if (liveActive) 0f else 1f,
        animationSpec = tween(450),
        label = "lockStillAlpha",
    )

    val stillHeight = if (tallArtwork) width * 4f / 3f else width
    val stillTop = artTop(cardTop, height, stillHeight)
    val lyricsScrimAlpha by animateFloatAsState(
        targetValue = if (lyricsOpen) 1f else 0f,
        animationSpec = tween(if (lyricsOpen) 340 else 240, easing = FastOutSlowInEasing),
        label = "lockLyricsScrim",
    )

    Box(Modifier.fillMaxSize()) {
        // Blurred artwork backdrop across the full screen
        if (!thumbUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .fillMaxSize()
                    .blur(if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) 64.dp else 32.dp),
            )
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.28f),
                            0.55f to Color.Black.copy(alpha = 0.36f),
                            1.0f to Color.Black.copy(alpha = 0.56f),
                        ),
                    ),
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(
                        Brush.verticalGradient(
                            listOf(Color(0xFF1F2229), Color(0xFF0E1014), Color.Black),
                        ),
                    ),
            )
        }

        // Sharp cover artwork (fades out into blurred backdrop when lyrics are open)
        val foregroundArtAlpha = stillAlpha * (1f - lyricsScrimAlpha)
        if (foregroundArtAlpha > 0f && !thumbUrl.isNullOrBlank()) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(thumbUrl)
                    .crossfade(true)
                    .build(),
                contentDescription = null,
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .offset(y = stillTop)
                    .fillMaxWidth()
                    .height(stillHeight)
                    .graphicsLayer {
                        alpha = foregroundArtAlpha
                        compositingStrategy = CompositingStrategy.Offscreen
                    }
                    .edgeFade(top = ART_TOP_FADE_FRACTION, bottom = ART_FADE_FRACTION),
            )
        }

        val liveVideoModifier = if (lyricsOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            Modifier.blur(42.dp)
        } else {
            Modifier
        }
        if (ytVideo != null) {
            YouTubeVideoBackground(
                video = ytVideo,
                isPlaying = isPlaying,
                onShowingChange = { shown -> ytVideoShowing = shown },
                modifier = Modifier
                    .fillMaxSize()
                    .then(liveVideoModifier),
            )
        } else if (videoUrl != null) {
            val clipModifier = if (isSpotifyCanvas) {
                Modifier.fillMaxSize()
            } else {
                Modifier
                    .offset(y = stillTop)
                    .fillMaxWidth()
                    .height(stillHeight)
            }
            CanvasArtworkPlayer(
                renderMode = CanvasRenderMode.Video(primaryUrl = videoUrl),
                isPlaying = isPlaying,
                resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                onReady = { clipRendered = true },
                modifier = clipModifier.then(liveVideoModifier),
            )
        }

        // Subtle dark gradient at the top behind the status bar & clock
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(170.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.32f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )

        // Dark scrim when lyrics are open so lyrics stand out clearly
        if (lyricsScrimAlpha > 0f) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .graphicsLayer { alpha = lyricsScrimAlpha }
                    .background(
                        Brush.verticalGradient(
                            0.0f to Color.Black.copy(alpha = 0.78f),
                            0.5f to Color.Black.copy(alpha = 0.68f),
                            1.0f to Color.Black.copy(alpha = 0.78f),
                        ),
                    ),
            )
        }
    }
}

private fun Modifier.edgeFade(top: Float, bottom: Float): Modifier = drawWithContent {
    drawContent()
    val stops = Array(17) { i ->
        val t = i / 16f
        t to Color.Black.copy(alpha = 1f - smootherStep(t))
    }
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = stops,
            startY = size.height * (1f - bottom),
            endY = size.height,
        ),
        blendMode = BlendMode.DstIn,
    )
    drawRect(
        brush = Brush.verticalGradient(
            colorStops = stops,
            startY = size.height * top,
            endY = 0f,
        ),
        blendMode = BlendMode.DstIn,
    )
}

@Composable
private fun LockScreenChrome(
    metadata: MediaMetadata,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: Long,
    durationMs: Long,
    liked: Boolean,
    canSkipNext: Boolean,
    lyricsOpen: Boolean,
    lyricsSyncOffset: Int,
    statusTop: Dp,
    quickActions: Boolean,
    torchAvailable: Boolean,
    torchOn: Boolean,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleLyrics: () -> Unit,
    onToggleTorch: () -> Unit,
    onOpenApp: () -> Unit,
    onCardTop: (Dp) -> Unit,
) {
    val density = LocalDensity.current
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter,
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize()
                .padding(bottom = 27.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
            ) {
                androidx.compose.animation.AnimatedVisibility(
                    visible = lyricsOpen,
                    enter = fadeIn(tween(300)),
                    exit = fadeOut(tween(180)),
                    modifier = Modifier.fillMaxSize(),
                ) {
                    CompositionLocalProvider(LocalContentColor provides Color.White) {
                        LyricsContent(
                            lyricsMode = lyricsMode,
                            sliderPositionProvider = { null },
                            lyricsSyncOffset = lyricsSyncOffset,
                            textColor = Color.White,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(top = statusTop, start = 12.dp, end = 12.dp),
                        )
                    }
                }
            }

            Spacer(Modifier.height(12.dp))

            LockScreenMediaCard(
                metadata = metadata,
                isPlaying = isPlaying,
                isLoading = isLoading,
                positionMs = positionMs,
                durationMs = durationMs,
                liked = liked,
                canSkipNext = canSkipNext,
                lyricsOpen = lyricsOpen,
                onToggleLike = onToggleLike,
                onPrevious = onPrevious,
                onPlayPause = onPlayPause,
                onNext = onNext,
                onSeek = onSeek,
                onToggleLyrics = onToggleLyrics,
                modifier = Modifier
                    .padding(horizontal = 13.dp)
                    .onGloballyPositioned { onCardTop(with(density) { it.positionInParent().y.toDp() }) },
            )

            Spacer(Modifier.height(19.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 36.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                if (quickActions && torchAvailable) {
                    LockQuickAction(
                        icon = rememberVectorPainter(
                            if (torchOn) Icons.Rounded.FlashlightOn else Icons.Rounded.FlashlightOff,
                        ),
                        iconSize = DpSize(22.dp, 22.dp),
                        contentDescription = stringResource(R.string.lock_screen_flashlight),
                        active = torchOn,
                        onClick = onToggleTorch,
                    )
                } else {
                    Spacer(Modifier.size(QUICK_ACTION_SIZE))
                }

                LockScreenCompactClock(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 12.dp),
                )

                if (quickActions) {
                    LockQuickAction(
                        icon = painterResource(R.drawable.sekai_tune_logo_white_transparent),
                        iconSize = DpSize(26.dp, 26.dp),
                        contentDescription = stringResource(R.string.lock_screen_open_app),
                        active = false,
                        onClick = onOpenApp,
                    )
                } else {
                    Spacer(Modifier.size(QUICK_ACTION_SIZE))
                }
            }
        }
    }
}

@Composable
private fun LockScreenCompactClock(
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay((60 - now.second) * 1000L - now.nano / 1_000_000L + 50L)
        }
    }
    val locale = Locale.getDefault()
    val timeFormat = remember(locale) {
        DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", locale)
    }
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
    }
    val family = MaterialTheme.typography.titleLarge.fontFamily

    Column(
        modifier = modifier,
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(
            text = now.format(timeFormat),
            style = TextStyle(
                fontFamily = family,
                fontSize = 22.sp,
                lineHeight = 24.sp,
                fontWeight = FontWeight.W700,
                letterSpacing = (-0.3).sp,
                fontFeatureSettings = CLOCK_FEATURES,
            ),
            color = Color.White.copy(alpha = 0.92f),
            maxLines = 1,
        )
        Spacer(Modifier.height(1.dp))
        Text(
            text = now.format(dateFormat),
            style = TextStyle(
                fontFamily = family,
                fontSize = 12.sp,
                lineHeight = 14.sp,
                fontWeight = FontWeight.W500,
                letterSpacing = 0.sp,
            ),
            color = Color.White.copy(alpha = 0.68f),
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun LockScreenClock(
    large: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    var now by remember { mutableStateOf(LocalDateTime.now()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = LocalDateTime.now()
            delay((60 - now.second) * 1000L - now.nano / 1_000_000L + 50L)
        }
    }
    val locale = Locale.getDefault()
    val timeFormat = remember(locale) {
        DateTimeFormatter.ofPattern(if (DateFormat.is24HourFormat(context)) "H:mm" else "h:mm", locale)
    }
    val dateFormat = remember(locale) {
        DateTimeFormatter.ofPattern(DateFormat.getBestDateTimePattern(locale, "EEEMMMd"), locale)
    }
    val family = MaterialTheme.typography.titleLarge.fontFamily

    if (large) {
        Column(modifier = modifier, horizontalAlignment = Alignment.CenterHorizontally) {
            Text(
                text = now.format(dateFormat),
                style = TextStyle(
                    fontFamily = family,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.W700,
                    letterSpacing = 0.sp,
                ),
                color = Color.White.copy(alpha = 0.88f),
            )
            val timeStyle = TextStyle(
                fontFamily = family,
                fontSize = 104.sp,
                lineHeight = 104.sp,
                fontWeight = FontWeight.W800,
                letterSpacing = (-2).sp,
                fontFeatureSettings = CLOCK_FEATURES,
                lineHeightStyle = LineHeightStyle(LineHeightStyle.Alignment.Center, LineHeightStyle.Trim.Both),
            )
            GlassClockText(
                text = now.format(timeFormat),
                style = timeStyle,
                modifier = Modifier.padding(top = LARGE_CLOCK_GAP),
            )
        }
    } else {
        Row(modifier = modifier, verticalAlignment = Alignment.Bottom) {
            Text(
                text = now.format(timeFormat),
                style = TextStyle(
                    fontFamily = family,
                    fontSize = 25.sp,
                    fontWeight = FontWeight.W800,
                    letterSpacing = (-0.2).sp,
                    fontFeatureSettings = CLOCK_FEATURES,
                ),
                color = Color.White.copy(alpha = 0.90f),
            )
            Spacer(Modifier.width(18.dp))
            Text(
                text = now.format(dateFormat),
                style = TextStyle(
                    fontFamily = family,
                    fontSize = 24.sp,
                    fontWeight = FontWeight.W700,
                    letterSpacing = (-0.2).sp,
                ),
                color = Color.White.copy(alpha = 0.72f),
            )
        }
    }
}

@Composable
private fun GlassClockText(
    text: String,
    style: TextStyle,
    modifier: Modifier = Modifier,
) {
    val density = LocalDensity.current
    val fonts = LocalFontFamilyResolver.current
    val typeface = remember(style.fontFamily, style.fontWeight, fonts) {
        fonts.resolve(style.fontFamily, style.fontWeight ?: FontWeight.Normal).value as? Typeface
    }
    val glyphs = remember(text, style, typeface, density) {
        val fontSizePx = with(density) { style.fontSize.toPx() }
        val paint = android.graphics.Paint(android.graphics.Paint.ANTI_ALIAS_FLAG).apply {
            this.typeface = typeface
            textSize = fontSizePx
            if (style.letterSpacing.isSp && style.fontSize.isSp) {
                letterSpacing = style.letterSpacing.value / style.fontSize.value
            }
            fontFeatureSettings = style.fontFeatureSettings
        }
        val outline = android.graphics.Path()
        paint.getTextPath(text, 0, text.length, 0f, 0f, outline)
        val ink = RectF()
        outline.computeBounds(ink, true)
        outline.offset(-ink.left, -ink.top)
        Pair(
            outline.asComposePath(),
            IntSize(ceil(ink.width()).toInt().coerceAtLeast(1), ceil(ink.height()).toInt().coerceAtLeast(1)),
        )
    }
    val path = glyphs.first
    val sizePx = glyphs.second
    val shape = remember(path) { GenericShape { _, _ -> addPath(path) } }
    val size = with(density) { DpSize(sizePx.width.toDp(), sizePx.height.toDp()) }

    Box(modifier.size(size)) {
        // Subtle drop shadow
        Canvas(
            Modifier
                .matchParentSize()
                .graphicsLayer {
                    translationY = 2.dp.toPx()
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                        val radius = 10.dp.toPx()
                        renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                    }
                },
        ) {
            drawPath(path, Color.Black.copy(alpha = 0.20f))
        }

        // Frosted fill
        Box(
            Modifier
                .matchParentSize()
                .clip(shape)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.72f),
                        0.5f to Color.White.copy(alpha = 0.46f),
                        1.0f to Color.White.copy(alpha = 0.60f),
                    ),
                ),
        )

        // Inner specular rim
        Box(
            Modifier
                .matchParentSize()
                .clip(shape),
        ) {
            Canvas(
                Modifier
                    .matchParentSize()
                    .graphicsLayer {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                            val radius = 2.5.dp.toPx()
                            renderEffect = BlurEffect(radius, radius, TileMode.Decal)
                        }
                    },
            ) {
                drawPath(
                    path,
                    brush = Brush.verticalGradient(
                        0.0f to Color.White.copy(alpha = 0.75f),
                        0.5f to Color.White.copy(alpha = 0.18f),
                        1.0f to Color.White.copy(alpha = 0.42f),
                    ),
                    style = Stroke(width = 3.dp.toPx()),
                )
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun LockScreenMediaCard(
    metadata: MediaMetadata,
    isPlaying: Boolean,
    isLoading: Boolean,
    positionMs: Long,
    durationMs: Long,
    liked: Boolean,
    canSkipNext: Boolean,
    lyricsOpen: Boolean,
    onToggleLike: () -> Unit,
    onPrevious: () -> Unit,
    onPlayPause: () -> Unit,
    onNext: () -> Unit,
    onSeek: (Long) -> Unit,
    onToggleLyrics: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val artistText = remember(metadata.artists) {
        metadata.artists.joinToString(", ") { it.name }.ifBlank { "" }
    }
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val safeDuration = durationMs.coerceAtLeast(0L)
    val playedMs = scrubFraction?.let { (it * safeDuration).toLong() } ?: positionMs.coerceIn(0L, safeDuration)
    val fraction = scrubFraction ?: if (safeDuration > 0L) playedMs.toFloat() / safeDuration else 0f

    Column(
        modifier = modifier
            .fillMaxWidth()
            .clip(CARD_SHAPE)
            .background(Color.Black.copy(alpha = 0.22f))
            .background(Color.White.copy(alpha = 0.10f))
            .border(
                width = 0.8.dp,
                brush = Brush.verticalGradient(
                    listOf(Color.White.copy(alpha = 0.30f), Color.White.copy(alpha = 0.12f)),
                ),
                shape = CARD_SHAPE,
            )
            .padding(start = 18.dp, end = 18.dp, top = 16.dp, bottom = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = metadata.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .basicMarquee(iterations = Int.MAX_VALUE),
        )
        if (artistText.isNotEmpty()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = artistText,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = 17.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .basicMarquee(iterations = Int.MAX_VALUE),
            )
        }

        Spacer(Modifier.height(10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatLockTime(playedMs),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = 13.sp),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.widthIn(min = 36.dp),
            )
            ThinLockScrubber(
                value = fraction.coerceIn(0f, 1f),
                onValueChange = { scrubFraction = it },
                onValueChangeFinished = {
                    scrubFraction?.takeIf { safeDuration > 0L }?.let {
                        onSeek((it * safeDuration).toLong())
                    }
                    scrubFraction = null
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 8.dp),
            )
            Text(
                text = "-" + formatLockTime((safeDuration - playedMs).coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = 13.sp,
                    textAlign = TextAlign.End,
                ),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.widthIn(min = 40.dp),
            )
        }

        Spacer(Modifier.height(4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onToggleLike) {
                Icon(
                    painter = painterResource(if (liked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = null,
                    tint = if (liked) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(23.dp),
                )
            }

            IconButton(onClick = onPrevious) {
                Icon(
                    painter = painterResource(R.drawable.apple_skip_previous),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(34.dp),
                )
            }

            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .clickable(onClick = onPlayPause),
                contentAlignment = Alignment.Center,
            ) {
                if (isLoading) {
                    CircularProgressIndicator(
                        color = Color.White,
                        strokeWidth = 2.5.dp,
                        modifier = Modifier.size(26.dp),
                    )
                } else {
                    Icon(
                        painter = painterResource(if (isPlaying) R.drawable.pause_applemusic else R.drawable.play_applemusic),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(36.dp),
                    )
                }
            }

            IconButton(onClick = onNext, enabled = canSkipNext) {
                Icon(
                    painter = painterResource(R.drawable.apple_skip_next),
                    contentDescription = null,
                    tint = if (canSkipNext) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(34.dp),
                )
            }

            IconButton(onClick = onToggleLyrics) {
                Icon(
                    painter = painterResource(R.drawable.lyrics),
                    contentDescription = stringResource(R.string.lyrics),
                    tint = if (lyricsOpen) Color.White else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(23.dp),
                )
            }
        }
    }
}

@Composable
private fun LockQuickAction(
    icon: Painter,
    iconSize: DpSize,
    contentDescription: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(QUICK_ACTION_SIZE)
            .clip(CircleShape)
            .background(
                if (active) Color.White else Color.Black.copy(alpha = 0.36f),
            )
            .border(
                width = 0.8.dp,
                color = Color.White.copy(alpha = if (active) 0f else 0.22f),
                shape = CircleShape,
            )
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = ripple(color = if (active) Color.Black else Color.White),
                onClick = onClick,
            ),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = icon,
            contentDescription = contentDescription,
            tint = if (active) Color.Black else Color.White.copy(alpha = 0.90f),
            modifier = Modifier.size(iconSize),
        )
    }
}

@Composable
private fun ThinLockScrubber(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    val trackHeight by animateFloatAsState(
        targetValue = if (dragging) 11f else 6f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "lockScrubberHeight",
    )
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .height(24.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                    onValueChange(fraction)
                    onValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onDragStart = { offset ->
                        dragging = true
                        val fraction = (offset.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChange(fraction)
                    },
                    onDragEnd = {
                        dragging = false
                        onValueChangeFinished()
                    },
                    onDragCancel = {
                        dragging = false
                        onValueChangeFinished()
                    },
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val fraction = (change.position.x / size.width.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
                        onValueChange(fraction)
                    },
                )
            },
        contentAlignment = Alignment.Center,
    ) {
        val hPx = with(density) { trackHeight.dp.toPx() }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            val top = (size.height - hPx) / 2f
            val corner = androidx.compose.ui.geometry.CornerRadius(hPx / 2f, hPx / 2f)
            drawRoundRect(
                color = Color.White.copy(alpha = 0.26f),
                topLeft = Offset(0f, top),
                size = Size(size.width, hPx),
                cornerRadius = corner,
            )
            val activeWidth = (size.width * value.coerceIn(0f, 1f)).coerceAtLeast(0f)
            if (activeWidth > 0f) {
                drawRoundRect(
                    color = Color.White.copy(alpha = 0.92f),
                    topLeft = Offset(0f, top),
                    size = Size(activeWidth, hPx),
                    cornerRadius = corner,
                )
            }
        }
    }
}

private fun formatLockTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(Locale.ROOT, total / 60L, total % 60L)
}
