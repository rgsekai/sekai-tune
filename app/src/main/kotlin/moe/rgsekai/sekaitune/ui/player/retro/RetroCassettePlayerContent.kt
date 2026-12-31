/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.retro

import android.content.Context
import android.media.AudioManager
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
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
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.player.LyricsScreen
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private val RetroCreamTop = Color(0xFFF3EFE2)
private val RetroCreamBottom = Color(0xFFE1DAC6)
private val RetroBezelSilver = Color(0xFFDCD8CC)
private val RetroBezelHighlight = Color(0xFFFDFBF5)
private val RetroBezelShadow = Color(0xFF9C9686)
private val RetroMeterBay = Color(0xFF283743)
private val RetroMeterBayDark = Color(0xFF1A242D)
private val RetroInk = Color(0xFF2A2824)
private val RetroOrangeButton = Color(0xFFF06F2B)
private val RetroOrangeButtonDark = Color(0xFFC24614)
private val RetroVfdBg = Color(0xFF161511)
private val RetroVfdGreen = Color(0xFF8CFF7A)
private val RetroVfdAmber = Color(0xFFFFBC42)

@Composable
fun RetroCassettePlayerContent(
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
    onRewindClick: () -> Unit = {},
    onFastForwardClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onSliderValueChange: (Long) -> Unit = {},
    onSliderValueChangeFinished: () -> Unit = {},
    onToggleLyrics: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onOpenLibrary: () -> Unit = {},
    onOpenSettings: () -> Unit = {},
    onOpenEqualizer: () -> Unit = {},
    onMenuClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val systemInsets = WindowInsets.systemBars.asPaddingValues()

    if (!isPreview) {
        BackHandler(enabled = lyricsOpen) {
            onToggleLyrics()
        }
    }

    // Physical deck switches
    var dolbyNrOn by remember { mutableStateOf(true) }
    var bassBoostOn by remember { mutableStateOf(false) }

    // Real STREAM_MUSIC volume control
    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        mutableFloatStateOf(
            if (isPreview) 0.55f
            else (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume).coerceIn(0f, 1f),
        )
    }

    // Continuous mechanical animation phase when playing
    val infiniteTransition = rememberInfiniteTransition(label = "retroDeckAnim")
    val reelSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2600, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "retroReelSpin",
    )
    val meterPulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1900, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "retroMeterPulse",
    )

    val activeLevel by animateFloatAsState(
        targetValue = if (data.isPlaying) 1f else 0f,
        animationSpec = tween(320),
        label = "retroActiveLevel",
    )

    val progressFraction = if (data.durationMs > 0L) {
        (data.progressMs.toFloat() / data.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to RetroCreamTop,
                    0.6f to RetroBezelSilver,
                    1f to RetroCreamBottom,
                ),
            ),
    ) {
        // Subtle brushed aluminum horizontal grain texture across the chassis
        Canvas(modifier = Modifier.fillMaxSize()) {
            val stepPx = 3.dp.toPx()
            var y = 0f
            var idx = 0
            while (y < size.height) {
                val alpha = if (idx % 2 == 0) 0.035f else 0.018f
                drawLine(
                    color = if (idx % 3 == 0) Color.White.copy(alpha = alpha) else Color.Black.copy(alpha = alpha * 0.6f),
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = 1f,
                )
                y += stepPx
                idx++
            }
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = if (isPreview) 8.dp else systemInsets.calculateTopPadding() + 6.dp,
                    bottom = if (isPreview) 8.dp else systemInsets.calculateBottomPadding() + 8.dp,
                    start = 14.dp,
                    end = 14.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Top Metallic Header: LIBRARY | RETRO PLAYER | SETTINGS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                RetroPillButton(
                    label = "LIBRARY",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenLibrary()
                    },
                )
                Text(
                    text = "RETRO PLAYER",
                    color = RetroInk,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace,
                    letterSpacing = 2.sp,
                )
                RetroPillButton(
                    label = "SETTINGS",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    },
                )
            }

            // 2. Brushed Metallic Cassette Housing + VFD Marquee
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(6.dp, RoundedCornerShape(14.dp), clip = false)
                    .clip(RoundedCornerShape(14.dp))
                    .background(
                        Brush.verticalGradient(
                            0f to Color(0xFFEBE7DA),
                            0.5f to Color(0xFFD6D1C3),
                            1f to Color(0xFFC5BFAE),
                        ),
                    )
                    .border(1.5.dp, RetroBezelShadow, RoundedCornerShape(14.dp))
                    .padding(10.dp),
            ) {
                // 4 corner slotted screws
                DeckScrew(Modifier.align(Alignment.TopStart))
                DeckScrew(Modifier.align(Alignment.TopEnd))
                DeckScrew(Modifier.align(Alignment.BottomStart))
                DeckScrew(Modifier.align(Alignment.BottomEnd))

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    // Cassette tape window with spinning reels
                    CassetteDeckWindow(
                        title = data.title.ifBlank { "SEKAI TUNE TAPE" },
                        progressFraction = progressFraction,
                        reelAngle = if (data.isPlaying) reelSpin else 22f,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(148.dp),
                    )

                    // VFD Phosphor Now Playing Display
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(6.dp))
                            .background(RetroVfdBg)
                            .border(1.5.dp, Color(0xFF45433A), RoundedCornerShape(6.dp))
                            .padding(horizontal = 10.dp, vertical = 7.dp),
                    ) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally,
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = "NOW PLAYING: ",
                                    color = RetroVfdGreen,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    letterSpacing = 1.sp,
                                )
                                Text(
                                    text = data.title.ifBlank { "NO TRACK" }.uppercase(),
                                    color = RetroVfdAmber,
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    fontFamily = FontFamily.Monospace,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                            }
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = data.artist.ifBlank { "UNKNOWN ARTIST" }.uppercase(),
                                color = RetroVfdAmber.copy(alpha = 0.78f),
                                fontSize = 10.sp,
                                fontFamily = FontFamily.Monospace,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                }
            }

            // 3. Dark Slate Meter Bay: Dual Analog VU Meters + 10-Band LED Spectrum
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        Brush.verticalGradient(
                            0f to RetroMeterBay,
                            1f to RetroMeterBayDark,
                        ),
                    )
                    .border(1.5.dp, Color(0xFF12181E), RoundedCornerShape(10.dp))
                    .padding(10.dp),
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    DualAnalogVuMeter(
                        phase = meterPulse,
                        activeLevel = activeLevel,
                        boost = if (bassBoostOn) 0.18f else 0f,
                        modifier = Modifier
                            .weight(1.05f)
                            .height(68.dp),
                    )
                    LedSpectrumAnalyzer(
                        phase = meterPulse,
                        activeLevel = activeLevel,
                        boost = if (bassBoostOn) 0.18f else 0f,
                        modifier = Modifier
                            .weight(1f)
                            .height(68.dp),
                    )
                }
            }

            // 4. Time Counters + Metallic Scrubber Rail
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                SegmentTimeBox(text = formatRetroTime(data.progressMs))

                RetroMetallicSlider(
                    value = progressFraction,
                    onValueChange = { frac ->
                        if (data.durationMs > 0L) {
                            onSliderValueChange((frac * data.durationMs).toLong())
                        }
                    },
                    onValueChangeFinished = onSliderValueChangeFinished,
                    modifier = Modifier.weight(1f),
                )

                val remaining = (data.durationMs - data.progressMs).coerceAtLeast(0L)
                SegmentTimeBox(text = "-${formatRetroTime(remaining)}")
            }

            // 5. Tactile Transport Deck & Toggle Switches
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                // Left switches
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RetroToggleSwitch(
                        label = "DOLBY NR",
                        checked = dolbyNrOn,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            dolbyNrOn = !dolbyNrOn
                        },
                    )
                    RetroToggleSwitch(
                        label = "AUTO REV",
                        checked = repeatEnabled,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onRepeatClick()
                        },
                    )
                }

                // Center transport buttons
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroTransportKey(
                            iconRes = R.drawable.fast_rewind,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onRewindClick()
                            },
                        )
                        RetroTransportKey(
                            iconRes = R.drawable.skip_previous,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onPreviousClick()
                            },
                        )
                    }

                    // Glowing Orange Central Play/Pause Button
                    Box(
                        modifier = Modifier
                            .size(62.dp)
                            .shadow(6.dp, CircleShape, clip = false)
                            .clip(CircleShape)
                            .background(
                                Brush.radialGradient(
                                    colors = listOf(Color(0xFFFF9859), RetroOrangeButton, RetroOrangeButtonDark),
                                ),
                            )
                            .border(2.5.dp, Color(0xFF8F350E), CircleShape)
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
                            tint = Color(0xFF2B1306),
                            modifier = Modifier.size(28.dp),
                        )
                    }

                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        RetroTransportKey(
                            iconRes = R.drawable.fast_forward,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onFastForwardClick()
                            },
                        )
                        RetroTransportKey(
                            iconRes = R.drawable.skip_next,
                            onClick = {
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                onNextClick()
                            },
                        )
                    }
                }

                // Right switches
                Column(
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    RetroToggleSwitch(
                        label = "BASS",
                        checked = bassBoostOn,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            bassBoostOn = !bassBoostOn
                        },
                    )
                    RetroToggleSwitch(
                        label = "SHUFFLE",
                        checked = shuffleEnabled,
                        onToggle = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onShuffleClick()
                        },
                    )
                }
            }

            // 6. Bottom Volume Slider + 4 Tactile Quick Action Keys
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Row(
                    modifier = Modifier.weight(1f),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Icon(
                        painter = painterResource(R.drawable.volume_up),
                        contentDescription = null,
                        tint = RetroInk,
                        modifier = Modifier.size(16.dp),
                    )
                    RetroMetallicSlider(
                        value = volumeFraction,
                        onValueChange = { frac ->
                            volumeFraction = frac
                            if (!isPreview) {
                                val targetVol = (frac * maxVolume).toInt().coerceIn(0, maxVolume)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                            }
                        },
                        onValueChangeFinished = {},
                        modifier = Modifier.weight(1f),
                    )
                }

                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    RetroMiniSquareKey(
                        iconRes = R.drawable.queue_music,
                        label = "MIXES",
                        active = false,
                        onClick = onOpenQueue,
                    )
                    RetroMiniSquareKey(
                        iconRes = R.drawable.lyrics,
                        label = "LYRICS",
                        active = lyricsOpen,
                        onClick = onToggleLyrics,
                    )
                    RetroMiniSquareKey(
                        iconRes = R.drawable.equalizer,
                        label = "EQ",
                        active = bassBoostOn,
                        onClick = onOpenEqualizer,
                    )
                    RetroMiniSquareKey(
                        iconRes = if (data.isLiked) R.drawable.favorite else R.drawable.more_vert,
                        label = if (data.isLiked) "LIKED" else "MORE",
                        active = data.isLiked,
                        onClick = if (data.isLiked) onLikeClick else onMenuClick,
                    )
                }
            }
        }

        // Fullscreen Lyrics Overlay when toggled
        AnimatedVisibility(
            visible = lyricsOpen && !isPreview,
            enter = fadeIn(tween(240)),
            exit = fadeOut(tween(200)),
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color(0xEE181612))
                    .padding(top = systemInsets.calculateTopPadding(), bottom = systemInsets.calculateBottomPadding()),
            ) {
                LyricsScreen(
                    mediaMetadata = null,
                    onBackClick = onToggleLyrics,
                )
            }
        }
    }
}

@Composable
private fun CassetteDeckWindow(
    title: String,
    progressFraction: Float,
    reelAngle: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .background(Color(0xFF1F2126))
            .border(2.dp, Color(0xFF3E4149), RoundedCornerShape(10.dp))
            .padding(6.dp),
    ) {
        // Cassette shell
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            // Outer shell
            drawRoundRect(
                color = Color(0xFF2B2E35),
                cornerRadius = CornerRadius(8.dp.toPx()),
            )
            // Orange & cream cassette sticker label
            val labelTop = h * 0.10f
            val labelH = h * 0.66f
            drawRoundRect(
                color = Color(0xFFF6F1E3),
                topLeft = Offset(w * 0.06f, labelTop),
                size = Size(w * 0.88f, labelH),
                cornerRadius = CornerRadius(5.dp.toPx()),
            )
            drawRect(
                color = RetroOrangeButton,
                topLeft = Offset(w * 0.06f, labelTop + labelH * 0.34f),
                size = Size(w * 0.88f, labelH * 0.44f),
            )

            // Center dark tape window
            val winW = w * 0.66f
            val winH = h * 0.40f
            val winLeft = (w - winW) / 2f
            val winTop = h * 0.34f
            drawRoundRect(
                color = Color(0xFF15171A),
                topLeft = Offset(winLeft, winTop),
                size = Size(winW, winH),
                cornerRadius = CornerRadius(14.dp.toPx()),
            )

            // Left & right tape spools (left shrinks, right grows as track progresses)
            val leftCenter = Offset(w * 0.31f, winTop + winH / 2f)
            val rightCenter = Offset(w * 0.69f, winTop + winH / 2f)
            val maxSpoolR = winH * 0.62f
            val minSpoolR = winH * 0.36f
            val leftTapeR = maxSpoolR - (maxSpoolR - minSpoolR) * progressFraction
            val rightTapeR = minSpoolR + (maxSpoolR - minSpoolR) * progressFraction

            drawTapeReel(leftCenter, leftTapeR, winH * 0.24f, reelAngle)
            drawTapeReel(rightCenter, rightTapeR, winH * 0.24f, reelAngle)

            // Tape window tick marks
            val midX = w / 2f
            for (i in -3..3) {
                val x = midX + i * 6.dp.toPx()
                drawLine(
                    color = Color.White.copy(alpha = 0.4f),
                    start = Offset(x, winTop + winH * 0.35f),
                    end = Offset(x, winTop + winH * 0.65f),
                    strokeWidth = 1.dp.toPx(),
                )
            }
        }

        // Cassette header text
        Text(
            text = title.uppercase(),
            color = RetroInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center,
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(top = 15.dp, start = 24.dp, end = 24.dp),
        )

        Text(
            text = "SIDE A",
            color = RetroInk.copy(alpha = 0.8f),
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier
                .align(Alignment.BottomEnd)
                .padding(end = 18.dp, bottom = 36.dp),
        )
    }
}

private fun DrawScope.drawTapeReel(
    center: Offset,
    tapeRadius: Float,
    hubRadius: Float,
    angleDegrees: Float,
) {
    // Magnetic brown tape pack
    drawCircle(
        color = Color(0xFF4B3222),
        radius = tapeRadius,
        center = center,
    )
    drawCircle(
        color = Color(0xFF332116),
        radius = tapeRadius * 0.82f,
        center = center,
        style = Stroke(width = 1.5.dp.toPx()),
    )
    // White/silver sprocket hub
    drawCircle(
        color = Color(0xFFDAD6CA),
        radius = hubRadius,
        center = center,
    )
    drawCircle(
        color = Color(0xFF1A1B1E),
        radius = hubRadius * 0.56f,
        center = center,
    )
    // 6 rotating teeth
    rotate(degrees = angleDegrees, pivot = center) {
        for (i in 0 until 6) {
            val rad = (i * 60f) * PI.toFloat() / 180f
            val p1 = center + Offset(cos(rad), sin(rad)) * (hubRadius * 0.55f)
            val p2 = center + Offset(cos(rad), sin(rad)) * (hubRadius * 0.96f)
            drawLine(
                color = Color(0xFF2B2C30),
                start = p1,
                end = p2,
                strokeWidth = 2.dp.toPx(),
                cap = StrokeCap.Round,
            )
        }
    }
}

@Composable
private fun DualAnalogVuMeter(
    phase: Float,
    activeLevel: Float,
    boost: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFFF6E7BD),
                    1f to Color(0xFFE5CE95),
                ),
            )
            .border(1.5.dp, Color(0xFF4F4839), RoundedCornerShape(6.dp)),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val halfW = size.width / 2f
            val h = size.height
            drawLine(
                color = Color(0xFF9C8D6B),
                start = Offset(halfW, 6.dp.toPx()),
                end = Offset(halfW, h - 6.dp.toPx()),
                strokeWidth = 1.dp.toPx(),
            )
            val leftDeflect = activeLevel * (0.48f + 0.32f * sin(phase * 2.1f) + boost).coerceIn(0f, 1f)
            val rightDeflect = activeLevel * (0.45f + 0.34f * cos(phase * 1.9f + 0.7f) + boost).coerceIn(0f, 1f)
            drawVuDial(Offset(halfW * 0.5f, h * 0.92f), halfW * 0.42f, leftDeflect)
            drawVuDial(Offset(halfW * 1.5f, h * 0.92f), halfW * 0.42f, rightDeflect)
        }
    }
}

private fun DrawScope.drawVuDial(pivot: Offset, radius: Float, deflection: Float) {
    val startDeg = -132f
    val sweepDeg = 84f
    for (i in 0..8) {
        val t = i / 8f
        val deg = startDeg + sweepDeg * t
        val rad = deg * PI.toFloat() / 180f
        val isRed = t >= 0.72f
        val p1 = pivot + Offset(cos(rad), sin(rad)) * (radius * 0.76f)
        val p2 = pivot + Offset(cos(rad), sin(rad)) * (radius * 0.96f)
        drawLine(
            color = if (isRed) Color(0xFFC92A2A) else Color(0xFF322D22),
            start = p1,
            end = p2,
            strokeWidth = if (i % 2 == 0) 1.5.dp.toPx() else 1.dp.toPx(),
        )
    }
    val needleDeg = startDeg + sweepDeg * deflection.coerceIn(0.04f, 0.98f)
    val needleRad = needleDeg * PI.toFloat() / 180f
    drawLine(
        color = Color(0xFFB3241C),
        start = pivot,
        end = pivot + Offset(cos(needleRad), sin(needleRad)) * (radius * 0.88f),
        strokeWidth = 1.6.dp.toPx(),
        cap = StrokeCap.Round,
    )
    drawCircle(color = Color(0xFF2B2823), radius = 3.dp.toPx(), center = pivot)
}

@Composable
private fun LedSpectrumAnalyzer(
    phase: Float,
    activeLevel: Float,
    boost: Float,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier
            .clip(RoundedCornerShape(6.dp))
            .background(Color(0xFF12161B))
            .border(1.5.dp, Color(0xFF37424D), RoundedCornerShape(6.dp))
            .padding(6.dp),
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val cols = 9
            val rows = 8
            val colGap = 3.dp.toPx()
            val rowGap = 2.dp.toPx()
            val cellW = (size.width - colGap * (cols - 1)) / cols
            val cellH = (size.height - rowGap * (rows - 1)) / rows

            for (c in 0 until cols) {
                val wave = 0.42f + 0.44f * sin(phase * 1.8f + c * 0.72f) + (if (c < 3) boost else 0f)
                val litRows = (activeLevel * wave * rows).toInt().coerceIn(0, rows)
                for (r in 0 until rows) {
                    val fromBottom = rows - 1 - r
                    val lit = fromBottom < litRows
                    val baseColor = when {
                        fromBottom >= 6 -> Color(0xFFEF4444)
                        fromBottom >= 4 -> Color(0xFFF59E0B)
                        else -> Color(0xFF4ADE80)
                    }
                    drawRoundRect(
                        color = if (lit) baseColor else baseColor.copy(alpha = 0.14f),
                        topLeft = Offset(c * (cellW + colGap), r * (cellH + rowGap)),
                        size = Size(cellW, cellH),
                        cornerRadius = CornerRadius(1.dp.toPx()),
                    )
                }
            }
        }
    }
}

@Composable
private fun SegmentTimeBox(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(RetroVfdBg)
            .border(1.dp, Color(0xFF5C584D), RoundedCornerShape(5.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = text,
            color = RetroVfdAmber,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun RetroMetallicSlider(
    value: Float,
    onValueChange: (Float) -> Unit,
    onValueChangeFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BoxWithConstraints(
        modifier = modifier
            .height(28.dp)
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val frac = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                    onValueChange(frac)
                    onValueChangeFinished()
                }
            }
            .pointerInput(Unit) {
                detectHorizontalDragGestures(
                    onHorizontalDrag = { change, _ ->
                        change.consume()
                        val frac = (change.position.x / size.width.toFloat()).coerceIn(0f, 1f)
                        onValueChange(frac)
                    },
                    onDragEnd = onValueChangeFinished,
                    onDragCancel = onValueChangeFinished,
                )
            },
        contentAlignment = Alignment.CenterStart,
    ) {
        val clamped = value.coerceIn(0f, 1f)
        // Recessed rail
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(6.dp)
                .clip(RoundedCornerShape(3.dp))
                .background(Color(0xFF7D786A))
                .border(0.75.dp, Color(0xFF47433B), RoundedCornerShape(3.dp)),
        )
        // Thumb
        val thumbW = 14.dp
        val travel = (maxWidth - thumbW).coerceAtLeast(0.dp)
        Box(
            modifier = Modifier
                .offset(x = travel * clamped)
                .width(thumbW)
                .height(22.dp)
                .shadow(3.dp, RoundedCornerShape(3.dp), clip = false)
                .clip(RoundedCornerShape(3.dp))
                .background(
                    Brush.verticalGradient(
                        0f to RetroBezelHighlight,
                        1f to Color(0xFFB8B2A2),
                    ),
                )
                .border(1.dp, Color(0xFF5D584B), RoundedCornerShape(3.dp)),
        )
    }
}

@Composable
private fun RetroPillButton(
    label: String,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .shadow(2.dp, RoundedCornerShape(6.dp), clip = false)
            .clip(RoundedCornerShape(6.dp))
            .background(
                Brush.verticalGradient(
                    0f to RetroBezelHighlight,
                    1f to Color(0xFFC5BFB0),
                ),
            )
            .border(1.dp, RetroBezelShadow, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 5.dp),
    ) {
        Text(
            text = label,
            color = RetroInk,
            fontSize = 10.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun RetroTransportKey(
    iconRes: Int,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .width(44.dp)
            .height(26.dp)
            .shadow(2.dp, RoundedCornerShape(5.dp), clip = false)
            .clip(RoundedCornerShape(5.dp))
            .background(
                Brush.verticalGradient(
                    0f to RetroBezelHighlight,
                    1f to Color(0xFFB9B2A2),
                ),
            )
            .border(1.dp, Color(0xFF6B665A), RoundedCornerShape(5.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = RetroInk,
            modifier = Modifier.size(15.dp),
        )
    }
}

@Composable
private fun RetroToggleSwitch(
    label: String,
    checked: Boolean,
    onToggle: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onToggle),
    ) {
        Text(
            text = label,
            color = RetroInk,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
        Spacer(Modifier.height(3.dp))
        Box(
            modifier = Modifier
                .width(34.dp)
                .height(16.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(if (checked) Color(0xFF47574B) else Color(0xFF666258))
                .border(1.dp, Color(0xFF33312C), RoundedCornerShape(8.dp))
                .padding(2.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(12.dp)
                    .align(if (checked) Alignment.CenterEnd else Alignment.CenterStart)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            colors = listOf(Color.White, Color(0xFFB7B1A3)),
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun RetroMiniSquareKey(
    iconRes: Int,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier.clickable(onClick = onClick),
    ) {
        Box(
            modifier = Modifier
                .size(30.dp)
                .shadow(2.dp, RoundedCornerShape(6.dp), clip = false)
                .clip(RoundedCornerShape(6.dp))
                .background(
                    if (active) RetroOrangeButton.copy(alpha = 0.25f) else Color(0xFFD5CFC0),
                )
                .border(
                    1.dp,
                    if (active) RetroOrangeButtonDark else RetroBezelShadow,
                    RoundedCornerShape(6.dp),
                ),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = if (active) RetroOrangeButtonDark else RetroInk,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = RetroInk,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun DeckScrew(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier
            .size(9.dp)
            .clip(CircleShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(Color(0xFFF2EFE5), Color(0xFF8A8476)),
                ),
            )
            .border(0.75.dp, Color(0xFF5D584D), CircleShape),
    )
}

private fun formatRetroTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
