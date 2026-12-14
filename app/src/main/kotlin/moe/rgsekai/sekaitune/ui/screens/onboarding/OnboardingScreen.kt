/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3ExpressiveApi::class)

package moe.rgsekai.sekaitune.ui.screens.onboarding

import androidx.annotation.DrawableRes
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateIntAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.IntrinsicSize
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.about.GitHubProfile
import moe.rgsekai.sekaitune.onboarding.OnboardingEvent
import moe.rgsekai.sekaitune.onboarding.OnboardingScreenState
import moe.rgsekai.sekaitune.onboarding.OnboardingSocialLinkUiModel
import moe.rgsekai.sekaitune.onboarding.OnboardingUiState
import moe.rgsekai.sekaitune.onboarding.OnboardingViewModel
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.utils.isTvDevice
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.roundToInt

private const val GITHUB_REPO_URL = "https://github.com/rgsekai/sekai-tune"
private const val GITHUB_RELEASES_URL = "https://github.com/rgsekai/sekai-tune/releases"
private const val GITHUB_PROFILE_URL = "https://github.com/rgsekai"

private val DefaultGitHubProfile =
    GitHubProfile(
        login = "rgsekai",
        name = "rgsekai",
        avatarUrl = "",
        profileUrl = GITHUB_PROFILE_URL,
    )

private val BgTop = Color(0xFF040506)
private val BgMid = Color(0xFF080C0E)
private val BgBottom = Color(0xFF0D1517)

private val BentoMint = Color(0xFFD5F2E1)
private val BentoYellow = Color(0xFFFAF0B8)
private val BentoPink = Color(0xFFF6D6DF)
private val BentoBlue = Color(0xFFDCECFB)
private val DarkInk = Color(0xFF111315)
private val MutedInk = Color(0xFF4A5056)
private val MintAccent = Color(0xFF7CE2AD)

@Composable
fun OnboardingRoute(
    modifier: Modifier = Modifier,
    viewModel: OnboardingViewModel = hiltViewModel(),
    onNavigateToSupport: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {},
    onNavigateToHome: () -> Unit = {},
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current || context.isTvDevice()
    if (isTv) {
        LaunchedEffect(Unit) {
            viewModel.complete()
            onNavigateToHome()
        }
        return
    }

    val state by viewModel.screenState.collectAsStateWithLifecycle()
    val uriHandler = LocalUriHandler.current

    LaunchedEffect(viewModel) {
        viewModel.events.collect { event ->
            when (event) {
                is OnboardingEvent.OpenUri -> {
                    runCatching { uriHandler.openUri(event.url) }
                }
                OnboardingEvent.NavigateToSupport -> {
                    onNavigateToSupport()
                }
                OnboardingEvent.NavigateToLogin -> {
                    onNavigateToLogin()
                }
                OnboardingEvent.NavigateToHome -> {
                    onNavigateToHome()
                }
            }
        }
    }

    OnboardingScreen(
        state = state,
        onStartListening = viewModel::complete,
        onGiveStar = { viewModel.onOpenUri(GITHUB_REPO_URL) },
        onSupport = viewModel::onSupportClick,
        onSocialClick = { link -> viewModel.onOpenUri(link.url) },
        onProfileClick = { profile -> viewModel.onOpenUri(profile.profileUrl) },
        onDownloadsClick = { viewModel.onOpenUri(GITHUB_RELEASES_URL) },
        onLoginWithGoogle = viewModel::onLoginClick,
        modifier = modifier,
    )
}

@Suppress("UNUSED_PARAMETER")
@Composable
fun OnboardingScreen(
    state: OnboardingScreenState,
    onStartListening: () -> Unit,
    onGiveStar: () -> Unit,
    onSupport: () -> Unit,
    onSocialClick: (OnboardingSocialLinkUiModel) -> Unit,
    onProfileClick: (GitHubProfile) -> Unit = {},
    onDownloadsClick: () -> Unit = {},
    onLoginWithGoogle: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = BgTop,
    ) { padding ->
        Box(modifier = Modifier.fillMaxSize()) {
            OnboardingAmbientBackground()

            when (state) {
                OnboardingScreenState.Loading -> {
                    LoadingContent(contentPadding = padding)
                }

                OnboardingScreenState.Empty -> {
                    MessageContent(
                        title = stringResource(R.string.onboarding_empty_title),
                        subtitle = stringResource(R.string.onboarding_empty_subtitle),
                        actionLabel = stringResource(R.string.onboarding_start_listening),
                        onAction = onStartListening,
                        contentPadding = padding,
                    )
                }

                is OnboardingScreenState.Error -> {
                    MessageContent(
                        title = stringResource(state.messageResId),
                        subtitle = stringResource(R.string.onboarding_empty_subtitle),
                        actionLabel = stringResource(R.string.onboarding_start_listening),
                        onAction = onStartListening,
                        contentPadding = padding,
                    )
                }

                is OnboardingScreenState.Success -> {
                    WelcomeScreenContent(
                        uiState = state.uiState,
                        onStartListening = onStartListening,
                        onGiveStar = onGiveStar,
                        onSupport = onSupport,
                        onProfileClick = onProfileClick,
                        onDownloadsClick = onDownloadsClick,
                        onLoginWithGoogle = onLoginWithGoogle,
                        contentPadding = padding,
                    )
                }
            }
        }
    }
}

@Composable
private fun OnboardingAmbientBackground() {
    val transition = rememberInfiniteTransition(label = "onboarding_ambient")
    val drift by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 10_000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "ambient_drift",
        )
    val spin by
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 360f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 28_000, easing = LinearEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "ambient_spin",
        )
    val floatY by
        transition.animateFloat(
            initialValue = -10f,
            targetValue = 10f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 6_500, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "ambient_float",
        )

    val cookieShape = MaterialShapes.Cookie9Sided.toShape()
    val dashEffect = remember { PathEffect.dashPathEffect(floatArrayOf(12f, 12f), 0f) }

    Box(modifier = Modifier.fillMaxSize()) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            drawRect(
                brush =
                    Brush.verticalGradient(
                        colors = listOf(BgTop, BgMid, BgBottom),
                    ),
            )

            // Bottom sage-mint ambient glow
            val mintCenter = Offset(size.width * (0.45f + 0.1f * drift), size.height * (0.94f - 0.04f * drift))
            val mintRadius = size.width * (0.78f + 0.08f * drift)
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color(0xFF38B889).copy(alpha = 0.22f),
                                Color(0xFF1E6E52).copy(alpha = 0.08f),
                                Color.Transparent,
                            ),
                        center = mintCenter,
                        radius = mintRadius,
                    ),
                center = mintCenter,
                radius = mintRadius,
            )

            // Top-right warm butter-gold glow
            val goldCenter = Offset(size.width * (0.96f - 0.08f * drift), size.height * (0.16f + 0.05f * drift))
            val goldRadius = size.width * 0.56f
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color(0xFFE2CB6C).copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                        center = goldCenter,
                        radius = goldRadius,
                    ),
                center = goldCenter,
                radius = goldRadius,
            )

            // Mid-left soft cool teal glow
            val tealCenter = Offset(size.width * (0.04f + 0.07f * drift), size.height * (0.36f + 0.06f * drift))
            val tealRadius = size.width * 0.52f
            drawCircle(
                brush =
                    Brush.radialGradient(
                        colors =
                            listOf(
                                Color(0xFF5EA8B8).copy(alpha = 0.14f),
                                Color.Transparent,
                            ),
                        center = tealCenter,
                        radius = tealRadius,
                    ),
                center = tealCenter,
                radius = tealRadius,
            )

            // Slow-spinning orbital vinyl rings in top-right corner
            val ringCenter = Offset(size.width * 0.92f, size.height * 0.08f)
            val outerRingRadius = size.width * 0.34f
            rotate(degrees = spin, pivot = ringCenter) {
                drawCircle(
                    color = BentoMint.copy(alpha = 0.14f),
                    radius = outerRingRadius,
                    center = ringCenter,
                    style = Stroke(width = 1.2.dp.toPx(), pathEffect = dashEffect),
                )
            }
            drawCircle(
                color = BentoYellow.copy(alpha = 0.10f),
                radius = outerRingRadius * 0.72f,
                center = ringCenter,
                style = Stroke(width = 1.dp.toPx()),
            )
        }

        // Floating Material 3 scalloped expressive shape
        Box(
            modifier =
                Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 104.dp, end = 20.dp)
                    .size(72.dp)
                    .graphicsLayer {
                        translationY = floatY
                        rotationZ = spin * 0.8f
                    }.clip(cookieShape)
                    .background(BentoMint.copy(alpha = 0.10f))
                    .border(1.5.dp, BentoMint.copy(alpha = 0.20f), cookieShape),
        )

        // Floating subtle musical note silhouette
        Icon(
            painter = painterResource(R.drawable.music_note),
            contentDescription = null,
            tint = BentoYellow.copy(alpha = 0.13f),
            modifier =
                Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = 18.dp, bottom = 152.dp)
                    .size(44.dp)
                    .offset { IntOffset(0, (-floatY).roundToInt()) },
        )
    }
}

@Composable
private fun WelcomeScreenContent(
    uiState: OnboardingUiState,
    onStartListening: () -> Unit,
    onGiveStar: () -> Unit,
    onSupport: () -> Unit,
    onProfileClick: (GitHubProfile) -> Unit,
    onDownloadsClick: () -> Unit,
    onLoginWithGoogle: () -> Unit,
    contentPadding: PaddingValues,
) {
    val scrollState = rememberScrollState()

    BoxWithConstraints(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        contentAlignment = Alignment.TopCenter,
    ) {
        val minContentHeight = maxHeight

        Column(
            modifier =
                Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .heightIn(min = minContentHeight)
                    .verticalScroll(scrollState)
                    .padding(horizontal = 20.dp)
                    .padding(top = 12.dp, bottom = 20.dp),
            verticalArrangement = Arrangement.Center,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth(),
            ) {
                OnboardingHeroHeader(uiState = uiState)

                Spacer(modifier = Modifier.height(6.dp))

                OnboardingBentoGrid(
                    gitHubProfile = uiState.gitHubProfile,
                    starsCountFormatted = uiState.starsCountFormatted,
                    onProfileClick = onProfileClick,
                    onGiveStar = onGiveStar,
                    onSupport = onSupport,
                )

                DownloadsBentoCard(
                    totalDownloadsCount = uiState.totalDownloadsCount,
                    onClick = onDownloadsClick,
                )
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(top = 22.dp),
            ) {
                PrimaryStartButton(onClick = onStartListening)
                LoginWithGoogleButton(onClick = onLoginWithGoogle)
            }
        }
    }
}

@Composable
private fun OnboardingHeroHeader(uiState: OnboardingUiState) {
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        Surface(
            modifier = Modifier.size(46.dp),
            shape = RoundedCornerShape(14.dp),
            color = BentoMint.copy(alpha = 0.09f),
            border = BorderStroke(1.dp, BentoMint.copy(alpha = 0.22f)),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    painter = painterResource(R.drawable.sekai_tune_logo_white_transparent),
                    contentDescription = null,
                    tint = Color.White,
                    modifier = Modifier.size(26.dp),
                )
            }
        }

        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Text(
                text = stringResource(R.string.onboarding_welcome_title),
                style =
                    MaterialTheme.typography.headlineLarge.copy(
                        fontWeight = FontWeight.ExtraBold,
                        fontSize = 30.sp,
                        lineHeight = 34.sp,
                        letterSpacing = (-0.6).sp,
                    ),
                color = Color.White,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )

            Text(
                text = stringResource(R.string.onboarding_welcome_tagline),
                style =
                    MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 14.sp,
                        lineHeight = 20.sp,
                    ),
                color = Color(0xFFA6B0B3),
            )
        }

        MetadataBadgeRow(uiState = uiState)
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MetadataBadgeRow(uiState: OnboardingUiState) {
    val pulseTransition = rememberInfiniteTransition(label = "version_dot")
    val dotAlpha by
        pulseTransition.animateFloat(
            initialValue = 1f,
            targetValue = 0.45f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 1_400, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "dot_alpha",
        )

    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        BadgePill(text = stringResource(uiState.variantLabelResId))
        BadgePill(
            text =
                stringResource(
                    R.string.onboarding_version_label,
                    uiState.versionName,
                ),
            leadingContent = {
                Box(
                    modifier =
                        Modifier
                            .size(6.dp)
                            .alpha(dotAlpha)
                            .clip(CircleShape)
                            .background(MintAccent),
                )
            },
        )
    }
}

@Composable
private fun BadgePill(
    text: String,
    leadingContent: (@Composable () -> Unit)? = null,
) {
    Surface(
        shape = CircleShape,
        color = Color.White.copy(alpha = 0.06f),
        contentColor = Color(0xFFDCE4E6),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.12f)),
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            leadingContent?.invoke()
            Text(
                text = text,
                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    }
}

@Composable
private fun OnboardingBentoGrid(
    gitHubProfile: GitHubProfile?,
    starsCountFormatted: String?,
    onProfileClick: (GitHubProfile) -> Unit,
    onGiveStar: () -> Unit,
    onSupport: () -> Unit,
) {
    val haptic = LocalHapticFeedback.current
    val starsSubtitle =
        if (starsCountFormatted != null) {
            stringResource(R.string.onboarding_bento_github_stars, starsCountFormatted)
        } else {
            stringResource(R.string.onboarding_bento_github_repo)
        }

    Row(
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            Modifier
                .fillMaxWidth()
                .heightIn(min = 232.dp)
                .height(IntrinsicSize.Max),
    ) {
        CreatorBentoCard(
            profile = gitHubProfile,
            onClick = {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onProfileClick(gitHubProfile ?: DefaultGitHubProfile)
            },
            modifier =
                Modifier
                    .weight(1.12f)
                    .fillMaxHeight(),
        )

        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .weight(1f)
                    .fillMaxHeight(),
        ) {
            BentoActionTile(
                iconRes = R.drawable.star,
                title = stringResource(R.string.onboarding_bento_give_star),
                subtitle = starsSubtitle,
                containerColor = BentoYellow,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onGiveStar()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
            BentoActionTile(
                iconRes = R.drawable.favorite,
                title = stringResource(R.string.onboarding_bento_support),
                subtitle = stringResource(R.string.onboarding_bento_development),
                containerColor = BentoPink,
                onClick = {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    onSupport()
                },
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .weight(1f),
            )
        }
    }
}

@Composable
private fun CreatorBentoCard(
    profile: GitHubProfile?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val displayName = profile?.name?.takeIf { it.isNotBlank() } ?: DefaultGitHubProfile.name
    val handle = "@${profile?.login?.takeIf { it.isNotBlank() } ?: DefaultGitHubProfile.login}"
    val avatarUrl = profile?.avatarUrl.orEmpty()

    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = BentoMint,
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(16.dp),
        ) {
            Row(
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
                modifier = Modifier.fillMaxWidth(),
            ) {
                Text(
                    text = stringResource(R.string.onboarding_bento_creator).uppercase(),
                    style =
                        MaterialTheme.typography.labelSmall.copy(
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.8.sp,
                        ),
                    color = MutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f),
                )
                Spacer(Modifier.width(6.dp))
                Surface(
                    shape = CircleShape,
                    color = DarkInk,
                    contentColor = Color.White,
                ) {
                    Text(
                        text = stringResource(R.string.onboarding_bento_github),
                        style = MaterialTheme.typography.labelSmall.copy(fontWeight = FontWeight.SemiBold),
                        modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(8.dp),
                modifier = Modifier.padding(vertical = 12.dp),
            ) {
                Surface(
                    shape = CircleShape,
                    color = DarkInk,
                    modifier = Modifier.size(42.dp),
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = displayName.take(2).lowercase(),
                            style =
                                MaterialTheme.typography.labelLarge.copy(
                                    fontWeight = FontWeight.ExtraBold,
                                ),
                            color = BentoMint,
                        )
                        if (avatarUrl.isNotBlank()) {
                            AsyncImage(
                                model = avatarUrl,
                                contentDescription = displayName,
                                contentScale = ContentScale.Crop,
                                modifier =
                                    Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape),
                            )
                        }
                    }
                }

                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    Text(
                        text = displayName,
                        style =
                            MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontSize = 17.sp,
                                letterSpacing = (-0.3).sp,
                            ),
                        color = DarkInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                    Text(
                        text = handle,
                        style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                        color = MutedInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            }

            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                OnboardingEqualizerBars()
                Text(
                    text = stringResource(R.string.onboarding_bento_open_source),
                    style = MaterialTheme.typography.labelSmall,
                    color = MutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun OnboardingEqualizerBars() {
    val eqTransition = rememberInfiniteTransition(label = "creator_eq")
    val barHeights =
        listOf(
            eqTransition.animateFloat(
                initialValue = 0.35f,
                targetValue = 1f,
                animationSpec = infiniteRepeatable(tween(900, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq_0",
            ),
            eqTransition.animateFloat(
                initialValue = 0.85f,
                targetValue = 0.3f,
                animationSpec = infiniteRepeatable(tween(750, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq_1",
            ),
            eqTransition.animateFloat(
                initialValue = 0.45f,
                targetValue = 0.95f,
                animationSpec = infiniteRepeatable(tween(1_050, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq_2",
            ),
            eqTransition.animateFloat(
                initialValue = 0.9f,
                targetValue = 0.4f,
                animationSpec = infiniteRepeatable(tween(820, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq_3",
            ),
            eqTransition.animateFloat(
                initialValue = 0.4f,
                targetValue = 0.9f,
                animationSpec = infiniteRepeatable(tween(980, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq_4",
            ),
            eqTransition.animateFloat(
                initialValue = 0.7f,
                targetValue = 0.3f,
                animationSpec = infiniteRepeatable(tween(880, easing = FastOutSlowInEasing), RepeatMode.Reverse),
                label = "eq_5",
            ),
        )
    val barAlphas = remember { listOf(1f, 0.75f, 1f, 0.6f, 0.85f, 0.5f) }

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.Bottom,
        modifier = Modifier.height(14.dp),
    ) {
        barHeights.forEachIndexed { index, heightState ->
            Box(
                modifier =
                    Modifier
                        .width(4.dp)
                        .height((14f * heightState.value).dp)
                        .clip(CircleShape)
                        .background(DarkInk.copy(alpha = barAlphas[index])),
            )
        }
    }
}

@Composable
private fun BentoActionTile(
    @DrawableRes iconRes: Int,
    title: String,
    subtitle: String,
    containerColor: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        shape = RoundedCornerShape(24.dp),
        color = containerColor,
        modifier = modifier,
    ) {
        Column(
            verticalArrangement = Arrangement.SpaceBetween,
            modifier =
                Modifier
                    .fillMaxSize()
                    .padding(14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = DarkInk,
                contentColor = Color.White,
                modifier = Modifier.size(34.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(iconRes),
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(16.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                Text(
                    text = title,
                    style =
                        MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            letterSpacing = (-0.2).sp,
                        ),
                    color = DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun DownloadsBentoCard(
    totalDownloadsCount: Int?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val haptic = LocalHapticFeedback.current
    val targetCount = (totalDownloadsCount ?: 0).coerceAtLeast(0)
    val animatedCount by
        animateIntAsState(
            targetValue = targetCount,
            animationSpec = tween(durationMillis = 1_200, easing = FastOutSlowInEasing),
            label = "downloads_count_up",
        )
    val formattedCount =
        if (totalDownloadsCount != null && totalDownloadsCount > 0) {
            NumberFormat.getNumberInstance(Locale.US).format(animatedCount)
        } else {
            "—"
        }

    val motion = rememberInfiniteTransition(label = "downloads_bento_motion")
    val arrowOffsetY by
        motion.animateFloat(
            initialValue = -1.5f,
            targetValue = 1.5f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 1_100, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "download_arrow_bob",
        )
    val dotAlpha by
        motion.animateFloat(
            initialValue = 0.45f,
            targetValue = 1f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 1_000, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Reverse,
                ),
            label = "download_dot_pulse",
        )

    Surface(
        onClick = {
            haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
            onClick()
        },
        shape = RoundedCornerShape(24.dp),
        color = BentoBlue,
        modifier = modifier.fillMaxWidth(),
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = DarkInk,
                contentColor = Color.White,
                modifier = Modifier.size(36.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.download),
                        contentDescription = null,
                        tint = Color.White,
                        modifier =
                            Modifier
                                .size(17.dp)
                                .offset(y = arrowOffsetY.dp),
                    )
                }
            }

            Column(
                verticalArrangement = Arrangement.spacedBy(2.dp),
                modifier = Modifier.weight(1f),
            ) {
                Text(
                    text = stringResource(R.string.github_downloads_title),
                    style =
                        MaterialTheme.typography.titleSmall.copy(
                            fontWeight = FontWeight.ExtraBold,
                            fontSize = 15.5.sp,
                            letterSpacing = (-0.2).sp,
                        ),
                    color = DarkInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = stringResource(R.string.onboarding_bento_downloads_subtitle),
                    style = MaterialTheme.typography.bodySmall.copy(fontWeight = FontWeight.Medium),
                    color = MutedInk,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }

            Surface(
                shape = RoundedCornerShape(999.dp),
                color = DarkInk,
                contentColor = Color.White,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                ) {
                    Box(
                        modifier =
                            Modifier
                                .size(6.dp)
                                .clip(CircleShape)
                                .background(MintAccent.copy(alpha = dotAlpha)),
                    )
                    Text(
                        text = formattedCount,
                        style =
                            MaterialTheme.typography.labelLarge.copy(
                                fontWeight = FontWeight.ExtraBold,
                                fontFeatureSettings = "tnum",
                            ),
                        color = Color.White,
                        maxLines = 1,
                    )
                }
            }
        }
    }
}

@Composable
private fun PrimaryStartButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val sheenTransition = rememberInfiniteTransition(label = "cta_sheen")
    val sheenProgress by
        sheenTransition.animateFloat(
            initialValue = -0.6f,
            targetValue = 1.6f,
            animationSpec =
                infiniteRepeatable(
                    animation = tween(durationMillis = 3_600, easing = FastOutSlowInEasing),
                    repeatMode = RepeatMode.Restart,
                ),
            label = "sheen_progress",
        )

    Button(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        colors =
            ButtonDefaults.buttonColors(
                containerColor = Color.White,
                contentColor = DarkInk,
            ),
        contentPadding = PaddingValues(0.dp),
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .drawBehind {
                        val bandWidth = size.width * 0.35f
                        val startX = (size.width + bandWidth * 2f) * sheenProgress - bandWidth * 1.5f
                        drawRect(
                            brush =
                                Brush.horizontalGradient(
                                    colors =
                                        listOf(
                                            Color.Transparent,
                                            BentoMint.copy(alpha = 0.45f),
                                            Color.Transparent,
                                        ),
                                    startX = startX,
                                    endX = startX + bandWidth,
                                ),
                        )
                    }.padding(vertical = 14.dp, horizontal = 16.dp),
            contentAlignment = Alignment.Center,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center,
            ) {
                Icon(
                    painter = painterResource(R.drawable.play),
                    contentDescription = null,
                    tint = DarkInk,
                    modifier = Modifier.size(18.dp),
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(R.string.onboarding_start_listening),
                    style =
                        MaterialTheme.typography.titleMedium.copy(
                            fontWeight = FontWeight.Bold,
                            fontSize = 15.sp,
                        ),
                    color = DarkInk,
                )
            }
        }
    }
}

@Composable
private fun LoginWithGoogleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onClick,
        modifier = modifier.fillMaxWidth(),
        shape = RoundedCornerShape(28.dp),
        color = Color.White.copy(alpha = 0.06f),
        border = BorderStroke(1.dp, Color.White.copy(alpha = 0.14f)),
    ) {
        Row(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 16.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_google_logo_color),
                contentDescription = null,
                modifier = Modifier.size(18.dp),
                tint = Color.Unspecified,
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(
                text = stringResource(R.string.onboarding_login_with_google),
                style =
                    MaterialTheme.typography.titleMedium.copy(
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                    ),
                color = Color.White,
            )
        }
    }
}

@Composable
private fun LoadingContent(contentPadding: PaddingValues) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(contentPadding),
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator()
    }
}

@Composable
private fun MessageContent(
    title: String,
    subtitle: String,
    actionLabel: String,
    onAction: () -> Unit,
    contentPadding: PaddingValues,
) {
    Box(
        modifier =
            Modifier
                .fillMaxSize()
                .padding(contentPadding)
                .padding(horizontal = 24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Column(
            modifier = Modifier.widthIn(max = 480.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = Color.White,
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = Color(0xFF9E9EA7),
            )
            Button(
                onClick = onAction,
                shape = RoundedCornerShape(24.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = Color.White,
                        contentColor = DarkInk,
                    ),
            ) {
                Text(text = actionLabel)
            }
        }
    }
}
