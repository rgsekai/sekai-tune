/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.glass

import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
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
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.CompositingStrategy
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInParent
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.media3.ui.AspectRatioFrameLayout
import coil3.compose.AsyncImage
import coil3.request.ImageRequest
import coil3.request.crossfade
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.canvas.models.CanvasArtwork
import moe.rgsekai.sekaitune.constants.LyricsMode
import moe.rgsekai.sekaitune.constants.LyricsModeKey
import moe.rgsekai.sekaitune.ui.player.CanvasArtworkPlayer
import moe.rgsekai.sekaitune.ui.player.CanvasRenderMode
import moe.rgsekai.sekaitune.ui.player.LyricsContent
import moe.rgsekai.sekaitune.ui.player.SongVideo
import moe.rgsekai.sekaitune.ui.player.YouTubeVideoBackground
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import java.util.Locale

private const val ART_FADE_FRACTION = 0.42f
private const val ART_TOP_FADE_FRACTION = 0.20f
private val CARD_SHAPE = RoundedCornerShape(30.dp)

private fun smootherStep(t: Float): Float {
    val x = t.coerceIn(0f, 1f)
    return x * x * x * (x * (x * 6f - 15f) + 10f)
}

private fun artTop(cardTop: Dp, screen: Dp, art: Dp): Dp {
    val centre = if (cardTop > 0.dp) cardTop / 2 else screen / 2
    return (centre - art / 2).coerceIn(0.dp, (screen - art).coerceAtLeast(0.dp))
}

@Composable
fun GlassPlayerContent(
    data: PlayerPreviewData,
    onLikeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    isLoading: Boolean = false,
    canSkipNext: Boolean = true,
    lyricsOpen: Boolean = false,
    lyricsSyncOffset: Int = 0,
    songVideo: SongVideo? = null,
    canvasArtwork: CanvasArtwork? = null,
    isPlayerExpanded: Boolean = true,
    isPreview: Boolean = false,
    onSliderValueChange: (Long) -> Unit = {},
    onSliderValueChangeFinished: () -> Unit = {},
    onToggleLyrics: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onMenuClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val density = LocalDensity.current
    val lyricsMode by rememberEnumPreference(LyricsModeKey, LyricsMode.ENHANCED)
    var cardTop by remember { mutableStateOf(0.dp) }

    if (!isPreview) {
        BackHandler(enabled = lyricsOpen) {
            onToggleLyrics()
        }
    }

    val videoUrl = (canvasArtwork?.preferredVerticalAnimationUrl ?: canvasArtwork?.preferredAnimationUrl)
        ?.takeIf { it.isNotBlank() }
    val isSpotifyCanvas = !canvasArtwork?.preferredVerticalAnimationUrl.isNullOrBlank() && videoUrl != null
    var ytVideoShowing by remember(songVideo?.videoId) { mutableStateOf(false) }
    var clipRendered by remember(videoUrl) { mutableStateOf(false) }
    val liveActive = !isPreview && isPlayerExpanded && ((songVideo != null && ytVideoShowing) || (videoUrl != null && clipRendered))

    val stillAlpha by animateFloatAsState(
        targetValue = if (liveActive) 0f else 1f,
        animationSpec = tween(450),
        label = "glassStillAlpha",
    )
    val lyricsScrimAlpha by animateFloatAsState(
        targetValue = if (lyricsOpen && !isPreview) 1f else 0f,
        animationSpec = tween(if (lyricsOpen) 340 else 240, easing = FastOutSlowInEasing),
        label = "glassLyricsScrim",
    )

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(Color.Black),
    ) {
        val width = maxWidth
        val height = maxHeight
        val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val stillHeight = width * 4f / 3f
        val stillTop = artTop(cardTop, height, stillHeight)

        // Blurred backdrop across the entire screen
        AsyncImage(
            model = ImageRequest.Builder(context)
                .data(data.artworkModel)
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

        // Sharp cover artwork (fades out into blurred backdrop when lyrics or live video/canvas are active)
        val foregroundArtAlpha = stillAlpha * (1f - lyricsScrimAlpha)
        if (foregroundArtAlpha > 0f) {
            AsyncImage(
                model = ImageRequest.Builder(context)
                    .data(data.artworkModel)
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

        if (!isPreview && isPlayerExpanded) {
            val liveVideoModifier = if (lyricsOpen && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                Modifier.blur(42.dp)
            } else {
                Modifier
            }
            if (songVideo != null) {
                YouTubeVideoBackground(
                    video = songVideo,
                    isPlaying = data.isPlaying,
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
                    isPlaying = data.isPlaying,
                    resizeMode = AspectRatioFrameLayout.RESIZE_MODE_ZOOM,
                    onReady = { clipRendered = true },
                    modifier = clipModifier.then(liveVideoModifier),
                )
            }
        }

        // Subtle top gradient behind status bar
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(140.dp)
                .background(
                    Brush.verticalGradient(
                        0.0f to Color.Black.copy(alpha = 0.30f),
                        1.0f to Color.Transparent,
                    ),
                ),
        )

        // Dark scrim when lyrics are open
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

        Box(
            modifier = Modifier.fillMaxSize(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier = Modifier
                    .widthIn(max = 520.dp)
                    .fillMaxSize()
                    .padding(bottom = navBottom + if (isPreview) 10.dp else 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                ) {
                    androidx.compose.animation.AnimatedVisibility(
                        visible = lyricsOpen && !isPreview,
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

                Spacer(Modifier.height(if (isPreview) 6.dp else 12.dp))

                GlassMediaCard(
                    data = data,
                    isLoading = isLoading,
                    canSkipNext = canSkipNext,
                    lyricsOpen = lyricsOpen,
                    isPreview = isPreview,
                    onLikeClick = onLikeClick,
                    onPreviousClick = onPreviousClick,
                    onPlayPauseClick = onPlayPauseClick,
                    onNextClick = onNextClick,
                    onSliderValueChange = onSliderValueChange,
                    onSliderValueChangeFinished = onSliderValueChangeFinished,
                    onToggleLyrics = onToggleLyrics,
                    onOpenQueue = onOpenQueue,
                    onMenuClick = onMenuClick,
                    modifier = Modifier
                        .padding(horizontal = if (isPreview) 8.dp else 13.dp)
                        .onGloballyPositioned { cardTop = with(density) { it.positionInParent().y.toDp() } },
                )
            }
        }
    }
}

@Composable
private fun GlassMediaCard(
    data: PlayerPreviewData,
    isLoading: Boolean,
    canSkipNext: Boolean,
    lyricsOpen: Boolean,
    isPreview: Boolean,
    onLikeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onSliderValueChange: (Long) -> Unit,
    onSliderValueChangeFinished: () -> Unit,
    onToggleLyrics: () -> Unit,
    onOpenQueue: () -> Unit,
    onMenuClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var scrubFraction by remember { mutableStateOf<Float?>(null) }
    val safeDuration = data.durationMs.coerceAtLeast(0L)
    val playedMs = scrubFraction?.let { (it * safeDuration).toLong() } ?: data.progressMs.coerceIn(0L, safeDuration)
    val fraction = scrubFraction ?: if (safeDuration > 0L) playedMs.toFloat() / safeDuration else 0f

    var dragY by remember { mutableStateOf(0f) }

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
            .then(
                if (isPreview) {
                    Modifier
                } else {
                    Modifier
                        .combinedClickable(
                            onClick = {},
                            onLongClick = onMenuClick,
                        )
                        .pointerInput(Unit) {
                            detectVerticalDragGestures(
                                onDragStart = { dragY = 0f },
                                onVerticalDrag = { _, dragAmount -> dragY += dragAmount },
                                onDragEnd = {
                                    if (dragY < -48f) {
                                        onOpenQueue()
                                    }
                                    dragY = 0f
                                },
                                onDragCancel = { dragY = 0f },
                            )
                        }
                },
            )
            .padding(
                start = if (isPreview) 10.dp else 18.dp,
                end = if (isPreview) 10.dp else 18.dp,
                top = if (isPreview) 10.dp else 16.dp,
                bottom = if (isPreview) 4.dp else 6.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(
            text = data.title,
            style = MaterialTheme.typography.titleLarge.copy(
                fontSize = if (isPreview) 11.sp else 18.sp,
                fontWeight = FontWeight.SemiBold,
            ),
            color = Color.White,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .fillMaxWidth()
                .then(if (isPreview) Modifier else Modifier.basicMarquee(iterations = Int.MAX_VALUE)),
        )
        if (data.artist.isNotEmpty()) {
            Spacer(Modifier.height(1.dp))
            Text(
                text = data.artist,
                style = MaterialTheme.typography.titleMedium.copy(
                    fontSize = if (isPreview) 10.sp else 17.sp,
                    fontWeight = FontWeight.Medium,
                ),
                color = Color.White.copy(alpha = 0.62f),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .then(if (isPreview) Modifier else Modifier.basicMarquee(iterations = Int.MAX_VALUE)),
            )
        }

        Spacer(Modifier.height(if (isPreview) 6.dp else 10.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Text(
                text = formatGlassTime(playedMs),
                style = MaterialTheme.typography.labelMedium.copy(fontSize = if (isPreview) 8.sp else 13.sp),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.widthIn(min = if (isPreview) 22.dp else 36.dp),
            )
            ThinGlassScrubber(
                value = fraction.coerceIn(0f, 1f),
                enabled = !isPreview,
                onValueChange = { frac ->
                    scrubFraction = frac
                    if (safeDuration > 0L) {
                        onSliderValueChange((frac * safeDuration).toLong())
                    }
                },
                onValueChangeFinished = {
                    scrubFraction = null
                    onSliderValueChangeFinished()
                },
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = if (isPreview) 4.dp else 8.dp),
            )
            Text(
                text = "-" + formatGlassTime((safeDuration - playedMs).coerceAtLeast(0L)),
                style = MaterialTheme.typography.labelMedium.copy(
                    fontSize = if (isPreview) 8.sp else 13.sp,
                    textAlign = TextAlign.End,
                ),
                color = Color.White.copy(alpha = 0.65f),
                modifier = Modifier.widthIn(min = if (isPreview) 26.dp else 40.dp),
            )
        }

        Spacer(Modifier.height(if (isPreview) 2.dp else 4.dp))

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            val iconSize = if (isPreview) 14.dp else 23.dp
            val skipSize = if (isPreview) 20.dp else 34.dp
            val playSize = if (isPreview) 22.dp else 36.dp

            IconButton(
                onClick = onLikeClick,
                modifier = if (isPreview) Modifier.size(24.dp) else Modifier,
            ) {
                Icon(
                    painter = painterResource(if (data.isLiked) R.drawable.favorite else R.drawable.favorite_border),
                    contentDescription = null,
                    tint = if (data.isLiked) Color(0xFFFF4D6D) else Color.White.copy(alpha = 0.85f),
                    modifier = Modifier.size(iconSize),
                )
            }

            IconButton(
                onClick = onPreviousClick,
                modifier = if (isPreview) Modifier.size(24.dp) else Modifier,
            ) {
                Icon(
                    painter = painterResource(R.drawable.apple_skip_previous),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(skipSize),
                )
            }

            Box(
                modifier = Modifier
                    .size(if (isPreview) 28.dp else 52.dp)
                    .clip(CircleShape)
                    .clickable(enabled = !isPreview, onClick = onPlayPauseClick),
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
                        painter = painterResource(if (data.isPlaying) R.drawable.pause_applemusic else R.drawable.play_applemusic),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(playSize),
                    )
                }
            }

            IconButton(
                onClick = onNextClick,
                enabled = canSkipNext,
                modifier = if (isPreview) Modifier.size(24.dp) else Modifier,
            ) {
                Icon(
                    painter = painterResource(R.drawable.apple_skip_next),
                    contentDescription = null,
                    tint = if (canSkipNext) Color.White else Color.White.copy(alpha = 0.35f),
                    modifier = Modifier.size(skipSize),
                )
            }

            IconButton(
                onClick = onToggleLyrics,
                modifier = if (isPreview) Modifier.size(24.dp) else Modifier,
            ) {
                Icon(
                    painter = painterResource(R.drawable.lyrics),
                    contentDescription = stringResource(R.string.lyrics),
                    tint = if (lyricsOpen) Color.White else Color.White.copy(alpha = 0.72f),
                    modifier = Modifier.size(iconSize),
                )
            }
        }
    }
}

@Composable
private fun ThinGlassScrubber(
    value: Float,
    enabled: Boolean,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    var dragging by remember { mutableStateOf(false) }
    val trackHeight by animateFloatAsState(
        targetValue = if (dragging) 11f else 6f,
        animationSpec = spring(dampingRatio = 0.85f, stiffness = 500f),
        label = "glassScrubberHeight",
    )
    val density = LocalDensity.current

    Box(
        modifier = modifier
            .height(24.dp)
            .then(
                if (!enabled) {
                    Modifier
                } else {
                    Modifier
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
                        }
                },
            ),
        contentAlignment = Alignment.Center,
    ) {
        val hPx = with(density) { trackHeight.dp.toPx() }
        Canvas(
            modifier = Modifier
                .fillMaxWidth()
                .height(12.dp),
        ) {
            val top = (size.height - hPx) / 2f
            val corner = CornerRadius(hPx / 2f, hPx / 2f)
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

private fun formatGlassTime(ms: Long): String {
    val total = (ms / 1000L).coerceAtLeast(0L)
    return "%d:%02d".format(Locale.ROOT, total / 60L, total % 60L)
}
