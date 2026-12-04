/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.wave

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
import androidx.compose.foundation.layout.statusBars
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalViewConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.C
import androidx.media3.common.Player
import coil3.compose.AsyncImage
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.SyncLikesToSpotifyKey
import moe.rgsekai.sekaitune.db.entities.LyricsEntity
import moe.rgsekai.sekaitune.lyrics.LyricsEntry
import moe.rgsekai.sekaitune.lyrics.LyricsUtils
import moe.rgsekai.sekaitune.playback.PlayerConnection
import moe.rgsekai.sekaitune.ui.component.PlayerSliderTrack
import moe.rgsekai.sekaitune.ui.player.flagship.FollowPicture
import moe.rgsekai.sekaitune.ui.player.flagship.ToneAccent
import moe.rgsekai.sekaitune.ui.player.flagship.ToneDeep
import moe.rgsekai.sekaitune.ui.player.flagship.rememberAmbientColors
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import moe.rgsekai.sekaitune.ui.theme.PlayerBackgroundColorUtils
import moe.rgsekai.sekaitune.utils.makeTimeString
import moe.rgsekai.sekaitune.utils.rememberPreference
import kotlin.math.abs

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
    isPlayerExpanded: Boolean = true,
    isPreview: Boolean = false,
) {
    val syncLikesToSpotify by rememberPreference(SyncLikesToSpotifyKey, false)
    val artworkUrl = (data.artworkModel as? String)?.takeIf { it.isNotBlank() }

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

    val statusTop = if (isPreview) 12.dp else WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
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
                    WaveHeader(
                        albumName = albumName?.takeIf { it.isNotBlank() } ?: data.title,
                        foreground = foreground,
                        secondaryForeground = secondaryForeground,
                        onBackClick = onBackClick,
                        onMenuClick = onMenuClick,
                    )
                    Spacer(Modifier.height(10.dp))
                    WaveArtworkCard(
                        data = data,
                        isRadio = isRadio,
                        cardColor = cardColor,
                        borderColor = cardBorderColor,
                        foreground = foreground,
                        secondaryForeground = secondaryForeground,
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
                    WaveLyricsBlock(
                        currentLine = currentLyric,
                        nextLine = nextLyric,
                        foreground = foreground,
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .swipeUpToOpenQueue(enabled = !isPreview, onOpenQueue = onOpenQueue),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        WaveProgressBlock(
                            data = data,
                            isRadio = isRadio,
                            waveColor = waveAccent,
                            foreground = foreground,
                            secondaryForeground = secondaryForeground,
                            isPlayerExpanded = isPlayerExpanded,
                            isPreview = isPreview,
                            onSliderValueChange = onSliderValueChange,
                            onSliderValueChangeFinished = onSliderValueChangeFinished,
                        )
                        WaveTransportRow(
                            isPlaying = data.isPlaying,
                            shuffleModeEnabled = shuffleModeEnabled,
                            repeatMode = repeatMode,
                            foreground = foreground,
                            accentColor = waveAccent,
                            onShuffleClick = onShuffleClick,
                            onPreviousClick = onPreviousClick,
                            onPlayPauseClick = onPlayPauseClick,
                            onNextClick = onNextClick,
                            onRepeatClick = onRepeatClick,
                        )
                        WaveBottomBar(
                            isLiked = data.isLiked,
                            syncLikesToSpotify = syncLikesToSpotify,
                            foreground = foreground,
                            accentColor = waveAccent,
                            onOpenQueue = onOpenQueue,
                            onLikeClick = onLikeClick,
                        )
                    }
                }
            }
        } else {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(top = statusTop + 6.dp, bottom = navBottom + 6.dp, start = 22.dp, end = 22.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                // 1. Header
                WaveHeader(
                    albumName = albumName?.takeIf { it.isNotBlank() } ?: data.title,
                    foreground = foreground,
                    secondaryForeground = secondaryForeground,
                    onBackClick = onBackClick,
                    onMenuClick = onMenuClick,
                )

                Spacer(Modifier.height(10.dp))

                // 2. Tinted rounded card with artwork + title + artist
                WaveArtworkCard(
                    data = data,
                    isRadio = isRadio,
                    cardColor = cardColor,
                    borderColor = cardBorderColor,
                    foreground = foreground,
                    secondaryForeground = secondaryForeground,
                    modifier = Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth(),
                )

                Spacer(Modifier.height(16.dp))

                // 3. Two lyric lines
                WaveLyricsBlock(
                    currentLine = currentLyric,
                    nextLine = nextLyric,
                    foreground = foreground,
                )

                Spacer(Modifier.height(6.dp))

                // Lower section: wave + progress bar + controls + queue handle (swipe up opens queue)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .swipeUpToOpenQueue(enabled = !isPreview, onOpenQueue = onOpenQueue),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    // 4. Translucent audio-synced wave behind thin progress bar + timestamps
                    WaveProgressBlock(
                        data = data,
                        isRadio = isRadio,
                        waveColor = waveAccent,
                        foreground = foreground,
                        secondaryForeground = secondaryForeground,
                        isPlayerExpanded = isPlayerExpanded,
                        isPreview = isPreview,
                        onSliderValueChange = onSliderValueChange,
                        onSliderValueChangeFinished = onSliderValueChangeFinished,
                    )

                    Spacer(Modifier.height(10.dp))

                    // 5. Controls row
                    WaveTransportRow(
                        isPlaying = data.isPlaying,
                        shuffleModeEnabled = shuffleModeEnabled,
                        repeatMode = repeatMode,
                        foreground = foreground,
                        accentColor = waveAccent,
                        onShuffleClick = onShuffleClick,
                        onPreviousClick = onPreviousClick,
                        onPlayPauseClick = onPlayPauseClick,
                        onNextClick = onNextClick,
                        onRepeatClick = onRepeatClick,
                    )

                    Spacer(Modifier.height(8.dp))

                    // 6 & 7. Queue / Heart + swipe-up drag handle
                    WaveBottomBar(
                        isLiked = data.isLiked,
                        syncLikesToSpotify = syncLikesToSpotify,
                        foreground = foreground,
                        accentColor = waveAccent,
                        onOpenQueue = onOpenQueue,
                        onLikeClick = onLikeClick,
                    )
                }
            }
        }
    }
}

@Composable
private fun WaveHeader(
    albumName: String,
    foreground: Color,
    secondaryForeground: Color,
    onBackClick: () -> Unit,
    onMenuClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onBackClick, modifier = Modifier.size(40.dp)) {
            Icon(
                painter = painterResource(R.drawable.arrow_back),
                contentDescription = null,
                tint = foreground,
                modifier = Modifier.size(22.dp),
            )
        }

        Column(
            modifier = Modifier
                .weight(1f)
                .padding(horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
        ) {
            Text(
                text = albumName,
                color = foreground,
                style = MaterialTheme.typography.bodyMedium,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            Text(
                text = stringResource(R.string.wave_now_playing),
                color = secondaryForeground,
                style = MaterialTheme.typography.labelSmall,
                fontSize = 11.sp,
                maxLines = 1,
            )
        }

        IconButton(onClick = onMenuClick, modifier = Modifier.size(40.dp)) {
            Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = stringResource(R.string.more_options),
                tint = foreground,
                modifier = Modifier.size(22.dp),
            )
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
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(24.dp))
            .background(cardColor)
            .border(1.dp, borderColor, RoundedCornerShape(24.dp))
            .padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        AsyncImage(
            model = data.artworkModel,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .weight(1f, fill = false)
                .aspectRatio(1f)
                .clip(RoundedCornerShape(18.dp)),
        )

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
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(48.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (currentLine.isNotBlank()) {
            Text(
                text = currentLine,
                color = foreground.copy(alpha = 0.95f),
                style = MaterialTheme.typography.bodyMedium,
                fontSize = 14.sp,
                fontWeight = FontWeight.Medium,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                textAlign = TextAlign.Center,
            )
            if (nextLine.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = nextLine,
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

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun WaveProgressBlock(
    data: PlayerPreviewData,
    isRadio: Boolean,
    waveColor: Color,
    foreground: Color,
    secondaryForeground: Color,
    isPlayerExpanded: Boolean,
    isPreview: Boolean,
    onSliderValueChange: ((Long) -> Unit)?,
    onSliderValueChangeFinished: (() -> Unit)?,
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(108.dp),
        contentAlignment = Alignment.BottomCenter,
    ) {
        // Two-layer translucent audio-synced wave filling behind progress bar and timestamps
        AudioWaveVisualizer(
            waveColor = waveColor,
            isPlaying = data.isPlaying,
            isPlayerExpanded = isPlayerExpanded,
            isPreview = isPreview,
            modifier = Modifier.matchParentSize(),
        )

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
    shuffleModeEnabled: Boolean,
    repeatMode: Int,
    foreground: Color,
    accentColor: Color,
    onShuffleClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    onRepeatClick: () -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        IconButton(onClick = onShuffleClick) {
            Icon(
                painter = painterResource(if (shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle),
                contentDescription = null,
                tint = if (shuffleModeEnabled) lerp(accentColor, Color.White, 0.35f) else foreground.copy(alpha = 0.72f),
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

        IconButton(onClick = onRepeatClick) {
            val repeatIcon = when (repeatMode) {
                Player.REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                Player.REPEAT_MODE_ALL -> R.drawable.repeat_on
                else -> R.drawable.repeat
            }
            val repeatActive = repeatMode != Player.REPEAT_MODE_OFF
            Icon(
                painter = painterResource(repeatIcon),
                contentDescription = null,
                tint = if (repeatActive) lerp(accentColor, Color.White, 0.35f) else foreground.copy(alpha = 0.72f),
                modifier = Modifier.size(22.dp),
            )
        }
    }
}

@Composable
private fun WaveBottomBar(
    isLiked: Boolean,
    syncLikesToSpotify: Boolean,
    foreground: Color,
    accentColor: Color,
    onOpenQueue: () -> Unit,
    onLikeClick: () -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(onClick = onOpenQueue, modifier = Modifier.size(38.dp)) {
                Icon(
                    painter = painterResource(R.drawable.queue_music),
                    contentDescription = stringResource(R.string.flagship_queue),
                    tint = foreground.copy(alpha = 0.85f),
                    modifier = Modifier.size(22.dp),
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

        Spacer(Modifier.height(6.dp))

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
private fun Modifier.swipeUpToOpenQueue(
    enabled: Boolean,
    onOpenQueue: () -> Unit,
): Modifier {
    if (!enabled) return this
    val touchSlop = LocalViewConfiguration.current.touchSlop
    return pointerInput(onOpenQueue, touchSlop) {
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            var totalDx = 0f
            var totalDy = 0f
            var triggered = false
            var lockedHorizontal = false

            while (true) {
                val event = awaitPointerEvent()
                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                if (!change.pressed) break

                val delta = change.positionChange()
                totalDx += delta.x
                totalDy += delta.y

                if (!lockedHorizontal && abs(totalDx) > touchSlop && abs(totalDx) > abs(totalDy)) {
                    lockedHorizontal = true
                }

                if (!lockedHorizontal && !triggered && totalDy < -touchSlop && abs(totalDy) > abs(totalDx) * 1.25f) {
                    change.consume()
                    triggered = true
                    onOpenQueue()
                    break
                } else if (!lockedHorizontal && delta.y < 0f && abs(totalDy) > abs(totalDx)) {
                    change.consume()
                }
            }
        }
    }
}
