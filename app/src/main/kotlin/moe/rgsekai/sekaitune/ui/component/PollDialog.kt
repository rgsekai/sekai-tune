/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.component

import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.utils.PollChecker
import moe.rgsekai.sekaitune.utils.RemotePoll
import moe.rgsekai.sekaitune.utils.isTvDevice
import kotlin.math.roundToInt

@Composable
fun PollDialog(
    poll: RemotePoll,
    installId: String,
    onDismiss: () -> Unit,
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current || context.isTvDevice()
    if (isTv) return

    val coroutineScope = rememberCoroutineScope()
    var selectedIndex by remember(poll.id) { mutableStateOf<Int?>(null) }
    var isSubmitting by remember(poll.id) { mutableStateOf(false) }
    var hasVoted by remember(poll.id) { mutableStateOf(false) }
    var counts by remember(poll.id) { mutableStateOf(poll.counts) }
    var totalVotes by remember(poll.id) { mutableStateOf(poll.totalVotes) }
    var errorMessage by remember(poll.id) { mutableStateOf<String?>(null) }

    val infiniteTransition = rememberInfiniteTransition(label = "poll_dot")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "poll_dot_alpha",
    )
    val dotScale by infiniteTransition.animateFloat(
        initialValue = 1.12f,
        targetValue = 0.85f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "poll_dot_scale",
    )

    Dialog(
        onDismissRequest = {
            if (!isSubmitting) onDismiss()
        },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = !isSubmitting,
                dismissOnClickOutside = !isSubmitting,
            ),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.55f))
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                    ) {
                        if (!isSubmitting) onDismiss()
                    }
                    .padding(horizontal = 24.dp, vertical = 32.dp),
            contentAlignment = Alignment.Center,
        ) {
            Surface(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                        ) { /* consume click */ },
                shape = RoundedCornerShape(28.dp),
                color = MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.96f),
                tonalElevation = 8.dp,
                shadowElevation = 16.dp,
                border =
                    BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f),
                    ),
            ) {
                Column(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(24.dp),
                ) {
                    // Header with blinking red dot + title
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Box(
                            modifier = Modifier.size(18.dp),
                            contentAlignment = Alignment.Center,
                        ) {
                            Box(
                                modifier =
                                    Modifier
                                        .size(18.dp)
                                        .graphicsLayer {
                                            alpha = dotAlpha * 0.35f
                                            scaleX = dotScale * 1.15f
                                            scaleY = dotScale * 1.15f
                                        }
                                        .clip(CircleShape)
                                        .background(Color(0xFFE53935)),
                            )
                            Box(
                                modifier =
                                    Modifier
                                        .size(9.dp)
                                        .graphicsLayer {
                                            alpha = dotAlpha
                                            scaleX = dotScale
                                            scaleY = dotScale
                                        }
                                        .clip(CircleShape)
                                        .background(Color(0xFFE53935)),
                            )
                        }

                        Spacer(modifier = Modifier.width(10.dp))

                        Text(
                            text = poll.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    HorizontalDivider(
                        thickness = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.28f),
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Question
                    Text(
                        text = poll.question,
                        style = MaterialTheme.typography.bodyLarge,
                        fontWeight = FontWeight.Medium,
                        lineHeight = 22.sp,
                        color = MaterialTheme.colorScheme.onSurface,
                    )

                    Spacer(modifier = Modifier.height(14.dp))

                    // Options list
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        poll.options.forEachIndexed { idx, optionText ->
                            val isSelected = selectedIndex == idx
                            val count = counts.getOrElse(idx) { 0 }
                            val fraction =
                                if (hasVoted && totalVotes > 0) {
                                    (count.toFloat() / totalVotes.toFloat()).coerceIn(0f, 1f)
                                } else {
                                    0f
                                }
                            val animatedFraction by animateFloatAsState(
                                targetValue = fraction,
                                animationSpec = tween(durationMillis = 500, easing = FastOutSlowInEasing),
                                label = "poll_bar_$idx",
                            )
                            val pctText = if (totalVotes > 0) "${(fraction * 100).roundToInt()}%" else "0%"

                            val borderColor =
                                if (isSelected) {
                                    Color.White.copy(alpha = 0.85f)
                                } else {
                                    MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
                                }

                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .height(48.dp)
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest.copy(alpha = 0.6f))
                                        .border(
                                            width = if (isSelected) 1.5.dp else 1.dp,
                                            color = borderColor,
                                            shape = RoundedCornerShape(16.dp),
                                        )
                                        .clickable(enabled = !hasVoted && !isSubmitting) {
                                            selectedIndex = idx
                                            errorMessage = null
                                        },
                            ) {
                                if (hasVoted) {
                                    Box(
                                        modifier =
                                            Modifier
                                                .fillMaxHeight()
                                                .fillMaxWidth(animatedFraction)
                                                .background(
                                                    if (isSelected) {
                                                        Color.White.copy(alpha = 0.22f)
                                                    } else {
                                                        Color.White.copy(alpha = 0.10f)
                                                    },
                                                ),
                                    )
                                }

                                Row(
                                    modifier =
                                        Modifier
                                            .fillMaxSize()
                                            .padding(horizontal = 16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                ) {
                                    Row(
                                        modifier = Modifier.weight(1f),
                                        verticalAlignment = Alignment.CenterVertically,
                                    ) {
                                        if (!hasVoted) {
                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .border(
                                                            width = if (isSelected) 5.dp else 1.5.dp,
                                                            color =
                                                                if (isSelected) {
                                                                    Color.White
                                                                } else {
                                                                    MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                                                                },
                                                            shape = CircleShape,
                                                        ),
                                            )
                                            Spacer(modifier = Modifier.width(12.dp))
                                        }
                                        Text(
                                            text = optionText,
                                            style = MaterialTheme.typography.bodyMedium,
                                            fontWeight = if (isSelected) FontWeight.SemiBold else FontWeight.Normal,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }

                                    if (hasVoted) {
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(
                                            text = pctText,
                                            style = MaterialTheme.typography.labelLarge,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onSurface,
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (hasVoted) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = "$totalVotes ${if (totalVotes == 1) "vote" else "votes"} total",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    if (!errorMessage.isNullOrBlank()) {
                        Spacer(modifier = Modifier.height(10.dp))
                        Text(
                            text = errorMessage!!,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.error,
                        )
                    }

                    Spacer(modifier = Modifier.height(20.dp))

                    // Primary white pill button (Vote -> Done)
                    val canTapPrimary = hasVoted || (selectedIndex != null && !isSubmitting)
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(
                                    if (canTapPrimary) Color.White else Color.White.copy(alpha = 0.35f),
                                )
                                .clickable(enabled = canTapPrimary) {
                                    if (hasVoted) {
                                        onDismiss()
                                    } else {
                                        val choice = selectedIndex ?: return@clickable
                                        isSubmitting = true
                                        errorMessage = null
                                        coroutineScope.launch {
                                            PollChecker.submitVote(poll.id, choice, installId)
                                                .onSuccess { res ->
                                                    counts = res.counts
                                                    totalVotes = res.totalVotes
                                                    hasVoted = true
                                                }
                                                .onFailure { err ->
                                                    errorMessage = err.message ?: "Failed to submit vote."
                                                }
                                            isSubmitting = false
                                        }
                                    }
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isSubmitting) {
                            CircularProgressIndicator(
                                modifier = Modifier.size(20.dp),
                                strokeWidth = 2.dp,
                                color = Color.Black,
                            )
                        } else {
                            Text(
                                text = if (hasVoted) "Done" else "Vote",
                                style = MaterialTheme.typography.labelLarge,
                                fontSize = 15.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.Black,
                            )
                        }
                    }

                    if (!hasVoted) {
                        Spacer(modifier = Modifier.height(6.dp))
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            TextButton(
                                enabled = !isSubmitting,
                                onClick = onDismiss,
                            ) {
                                Text(
                                    text = "Dismiss",
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
