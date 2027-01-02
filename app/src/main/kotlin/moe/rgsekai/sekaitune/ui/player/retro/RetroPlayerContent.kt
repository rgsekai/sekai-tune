/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.retro

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import kotlin.math.PI
import kotlin.math.sin

private val OsTeal = Color(0xFF008080)
private val OsSilver = Color(0xFFC0C0C0)
private val OsHighlight = Color(0xFFFFFFFF)
private val OsShadow = Color(0xFF404040)
private val OsMidShadow = Color(0xFF808080)
private val OsTitleNavy = Color(0xFF000080)
private val OsTitleBlue = Color(0xFF1084D0)
private val OsLcdBg = Color(0xFF0C1810)
private val OsLcdGreen = Color(0xFF39FF14)

@Composable
fun RetroPlayerContent(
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
    val haptics = LocalHapticFeedback.current
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeTopPadding = if (isPreview) 8.dp else maxOf(statusTop, cutoutTop, 28.dp) + 8.dp
    val safeBottomPadding = if (isPreview) 8.dp else navBottom + 8.dp

    val infiniteTransition = rememberInfiniteTransition(label = "retroOsEq")
    val eqPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "retroOsEqPhase",
    )
    val activeLevel by animateFloatAsState(
        targetValue = if (data.isPlaying) 1f else 0f,
        animationSpec = tween(260),
        label = "retroOsActive",
    )

    val progressFraction = if (data.durationMs > 0L) {
        (data.progressMs.toFloat() / data.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(OsTeal)
            .padding(
                top = safeTopPadding,
                bottom = safeBottomPadding,
                start = 12.dp,
                end = 12.dp,
            ),
    ) {
        // Main 90s OS Window Frame
        Column(
            modifier = Modifier
                .fillMaxSize()
                .bevelRaised()
                .background(OsSilver)
                .padding(4.dp),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Classic Title Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Brush.horizontalGradient(listOf(OsTitleNavy, OsTitleBlue)))
                    .padding(horizontal = 6.dp, vertical = 5.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(14.dp),
                    )
                    Text(
                        text = "SEKAI_TUNE.EXE",
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    OsTitleButton("_", onClick = onCollapseClick)
                    OsTitleButton("M", onClick = onMenuClick)
                    OsTitleButton("X", onClick = onCollapseClick)
                }
            }

            // 2. Menu Strip
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                OsMenuText("QUEUE", onClick = onOpenQueue)
                OsMenuText("LYRICS", onClick = onToggleLyrics)
                OsMenuText("EQ", onClick = onOpenEqualizer)
                OsMenuText("OPTIONS", onClick = onMenuClick)
            }

            // 3. Sunken Artwork + LCD Track & EQ Readout
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .weight(1f, fill = false)
                    .padding(horizontal = 4.dp)
                    .bevelSunken()
                    .background(Color(0xFFD4D0C8))
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Square sunken album art
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(210.dp)
                        .bevelSunken()
                        .background(Color.Black)
                        .padding(2.dp),
                ) {
                    AsyncImage(
                        model = data.artworkModel,
                        contentDescription = data.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                }

                // Classic Winamp-style Green LCD Display
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .bevelSunken()
                        .background(OsLcdBg)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Text(
                            text = if (data.isPlaying) "▶ PLAYING" else "■ PAUSED",
                            color = OsLcdGreen,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            fontFamily = FontFamily.Monospace,
                        )
                        Text(
                            text = data.formatTag.ifBlank { "OPUS" },
                            color = OsLcdGreen.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }

                    Text(
                        text = data.title.ifBlank { "NO TRACK LOADED" }.uppercase(),
                        color = OsLcdGreen,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = data.artist.ifBlank { "UNKNOWN ARTIST" }.uppercase(),
                        color = OsLcdGreen.copy(alpha = 0.78f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier
                            .clickable(enabled = !isPreview) { onArtistClick() }
                            .padding(vertical = 2.dp),
                    )

                    // 12-band pixel EQ inside LCD
                    Canvas(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp),
                    ) {
                        val cols = 14
                        val gap = 3.dp.toPx()
                        val w = (size.width - gap * (cols - 1)) / cols
                        for (c in 0 until cols) {
                            val amp = activeLevel * (0.25f + 0.75f * kotlin.math.abs(sin(eqPhase * 1.4f + c * 0.55f)))
                            val barH = (size.height * amp).coerceAtLeast(2.dp.toPx())
                            drawRect(
                                color = if (amp > 0.78f) Color(0xFFFFD447) else OsLcdGreen,
                                topLeft = Offset(c * (w + gap), size.height - barH),
                                size = Size(w, barH),
                            )
                        }
                    }
                }
            }

            // 4. Sunken Progress Scrubber + Time
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Text(
                        text = formatOsTime(data.progressMs),
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                    Text(
                        text = formatOsTime(data.durationMs),
                        color = Color.Black,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Monospace,
                    )
                }

                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(24.dp)
                        .pointerInput(Unit) {
                            detectTapGestures { offset ->
                                val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                                if (data.durationMs > 0L) {
                                    onSliderValueChange((frac * data.durationMs).toLong())
                                    onSliderValueChangeFinished()
                                }
                            }
                        }
                        .pointerInput(Unit) {
                            detectHorizontalDragGestures(
                                onHorizontalDrag = { change, _ ->
                                    change.consume()
                                    val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                                    if (data.durationMs > 0L) {
                                        onSliderValueChange((frac * data.durationMs).toLong())
                                    }
                                },
                                onDragEnd = onSliderValueChangeFinished,
                                onDragCancel = onSliderValueChangeFinished,
                            )
                        },
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(8.dp)
                            .bevelSunken()
                            .background(Color(0xFF9C9C9C)),
                    )
                    val thumbW = 16.dp
                    val travel = (maxWidth - thumbW).coerceAtLeast(0.dp)
                    Box(
                        modifier = Modifier
                            .offset(x = travel * progressFraction)
                            .width(thumbW)
                            .height(20.dp)
                            .bevelRaised()
                            .background(OsSilver),
                    )
                }
            }

            // 5. 3D Beveled Transport Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                OsIconButton(
                    iconRes = R.drawable.shuffle,
                    active = shuffleEnabled,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onShuffleClick()
                    },
                    modifier = Modifier.weight(1f),
                )
                OsIconButton(
                    iconRes = R.drawable.skip_previous,
                    active = false,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPreviousClick()
                    },
                    modifier = Modifier.weight(1f),
                )
                OsIconButton(
                    iconRes = if (data.isPlaying) R.drawable.pause else R.drawable.play,
                    active = data.isPlaying,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPlayPauseClick()
                    },
                    modifier = Modifier.weight(1.35f),
                )
                OsIconButton(
                    iconRes = R.drawable.skip_next,
                    active = false,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNextClick()
                    },
                    modifier = Modifier.weight(1f),
                )
                OsIconButton(
                    iconRes = R.drawable.repeat,
                    active = repeatEnabled,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRepeatClick()
                    },
                    modifier = Modifier.weight(1f),
                )
                OsIconButton(
                    iconRes = if (data.isLiked) R.drawable.favorite else R.drawable.favorite_border,
                    active = data.isLiked,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLikeClick()
                    },
                    modifier = Modifier.weight(1f),
                )
            }

            // 6. Status Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp)
                    .bevelSunken()
                    .padding(horizontal = 6.dp, vertical = 3.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = if (lyricsOpen) "LYRICS: OPEN" else "READY • STEREO",
                    color = Color.Black,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                )
                Text(
                    text = "SEKAI OS 98",
                    color = Color.Black,
                    fontSize = 9.sp,
                    fontFamily = FontFamily.Monospace,
                )
            }
        }
    }
}

@Composable
private fun OsTitleButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(18.dp)
            .bevelRaised()
            .background(OsSilver)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = Color.Black,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun OsMenuText(label: String, onClick: () -> Unit) {
    Text(
        text = label,
        color = Color.Black,
        fontSize = 10.sp,
        fontWeight = FontWeight.SemiBold,
        fontFamily = FontFamily.Monospace,
        modifier = Modifier
            .clickable(onClick = onClick)
            .padding(horizontal = 2.dp, vertical = 2.dp),
    )
}

@Composable
private fun OsIconButton(
    iconRes: Int,
    active: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .height(38.dp)
            .then(if (active) Modifier.bevelSunken() else Modifier.bevelRaised())
            .background(if (active) Color(0xFFB0B0B0) else OsSilver)
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.Black,
            modifier = Modifier.size(18.dp),
        )
    }
}

private fun Modifier.bevelRaised(): Modifier = this.drawBehind {
    val s = 2.dp.toPx()
    drawLine(OsHighlight, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = s)
    drawLine(OsHighlight, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = s)
    drawLine(OsShadow, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = s)
    drawLine(OsShadow, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = s)
}

private fun Modifier.bevelSunken(): Modifier = this.drawBehind {
    val s = 1.5.dp.toPx()
    drawLine(OsMidShadow, Offset(0f, 0f), Offset(size.width, 0f), strokeWidth = s)
    drawLine(OsMidShadow, Offset(0f, 0f), Offset(0f, size.height), strokeWidth = s)
    drawLine(OsHighlight, Offset(0f, size.height), Offset(size.width, size.height), strokeWidth = s)
    drawLine(OsHighlight, Offset(size.width, 0f), Offset(size.width, size.height), strokeWidth = s)
}

private fun formatOsTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
