/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.reel

import android.content.Context
import android.media.AudioManager
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

private val StudioChassisTop = Color(0xFF1E1E20)
private val StudioChassisBottom = Color(0xFF141416)
private val StudioOledBg = Color(0xFF0A0A0B)
private val StudioAccentOrange = Color(0xFFFF5A1F)
private val StudioSteelLight = Color(0xFFB8BCC2)
private val StudioSteelMid = Color(0xFF757980)
private val StudioSteelDark = Color(0xFF3E4147)

enum class ReelControlMode {
    TEMPO,
    PITCH,
    REVERB,
    VOLUME,
}

@Composable
fun StudioReelPlayerContent(
    data: PlayerPreviewData,
    onLikeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPreview: Boolean = false,
    shuffleEnabled: Boolean = false,
    repeatEnabled: Boolean = false,
    queuePositionText: String = "1/1",
    tempoSpeed: Float = 1f,
    pitchSemitones: Int = 0,
    reverbMix: Float = 0f,
    onTempoChange: (Float) -> Unit = {},
    onPitchChange: (Int) -> Unit = {},
    onReverbChange: (Float) -> Unit = {},
    onRewindClick: () -> Unit = {},
    onFastForwardClick: () -> Unit = {},
    onShuffleClick: () -> Unit = {},
    onRepeatClick: () -> Unit = {},
    onSliderValueChange: (Long) -> Unit = {},
    onSliderValueChangeFinished: () -> Unit = {},
    onOpenQueue: () -> Unit = {},
    onArtistClick: () -> Unit = {},
) {
    val context = LocalContext.current
    val haptics = LocalHapticFeedback.current
    val scope = rememberCoroutineScope()

    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeTopPadding = if (isPreview) 8.dp else maxOf(statusTop, cutoutTop, 28.dp) + 6.dp
    val safeBottomPadding = if (isPreview) 8.dp else navBottom + 10.dp

    val audioManager = remember(context) {
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    }
    val maxVolume = remember(audioManager) {
        audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
    }
    var volumeFraction by remember {
        mutableFloatStateOf(
            if (isPreview) 0.65f
            else (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC).toFloat() / maxVolume).coerceIn(0f, 1f),
        )
    }

    var activeMode by remember { mutableStateOf<ReelControlMode?>(null) }
    var isDialTouched by remember { mutableStateOf(false) }

    // Normalized 0..1 values for each mode
    val tempoNorm = ((tempoSpeed - 0.5f) / 1.5f).coerceIn(0f, 1f)
    val pitchNorm = ((pitchSemitones + 12) / 24f).coerceIn(0f, 1f)
    val reverbNorm = reverbMix.coerceIn(0f, 1f)
    val volumeNorm = volumeFraction.coerceIn(0f, 1f)

    val progressFraction = if (data.durationMs > 0L) {
        (data.progressMs.toFloat() / data.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    // Reel rotation follows song progress when untouched, or user's spin + elastic limit resistance when touched
    val baseSongAngle = progressFraction * 1080f
    var userSpinOffset by remember { mutableFloatStateOf(0f) }
    val resistOvershoot = remember { Animatable(0f) }

    LaunchedEffect(isDialTouched) {
        if (!isDialTouched && resistOvershoot.value != 0f) {
            resistOvershoot.animateTo(
                targetValue = 0f,
                animationSpec = spring(
                    dampingRatio = Spring.DampingRatioMediumBouncy,
                    stiffness = Spring.StiffnessMedium,
                ),
            )
        }
    }

    val displayedArcFraction = when (activeMode) {
        ReelControlMode.TEMPO -> tempoNorm
        ReelControlMode.PITCH -> pitchNorm
        ReelControlMode.REVERB -> reverbNorm
        ReelControlMode.VOLUME -> volumeNorm
        null -> progressFraction
    }

    val reelRotationDeg = baseSongAngle + userSpinOffset + resistOvershoot.value

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(Brush.verticalGradient(0f to StudioChassisTop, 1f to StudioChassisBottom)),
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = safeTopPadding,
                    bottom = safeBottomPadding,
                    start = 16.dp,
                    end = 16.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Top Matte-Black OLED Display
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(8.dp, RoundedCornerShape(16.dp), clip = false)
                    .clip(RoundedCornerShape(16.dp))
                    .background(StudioOledBg)
                    .border(1.dp, Color.White.copy(alpha = 0.08f), RoundedCornerShape(16.dp))
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Status row: ▶ PLAYING | SHF RPT | 00:55 / 02:56
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (data.isPlaying) "▶ PLAYING" else "■ PAUSED",
                        color = Color.White.copy(alpha = 0.85f),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        fontFamily = FontFamily.Monospace,
                        letterSpacing = 1.sp,
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Text(
                            text = "SHF",
                            color = if (shuffleEnabled) StudioAccentOrange else Color.White.copy(alpha = 0.35f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "RPT",
                            color = if (repeatEnabled) StudioAccentOrange else Color.White.copy(alpha = 0.35f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold,
                        )
                        Text(
                            text = "${formatReelTime(data.progressMs)} / ${formatReelTime(data.durationMs)}",
                            color = Color.White.copy(alpha = 0.85f),
                            fontSize = 10.sp,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                }

                // Track row: Cover + Title + Clickable Artist + Queue position
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    AsyncImage(
                        model = data.artworkModel,
                        contentDescription = data.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color(0xFF1E1E22)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = data.title.ifBlank { "UNTITLED" }.uppercase(),
                            color = Color.White,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.ExtraBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        Text(
                            text = "${data.artist.ifBlank { "UNKNOWN ARTIST" }.uppercase()} ›",
                            color = Color.White.copy(alpha = 0.65f),
                            fontSize = 11.sp,
                            fontFamily = FontFamily.Monospace,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.clickable(enabled = !isPreview) { onArtistClick() },
                        )
                    }
                    Text(
                        text = "$queuePositionText ›",
                        color = Color.White.copy(alpha = 0.72f),
                        fontSize = 11.sp,
                        fontFamily = FontFamily.Monospace,
                        modifier = Modifier
                            .clickable(enabled = !isPreview) { onOpenQueue() }
                            .padding(horizontal = 4.dp, vertical = 4.dp),
                    )
                }

                // Waveform Scrubber
                ReelWaveformScrubber(
                    progress = progressFraction,
                    onSeek = { frac ->
                        if (data.durationMs > 0L) {
                            onSliderValueChange((frac * data.durationMs).toLong())
                        }
                    },
                    onSeekFinished = onSliderValueChangeFinished,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(30.dp),
                )

                // Parameter Readout Pills: TMP | PIT | REV | VOL
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    val pitchLabel = if (pitchSemitones >= 0) "+${pitchSemitones}st" else "${pitchSemitones}st"
                    ReelParamPill(
                        text = "TMP ×${"%.2f".format(tempoSpeed)}",
                        active = activeMode == ReelControlMode.TEMPO,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeMode = if (activeMode == ReelControlMode.TEMPO) null else ReelControlMode.TEMPO
                        },
                    )
                    ReelParamPill(
                        text = "PIT $pitchLabel",
                        active = activeMode == ReelControlMode.PITCH,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeMode = if (activeMode == ReelControlMode.PITCH) null else ReelControlMode.PITCH
                        },
                    )
                    ReelParamPill(
                        text = "REV ${(reverbNorm * 100).roundToInt()}%",
                        active = activeMode == ReelControlMode.REVERB,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeMode = if (activeMode == ReelControlMode.REVERB) null else ReelControlMode.REVERB
                        },
                    )
                    ReelParamPill(
                        text = "VOL ${(volumeNorm * 100).roundToInt()}%",
                        active = activeMode == ReelControlMode.VOLUME,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            activeMode = if (activeMode == ReelControlMode.VOLUME) null else ReelControlMode.VOLUME
                        },
                    )
                }
            }

            // 2. Center Motorized Brushed-Steel Reel + Tucked Shuffle / Repeat Buttons
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(256.dp),
            ) {
                // Tucked Shuffle & Repeat buttons top-right
                Column(
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 4.dp, end = 2.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    ReelRoundSmallButton(
                        iconRes = R.drawable.shuffle,
                        active = shuffleEnabled,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onShuffleClick()
                        },
                    )
                    ReelRoundSmallButton(
                        iconRes = R.drawable.repeat,
                        active = repeatEnabled,
                        onClick = {
                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            onRepeatClick()
                        },
                    )
                }

                // Brushed-steel motorized dial
                var lastTouchAngle by remember { mutableFloatStateOf(0f) }
                var hapticAccumulator by remember { mutableFloatStateOf(0f) }
                var hitLimitRecently by remember { mutableStateOf(false) }

                Box(
                    modifier = Modifier
                        .size(240.dp)
                        .align(Alignment.Center)
                        .pointerInput(activeMode, data.durationMs, tempoSpeed, pitchSemitones, reverbMix, volumeFraction) {
                            detectDragGestures(
                                onDragStart = { offset ->
                                    isDialTouched = true
                                    hitLimitRecently = false
                                    hapticAccumulator = 0f
                                    lastTouchAngle = atan2(
                                        offset.y - size.height / 2f,
                                        offset.x - size.width / 2f,
                                    ) * 180f / PI.toFloat()
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                },
                                onDrag = { change, _ ->
                                    change.consume()
                                    val angle = atan2(
                                        change.position.y - size.height / 2f,
                                        change.position.x - size.width / 2f,
                                    ) * 180f / PI.toFloat()
                                    var delta = angle - lastTouchAngle
                                    if (delta > 180f) delta -= 360f
                                    if (delta < -180f) delta += 360f
                                    lastTouchAngle = angle

                                    val mode = activeMode
                                    if (mode == null) {
                                        // 10x slower precision song scrubbing / skipping when no button is active
                                        userSpinOffset += delta
                                        if (data.durationMs > 0L) {
                                            val fracDelta = delta / 3600f // 10 full spins = 100% of song
                                            val nextMs = (data.progressMs + (fracDelta * data.durationMs).toLong())
                                                .coerceIn(0L, data.durationMs)
                                            onSliderValueChange(nextMs)
                                        }
                                        hapticAccumulator += abs(delta)
                                        if (hapticAccumulator >= 14f) {
                                            hapticAccumulator = 0f
                                            haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                        }
                                    } else {
                                        // Adjust active EQ/Volume parameter with full-limit resistance
                                        val normDelta = delta / 270f
                                        val currentNorm = when (mode) {
                                            ReelControlMode.TEMPO -> ((tempoSpeed - 0.5f) / 1.5f).coerceIn(0f, 1f)
                                            ReelControlMode.PITCH -> ((pitchSemitones + 12) / 24f).coerceIn(0f, 1f)
                                            ReelControlMode.REVERB -> reverbMix.coerceIn(0f, 1f)
                                            ReelControlMode.VOLUME -> volumeFraction.coerceIn(0f, 1f)
                                        }
                                        val rawTarget = currentNorm + normDelta
                                        if (rawTarget < 0f || rawTarget > 1f) {
                                            // Past limit: resist further spin via damped elastic overshoot
                                            val clampedOver = (resistOvershoot.value + delta * 0.20f).coerceIn(-18f, 18f)
                                            scope.launch { resistOvershoot.snapTo(clampedOver) }
                                            if (!hitLimitRecently) {
                                                hitLimitRecently = true
                                                haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                            }
                                            applyModeValue(
                                                mode = mode,
                                                norm = rawTarget.coerceIn(0f, 1f),
                                                isPreview = isPreview,
                                                audioManager = audioManager,
                                                maxVolume = maxVolume,
                                                onTempoChange = onTempoChange,
                                                onPitchChange = onPitchChange,
                                                onReverbChange = onReverbChange,
                                                onVolumeUpdated = { volumeFraction = it },
                                            )
                                        } else {
                                            hitLimitRecently = false
                                            userSpinOffset += delta
                                            applyModeValue(
                                                mode = mode,
                                                norm = rawTarget,
                                                isPreview = isPreview,
                                                audioManager = audioManager,
                                                maxVolume = maxVolume,
                                                onTempoChange = onTempoChange,
                                                onPitchChange = onPitchChange,
                                                onReverbChange = onReverbChange,
                                                onVolumeUpdated = { volumeFraction = it },
                                            )
                                            hapticAccumulator += abs(delta)
                                            if (hapticAccumulator >= 12f) {
                                                hapticAccumulator = 0f
                                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                            }
                                        }
                                    }
                                },
                                onDragEnd = {
                                    if (activeMode == null) onSliderValueChangeFinished()
                                    isDialTouched = false
                                },
                                onDragCancel = {
                                    if (activeMode == null) onSliderValueChangeFinished()
                                    isDialTouched = false
                                },
                            )
                        },
                    contentAlignment = Alignment.Center,
                ) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension * 0.41f

                        // Outer recessed track & orange progress/parameter arc
                        val arcR = r * 1.15f
                        val arcTL = c - Offset(arcR, arcR)
                        val arcSz = Size(arcR * 2f, arcR * 2f)
                        drawArc(
                            color = Color.Black.copy(alpha = 0.55f),
                            startAngle = 135f,
                            sweepAngle = 270f,
                            useCenter = false,
                            topLeft = arcTL,
                            size = arcSz,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        )
                        drawArc(
                            color = if (activeMode != null) StudioAccentOrange else Color.White.copy(alpha = 0.72f),
                            startAngle = 135f,
                            sweepAngle = 270f * displayedArcFraction.coerceIn(0f, 1f),
                            useCenter = false,
                            topLeft = arcTL,
                            size = arcSz,
                            style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                        )

                        // Deep bezel shadow
                        drawCircle(color = Color(0xFF0C0C0E), radius = r + 6.dp.toPx(), center = c)

                        // Rotating brushed stainless-steel reel
                        rotate(degrees = reelRotationDeg, pivot = c) {
                            drawCircle(
                                brush = Brush.sweepGradient(
                                    colors = listOf(
                                        StudioSteelDark,
                                        StudioSteelLight,
                                        StudioSteelMid,
                                        StudioSteelLight,
                                        StudioSteelDark,
                                        StudioSteelMid,
                                        StudioSteelDark,
                                    ),
                                    center = c,
                                ),
                                radius = r,
                                center = c,
                            )
                            // Concentric lathe grooves
                            for (ring in 1..14) {
                                val gr = r * (0.24f + ring * 0.05f)
                                drawCircle(
                                    color = if (ring % 2 == 0) Color.White.copy(alpha = 0.14f) else Color.Black.copy(alpha = 0.14f),
                                    radius = gr,
                                    center = c,
                                    style = Stroke(width = 0.7.dp.toPx()),
                                )
                            }
                            // Orange index tick mark on reel edge
                            val tickRad = (-135f) * PI.toFloat() / 180f
                            drawLine(
                                color = StudioAccentOrange,
                                start = c + Offset(cos(tickRad), sin(tickRad)) * (r * 0.80f),
                                end = c + Offset(cos(tickRad), sin(tickRad)) * (r * 0.93f),
                                strokeWidth = 2.6.dp.toPx(),
                                cap = StrokeCap.Round,
                            )
                        }

                        // Center spindle LED
                        drawCircle(color = Color(0xFF1A1A1D), radius = 10.dp.toPx(), center = c)
                        drawCircle(
                            color = if (activeMode != null) StudioAccentOrange else Color.White.copy(alpha = 0.85f),
                            radius = 4.dp.toPx(),
                            center = c,
                        )
                    }
                }
            }

            // 3. Four Mode Knobs: TEMPO | PITCH | REVERB | VOLUME
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReelModeKnob(
                    letter = "T",
                    label = "TEMPO",
                    active = activeMode == ReelControlMode.TEMPO,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeMode = if (activeMode == ReelControlMode.TEMPO) null else ReelControlMode.TEMPO
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onTempoChange(1f)
                    },
                )
                ReelModeKnob(
                    letter = "P",
                    label = "PITCH",
                    active = activeMode == ReelControlMode.PITCH,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeMode = if (activeMode == ReelControlMode.PITCH) null else ReelControlMode.PITCH
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPitchChange(0)
                    },
                )
                ReelModeKnob(
                    letter = "R",
                    label = "REVERB",
                    active = activeMode == ReelControlMode.REVERB,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeMode = if (activeMode == ReelControlMode.REVERB) null else ReelControlMode.REVERB
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onReverbChange(0f)
                    },
                )
                ReelModeKnob(
                    letter = "V",
                    label = "VOLUME",
                    active = activeMode == ReelControlMode.VOLUME,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        activeMode = if (activeMode == ReelControlMode.VOLUME) null else ReelControlMode.VOLUME
                    },
                    onLongClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onLikeClick()
                    },
                )
            }

            // 4. Bottom Tactile Transport Deck: PREV | REW | PLAY/PAUSE | FF | NEXT
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                ReelTransportKey(
                    iconRes = R.drawable.skip_previous,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onPreviousClick()
                    },
                )
                ReelTransportKey(
                    iconRes = R.drawable.replay,
                    modifier = Modifier.weight(1.1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onRewindClick()
                    },
                )
                ReelTransportKey(
                    iconRes = if (data.isPlaying) R.drawable.pause else R.drawable.play,
                    modifier = Modifier.weight(1.25f),
                    highlight = data.isPlaying,
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onPlayPauseClick()
                    },
                )
                ReelTransportKey(
                    iconRes = R.drawable.fast_forward,
                    modifier = Modifier.weight(1.1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onFastForwardClick()
                    },
                )
                ReelTransportKey(
                    iconRes = R.drawable.skip_next,
                    modifier = Modifier.weight(1f),
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onNextClick()
                    },
                )
            }
        }
    }
}

private fun applyModeValue(
    mode: ReelControlMode,
    norm: Float,
    isPreview: Boolean,
    audioManager: AudioManager,
    maxVolume: Int,
    onTempoChange: (Float) -> Unit,
    onPitchChange: (Int) -> Unit,
    onReverbChange: (Float) -> Unit,
    onVolumeUpdated: (Float) -> Unit,
) {
    val clamped = norm.coerceIn(0f, 1f)
    when (mode) {
        ReelControlMode.TEMPO -> onTempoChange((0.5f + clamped * 1.5f).coerceIn(0.5f, 2f))
        ReelControlMode.PITCH -> onPitchChange((clamped * 24f - 12f).roundToInt().coerceIn(-12, 12))
        ReelControlMode.REVERB -> onReverbChange(clamped)
        ReelControlMode.VOLUME -> {
            onVolumeUpdated(clamped)
            if (!isPreview) {
                val targetVol = (clamped * maxVolume).roundToInt().coerceIn(0, maxVolume)
                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
            }
        }
    }
}

@Composable
private fun ReelWaveformScrubber(
    progress: Float,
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
            val bars = 38
            val gap = 3.dp.toPx()
            val barW = ((size.width - gap * (bars - 1)) / bars).coerceAtLeast(2f)
            val midY = size.height / 2f
            for (i in 0 until bars) {
                val t = i / (bars - 1f)
                val amp = 0.20f + 0.80f * abs(sin(i * 0.78f + 0.3f))
                val barH = size.height * amp
                drawRoundRect(
                    color = if (t <= progress) Color.White else Color.White.copy(alpha = 0.24f),
                    topLeft = Offset(i * (barW + gap), midY - barH / 2f),
                    size = Size(barW, barH),
                    cornerRadius = CornerRadius(barW / 2f),
                )
            }
        }
    }
}

@Composable
private fun ReelParamPill(
    text: String,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) StudioAccentOrange.copy(alpha = 0.16f) else Color.Transparent)
            .border(
                width = 1.dp,
                color = if (active) StudioAccentOrange.copy(alpha = 0.55f) else Color.Transparent,
                shape = RoundedCornerShape(6.dp),
            )
            .clickable(onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = if (active) StudioAccentOrange else Color.White.copy(alpha = 0.78f),
            fontSize = 10.sp,
            fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
            fontFamily = FontFamily.Monospace,
        )
    }
}

@Composable
private fun ReelRoundSmallButton(
    iconRes: Int,
    active: Boolean,
    onClick: () -> Unit,
) {
    Box(
        modifier = Modifier
            .size(34.dp)
            .shadow(4.dp, CircleShape, clip = false)
            .clip(CircleShape)
            .background(Color(0xFF28282C))
            .border(
                width = 1.dp,
                color = if (active) StudioAccentOrange else Color.White.copy(alpha = 0.14f),
                shape = CircleShape,
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = if (active) StudioAccentOrange else Color.White.copy(alpha = 0.85f),
            modifier = Modifier.size(16.dp),
        )
    }
}

@Composable
private fun ReelModeKnob(
    letter: String,
    label: String,
    active: Boolean,
    onClick: () -> Unit,
    onLongClick: () -> Unit,
) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Box(
            modifier = Modifier
                .size(56.dp)
                .clip(CircleShape)
                .background(Color(0xFF0E0E10))
                .border(
                    width = if (active) 2.dp else 1.dp,
                    color = if (active) StudioAccentOrange.copy(alpha = 0.75f) else Color.White.copy(alpha = 0.08f),
                    shape = CircleShape,
                )
                .combinedClickable(onClick = onClick, onLongClick = onLongClick),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .shadow(6.dp, CircleShape, clip = false)
                    .clip(CircleShape)
                    .background(Brush.radialGradient(listOf(Color(0xFF3A3B40), Color(0xFF1F2024)))),
                contentAlignment = Alignment.Center,
            ) {
                if (active) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopCenter)
                            .padding(top = 5.dp)
                            .size(4.dp)
                            .clip(CircleShape)
                            .background(StudioAccentOrange),
                    )
                }
                Text(
                    text = letter,
                    color = if (active) StudioAccentOrange else Color.White.copy(alpha = 0.88f),
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
        Spacer(Modifier.height(5.dp))
        Text(
            text = label,
            color = if (active) StudioAccentOrange else Color.White.copy(alpha = 0.65f),
            fontSize = 9.sp,
            fontFamily = FontFamily.Monospace,
            letterSpacing = 1.sp,
        )
    }
}

@Composable
private fun ReelTransportKey(
    iconRes: Int,
    modifier: Modifier = Modifier,
    highlight: Boolean = false,
    onClick: () -> Unit,
) {
    Box(
        modifier = modifier
            .height(56.dp)
            .shadow(4.dp, RoundedCornerShape(10.dp), clip = false)
            .clip(RoundedCornerShape(10.dp))
            .background(
                Brush.verticalGradient(
                    0f to Color(0xFF2B2C30),
                    1f to Color(0xFF1D1E22),
                ),
            )
            .border(
                width = 1.dp,
                color = if (highlight) StudioAccentOrange.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.08f),
                shape = RoundedCornerShape(10.dp),
            )
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp),
        )
    }
}

private fun formatReelTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
