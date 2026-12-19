/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.component

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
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
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.utils.RemoteAnnouncement
import moe.rgsekai.sekaitune.utils.isTvDevice

private const val DISMISS_COUNTDOWN_MS = 2000

@Composable
fun AnnouncementDialog(
    announcement: RemoteAnnouncement,
    onDismiss: () -> Unit,
    onActionClick: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current || context.isTvDevice()
    if (isTv) return

    var isPendingDismiss by remember(announcement.id) { mutableStateOf(false) }
    val dismissProgress = remember(announcement.id) { Animatable(0f) }

    LaunchedEffect(isPendingDismiss, announcement.id) {
        if (isPendingDismiss) {
            dismissProgress.snapTo(0f)
            dismissProgress.animateTo(
                targetValue = 1f,
                animationSpec = tween(durationMillis = DISMISS_COUNTDOWN_MS, easing = LinearEasing),
            )
            if (isPendingDismiss) {
                onDismiss()
            }
        } else {
            dismissProgress.snapTo(0f)
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "announcement_dot")
    val dotAlpha by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 0.25f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "dot_alpha",
    )
    val dotScale by infiniteTransition.animateFloat(
        initialValue = 1.12f,
        targetValue = 0.85f,
        animationSpec =
            infiniteRepeatable(
                animation = tween(durationMillis = 750, easing = FastOutSlowInEasing),
                repeatMode = RepeatMode.Reverse,
            ),
        label = "dot_scale",
    )

    Dialog(
        onDismissRequest = {
            if (!isPendingDismiss) {
                onDismiss()
            }
        },
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                dismissOnBackPress = !isPendingDismiss,
                dismissOnClickOutside = !isPendingDismiss,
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
                        if (!isPendingDismiss) {
                            onDismiss()
                        }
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
                        ) { /* consume click so card tap doesn't dismiss */ },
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
                    // Top header with blinking red dot + title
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
                            text = announcement.title,
                            style = MaterialTheme.typography.titleLarge,
                            fontWeight = FontWeight.Bold,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }

                    Spacer(modifier = Modifier.height(14.dp))

                    // Message body
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .heightIn(max = 260.dp)
                                .verticalScroll(rememberScrollState()),
                    ) {
                        Text(
                            text = announcement.message,
                            style = MaterialTheme.typography.bodyMedium,
                            fontSize = 15.sp,
                            lineHeight = 22.sp,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }

                    Spacer(modifier = Modifier.height(22.dp))

                    // Optional action link button
                    if (
                        announcement.actionText.isNotBlank() &&
                        announcement.actionUrl.isNotBlank() &&
                        onActionClick != null
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.Center,
                        ) {
                            TextButton(
                                onClick = {
                                    isPendingDismiss = false
                                    onActionClick(announcement.actionUrl)
                                },
                            ) {
                                Text(
                                    text = announcement.actionText,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.primary,
                                )
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                    }

                    // White pill Dismiss button -> turns into Cancel with top-to-bottom dim timer fill
                    Box(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clip(CircleShape)
                                .background(Color.White)
                                .clickable {
                                    isPendingDismiss = !isPendingDismiss
                                },
                        contentAlignment = Alignment.Center,
                    ) {
                        if (isPendingDismiss) {
                            Box(
                                modifier =
                                    Modifier
                                        .fillMaxWidth()
                                        .fillMaxHeight(dismissProgress.value.coerceIn(0f, 1f))
                                        .align(Alignment.TopCenter)
                                        .background(Color.Black.copy(alpha = 0.28f)),
                            )
                        }

                        Text(
                            text = if (isPendingDismiss) "Cancel" else announcement.dismissText,
                            style = MaterialTheme.typography.labelLarge,
                            fontSize = 15.sp,
                            fontWeight = FontWeight.Bold,
                            color = Color.Black,
                        )
                    }
                }
            }
        }
    }
}
