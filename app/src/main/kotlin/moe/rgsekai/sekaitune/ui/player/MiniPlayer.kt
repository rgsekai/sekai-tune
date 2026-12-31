/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.player

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import moe.rgsekai.sekaitune.constants.AppWrapperPreset
import moe.rgsekai.sekaitune.ui.theme.wrapper.LocalAppWrapperTokens
import moe.rgsekai.sekaitune.ui.theme.wrapper.wrapperBorderColor
import moe.rgsekai.sekaitune.ui.theme.wrapper.wrapperHardShadow
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.LocalPlayerConnection
import moe.rgsekai.sekaitune.constants.MiniPlayerBackgroundStyle
import moe.rgsekai.sekaitune.constants.MiniPlayerBackgroundStyleKey
import moe.rgsekai.sekaitune.ui.component.GlassComponent
import moe.rgsekai.sekaitune.ui.component.LocalGlassEffectConfig
import moe.rgsekai.sekaitune.ui.component.isGlassSupported
import moe.rgsekai.sekaitune.ui.component.liquidGlass
import moe.rgsekai.sekaitune.ui.theme.PlayerColorExtractor
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference
import kotlin.math.roundToInt

private const val MiniPlayerPaletteCacheSize = 24

@Composable
fun MiniPlayer(
    positionProvider: () -> Long,
    duration: Long,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
) {
    NewMiniPlayer(
        positionProvider = positionProvider,
        duration = duration,
        modifier = modifier,
        pureBlack = pureBlack,
    )
}

@Composable
fun MiniPlayer(
    position: Long,
    duration: Long,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
) {
    MiniPlayer(
        positionProvider = { position },
        duration = duration,
        modifier = modifier,
        pureBlack = pureBlack,
    )
}

@Composable
private fun NewMiniPlayer(
    positionProvider: () -> Long,
    duration: Long,
    modifier: Modifier = Modifier,
    pureBlack: Boolean,
) {
    val playerConnection = LocalPlayerConnection.current ?: return
    val context = LocalContext.current
    val layoutDirection = LocalLayoutDirection.current
    val coroutineScope = rememberCoroutineScope()
    val swipeSensitivity = 0.73f
    val swipeThumbnail by rememberPreference(moe.rgsekai.sekaitune.constants.SwipeThumbnailKey, true)
    val miniPlayerBackgroundStyle by rememberEnumPreference(
        key = MiniPlayerBackgroundStyleKey,
        defaultValue = MiniPlayerBackgroundStyle.GLOW,
    )
    val glassConfig = LocalGlassEffectConfig.current
    val useGlass = (miniPlayerBackgroundStyle == MiniPlayerBackgroundStyle.LIQUID_GLASS || glassConfig.isEnabledFor(GlassComponent.MINI_PLAYER)) && isGlassSupported()

    val mediaMetadata by playerConnection.mediaMetadata.collectAsStateWithLifecycle()
    var gradientColors by remember {
        mutableStateOf<List<Color>>(emptyList())
    }
    val gradientColorsCache =
        remember {
            object : LinkedHashMap<String, List<Color>>(MiniPlayerPaletteCacheSize, 0.75f, true) {
                override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Color>>?): Boolean =
                    size > MiniPlayerPaletteCacheSize
            }
        }
    val fallbackColor = MaterialTheme.colorScheme.surface.toArgb()
    val shouldUseArtworkBackground = !useGlass && miniPlayerBackgroundStyle != MiniPlayerBackgroundStyle.THEME

    LaunchedEffect(
        mediaMetadata?.id,
        mediaMetadata?.thumbnailUrl,
        shouldUseArtworkBackground,
        fallbackColor,
    ) {
        if (!shouldUseArtworkBackground) {
            gradientColors = emptyList()
            return@LaunchedEffect
        }

        val currentMetadata = mediaMetadata
        val thumbnailUrl = currentMetadata?.thumbnailUrl
        if (currentMetadata == null || thumbnailUrl.isNullOrBlank()) {
            gradientColors = emptyList()
            return@LaunchedEffect
        }

        val cachedColors = gradientColorsCache[currentMetadata.id]
        if (cachedColors != null) {
            gradientColors = cachedColors
            return@LaunchedEffect
        }

        val request =
            ImageRequest
                .Builder(context)
                .data(thumbnailUrl)
                .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                .allowHardware(false)
                .build()

        val extractedColors =
            runCatching {
                val result =
                    withContext(Dispatchers.IO) {
                        context.imageLoader.execute(request)
                    }
                val bitmap = result.image?.toBitmap() ?: return@runCatching emptyList()
                val palette =
                    withContext(Dispatchers.Default) {
                        Palette
                            .from(bitmap)
                            .maximumColorCount(PlayerColorExtractor.Config.MAX_COLOR_COUNT)
                            .resizeBitmapArea(PlayerColorExtractor.Config.BITMAP_AREA)
                            .generate()
                    }
                PlayerColorExtractor.extractGradientColors(
                    palette = palette,
                    fallbackColor = fallbackColor,
                )
            }.getOrDefault(emptyList())

        if (extractedColors.isNotEmpty()) {
            gradientColorsCache[currentMetadata.id] = extractedColors
        }
        gradientColors = extractedColors
    }

    val backgroundPalette =
        remember(gradientColors) {
            MiniPlayerBackgroundPalette.from(gradientColors)
        }
    val effectiveBackgroundStyle =
        if (shouldUseArtworkBackground && (backgroundPalette != null || !mediaMetadata?.thumbnailUrl.isNullOrBlank())) {
            miniPlayerBackgroundStyle
        } else {
            MiniPlayerBackgroundStyle.THEME
        }

    val contentColors =
        rememberMiniPlayerContentColors(
            useArtworkBackground = !useGlass && effectiveBackgroundStyle != MiniPlayerBackgroundStyle.THEME,
            useGlass = useGlass,
            glassTextColor = if (useGlass && glassConfig.textColor != Color.Unspecified) glassConfig.textColor else Color.Unspecified,
        )

    val wrapperTokens = LocalAppWrapperTokens.current
    val shape = if (wrapperTokens.preset == AppWrapperPreset.MODERN || wrapperTokens.preset == AppWrapperPreset.PIXEL) {
        RoundedCornerShape(percent = 50)
    } else {
        RoundedCornerShape(wrapperTokens.navbar.cornerRadius)
    }
    val outlineColor = if (useGlass) {
        if (glassConfig.textColor != Color.Unspecified) glassConfig.textColor.copy(alpha = 0.3f)
        else MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    } else if (wrapperTokens.preset != AppWrapperPreset.MODERN) {
        wrapperBorderColor(wrapperTokens)
    } else {
        MaterialTheme.colorScheme.outline.copy(alpha = 0.3f)
    }
    val borderWidth = if (wrapperTokens.preset != AppWrapperPreset.MODERN) {
        wrapperTokens.navbar.borderWidth
    } else {
        1.dp
    }
    val shadowColor = MaterialTheme.colorScheme.onSurface
    val bgTint = if (useGlass) Color.Transparent else if (pureBlack) Color.Black else MaterialTheme.colorScheme.surfaceContainerHigh

    var slideDistance by remember { mutableFloatStateOf(0f) }

    SwipeableMiniPlayerBox(
        modifier = modifier,
        swipeSensitivity = swipeSensitivity,
        swipeThumbnail = swipeThumbnail,
        playerConnection = playerConnection,
        layoutDirection = layoutDirection,
        coroutineScope = coroutineScope,
        pureBlack = pureBlack,
        useLegacyBackground = false,
        slideDistanceProvider = { slideDistance },
    ) { offsetX ->
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .height(64.dp)
                    .wrapperHardShadow(
                        tokens = wrapperTokens,
                        cornerRadius = wrapperTokens.navbar.cornerRadius,
                        shadowColor = shadowColor,
                    )
                    .let { base ->
                        if (useGlass) {
                            base.clip(shape).liquidGlass(config = glassConfig, shape = shape)
                        } else {
                            base.clip(shape).background(bgTint)
                        }.border(borderWidth, outlineColor, shape)
                    },
        ) {
            if (!useGlass) {
                val isPlaying by playerConnection.isPlaying.collectAsStateWithLifecycle()
                MiniPlayerBackground(
                    style = effectiveBackgroundStyle,
                    palette = backgroundPalette,
                    thumbnailUrl = mediaMetadata?.thumbnailUrl,
                    isPlaying = isPlaying,
                    modifier = Modifier.fillMaxSize(),
                )
            }
            NewMiniPlayerContent(
                positionProvider = positionProvider,
                duration = duration,
                playerConnection = playerConnection,
                colors = contentColors,
                offsetX = offsetX,
                onSlideDistanceChanged = { slideDistance = it },
            )
        }
    }
}

@Composable
private fun rememberMiniPlayerContentColors(
    useArtworkBackground: Boolean,
    useGlass: Boolean = false,
    glassTextColor: Color = Color.Unspecified,
): MiniPlayerContentColors {
    val colorScheme = MaterialTheme.colorScheme
    return remember(
        useArtworkBackground,
        useGlass,
        glassTextColor,
        colorScheme.primary,
        colorScheme.outline,
        colorScheme.onSurface,
        colorScheme.onSurfaceVariant,
        colorScheme.surface,
        colorScheme.surfaceVariant,
        colorScheme.primaryContainer,
        colorScheme.onPrimaryContainer,
    ) {
        if (useGlass) {
            val textColor = if (glassTextColor != Color.Unspecified) glassTextColor else Color.White
            MiniPlayerContentColors(
                title = textColor,
                secondary = textColor.copy(alpha = 0.72f),
                progress = textColor,
                progressTrack = textColor.copy(alpha = 0.24f),
                artworkContainer = Color.White.copy(alpha = 0.14f),
                artworkBorder = textColor.copy(alpha = 0.22f),
                primaryButtonContainer = Color.White.copy(alpha = 0.16f),
                buttonBorder = textColor.copy(alpha = 0.24f),
                buttonIcon = textColor,
                disabledButtonIcon = textColor.copy(alpha = 0.38f),
                togetherContainer = Color.White.copy(alpha = 0.16f),
                togetherContent = textColor,
            )
        } else if (useArtworkBackground) {
            MiniPlayerContentColors(
                title = Color.White,
                secondary = Color.White.copy(alpha = 0.72f),
                progress = Color.White,
                progressTrack = Color.White.copy(alpha = 0.24f),
                artworkContainer = Color.White.copy(alpha = 0.14f),
                artworkBorder = Color.White.copy(alpha = 0.22f),
                primaryButtonContainer = Color.White.copy(alpha = 0.16f),
                buttonBorder = Color.White.copy(alpha = 0.24f),
                buttonIcon = Color.White,
                disabledButtonIcon = Color.White.copy(alpha = 0.38f),
                togetherContainer = Color.White.copy(alpha = 0.16f),
                togetherContent = Color.White,
            )
        } else {
            MiniPlayerContentColors(
                title = colorScheme.onSurface,
                secondary = colorScheme.onSurfaceVariant,
                progress = colorScheme.primary,
                progressTrack = colorScheme.outline.copy(alpha = 0.18f),
                artworkContainer = colorScheme.surfaceVariant,
                artworkBorder = colorScheme.outline.copy(alpha = 0.2f),
                primaryButtonContainer = colorScheme.surface,
                buttonBorder = colorScheme.outline.copy(alpha = 0.3f),
                buttonIcon = colorScheme.onSurface,
                disabledButtonIcon = colorScheme.onSurface.copy(alpha = 0.38f),
                togetherContainer = colorScheme.primaryContainer,
                togetherContent = colorScheme.onPrimaryContainer,
            )
        }
    }
}

@Composable
private fun MiniPlayerBackground(
    style: MiniPlayerBackgroundStyle,
    palette: MiniPlayerBackgroundPalette?,
    thumbnailUrl: String?,
    isPlaying: Boolean,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    when (style) {
        MiniPlayerBackgroundStyle.THEME, MiniPlayerBackgroundStyle.LIQUID_GLASS -> {
            Box(
                modifier = modifier.background(MaterialTheme.colorScheme.surfaceContainer),
            )
        }

        MiniPlayerBackgroundStyle.GRADIENT -> {
            val colors = palette ?: return
            Box(modifier = modifier) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(
                                Brush.verticalGradient(
                                    colorStops =
                                        arrayOf(
                                            0f to colors.first.copy(alpha = 0.95f),
                                            0.52f to colors.second.copy(alpha = 0.82f),
                                            1f to colors.third.copy(alpha = 0.72f),
                                        ),
                                ),
                            ),
                )
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .background(Color.Black.copy(alpha = 0.32f)),
                )
            }
        }

        MiniPlayerBackgroundStyle.GLOW -> {
            val colors = palette ?: return
            Box(
                modifier =
                    modifier.drawWithCache {
                        val width = size.width
                        val height = size.height
                        val startGlow =
                            Brush.radialGradient(
                                colors = listOf(colors.first.copy(alpha = 0.82f), colors.first.copy(alpha = 0.38f), Color.Transparent),
                                center = Offset(width * 0.12f, height * 0.42f),
                                radius = width * 0.72f,
                            )
                        val endGlow =
                            Brush.radialGradient(
                                colors = listOf(colors.second.copy(alpha = 0.78f), colors.second.copy(alpha = 0.34f), Color.Transparent),
                                center = Offset(width * 0.88f, height * 0.58f),
                                radius = width * 0.72f,
                            )
                        val topGlow =
                            Brush.radialGradient(
                                colors = listOf(colors.third.copy(alpha = 0.58f), Color.Transparent),
                                center = Offset(width * 0.52f, height * 0.05f),
                                radius = width * 0.54f,
                            )
                        val bottomGlow =
                            Brush.radialGradient(
                                colors = listOf(colors.fourth.copy(alpha = 0.46f), Color.Transparent),
                                center = Offset(width * 0.46f, height * 1.05f),
                                radius = width * 0.54f,
                            )

                        onDrawBehind {
                            drawRect(Color.Black)
                            drawRect(startGlow)
                            drawRect(endGlow)
                            drawRect(topGlow)
                            drawRect(bottomGlow)
                            drawRect(Color.Black.copy(alpha = 0.24f))
                        }
                    },
            )
        }

        MiniPlayerBackgroundStyle.LIVE_MESH -> {
            val rotation = if (isPlaying) {
                val infiniteTransition = rememberInfiniteTransition(label = "miniLiveMesh")
                val rot by infiniteTransition.animateFloat(
                    initialValue = 0f,
                    targetValue = 360f,
                    animationSpec = infiniteRepeatable(
                        animation = tween(60000, easing = LinearEasing),
                        repeatMode = RepeatMode.Restart,
                    ),
                    label = "miniLiveMeshRotation",
                )
                rot
            } else {
                0f
            }

            Box(
                modifier =
                    modifier.graphicsLayer {
                        scaleX = 1.5f
                        scaleY = 1.5f
                    },
            ) {
                if (!thumbnailUrl.isNullOrBlank()) {
                    val matrix = remember { ColorMatrix().apply { setToSaturation(1.6f) } }
                    AsyncImage(
                        model =
                            ImageRequest.Builder(context)
                                .data(thumbnailUrl)
                                .size(128, 128)
                                .allowHardware(false)
                                .build(),
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        colorFilter = ColorFilter.colorMatrix(matrix),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .blur(40.dp)
                                .graphicsLayer { rotationZ = rotation },
                    )
                }
                Box(modifier = Modifier.fillMaxSize().background(Color.Black.copy(alpha = 0.35f)))
            }
        }
    }
}

@Immutable
private data class MiniPlayerBackgroundPalette(
    val first: Color,
    val second: Color,
    val third: Color,
    val fourth: Color,
) {
    companion object {
        fun from(colors: List<Color>): MiniPlayerBackgroundPalette? {
            val first = colors.firstOrNull() ?: return null
            val second = colors.getOrElse(1) { first }
            val third = colors.getOrElse(2) { second }
            val fourth = colors.getOrElse(3) { first }
            return MiniPlayerBackgroundPalette(
                first = first,
                second = second,
                third = third,
                fourth = fourth,
            )
        }
    }
}




