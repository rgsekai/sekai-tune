/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player.phonograph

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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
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
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.player.styles.PlayerPreviewData
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private val WalnutLight = Color(0xFF54331E)
private val WalnutMid = Color(0xFF3E2414)
private val WalnutDark = Color(0xFF28150B)
private val BrassBright = Color(0xFFE5C47C)
private val BrassMid = Color(0xFFB59049)
private val BrassDark = Color(0xFF6B5224)
private val ParchmentTop = Color(0xFFF3EAD3)
private val ParchmentBottom = Color(0xFFE2D3B1)
private val TubeAmber = Color(0xFFFF9F3F)

@Composable
fun PhonographPlayerContent(
    data: PlayerPreviewData,
    onLikeClick: () -> Unit,
    onPreviousClick: () -> Unit,
    onPlayPauseClick: () -> Unit,
    onNextClick: () -> Unit,
    modifier: Modifier = Modifier,
    isPreview: Boolean = false,
    lyricsOpen: Boolean = false,
    onReplayClick: () -> Unit = {},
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
    val statusTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
    val cutoutTop = WindowInsets.displayCutout.asPaddingValues().calculateTopPadding()
    val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
    val safeTopPadding = if (isPreview) 8.dp else maxOf(statusTop, cutoutTop, 28.dp) + 6.dp
    val safeBottomPadding = if (isPreview) 8.dp else navBottom + 8.dp

    if (!isPreview) {
        BackHandler(enabled = lyricsOpen) {
            onToggleLyrics()
        }
    }

    // RPM speed selector: 0 -> 33, 1 -> 45, 2 -> 78
    var rpmMode by remember { mutableIntStateOf(0) }
    var monoMode by remember { mutableStateOf(false) }
    var hornFilterOn by remember { mutableStateOf(false) }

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

    val spinDurationMs = when (rpmMode) {
        1 -> 2600 // 45 RPM
        2 -> 1700 // 78 RPM
        else -> 3600 // 33 RPM
    }
    val infiniteTransition = rememberInfiniteTransition(label = "phonographAnim")
    val vinylSpin by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = spinDurationMs, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phonographSpin",
    )
    val tubePulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2200, easing = LinearEasing),
            repeatMode = RepeatMode.Restart,
        ),
        label = "phonographPulse",
    )

    val activeLevel by animateFloatAsState(
        targetValue = if (data.isPlaying) 1f else 0f,
        animationSpec = tween(380),
        label = "phonographActiveLevel",
    )

    val progressFraction = if (data.durationMs > 0L) {
        (data.progressMs.toFloat() / data.durationMs.toFloat()).coerceIn(0f, 1f)
    } else {
        0f
    }

    // Tonearm angle pivots from rest (0 deg) onto outer->inner vinyl groove (22..38 deg)
    val targetArmAngle = if (data.isPlaying) {
        22f + progressFraction * 16f
    } else {
        2f
    }
    val tonearmAngle by animateFloatAsState(
        targetValue = targetArmAngle,
        animationSpec = tween(durationMillis = 480),
        label = "tonearmAngle",
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    0f to WalnutLight,
                    0.5f to WalnutMid,
                    1f to WalnutDark,
                ),
            ),
    ) {
        // Rich procedural walnut woodgrain texture + brass border trim
        Canvas(modifier = Modifier.fillMaxSize()) {
            val w = size.width
            val h = size.height
            val grainStep = 7.dp.toPx()
            var y = 0f
            var i = 0
            while (y < h) {
                val wave = sin(i * 0.45f) * 3.dp.toPx()
                drawLine(
                    color = if (i % 2 == 0) Color.Black.copy(alpha = 0.14f) else Color(0xFF8C5A34).copy(alpha = 0.08f),
                    start = Offset(0f, y),
                    end = Offset(w, y + wave),
                    strokeWidth = 1.4.dp.toPx(),
                )
                y += grainStep
                i++
            }
            // Outer brass frame
            drawRect(
                color = BrassMid.copy(alpha = 0.55f),
                style = Stroke(width = 3.dp.toPx()),
            )
        }

        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(
                    top = safeTopPadding,
                    bottom = safeBottomPadding,
                    start = 14.dp,
                    end = 14.dp,
                ),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // 1. Header: ARCHIVE | THE PHONOGRAPH PLAYER | SETTINGS
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                BrassPlateButton(
                    label = "ARCHIVE",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenLibrary()
                    },
                )
                Text(
                    text = "THE PHONOGRAPH PLAYER",
                    color = BrassBright,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Serif,
                    letterSpacing = 1.2.sp,
                )
                BrassPlateButton(
                    label = "SETTINGS",
                    onClick = {
                        haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                        onOpenSettings()
                    },
                )
            }

            // 2. Turntable Bay: Vinyl LP + Articulated Brass Tonearm + Speed Lever + RPM Gauge
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(214.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(Color.Black.copy(alpha = 0.22f))
                    .border(1.5.dp, BrassDark, RoundedCornerShape(10.dp))
                    .padding(8.dp),
            ) {
                // Vinyl Platter (centered slightly left to give tonearm room)
                Box(
                    modifier = Modifier
                        .size(188.dp)
                        .align(Alignment.Center)
                        .offset(x = (-10).dp),
                    contentAlignment = Alignment.Center,
                ) {
                    val spinAngle = if (data.isPlaying) vinylSpin else 0f
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f
                        // Brass platter rim
                        drawCircle(color = BrassMid, radius = r, center = c)
                        // Vinyl disc
                        drawCircle(color = Color(0xFF121214), radius = r * 0.96f, center = c)
                        // Micro-grooves
                        for (g in 1..11) {
                            val gr = r * (0.42f + g * 0.045f)
                            drawCircle(
                                color = if (g % 3 == 0) Color.White.copy(alpha = 0.09f) else Color(0xFF232327),
                                radius = gr,
                                center = c,
                                style = Stroke(width = 0.9.dp.toPx()),
                            )
                        }
                        // Rotating specular sheen
                        rotate(degrees = spinAngle, pivot = c) {
                            drawArc(
                                color = Color.White.copy(alpha = 0.14f),
                                startAngle = -35f,
                                sweepAngle = 45f,
                                useCenter = true,
                                topLeft = c - Offset(r * 0.92f, r * 0.92f),
                                size = Size(r * 1.84f, r * 1.84f),
                            )
                            drawArc(
                                color = Color.White.copy(alpha = 0.10f),
                                startAngle = 145f,
                                sweepAngle = 45f,
                                useCenter = true,
                                topLeft = c - Offset(r * 0.92f, r * 0.92f),
                                size = Size(r * 1.84f, r * 1.84f),
                            )
                        }
                    }

                    // Center Album Art / Parchment Label spinning with the record
                    Box(
                        modifier = Modifier
                            .size(64.dp)
                            .clip(CircleShape)
                            .background(ParchmentTop)
                            .border(2.dp, BrassMid, CircleShape),
                        contentAlignment = Alignment.Center,
                    ) {
                        AsyncImage(
                            model = data.artworkModel,
                            contentDescription = data.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        // Center spindle
                        Box(
                            modifier = Modifier
                                .size(9.dp)
                                .clip(CircleShape)
                                .background(BrassBright)
                                .border(1.dp, Color.Black, CircleShape),
                        )
                    }
                }

                // Articulated Brass Tonearm on the right
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            onPlayPauseClick()
                        },
                ) {
                    val pivot = Offset(size.width * 0.85f, size.height * 0.16f)
                    drawCircle(color = BrassDark, radius = 14.dp.toPx(), center = pivot)
                    drawCircle(color = BrassBright, radius = 9.dp.toPx(), center = pivot)

                    rotate(degrees = tonearmAngle, pivot = pivot) {
                        val armLen = size.height * 0.64f
                        val elbow = pivot + Offset(-12.dp.toPx(), armLen * 0.68f)
                        val tip = elbow + Offset(-22.dp.toPx(), armLen * 0.28f)
                        val path = Path().apply {
                            moveTo(pivot.x, pivot.y)
                            lineTo(elbow.x, elbow.y)
                            lineTo(tip.x, tip.y)
                        }
                        drawPath(
                            path = path,
                            color = BrassBright,
                            style = Stroke(width = 4.5.dp.toPx(), cap = StrokeCap.Round),
                        )
                        // Headshell cartridge
                        drawRoundRect(
                            color = BrassMid,
                            topLeft = tip - Offset(8.dp.toPx(), 4.dp.toPx()),
                            size = Size(16.dp.toPx(), 10.dp.toPx()),
                            cornerRadius = CornerRadius(2.dp.toPx()),
                        )
                    }
                }

                // Bottom-left 33 / 45 / 78 Speed Lever
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .clip(RoundedCornerShape(8.dp))
                        .background(BrassDark.copy(alpha = 0.72f))
                        .border(1.dp, BrassMid, RoundedCornerShape(8.dp))
                        .clickable {
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                            rpmMode = (rpmMode + 1) % 3
                        }
                        .padding(horizontal = 8.dp, vertical = 4.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = when (rpmMode) {
                            1 -> "45 RPM"
                            2 -> "78 RPM"
                            else -> "33 RPM"
                        },
                        color = BrassBright,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                    )
                }

                // Bottom-right RPM Dial Gauge
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomEnd)
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(ParchmentTop)
                        .border(2.dp, BrassMid, CircleShape),
                    contentAlignment = Alignment.Center,
                ) {
                    val rpmFrac = when (rpmMode) {
                        1 -> 0.55f
                        2 -> 0.88f
                        else -> 0.30f
                    } * (0.25f + 0.75f * activeLevel)
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val c = Offset(size.width / 2f, size.height / 2f)
                        val r = size.minDimension / 2f
                        val deg = -140f + 220f * rpmFrac
                        val rad = deg * PI.toFloat() / 180f
                        drawLine(
                            color = Color(0xFF9E2A1C),
                            start = c,
                            end = c + Offset(cos(rad), sin(rad)) * (r * 0.68f),
                            strokeWidth = 1.6.dp.toPx(),
                            cap = StrokeCap.Round,
                        )
                    }
                    Text(
                        text = "RPM",
                        color = WalnutDark,
                        fontSize = 6.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.align(Alignment.BottomCenter).padding(bottom = 5.dp),
                    )
                }
            }

            // 3. Parchment Brass-Framed Nameplate with Pilot Lamp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .shadow(4.dp, RoundedCornerShape(8.dp), clip = false)
                    .clip(RoundedCornerShape(8.dp))
                    .background(Brush.verticalGradient(0f to ParchmentTop, 1f to ParchmentBottom))
                    .border(2.dp, BrassMid, RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Glowing amber pilot lamp
                val lampGlow = if (data.isPlaying) 0.78f + 0.22f * sin(tubePulse * 2f) else 0.25f
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.radialGradient(
                                colors = listOf(Color.White, TubeAmber.copy(alpha = lampGlow), BrassDark),
                            ),
                        )
                        .border(1.5.dp, BrassDark, CircleShape),
                )

                Column(
                    modifier = Modifier.weight(1f),
                    horizontalAlignment = Alignment.CenterHorizontally,
                ) {
                    Text(
                        text = "NOW PLAYING",
                        color = WalnutMid.copy(alpha = 0.75f),
                        fontSize = 8.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        letterSpacing = 2.sp,
                    )
                    Text(
                        text = data.title.ifBlank { "MOONLIGHT SONATA" }.uppercase(),
                        color = WalnutDark,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = data.artist.ifBlank { "SEKAI ARCHIVE" }.uppercase(),
                        color = WalnutMid,
                        fontSize = 10.sp,
                        fontFamily = FontFamily.Serif,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            // 4. Large Vintage Brass Chronometer / Speedometer Progress Gauge (interactive drag-to-seek + haptics)
            PhonographProgressDial(
                progressFraction = progressFraction,
                progressMs = data.progressMs,
                durationMs = data.durationMs,
                activeLevel = activeLevel,
                pulsePhase = tubePulse,
                onSeekFraction = { frac ->
                    if (data.durationMs > 0L) {
                        onSliderValueChange((frac * data.durationMs).toLong())
                    }
                },
                onSeekFinished = onSliderValueChangeFinished,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(148.dp),
            )

            // 5. Tactile Brass Transport (centered) + Bottom Action Strip + Right Vertical Brass Volume Bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    Box(
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        // Left: Replay + Mono/Stereo
                        Column(
                            modifier = Modifier.align(Alignment.CenterStart),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            BrassSmallSwitch(
                                label = "REPLAY",
                                active = false,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onReplayClick()
                                },
                            )
                            BrassSmallSwitch(
                                label = if (monoMode) "MONO" else "STEREO",
                                active = monoMode,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                    monoMode = !monoMode
                                },
                            )
                        }

                        // Aligned Center: PREV | PLAY/PAUSE | NEXT
                        Row(
                            modifier = Modifier
                                .align(Alignment.Center)
                                .padding(start = 42.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            BrassTransportButton(
                                iconRes = R.drawable.skip_previous,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onPreviousClick()
                                },
                            )

                            Box(
                                modifier = Modifier
                                    .size(62.dp)
                                    .shadow(8.dp, CircleShape, clip = false)
                                    .clip(CircleShape)
                                    .background(
                                        Brush.radialGradient(
                                            colors = listOf(Color(0xFF4D3423), Color(0xFF23150D)),
                                        ),
                                    )
                                    .border(3.dp, BrassMid, CircleShape)
                                    .clickable {
                                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                                        onPlayPauseClick()
                                    },
                                contentAlignment = Alignment.Center,
                            ) {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Icon(
                                        painter = painterResource(
                                            if (data.isPlaying) R.drawable.pause else R.drawable.play,
                                        ),
                                        contentDescription = if (data.isPlaying) "Pause" else "Play",
                                        tint = BrassBright,
                                        modifier = Modifier.size(21.dp),
                                    )
                                    Text(
                                        text = if (data.isPlaying) "PAUSE" else "PLAY",
                                        color = BrassBright,
                                        fontSize = 7.sp,
                                        fontWeight = FontWeight.Bold,
                                        fontFamily = FontFamily.Serif,
                                    )
                                }
                            }

                            BrassTransportButton(
                                iconRes = R.drawable.skip_next,
                                onClick = {
                                    haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    onNextClick()
                                },
                            )
                        }
                    }

                    // Bottom Brass Quick Action Strip shifted slightly left alongside vertical volume bar
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        BrassFooterAction(
                            iconRes = R.drawable.queue_music,
                            label = "QUEUE",
                            active = false,
                            onClick = onOpenQueue,
                        )
                        BrassFooterAction(
                            iconRes = R.drawable.favorite,
                            label = "FAVORITES",
                            active = data.isLiked,
                            onClick = onLikeClick,
                        )
                        BrassFooterAction(
                            iconRes = R.drawable.equalizer,
                            label = "EQUALIZER",
                            active = hornFilterOn,
                            onClick = onOpenEqualizer,
                        )
                        BrassFooterAction(
                            iconRes = R.drawable.lyrics,
                            label = "LYRICS",
                            active = lyricsOpen,
                            onClick = onToggleLyrics,
                        )
                    }
                }

                // Right: Vertical Brass Volume Bar
                BrassVerticalVolumeBar(
                    value = volumeFraction,
                    onValueChange = { frac ->
                        volumeFraction = frac
                        if (!isPreview) {
                            val targetVol = (frac * maxVolume).toInt().coerceIn(0, maxVolume)
                            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVol, 0)
                        }
                    },
                )
            }
        }
    }
}

@Composable
private fun PhonographProgressDial(
    progressFraction: Float,
    progressMs: Long,
    durationMs: Long,
    activeLevel: Float,
    pulsePhase: Float,
    onSeekFraction: (Float) -> Unit,
    onSeekFinished: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptics = LocalHapticFeedback.current
    var lastTickStep by remember { mutableIntStateOf(-1) }
    val clamped = progressFraction.coerceIn(0f, 1f)
    val remainingMs = (durationMs - progressMs).coerceAtLeast(0L)

    fun angleToFraction(touch: Offset, width: Float, height: Float): Float {
        val center = Offset(width / 2f, height * 0.54f)
        val deg = atan2(touch.y - center.y, touch.x - center.x) * 180f / PI.toFloat()
        // Sweep starts at 135 deg (bottom-left) clockwise 270 deg to 45 deg (bottom-right)
        var rel = (deg - 135f) % 360f
        if (rel < 0f) rel += 360f
        return when {
            rel <= 270f -> (rel / 270f).coerceIn(0f, 1f)
            rel < 315f -> 1f
            else -> 0f
        }
    }

    Box(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .background(Color(0xFF1A100A).copy(alpha = 0.72f))
            .border(1.5.dp, BrassDark, RoundedCornerShape(14.dp))
            .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
        // Large Brass Chronometer Gauge
        Box(
            modifier = Modifier
                .size(132.dp)
                .align(Alignment.Center)
                .pointerInput(durationMs) {
                    detectTapGestures { offset ->
                        val frac = angleToFraction(offset, size.width.toFloat(), size.height.toFloat())
                        haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        onSeekFraction(frac)
                        onSeekFinished()
                    }
                }
                .pointerInput(durationMs) {
                    detectDragGestures(
                        onDragStart = {
                            lastTickStep = (clamped * 20f).toInt()
                            haptics.performHapticFeedback(HapticFeedbackType.LongPress)
                        },
                        onDrag = { change, _ ->
                            change.consume()
                            val frac = angleToFraction(change.position, size.width.toFloat(), size.height.toFloat())
                            val step = (frac * 20f).toInt()
                            if (step != lastTickStep) {
                                lastTickStep = step
                                haptics.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }
                            onSeekFraction(frac)
                        },
                        onDragEnd = {
                            lastTickStep = -1
                            onSeekFinished()
                        },
                        onDragCancel = {
                            lastTickStep = -1
                            onSeekFinished()
                        },
                    )
                },
            contentAlignment = Alignment.Center,
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height * 0.54f)
                val r = size.minDimension * 0.45f
                val glowAlpha = activeLevel * (0.14f + 0.08f * sin(pulsePhase * 2.2f))

                // Outer brass bezel & parchment dial
                drawCircle(
                    brush = Brush.radialGradient(listOf(BrassBright, BrassDark)),
                    radius = r + 5.dp.toPx(),
                    center = center,
                )
                drawCircle(
                    brush = Brush.verticalGradient(listOf(ParchmentTop, ParchmentBottom)),
                    radius = r,
                    center = center,
                )
                if (glowAlpha > 0f) {
                    drawCircle(
                        color = TubeAmber.copy(alpha = glowAlpha),
                        radius = r * 0.86f,
                        center = center,
                    )
                }

                // Track arc (135 deg -> +270 deg)
                val arcRadius = r * 0.78f
                val arcTopLeft = center - Offset(arcRadius, arcRadius)
                val arcSize = Size(arcRadius * 2f, arcRadius * 2f)
                drawArc(
                    color = WalnutDark.copy(alpha = 0.20f),
                    startAngle = 135f,
                    sweepAngle = 270f,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )
                drawArc(
                    color = Color(0xFFB33A1E),
                    startAngle = 135f,
                    sweepAngle = 270f * clamped,
                    useCenter = false,
                    topLeft = arcTopLeft,
                    size = arcSize,
                    style = Stroke(width = 4.dp.toPx(), cap = StrokeCap.Round),
                )

                // Clock/speedometer ticks (24 ticks)
                for (i in 0..24) {
                    val deg = 135f + (270f * i / 24f)
                    val rad = deg * PI.toFloat() / 180f
                    val isMajor = i % 4 == 0
                    val inner = r * (if (isMajor) 0.56f else 0.64f)
                    val outer = r * 0.71f
                    drawLine(
                        color = WalnutDark.copy(alpha = if (isMajor) 0.88f else 0.45f),
                        start = center + Offset(cos(rad), sin(rad)) * inner,
                        end = center + Offset(cos(rad), sin(rad)) * outer,
                        strokeWidth = if (isMajor) 1.6.dp.toPx() else 0.9.dp.toPx(),
                        cap = StrokeCap.Round,
                    )
                }

                // Sweeping needle + drag bead
                val needleDeg = 135f + 270f * clamped
                val needleRad = needleDeg * PI.toFloat() / 180f
                val tip = center + Offset(cos(needleRad), sin(needleRad)) * (r * 0.68f)
                val beadPos = center + Offset(cos(needleRad), sin(needleRad)) * arcRadius

                drawLine(
                    color = Color(0xFF9E2A1C),
                    start = center,
                    end = tip,
                    strokeWidth = 2.2.dp.toPx(),
                    cap = StrokeCap.Round,
                )
                drawCircle(color = BrassDark, radius = 5.dp.toPx(), center = center)
                drawCircle(color = BrassBright, radius = 2.5.dp.toPx(), center = center)

                // Brass drag bead on arc
                drawCircle(color = WalnutDark, radius = 4.5.dp.toPx(), center = beadPos)
                drawCircle(color = BrassBright, radius = 3.dp.toPx(), center = beadPos)
            }

            Text(
                text = "TIME",
                color = WalnutMid,
                fontSize = 7.sp,
                fontWeight = FontWeight.Bold,
                fontFamily = FontFamily.Serif,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(bottom = 14.dp),
            )
        }

        // Elapsed & Remaining Brass Plates flanking the bottom corners
        Box(modifier = Modifier.align(Alignment.BottomStart)) {
            BrassTimePlate(text = formatPhonographTime(progressMs))
        }
        Box(modifier = Modifier.align(Alignment.BottomEnd)) {
            BrassTimePlate(text = "-${formatPhonographTime(remainingMs)}")
        }
    }
}

@Composable
private fun BrassPlateButton(label: String, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .shadow(2.dp, RoundedCornerShape(6.dp), clip = false)
            .clip(RoundedCornerShape(6.dp))
            .background(Brush.verticalGradient(0f to ParchmentTop, 1f to BrassMid))
            .border(1.dp, BrassDark, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 10.dp, vertical = 4.dp),
    ) {
        Text(
            text = label,
            color = WalnutDark,
            fontSize = 9.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        )
    }
}

@Composable
private fun BrassTimePlate(text: String) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(5.dp))
            .background(ParchmentBottom)
            .border(1.dp, BrassDark, RoundedCornerShape(5.dp))
            .padding(horizontal = 8.dp, vertical = 4.dp),
    ) {
        Text(
            text = text,
            color = WalnutDark,
            fontSize = 11.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        )
    }
}

@Composable
private fun BrassTransportButton(iconRes: Int, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .shadow(3.dp, RoundedCornerShape(10.dp), clip = false)
            .clip(RoundedCornerShape(10.dp))
            .background(Brush.verticalGradient(0f to BrassBright, 1f to BrassDark))
            .border(1.dp, WalnutDark, RoundedCornerShape(10.dp))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = WalnutDark,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun BrassSmallSwitch(label: String, active: Boolean, onClick: () -> Unit) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(6.dp))
            .background(if (active) BrassBright else BrassDark.copy(alpha = 0.72f))
            .border(1.dp, BrassMid, RoundedCornerShape(6.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 5.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = label,
            color = if (active) WalnutDark else BrassBright,
            fontSize = 8.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        )
    }
}

@Composable
private fun BrassVerticalVolumeBar(
    value: Float,
    onValueChange: (Float) -> Unit,
) {
    val clamped = value.coerceIn(0f, 1f)
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .width(34.dp)
                .height(112.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF1A110B))
                .border(1.5.dp, BrassMid, RoundedCornerShape(8.dp))
                .pointerInput(Unit) {
                    detectTapGestures { offset ->
                        val frac = (1f - offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(frac)
                    }
                }
                .pointerInput(Unit) {
                    detectVerticalDragGestures { change, _ ->
                        change.consume()
                        val frac = (1f - change.position.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onValueChange(frac)
                    }
                },
            contentAlignment = Alignment.BottomCenter,
        ) {
            // Brass fill + tick marks
            Canvas(modifier = Modifier.fillMaxSize()) {
                val fillH = size.height * clamped
                if (fillH > 0f) {
                    drawRoundRect(
                        brush = Brush.verticalGradient(
                            0f to BrassBright,
                            1f to BrassDark,
                        ),
                        topLeft = Offset(3.dp.toPx(), size.height - fillH),
                        size = Size(size.width - 6.dp.toPx(), fillH),
                        cornerRadius = CornerRadius(4.dp.toPx()),
                    )
                }
                for (t in 1..4) {
                    val ty = size.height * (t / 5f)
                    drawLine(
                        color = BrassBright.copy(alpha = 0.35f),
                        start = Offset(4.dp.toPx(), ty),
                        end = Offset(size.width - 4.dp.toPx(), ty),
                        strokeWidth = 1.dp.toPx(),
                    )
                }
            }
            // Brass thumb bar
            val thumbH = 12.dp
            val travel = (maxHeight - thumbH - 4.dp).coerceAtLeast(0.dp)
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .offset(y = -(travel * clamped) - 2.dp)
                    .width(26.dp)
                    .height(thumbH)
                    .shadow(3.dp, RoundedCornerShape(3.dp), clip = false)
                    .clip(RoundedCornerShape(3.dp))
                    .background(Brush.verticalGradient(0f to ParchmentTop, 1f to BrassMid))
                    .border(1.dp, WalnutDark, RoundedCornerShape(3.dp)),
            )
        }
        Text(
            text = "VOL",
            color = BrassBright,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
        )
    }
}

@Composable
private fun BrassFooterAction(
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
                .clip(CircleShape)
                .background(if (active) BrassBright else BrassDark.copy(alpha = 0.65f))
                .border(1.dp, BrassMid, CircleShape),
            contentAlignment = Alignment.Center,
        ) {
            Icon(
                painter = painterResource(iconRes),
                contentDescription = label,
                tint = if (active) WalnutDark else BrassBright,
                modifier = Modifier.size(15.dp),
            )
        }
        Spacer(Modifier.height(2.dp))
        Text(
            text = label,
            color = BrassBright,
            fontSize = 7.sp,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Serif,
            textAlign = TextAlign.Center,
        )
    }
}

private fun formatPhonographTime(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val min = totalSec / 60L
    val sec = totalSec % 60L
    return "%02d:%02d".format(min, sec)
}
