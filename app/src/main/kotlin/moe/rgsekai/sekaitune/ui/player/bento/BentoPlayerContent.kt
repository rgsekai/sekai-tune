/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.bento

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import kotlin.math.abs
import kotlin.math.sin

private val BentoLightBg = Color(0xFFF7F5FF)
private val BentoDarkBg = Color(0xFF15131E)
private val BentoLavender = Color(0xFF7D68B8)
private val BentoMustard = Color(0xFFFFD447)
private val BentoPeach = Color(0xFFF7C47D)
private val BentoPink = Color(0xFFE95C76)

@Composable
fun BentoPlayerContent(
    data: PlayerPreviewData,
    onLikeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPreview: Boolean = false,
    lyricsOpen: Boolean = false,
    shuffleEnabled: Boolean = false,
    repeatEnabled: Boolean = false,
    onCollapseClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onSliderValueChange: (Long) -> Unit = {},
    onSliderValueChangeFinished: () -> Unit = {},
    onToggleLyrics: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onArtistClick: () -> Unit = {},
    onMenuClick: () -> Unit = {},
) {
    val isDark = isSystemInDarkTheme()
    val haptics = LocalHapticFeedback.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeTopPadding = if (isPreview) 10.dp else maxOf(statusTop, cutoutTop, 28.dp) + 8.dp
    val safeBottomPadding = if (isPreview) 10.dp else navBottom + 10.dp

    val bg = if (isDark) BentoDarkBg else BentoLightBg
    val cardSurface = if (isDark) Color(0xFF211E2D) else Color.White
    val ink = if (isDark) Color(0xFFF5F3FF) else Color(0xFF1B1924)
    val mutedInk = if (isDark) Color(0xFFB5B0CC) else Color(0xFF6B6780)
    val shadowTone = if (isDark) Color(0xFF0A090F) else Color(0xFF231F33)

    val progressFraction = if (data.durationMs > 0L) {
        (data.progressMs.toFloat() / data.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(bg),
    ) {
        // Subtle geometric dot accent
        Canvas(modifier = Modifier.fillMaxSize()) {
            val dotColor = BentoLavender.copy(alpha = if (isDark) 0.14f else 0.10f)
            drawCircle(color = dotColor, radius = 90.dp.toPx(), center = Offset(size.width * 0.9f, size.height * 0.14f))
            drawCircle(color = BentoMustard.copy(alpha = if (isDark) 0.10f else 0.18f), radius = 70.dp.toPx(), center = Offset(size.width * 0.1f, size.height * 0.85f))
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = safeTopPadding,
                    bottom = safeBottomPadding,
                    start = 18.dp,
                    end = 18.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Top Bar: Back Button | Now Playing | Menu
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BentoSquareIconButton(
                    iconRes = R.drawable.arrow_back,
                    containerColor = BentoPeach,
                    borderColor = ink,
                    shadowColor = shadowTone,
                    tint = Color(0xFF1B1924),
                    onClick = onCollapseClick,
                )
                Text(
                    text = "Now Playing",
                    color = ink,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                )
                BentoSquareIconButton(
                    iconRes = R.drawable.more_vert,
                    containerColor = cardSurface,
                    borderColor = ink,
                    shadowColor = shadowTone,
                    tint = ink,
                    onClick = onMenuClick,
                )
            }

            // 2. Track Title + Artist + Heart
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = data.title.ifBlank { "Untitled Track" },
                        color = ink,
                        fontSize = 21.sp,
                        fontWeight = FontWeight.ExtraBold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Spacer(Modifier.height(2.dp))
                    Text(
                        text = data.artist.ifBlank { "Unknown Artist" },
                        color = mutedInk,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable(enabled = !isPreview) { onArtistClick() }
                            .padding(vertical = 2.dp),
                    )
                }
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onLikeClick()
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Icon(
                        painter = painterResource(
                            if (data.isLiked) R.drawable.favorite else R.drawable.favorite_border,
                        ),
                        contentDescription = "Like",
                        tint = if (data.isLiked) BentoPink else mutedInk,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            // 3. Neobrutalist Framed Album Art Card
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .aspectRatio(1.18f)
                    .neobrutalShadow(cornerRadius = 18.dp, offset = 4.dp, shadowColor = BentoLavender)
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardSurface)
                    .border(2.dp, ink, RoundedCornerShape(18.dp)),
            ) {
                AsyncImage(
                    model = data.artworkModel,
                    contentDescription = data.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )

                if (data.formatTag.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(10.dp)
                            .neobrutalShadow(cornerRadius = 8.dp, offset = 2.dp, shadowColor = ink)
                            .clip(RoundedCornerShape(8.dp))
                            .background(BentoMustard)
                            .border(1.5.dp, ink, RoundedCornerShape(8.dp))
                            .padding(horizontal = 8.dp, vertical = 3.dp),
                    ) {
                        Text(
                            text = data.formatTag,
                            color = Color(0xFF1B1924),
                            fontSize = 10.sp,
                            fontWeight = FontWeight.ExtraBold,
                        )
                    }
                }
            }

            // 4. Neobrutalist Waveform Scrubber & Transport Card
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .neobrutalShadow(cornerRadius = 18.dp, offset = 4.dp, shadowColor = BentoLavender)
                    .clip(RoundedCornerShape(18.dp))
                    .background(cardSurface)
                    .border(2.dp, ink, RoundedCornerShape(18.dp))
                    .padding(horizontal = 16.dp, vertical = 14.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp),
            ) {
                // Waveform Scrubber Row: 01:13 [ ||||||||||| ] 04:38
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Text(
                        text = formatBentoTime(data.progressMs),
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                    BentoWaveformBar(
                        progress = progressFraction,
                        activeColor = BentoPeach,
                        inactiveColor = ink.copy(alpha = 0.28f),
                        onSeek = { frac ->
                            if (data.durationMs > 0L) {
                                onSliderValueChange((frac * data.durationMs).toLong())
                            }
                        },
                        onSeekFinished = onSliderValueChangeFinished,
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp),
                    )
                    Text(
                        text = formatBentoTime(data.durationMs),
                        color = ink,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                    )
                }

                // Transport Controls Row
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Icon(
                        painter = painterResource(R.drawable.repeat),
                        contentDescription = "Repeat",
                        tint = if (repeatEnabled) BentoLavender else mutedInk,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRepeatClick()
                            },
                    )
                    Icon(
                        painter = painterResource(R.drawable.skip_previous),
                        contentDescription = "Previous",
                        tint = ink,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPreviousClick()
                            },
                    )
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .neobrutalShadow(cornerRadius = 27.dp, offset = 3.dp, shadowColor = ink)
                            .clip(CircleShape)
                            .background(BentoPeach)
                            .border(2.dp, ink, CircleShape)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                onPlayPauseClick()
                            },
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(
                                if (data.isPlaying) R.drawable.pause else R.drawable.play,
                            ),
                            contentDescription = if (data.isPlaying) "Pause" else "Play",
                            tint = Color(0xFF1B1924),
                            modifier = Modifier.size(26.dp),
                        )
                    }
                    Icon(
                        painter = painterResource(R.drawable.skip_next),
                        contentDescription = "Next",
                        tint = ink,
                        modifier = Modifier
                            .size(28.dp)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNextClick()
                            },
                    )
                    Icon(
                        painter = painterResource(R.drawable.shuffle),
                        contentDescription = "Shuffle",
                        tint = if (shuffleEnabled) BentoLavender else mutedInk,
                        modifier = Modifier
                            .size(22.dp)
                            .clickable {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onShuffleClick()
                            },
                    )
                }
            }

            // 5. Bottom Lavender Neobrutalist Dock
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .neobrutalShadow(cornerRadius = 16.dp, offset = 4.dp, shadowColor = BentoMustard)
                    .clip(RoundedCornerShape(16.dp))
                    .background(BentoLavender)
                    .border(2.dp, ink, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BentoDockItem(
                    iconRes = R.drawable.lyrics,
                    selected = lyricsOpen,
                    ink = ink,
                    onClick = onToggleLyrics,
                )
                BentoDockItem(
                    iconRes = R.drawable.queue_music,
                    selected = false,
                    ink = ink,
                    onClick = onOpenQueue,
                )
                BentoDockItem(
                    iconRes = R.drawable.equalizer,
                    selected = false,
                    ink = ink,
                    onClick = onOpenEqualizer,
                )
                BentoDockItem(
                    iconRes = if (data.isLiked) R.drawable.favorite else R.drawable.favorite_border,
                    selected = data.isLiked,
                    ink = ink,
                    onClick = onLikeClick,
                )
            }
        }
    }
}

@Composable
private fun BentoSquareIconButton(
    iconRes: Int,
    containerColor: Color,
    borderColor: Color,
    shadowColor: Color,
    tint: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .neobrutalShadow(cornerRadius = 11.dp, offset = 2.5.dp, shadowColor = shadowColor)
            .clip(RoundedCornerShape(11.dp))
            .background(containerColor)
            .border(1.8.dp, borderColor, RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun BentoDockItem(
    iconRes: Int,
    selected: Boolean,
    ink: Color,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .background(if (selected) BentoMustard else Color.Transparent)
            .let { base ->
                if (selected) base.border(1.5.dp, ink, RoundedCornerShape(10.dp)) else base
            }
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (selected) Color(0xFF1B1924) else Color.White,
            modifier = Modifier.size(19.dp),
        )
    }
}

@Composable
private fun BentoWaveformBar(
    progress: Float,
    activeColor: Color,
    inactiveColor: Color,
    onSeek: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onSeek(frac)
                    onSeekFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onSeek(frac)
                    },
                    onDragEnd = onSeekFinished,
                    onDragCancel = onSeekFinished,
                )
            },
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val bars = 26
            val gap = 3.dp.toPx()
            val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
            val midY = size.height / 2f

            for (i in 0 until bars) {
                val t = i / (bars - 1f)
                val amp = 0.25f + 0.75f * abs(sin(i * 0.65f + 0.4f))
                val barH = size.height * amp
                val isLit = t <= progress
                drawRoundRect(
                    color = if (isLit) activeColor else inactiveColor,
                    topLeft = Offset(i * (barW + gap), midY - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f),
                )
            }
        }
    }
}

private fun Modifier.neobrutalShadow(
    cornerRadius: Dp,
    offset: Dp,
    shadowColor: Color,
): Modifier = this.drawBehind {
    val px = offset.toPx()
    val rPx = cornerRadius.toPx()
    drawRoundRect(
        color = shadowColor,
        topLeft = Offset(px, px),
        size = size,
        cornerRadius = CornerRadius(rPx, rPx),
    )
}

private fun formatBentoTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
