/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.SizeTransform
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.animateContentSize
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.VectorConverter
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.snapping.rememberSnapFlingBehavior
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.interaction.collectIsDraggedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListPrefetchStrategy
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.PageSize
import androidx.compose.foundation.pager.PagerState
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import android.os.Build
import kotlinx.coroutines.delay
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.constants.DisableBlurKey
import moe.rgsekai.sekaitune.utils.rememberPreference
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.carousel.HorizontalCenteredHeroCarousel
import androidx.compose.material3.carousel.rememberCarouselState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.saveable.rememberSaveable
import moe.rgsekai.sekaitune.BuildConfig
import moe.rgsekai.sekaitune.ui.component.LocalAppBackdrop
import moe.rgsekai.sekaitune.ui.component.LocalGlassEffectConfig
import moe.rgsekai.sekaitune.ui.component.backdrop.backdrops.layerBackdrop
import moe.rgsekai.sekaitune.ui.component.backdrop.backdrops.rememberLayerBackdrop
import moe.rgsekai.sekaitune.ui.component.isGlassSupported
import moe.rgsekai.sekaitune.ui.component.liquidGlass
import moe.rgsekai.sekaitune.utils.Updater
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.zIndex
import androidx.compose.ui.hapticfeedback.HapticFeedback
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.palette.graphics.Palette
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.allowHardware
import coil3.request.crossfade
import coil3.size.Size
import coil3.toBitmap
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.ui.theme.PlayerColorExtractor
import androidx.compose.material3.ripple
import moe.rgsekai.sekaitune.ui.theme.SekaiMotion
import moe.rgsekai.sekaitune.ui.theme.pressScale
import kotlinx.coroutines.CoroutineScope
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.GridThumbnailHeight
import moe.rgsekai.sekaitune.constants.HomeLayoutStyle
import moe.rgsekai.sekaitune.constants.ListItemHeight
import moe.rgsekai.sekaitune.constants.ListThumbnailSize
import moe.rgsekai.sekaitune.constants.ThumbnailCornerRadius
import moe.rgsekai.sekaitune.db.entities.Album
import moe.rgsekai.sekaitune.db.entities.Artist
import moe.rgsekai.sekaitune.db.entities.LocalItem
import moe.rgsekai.sekaitune.db.entities.Playlist
import moe.rgsekai.sekaitune.db.entities.Song
import moe.rgsekai.sekaitune.extensions.toMediaItem
import moe.rgsekai.sekaitune.extensions.togglePlayPause
import moe.rgsekai.sekaitune.innertube.models.AlbumItem
import moe.rgsekai.sekaitune.innertube.models.ArtistItem
import moe.rgsekai.sekaitune.innertube.models.PlaylistItem
import moe.rgsekai.sekaitune.innertube.models.SongItem
import moe.rgsekai.sekaitune.innertube.models.WatchEndpoint
import moe.rgsekai.sekaitune.innertube.models.YTItem
import moe.rgsekai.sekaitune.innertube.pages.HomePage
import moe.rgsekai.sekaitune.models.HeroCardItem
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.models.SimilarRecommendation
import moe.rgsekai.sekaitune.models.toMediaMetadata
import moe.rgsekai.sekaitune.playback.PlayerConnection
import moe.rgsekai.sekaitune.playback.queues.ListQueue
import moe.rgsekai.sekaitune.playback.queues.YouTubeAlbumRadio
import moe.rgsekai.sekaitune.playback.queues.YouTubeQueue
import moe.rgsekai.sekaitune.ui.component.AlbumGridItem
import moe.rgsekai.sekaitune.ui.component.ArtistGridItem
import moe.rgsekai.sekaitune.ui.component.RevealSeenState
import moe.rgsekai.sekaitune.ui.component.rememberRevealSeenState
import moe.rgsekai.sekaitune.ui.component.revealOnAppear
import moe.rgsekai.sekaitune.ui.component.MenuState
import moe.rgsekai.sekaitune.ui.component.SongGridItem
import moe.rgsekai.sekaitune.ui.component.SongListItem
import moe.rgsekai.sekaitune.ui.component.SpeedDialGridItem
import moe.rgsekai.sekaitune.ui.component.YouTubeGridItem
import moe.rgsekai.sekaitune.ui.menu.AlbumMenu
import moe.rgsekai.sekaitune.ui.menu.ArtistMenu
import moe.rgsekai.sekaitune.ui.menu.PlaylistMenu
import moe.rgsekai.sekaitune.ui.menu.SongMenu
import moe.rgsekai.sekaitune.ui.menu.YouTubeAlbumMenu
import moe.rgsekai.sekaitune.ui.menu.YouTubeArtistMenu
import moe.rgsekai.sekaitune.ui.menu.YouTubePlaylistMenu
import moe.rgsekai.sekaitune.ui.menu.YouTubeSongMenu
import kotlin.math.min
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin
import kotlin.random.Random

@OptIn(ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun HomeSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
    label: String? = null,
    thumbnail: (@Composable () -> Unit)? = null,
    onClick: (() -> Unit)? = null,
) {
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(12.dp),
        modifier =
            modifier
                .fillMaxWidth()
                
                .then(if (onClick != null) Modifier.clickable(onClick = onClick) else Modifier)
                .padding(horizontal = 16.dp, vertical = 10.dp),
    ) {
        thumbnail?.invoke()
        Column(
            verticalArrangement = Arrangement.Center,
            modifier = Modifier.weight(1f),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            label?.let {
                Text(
                    text = it,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (onClick != null) {
            Icon(
                painter = painterResource(R.drawable.arrow_forward),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

private val HeroSlideEasing = CubicBezierEasing(0.32f, 0f, 0.15f, 1f)
private const val HeroSlideMillis = 1150
private const val HeroAdvanceMillis = 5500L
private val HeroPillFill = Color.White.copy(alpha = 0.64f)
private val HeroPillContent = Color(0xFF2F2F2F)
private val HeroLabelColor = Color.White.copy(alpha = 0.69f)

private const val PageMediaTravel = 0.18f
private const val PageTextTravel = 0.42f
private const val PageWipeFeather = 0.55f
private const val PageWipeTrail = 0.25f
private val PageSwitchBlur = 18.dp
private const val PageWipeCurveReach = 0.6f
private const val PageWipeFlat = 0.04f
private const val PageWipeSettled = 0.001f
private const val PageWipeHidden = 0.999f

private fun PagerState.offsetOf(page: Int): Float =
    (page - currentPage) - currentPageOffsetFraction

private fun Modifier.pageMediaDrift(pageOffset: () -> Float): Modifier = graphicsLayer {
    val d = pageOffset().coerceIn(-1f, 1f)
    val scale = 1f + 2f * PageMediaTravel * kotlin.math.abs(d)
    scaleX = scale
    scaleY = scale
    translationX = d * size.width * PageMediaTravel
}

private fun Modifier.pageTextDrift(pageOffset: () -> Float): Modifier = graphicsLayer {
    val d = pageOffset()
    translationX = d * size.width * (PageTextTravel + PageMediaTravel)
    alpha = (1f - kotlin.math.abs(d) * 1.9f).coerceIn(0f, 1f)
}

private class PageWipeEdge {
    var incoming = false
    var centerX = 0f
    var centerY = 0f
    var inner = 0f
    var outer = 0f
    var blur = 0f

    fun update(d: Float, size: GeometrySize, curve: Float, blurPx: Float): Boolean {
        val a = kotlin.math.abs(d)
        if (a < PageWipeSettled || a >= PageWipeHidden) return false
        val w = size.width
        val feather = w * PageWipeFeather
        val progress = if (d > 0f) 1f - d else -d
        val off = w * PageWipeCurveReach / curve.coerceIn(PageWipeFlat, 1f)
        centerX = w + off
        centerY = size.height / 2f
        val from = off - feather
        val to = kotlin.math.hypot(centerX, centerY)
        val r = from + (to - from) * progress
        incoming = d > 0f
        if (incoming) {
            inner = r
            outer = r + feather
        } else {
            inner = r - feather * PageWipeTrail
            outer = inner + feather
        }
        blur = a * blurPx
        val erases = if (incoming) inner < to else outer > off
        return erases || blur > 0.5f
    }
}

private val FeatherEase = floatArrayOf(0f, 0.104f, 0.352f, 0.648f, 0.896f, 1f)

private fun featherStops(start: Float, inside: Color, outside: Color): Array<Pair<Float, Color>> {
    val s = start.coerceIn(0f, 0.999f)
    return Array(FeatherEase.size) { i ->
        val t = i / (FeatherEase.size - 1f)
        (s + (1f - s) * t) to lerp(inside, outside, FeatherEase[i])
    }
}

@Composable
private fun PageWipeCopy(
    pageLayer: GraphicsLayer,
    pageOffset: () -> Float,
    curve: () -> Float,
    blurPx: Float,
) {
    val edge = remember { PageWipeEdge() }
    Box(
        modifier = Modifier
            .fillMaxSize()
            .graphicsLayer {
                compositingStrategy = androidx.compose.ui.graphics.CompositingStrategy.Offscreen
                val a = kotlin.math.abs(pageOffset())
                if (blurPx > 0.5f && a >= PageWipeSettled && a < PageWipeHidden && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    val r = (a * blurPx).coerceIn(0f, 48f)
                    if (r > 0.5f) {
                        renderEffect = androidx.compose.ui.graphics.BlurEffect(r, r, androidx.compose.ui.graphics.TileMode.Clamp)
                    }
                }
            }
            .clipToBounds()
            .drawWithContent {
                if (!edge.update(pageOffset(), size, curve(), blurPx)) return@drawWithContent
                val w = size.width
                val h = size.height
                val halfH = h / 2f
                fun fullyInside(radius: Float): Float =
                    if (radius > halfH) kotlin.math.min(w, edge.centerX - kotlin.math.sqrt(radius * radius - halfH * halfH)) else w
                val left: Float
                val right: Float
                val maskLeft: Float
                val maskRight: Float
                if (edge.incoming) {
                    left = (edge.centerX - edge.outer).coerceAtLeast(0f)
                    right = w
                    maskLeft = left
                    maskRight = fullyInside(edge.inner)
                } else {
                    left = 0f
                    right = fullyInside(edge.inner)
                    maskLeft = (edge.centerX - edge.outer).coerceAtLeast(0f)
                    maskRight = right
                }
                if (right <= left) return@drawWithContent
                clipRect(left, 0f, right, h) { drawLayer(pageLayer) }
                if (maskRight > maskLeft) {
                    val center = Offset(edge.centerX, edge.centerY)
                    val stops = if (edge.incoming) {
                        featherStops(edge.inner / edge.outer, inside = Color.Transparent, outside = Color.Black)
                    } else {
                        featherStops(edge.inner / edge.outer, inside = Color.Black, outside = Color.Transparent)
                    }
                    drawRect(
                        brush = Brush.radialGradient(*stops, center = center, radius = edge.outer),
                        topLeft = Offset(maskLeft, 0f),
                        size = GeometrySize(maskRight - maskLeft, h),
                        blendMode = BlendMode.DstOut,
                    )
                }
            }
    )
}

@Composable
private fun PageWipe(
    pageOffset: () -> Float,
    curve: () -> Float,
    blur: Boolean,
    modifier: Modifier = Modifier,
    content: @Composable BoxScope.() -> Unit,
) {
    val blurPx = if (blur) with(LocalDensity.current) { PageSwitchBlur.toPx() } else 0f
    val pageLayer = rememberGraphicsLayer()
    val sourceEdge = remember { PageWipeEdge() }
    Box(
        modifier = modifier
            .fillMaxSize()
            .graphicsLayer {
                val d = pageOffset()
                translationX = -d * size.width
                alpha = if (kotlin.math.abs(d) >= PageWipeHidden) 0f else 1f
            }
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clipToBounds()
                .drawWithContent {
                    if (sourceEdge.update(pageOffset(), size, curve(), blurPx)) {
                        pageLayer.record { this@drawWithContent.drawContent() }
                    } else {
                        drawContent()
                    }
                },
            content = content,
        )
        PageWipeCopy(pageLayer = pageLayer, pageOffset = pageOffset, curve = curve, blurPx = blurPx)
    }
}

@Composable
private fun Modifier.heroPressBounce(
    interactionSource: MutableInteractionSource,
    pressedScale: Float = 0.88f,
): Modifier {
    val scale = remember { Animatable(1f) }
    androidx.compose.runtime.LaunchedEffect(interactionSource, pressedScale) {
        var pressed = 0
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    pressed++
                    launch { scale.animateTo(pressedScale, spring(dampingRatio = 1f, stiffness = 1600f)) }
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    pressed = (pressed - 1).coerceAtLeast(0)
                    if (pressed == 0) {
                        launch {
                            if (scale.value > pressedScale + 0.03f) scale.animateTo(pressedScale, tween(70))
                            scale.animateTo(1f, spring(dampingRatio = 0.38f, stiffness = 520f))
                        }
                    }
                }
            }
        }
    }
    return this.graphicsLayer {
        scaleX = scale.value
        scaleY = scale.value
    }
}

private const val HeroDim = 0.36f
private fun heroScrimColor(baseColor: Color, gradient: Float): Color =
    baseColor.copy(alpha = 1f - (1f - HeroDim) * (1f - gradient))

@Composable
private fun HeroScrims(modifier: Modifier = Modifier) {
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    val scrimBase = if (isDarkTheme) Color.Black else MaterialTheme.colorScheme.background
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .drawWithCache {
                    val bottomStart = 0.54f
                    val bottomEnd = 0.99f
                    val span = bottomEnd - bottomStart
                    val scrim =
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            bottomStart to Color.Transparent,
                            bottomStart + 0.25f * span to scrimBase.copy(alpha = 0.20f),
                            bottomStart + 0.52f * span to heroScrimColor(scrimBase, 0.45f),
                            bottomStart + 0.78f * span to heroScrimColor(scrimBase, 0.82f),
                            bottomEnd to scrimBase,
                            1f to scrimBase,
                            startY = 0f,
                            endY = size.height,
                        )
                    onDrawBehind { drawRect(scrim) }
                },
    )
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
fun QuickPicksSection(
    heroItems: List<HeroCardItem>,
    homeLayoutStyle: HomeLayoutStyle = HomeLayoutStyle.HERO_CARD,
    isRefreshing: Boolean = false,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    onShuffle: () -> Unit = {},
    latestVersionName: () -> String = { BuildConfig.VERSION_NAME },
    onOpenUpdatePrompt: () -> Unit = {},
    onUpdateBadgePositioned: (Offset) -> Unit = {},
    modifier: Modifier = Modifier,
) {
    val distinctHeroItems = remember(heroItems) { heroItems.distinctBy { it.id } }
    if (distinctHeroItems.isEmpty()) return

    when (homeLayoutStyle) {
        HomeLayoutStyle.HERO_CARD -> {
            HeroCardQuickPicksSection(
                distinctHeroItems = distinctHeroItems,
                mediaMetadata = mediaMetadata,
                isPlaying = isPlaying,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                onShuffle = onShuffle,
                latestVersionName = latestVersionName,
                onOpenUpdatePrompt = onOpenUpdatePrompt,
                onUpdateBadgePositioned = onUpdateBadgePositioned,
                modifier = modifier,
            )
        }
        HomeLayoutStyle.LIST_GRID -> {
            ListGridQuickPicksSection(
                distinctHeroItems = distinctHeroItems,
                mediaMetadata = mediaMetadata,
                isPlaying = isPlaying,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                onShuffle = onShuffle,
                latestVersionName = latestVersionName,
                onOpenUpdatePrompt = onOpenUpdatePrompt,
                onUpdateBadgePositioned = onUpdateBadgePositioned,
                modifier = modifier,
            )
        }
        HomeLayoutStyle.BENTO_GRID -> {
            BentoGridQuickPicksSection(
                distinctHeroItems = distinctHeroItems,
                mediaMetadata = mediaMetadata,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                onShuffle = onShuffle,
                latestVersionName = latestVersionName,
                onOpenUpdatePrompt = onOpenUpdatePrompt,
                onUpdateBadgePositioned = onUpdateBadgePositioned,
                modifier = modifier,
            )
        }
        HomeLayoutStyle.SHORTCUTS_GRID -> {
            ShortcutsVisualGridQuickPicksSection(
                distinctHeroItems = distinctHeroItems,
                mediaMetadata = mediaMetadata,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                onShuffle = onShuffle,
                latestVersionName = latestVersionName,
                onOpenUpdatePrompt = onOpenUpdatePrompt,
                onUpdateBadgePositioned = onUpdateBadgePositioned,
                modifier = modifier,
            )
        }
        HomeLayoutStyle.SPIDER_WEB -> {
            SpiderWebQuickPicksSection(
                distinctHeroItems = distinctHeroItems,
                isRefreshing = isRefreshing,
                mediaMetadata = mediaMetadata,
                isPlaying = isPlaying,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                onShuffle = onShuffle,
                latestVersionName = latestVersionName,
                onOpenUpdatePrompt = onOpenUpdatePrompt,
                onUpdateBadgePositioned = onUpdateBadgePositioned,
                modifier = modifier,
            )
        }
    }
}

@OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
    ExperimentalFoundationApi::class,
)
@Composable
private fun HeroCardQuickPicksSection(
    distinctHeroItems: List<HeroCardItem>,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    onShuffle: () -> Unit = {},
    latestVersionName: () -> String = { BuildConfig.VERSION_NAME },
    onOpenUpdatePrompt: () -> Unit = {},
    onUpdateBadgePositioned: (Offset) -> Unit = {},
    modifier: Modifier = Modifier,
) {

    val isSingleItem = distinctHeroItems.size == 1
    val initialPage =
        remember(distinctHeroItems.size) {
            if (isSingleItem) 0
            else (Int.MAX_VALUE / 2) - ((Int.MAX_VALUE / 2) % distinctHeroItems.size)
        }
    val pagerState =
        rememberPagerState(
            initialPage = initialPage,
            pageCount = { if (isSingleItem) 1 else Int.MAX_VALUE },
        )

    // Handle late-insertion safety: when new items arrive (e.g. new releases loaded in background),
    // prevent the pager from jumping or animating to a different card.
    val lastItemCount = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableIntStateOf(distinctHeroItems.size) }
    val lastVisibleItemId = androidx.compose.runtime.saveable.rememberSaveable { androidx.compose.runtime.mutableStateOf<String?>(null) }

    androidx.compose.runtime.LaunchedEffect(pagerState) {
        androidx.compose.runtime.snapshotFlow { pagerState.currentPage }.collect { curr ->
            val size = distinctHeroItems.size
            if (size > 0) {
                lastVisibleItemId.value = distinctHeroItems[curr.mod(size)].id
            }
        }
    }

    androidx.compose.runtime.LaunchedEffect(distinctHeroItems) {
        val prevSize = lastItemCount.intValue
        val newSize = distinctHeroItems.size
        lastItemCount.intValue = newSize

        if (prevSize > 0 && newSize != prevSize && !pagerState.isScrollInProgress) {
            val targetId = lastVisibleItemId.value
            if (targetId != null) {
                val newIndex = distinctHeroItems.indexOfFirst { it.id == targetId }
                if (newIndex != -1) {
                    val currentMod = pagerState.currentPage.mod(newSize)
                    if (currentMod != newIndex) {
                        val cycles = pagerState.currentPage / newSize
                        val targetPage = cycles * newSize + newIndex
                        pagerState.scrollToPage(targetPage)
                    }
                }
            }
        }
    }

    val (disableBlur) = rememberPreference(DisableBlurKey, defaultValue = false)
    val edgeBlur = !disableBlur && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S

    if (!isSingleItem) {
        val isDragged by pagerState.interactionSource.collectIsDraggedAsState()
        val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
        var isResumed by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(true) }

        androidx.compose.runtime.DisposableEffect(lifecycleOwner) {
            val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                isResumed = (event == androidx.lifecycle.Lifecycle.Event.ON_RESUME) ||
                    (lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED))
            }
            lifecycleOwner.lifecycle.addObserver(observer)
            isResumed = lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED)
            onDispose {
                lifecycleOwner.lifecycle.removeObserver(observer)
            }
        }

        androidx.compose.runtime.LaunchedEffect(pagerState, distinctHeroItems.size, isDragged, isResumed) {
            if (isDragged || !isResumed) return@LaunchedEffect
            while (true) {
                delay(HeroAdvanceMillis)
                pagerState.animateScrollToPage(
                    page = pagerState.currentPage + 1,
                    animationSpec = tween(HeroSlideMillis, easing = HeroSlideEasing),
                )
            }
        }
    }

    var userSwipe by remember { androidx.compose.runtime.mutableStateOf(false) }
    val dragging by pagerState.interactionSource.collectIsDraggedAsState()
    androidx.compose.runtime.LaunchedEffect(dragging) { if (dragging) userSwipe = true }
    androidx.compose.runtime.LaunchedEffect(pagerState) {
        androidx.compose.runtime.snapshotFlow { pagerState.isScrollInProgress }.collect { if (!it) userSwipe = false }
    }
    val wipeCurve by animateFloatAsState(if (userSwipe) 1f else 0f, tween(260), label = "heroWipeCurve")

    val screenHeight = LocalConfiguration.current.screenHeightDp.dp
    val heroHeight = screenHeight * 0.60f
    val heroContext = LocalContext.current

    LaunchedEffect(pagerState.currentPage, distinctHeroItems) {
        if (distinctHeroItems.isNotEmpty()) {
            val curr = pagerState.currentPage
            val prev = (curr - 1).mod(distinctHeroItems.size)
            val next = (curr + 1).mod(distinctHeroItems.size)
            listOf(prev, next).forEach { idx ->
                val preloadUrl = distinctHeroItems.getOrNull(idx)?.thumbnailUrl
                if (!preloadUrl.isNullOrBlank()) {
                    val req = ImageRequest.Builder(heroContext)
                        .data(preloadUrl)
                        .build()
                    heroContext.imageLoader.enqueue(req)
                }
            }
        }
    }

    val heroBackdrop =
        rememberLayerBackdrop {
            drawRect(Color.Black)
            drawContent()
        }

    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .height(heroHeight)
                .clipToBounds(),
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = !isSingleItem,
            modifier = Modifier.fillMaxSize().layerBackdrop(heroBackdrop),
        ) { page ->
            val pageOffset = remember(pagerState, page) { { pagerState.offsetOf(page) } }
            val item = distinctHeroItems[page.mod(distinctHeroItems.size)]
            val isItemActive = when (item) {
                is HeroCardItem.QuickPick -> item.song.id == mediaMetadata?.id
                is HeroCardItem.NewRelease -> item.album.id == mediaMetadata?.album?.id
            }
            val context = LocalContext.current

            val imageRequest =
                remember(item.thumbnailUrl, context) {
                    ImageRequest
                        .Builder(context)
                        .data(item.thumbnailUrl)
                        .memoryCacheKey(item.thumbnailUrl)
                        .diskCacheKey(item.thumbnailUrl)
                        .crossfade(false)
                        .build()
                }

            PageWipe(
                pageOffset = pageOffset,
                curve = { wipeCurve },
                blur = edgeBlur,
            ) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .combinedClickable(
                                onClick = {
                                    if (isItemActive) {
                                        playerConnection.player.togglePlayPause()
                                    } else {
                                        when (item) {
                                            is HeroCardItem.QuickPick -> {
                                                val song = item.song
                                                playerConnection.playQueue(
                                                    if (song.song.isLocal) {
                                                        ListQueue(items = listOf(song.toMediaItem()))
                                                    } else {
                                                        YouTubeQueue.radio(song.toMediaMetadata())
                                                    },
                                                )
                                            }
                                            is HeroCardItem.NewRelease -> {
                                                playerConnection.playQueue(
                                                    YouTubeAlbumRadio(item.album.playlistId)
                                                )
                                            }
                                        }
                                    }
                                },
                                onLongClick = {
                                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    menuState.show {
                                        when (item) {
                                            is HeroCardItem.QuickPick -> {
                                                SongMenu(
                                                    originalSong = item.song,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                            is HeroCardItem.NewRelease -> {
                                                YouTubeAlbumMenu(
                                                    albumItem = item.album,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        }
                                    }
                                },
                            ),
                ) {
                    // Background cover image with page drift & subtle zoom
                    AsyncImage(
                        model = imageRequest,
                        contentDescription = null,
                        contentScale = ContentScale.Crop,
                        placeholder = androidx.compose.ui.graphics.painter.ColorPainter(SekaiMotion.BoneColor),
                        modifier =
                            Modifier
                                .fillMaxSize()
                                .pageMediaDrift(pageOffset),
                    )

                    // Progressive blur band at bottom if blur is supported and enabled
                    if (edgeBlur) {
                        val edgeBase = if (MaterialTheme.colorScheme.background.luminance() < 0.5f) {
                            Color.Black
                        } else {
                            MaterialTheme.colorScheme.background
                        }
                        // Bottom blur band
                        Box(
                            modifier =
                                Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .fillMaxHeight(0.35f)
                                    .blur(30.dp)
                                    .background(
                                        Brush.verticalGradient(
                                            0f to Color.Transparent,
                                            0.5f to edgeBase.copy(alpha = 0.35f),
                                            1f to edgeBase.copy(alpha = 0.85f),
                                        ),
                                    ),
                        )
                    }

                    // Multi-stop scrim gradient
                    HeroScrims()

                    // Content at bottom-left with page text drift
                    Column(
                        modifier =
                            Modifier
                                .align(Alignment.BottomStart)
                                .pageTextDrift(pageOffset)
                                .padding(start = 36.dp, end = 36.dp, bottom = 44.dp),
                    ) {
                        // Title & Artist with smooth transition
                        val itemTitle = item.title
                        val artistName = item.artistNames

                        AnimatedContent(
                            targetState = itemTitle to artistName,
                            transitionSpec = {
                                (slideInVertically(spring(dampingRatio = 0.8f, stiffness = 420f)) { it / 3 } + fadeIn(tween(220)))
                                    .togetherWith(slideOutVertically(tween(160)) { -it / 3 } + fadeOut(tween(140)))
                                    .using(SizeTransform(clip = false))
                            },
                            label = "heroSongInfo",
                        ) { (title, artist) ->
                            Column {
                                // 1st line: Song/Album Title (single line with ellipsis)
                                Text(
                                    text = title,
                                    style = MaterialTheme.typography.headlineMedium.copy(
                                        fontSize = 24.sp,
                                        fontWeight = FontWeight.Bold,
                                        letterSpacing = (-0.04).sp,
                                        lineHeight = 30.sp,
                                    ),
                                    color = MaterialTheme.colorScheme.onBackground,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )

                                if (artist.isNotEmpty()) {
                                    Spacer(Modifier.height(2.dp))
                                    // 2nd line: Artist Name (low contrast / secondary tone)
                                    Text(
                                        text = artist,
                                        style = MaterialTheme.typography.titleMedium.copy(
                                            fontSize = 16.sp,
                                            fontWeight = FontWeight.Medium,
                                            letterSpacing = (-0.02).sp,
                                        ),
                                        color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.70f),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        val liveStatusBarTop = WindowInsets.statusBars.asPaddingValues().calculateTopPadding()
        var stableStatusBarTopDp by rememberSaveable { mutableFloatStateOf(0f) }
        if (liveStatusBarTop.value > 0f) {
            stableStatusBarTopDp = liveStatusBarTop.value
        }
        val statusBarTop = if (stableStatusBarTopDp > 0f) stableStatusBarTopDp.dp else liveStatusBarTop

        CompositionLocalProvider(LocalAppBackdrop provides heroBackdrop) {
            HomeTopActionMenu(
                navController = navController,
                onShuffle = onShuffle,
                latestVersionName = latestVersionName,
                onOpenUpdatePrompt = onOpenUpdatePrompt,
                onUpdateBadgePositioned = onUpdateBadgePositioned,
                useLiquidGlass = true,
                modifier =
                    Modifier
                        .align(Alignment.TopEnd)
                        .zIndex(10f)
                        .padding(
                            top = statusBarTop + 12.dp,
                            end = 16.dp,
                        ),
            )
        }
    }
}

private fun isHeroItemActive(
    item: HeroCardItem,
    mediaMetadata: MediaMetadata?,
): Boolean =
    when (item) {
        is HeroCardItem.QuickPick -> item.song.id == mediaMetadata?.id
        is HeroCardItem.NewRelease -> item.album.id == mediaMetadata?.album?.id
    }

private fun handleHeroItemClick(
    item: HeroCardItem,
    isItemActive: Boolean,
    playerConnection: PlayerConnection,
) {
    if (isItemActive) {
        playerConnection.player.togglePlayPause()
        return
    }
    when (item) {
        is HeroCardItem.QuickPick -> {
            val song = item.song
            playerConnection.playQueue(
                if (song.song.isLocal) {
                    ListQueue(items = listOf(song.toMediaItem()))
                } else {
                    YouTubeQueue.radio(song.toMediaMetadata())
                },
            )
        }
        is HeroCardItem.NewRelease -> {
            playerConnection.playQueue(
                YouTubeAlbumRadio(item.album.playlistId),
            )
        }
    }
}

private fun showHeroItemMenu(
    item: HeroCardItem,
    haptic: HapticFeedback,
    menuState: MenuState,
    navController: NavController,
) {
    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
    menuState.show {
        when (item) {
            is HeroCardItem.QuickPick -> {
                SongMenu(
                    originalSong = item.song,
                    navController = navController,
                    onDismiss = menuState::dismiss,
                )
            }
            is HeroCardItem.NewRelease -> {
                YouTubeAlbumMenu(
                    albumItem = item.album,
                    navController = navController,
                    onDismiss = menuState::dismiss,
                )
            }
        }
    }
}

@Composable
private fun HomeTopActionMenu(
    navController: NavController,
    onShuffle: () -> Unit,
    latestVersionName: () -> String,
    onOpenUpdatePrompt: () -> Unit,
    onUpdateBadgePositioned: (Offset) -> Unit,
    useLiquidGlass: Boolean = false,
    modifier: Modifier = Modifier,
) {
    val glassEffectConfig = LocalGlassEffectConfig.current
    val isGlass = useLiquidGlass && isGlassSupported()
    val isDarkTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
    var isMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val pillShape = RoundedCornerShape(24.dp)
    val pillBgColor = if (isDarkTheme) Color.Black.copy(alpha = 0.45f) else Color.White.copy(alpha = 0.78f)
    val pillRimColor = if (isDarkTheme) Color.White.copy(alpha = 0.18f) else Color.Black.copy(alpha = 0.12f)
    val pillIconTint = if (isDarkTheme) Color.White else Color.Black

    Row(
        modifier = modifier,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.Top,
    ) {
        if (
            BuildConfig.UPDATER_AVAILABLE &&
            Updater.isUpdateAvailable(latestVersionName(), BuildConfig.VERSION_NAME)
        ) {
            IconButton(
                onClick = onOpenUpdatePrompt,
                modifier =
                    Modifier
                        .size(48.dp)
                        .clip(CircleShape)
                        .then(
                            if (isGlass) {
                                Modifier
                                    .liquidGlass(
                                        config = glassEffectConfig.copy(
                                            surfaceOpacity = 28f,
                                            surfaceTintColor = if (isDarkTheme) Color.Black else Color.White,
                                        ),
                                        shape = CircleShape,
                                        applyEdgeEffects = true,
                                    )
                                    .border(BorderStroke(1.dp, pillRimColor), CircleShape)
                            } else {
                                Modifier
                                    .background(pillBgColor, CircleShape)
                                    .border(BorderStroke(1.dp, pillRimColor), CircleShape)
                            },
                        )
                        .onGloballyPositioned { coordinates ->
                            if (coordinates.isAttached) {
                                val pos = coordinates.positionInWindow()
                                val size = coordinates.size
                                onUpdateBadgePositioned(
                                    Offset(pos.x + size.width / 2f, pos.y + size.height / 2f),
                                )
                            }
                        },
            ) {
                Box(
                    modifier =
                        Modifier
                            .size(10.dp)
                            .clip(CircleShape)
                            .background(Color(0xFFE53935)),
                )
            }
        }

        Column(
            modifier =
                Modifier
                    .animateContentSize(
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioNoBouncy,
                            stiffness = Spring.StiffnessMediumLow,
                        ),
                    )
                    .clip(pillShape)
                    .then(
                        if (isGlass) {
                            Modifier
                                .liquidGlass(
                                    config = glassEffectConfig.copy(
                                        surfaceOpacity = 28f,
                                        surfaceTintColor = if (isDarkTheme) Color.Black else Color.White,
                                    ),
                                    shape = pillShape,
                                    applyEdgeEffects = true,
                                )
                                .border(BorderStroke(1.dp, pillRimColor), pillShape)
                        } else {
                            Modifier
                                .background(pillBgColor, pillShape)
                                .border(BorderStroke(1.dp, pillRimColor), pillShape)
                        },
                    )
                    .padding(vertical = 2.dp, horizontal = 2.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            IconButton(
                onClick = { isMenuExpanded = !isMenuExpanded },
                modifier = Modifier.size(44.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.more_horiz),
                    contentDescription = "More options",
                    tint = pillIconTint,
                    modifier = Modifier.size(24.dp),
                )
            }

            AnimatedVisibility(
                visible = isMenuExpanded,
                enter = fadeIn(animationSpec = tween(150)) + expandVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    expandFrom = Alignment.Top,
                ),
                exit = fadeOut(animationSpec = tween(100)) + shrinkVertically(
                    animationSpec = spring(
                        dampingRatio = Spring.DampingRatioNoBouncy,
                        stiffness = Spring.StiffnessMediumLow,
                    ),
                    shrinkTowards = Alignment.Top,
                ),
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    IconButton(
                        onClick = {
                            isMenuExpanded = false
                            navController.navigate("settings")
                        },
                        modifier = Modifier.size(44.dp),
                    ) {
                        BadgedBox(badge = {
                            if (
                                BuildConfig.UPDATER_AVAILABLE &&
                                Updater.isUpdateAvailable(latestVersionName(), BuildConfig.VERSION_NAME)
                            ) {
                                Badge()
                            }
                        }) {
                            Icon(
                                painter = painterResource(R.drawable.settings),
                                contentDescription = stringResource(R.string.settings),
                                tint = pillIconTint,
                                modifier = Modifier.size(24.dp),
                            )
                        }
                    }

                    IconButton(
                        onClick = { onShuffle() },
                        modifier = Modifier.size(44.dp),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.shuffle),
                            contentDescription = stringResource(R.string.shuffle),
                            tint = pillIconTint,
                            modifier = Modifier.size(24.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHomeSectionContainer(
    title: String,
    navController: NavController,
    onShuffle: () -> Unit,
    latestVersionName: () -> String,
    onOpenUpdatePrompt: () -> Unit,
    onUpdateBadgePositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
    content: @Composable ColumnScope.() -> Unit,
) {
    Box(modifier = modifier.fillMaxWidth()) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(start = 16.dp, end = 72.dp),
                contentAlignment = Alignment.CenterStart,
            ) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.headlineMedium.copy(
                        fontWeight = FontWeight.Bold,
                        letterSpacing = (-0.5).sp,
                    ),
                    color = MaterialTheme.colorScheme.onBackground,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
            Spacer(Modifier.height(8.dp))
            content()
        }
        HomeTopActionMenu(
            navController = navController,
            onShuffle = onShuffle,
            latestVersionName = latestVersionName,
            onOpenUpdatePrompt = onOpenUpdatePrompt,
            onUpdateBadgePositioned = onUpdateBadgePositioned,
            useLiquidGlass = false,
            modifier = Modifier
                .align(Alignment.TopEnd)
                .zIndex(10f)
                .padding(end = 16.dp),
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ListGridQuickPicksSection(
    distinctHeroItems: List<HeroCardItem>,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    onShuffle: () -> Unit,
    latestVersionName: () -> String,
    onOpenUpdatePrompt: () -> Unit,
    onUpdateBadgePositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val quickPickSongs = remember(distinctHeroItems) {
        distinctHeroItems.filterIsInstance<HeroCardItem.QuickPick>().map { it.song }
    }
    CompactHomeSectionContainer(
        title = stringResource(R.string.quick_picks),
        navController = navController,
        onShuffle = onShuffle,
        latestVersionName = latestVersionName,
        onOpenUpdatePrompt = onOpenUpdatePrompt,
        onUpdateBadgePositioned = onUpdateBadgePositioned,
        modifier = modifier,
    ) {
        if (quickPickSongs.isNotEmpty()) {
            BoxWithConstraints(modifier = Modifier.fillMaxWidth()) {
                val widthFactor = if (maxWidth * 0.475f >= 320.dp) 0.475f else 0.9f
                val itemWidth = maxWidth * widthFactor
                val lazyGridState = rememberLazyGridState()
                LazyHorizontalGrid(
                    state = lazyGridState,
                    rows = GridCells.Fixed(4),
                    flingBehavior = rememberSnapFlingBehavior(lazyGridState),
                    contentPadding =
                        WindowInsets.systemBars
                            .only(WindowInsetsSides.Horizontal)
                            .asPaddingValues(),
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(ListItemHeight * 4),
                ) {
                    items(
                        items = quickPickSongs,
                        key = { it.id },
                        contentType = { "quick_pick_song" },
                    ) { song ->
                        SongListItem(
                            song = song,
                            showInLibraryIcon = true,
                            isActive = song.id == mediaMetadata?.id,
                            isPlaying = isPlaying,
                            isSwipeable = false,
                            trailingContent = {
                                IconButton(
                                    onClick = {
                                        menuState.show {
                                            SongMenu(
                                                originalSong = song,
                                                navController = navController,
                                                onDismiss = menuState::dismiss,
                                            )
                                        }
                                    },
                                ) {
                                    Icon(
                                        painter = painterResource(R.drawable.more_vert),
                                        contentDescription = null,
                                    )
                                }
                            },
                            modifier =
                                Modifier
                                    .width(itemWidth)
                                    .combinedClickable(
                                        onClick = {
                                            if (song.id == mediaMetadata?.id) {
                                                playerConnection.player.togglePlayPause()
                                            } else {
                                                playerConnection.playQueue(
                                                    if (song.song.isLocal) {
                                                        ListQueue(items = listOf(song.toMediaItem()))
                                                    } else {
                                                        YouTubeQueue.radio(song.toMediaMetadata())
                                                    },
                                                )
                                            }
                                        },
                                        onLongClick = {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                            menuState.show {
                                                SongMenu(
                                                    originalSong = song,
                                                    navController = navController,
                                                    onDismiss = menuState::dismiss,
                                                )
                                            }
                                        },
                                    ),
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun BentoGridQuickPicksSection(
    distinctHeroItems: List<HeroCardItem>,
    mediaMetadata: MediaMetadata?,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    onShuffle: () -> Unit,
    latestVersionName: () -> String,
    onOpenUpdatePrompt: () -> Unit,
    onUpdateBadgePositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val spotlight = distinctHeroItems.firstOrNull() ?: return
    val sideItems = distinctHeroItems.drop(1).take(2)
    val wideItem = distinctHeroItems.getOrNull(3)

    CompactHomeSectionContainer(
        title = stringResource(R.string.home_layout_title),
        navController = navController,
        onShuffle = onShuffle,
        latestVersionName = latestVersionName,
        onOpenUpdatePrompt = onOpenUpdatePrompt,
        onUpdateBadgePositioned = onUpdateBadgePositioned,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp)
                .height(228.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            val spotlightActive = isHeroItemActive(spotlight, mediaMetadata)
            val spotlightShape = RoundedCornerShape(22.dp)
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(spotlightShape)
                    .background(Color(0xFF1A1A1E))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), spotlightShape)
                    .combinedClickable(
                        onClick = { handleHeroItemClick(spotlight, spotlightActive, playerConnection) },
                        onLongClick = { showHeroItemMenu(spotlight, haptic, menuState, navController) },
                    ),
            ) {
                AsyncImage(
                    model = spotlight.thumbnailUrl,
                    contentDescription = spotlight.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize(),
                )
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .background(
                            Brush.verticalGradient(
                                0.0f to Color.Black.copy(alpha = 0.18f),
                                0.45f to Color.Transparent,
                                1.0f to Color.Black.copy(alpha = 0.88f),
                            ),
                        ),
                )
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(12.dp)
                        .clip(CircleShape)
                        .background(Color.Black.copy(alpha = 0.48f))
                        .border(0.75.dp, Color.White.copy(alpha = 0.18f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = stringResource(
                            if (spotlight is HeroCardItem.NewRelease) {
                                R.string.home_bento_new_release
                            } else {
                                R.string.home_bento_top_pick
                            },
                        ),
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.6.sp,
                        color = Color.White,
                    )
                }
                Column(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(14.dp),
                ) {
                    Text(
                        text = spotlight.title,
                        style = MaterialTheme.typography.titleMedium.copy(fontWeight = FontWeight.Bold),
                        color = Color.White,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                    )
                    if (spotlight.artistNames.isNotEmpty()) {
                        Spacer(Modifier.height(2.dp))
                        Text(
                            text = spotlight.artistNames,
                            style = MaterialTheme.typography.bodySmall,
                            color = Color.White.copy(alpha = 0.72f),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    }
                }
            }

            if (sideItems.isNotEmpty()) {
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    sideItems.forEach { item ->
                        val itemActive = isHeroItemActive(item, mediaMetadata)
                        val tileShape = RoundedCornerShape(18.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(tileShape)
                                .background(Color(0xFF1A1A1E))
                                .border(1.dp, Color.White.copy(alpha = 0.12f), tileShape)
                                .combinedClickable(
                                    onClick = { handleHeroItemClick(item, itemActive, playerConnection) },
                                    onLongClick = { showHeroItemMenu(item, haptic, menuState, navController) },
                                ),
                        ) {
                            BentoExtractedColorBackdrop(
                                thumbnailUrl = item.thumbnailUrl,
                                modifier = Modifier.matchParentSize(),
                            )
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(10.dp),
                            ) {
                                AsyncImage(
                                    model = item.thumbnailUrl,
                                    contentDescription = item.title,
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(56.dp)
                                        .clip(RoundedCornerShape(12.dp)),
                                )
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = item.title,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.SemiBold),
                                        color = Color.White,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                    if (item.artistNames.isNotEmpty()) {
                                        Spacer(Modifier.height(2.dp))
                                        Text(
                                            text = item.artistNames,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White.copy(alpha = 0.74f),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        if (wideItem != null) {
            Spacer(Modifier.height(10.dp))
            val wideActive = isHeroItemActive(wideItem, mediaMetadata)
            val wideShape = RoundedCornerShape(18.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp)
                    .clip(wideShape)
                    .background(Color(0xFF1A1A1E))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), wideShape)
                    .combinedClickable(
                        onClick = { handleHeroItemClick(wideItem, wideActive, playerConnection) },
                        onLongClick = { showHeroItemMenu(wideItem, haptic, menuState, navController) },
                    ),
            ) {
                BentoExtractedColorBackdrop(
                    thumbnailUrl = wideItem.thumbnailUrl,
                    modifier = Modifier.matchParentSize(),
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    AsyncImage(
                        model = wideItem.thumbnailUrl,
                        contentDescription = wideItem.title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(12.dp)),
                    )
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = wideItem.title,
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.SemiBold),
                            color = Color.White,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (wideItem.artistNames.isNotEmpty()) {
                            Spacer(Modifier.height(2.dp))
                            Text(
                                text = wideItem.artistNames,
                                style = MaterialTheme.typography.bodySmall,
                                color = Color.White.copy(alpha = 0.74f),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                    Box(
                        modifier = Modifier
                            .size(34.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f)),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.play),
                            contentDescription = null,
                            tint = Color.White,
                            modifier = Modifier.size(18.dp),
                        )
                    }
                }
            }
        }
    }
}

private val bentoCardColorCache =
    object : LinkedHashMap<String, List<Color>>(24, 0.75f, true) {
        override fun removeEldestEntry(eldest: MutableMap.MutableEntry<String, List<Color>>?): Boolean = size > 24
    }

@Composable
private fun BentoExtractedColorBackdrop(
    thumbnailUrl: String?,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current
    val fallbackBase = Color(0xFF1A1A1E)
    val fallbackInt = remember(fallbackBase) { fallbackBase.toArgb() }

    var extractedColors by remember(thumbnailUrl) {
        mutableStateOf(
            if (!thumbnailUrl.isNullOrBlank()) {
                synchronized(bentoCardColorCache) { bentoCardColorCache[thumbnailUrl] }.orEmpty()
            } else {
                emptyList()
            },
        )
    }

    LaunchedEffect(thumbnailUrl) {
        if (thumbnailUrl.isNullOrBlank()) {
            extractedColors = emptyList()
            return@LaunchedEffect
        }
        val cached = synchronized(bentoCardColorCache) { bentoCardColorCache[thumbnailUrl] }
        if (cached != null) {
            extractedColors = cached
            return@LaunchedEffect
        }

        val request =
            ImageRequest
                .Builder(context)
                .data(thumbnailUrl)
                .size(PlayerColorExtractor.Config.IMAGE_SIZE, PlayerColorExtractor.Config.IMAGE_SIZE)
                .allowHardware(false)
                .build()

        val colors =
            runCatching {
                val result = withContext(Dispatchers.IO) { context.imageLoader.execute(request) }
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
                    fallbackColor = fallbackInt,
                )
            }.getOrDefault(emptyList())

        if (colors.isNotEmpty()) {
            synchronized(bentoCardColorCache) { bentoCardColorCache[thumbnailUrl] = colors }
            extractedColors = colors
        }
    }

    val startColor =
        remember(extractedColors) {
            val raw = extractedColors.firstOrNull() ?: fallbackBase
            lerp(raw, Color(0xFF141418), 0.52f)
        }
    val midColor =
        remember(extractedColors) {
            val raw = extractedColors.getOrElse(1) { extractedColors.firstOrNull() ?: fallbackBase }
            lerp(raw, Color(0xFF121216), 0.62f)
        }
    val endColor =
        remember(extractedColors) {
            val raw = extractedColors.getOrElse(2) { extractedColors.firstOrNull() ?: fallbackBase }
            lerp(raw, Color(0xFF0E0E12), 0.72f)
        }

    val animatedStart by animateColorAsState(startColor, label = "bentoCardStartColor")
    val animatedMid by animateColorAsState(midColor, label = "bentoCardMidColor")
    val animatedEnd by animateColorAsState(endColor, label = "bentoCardEndColor")

    Box(
        modifier =
            modifier.background(
                Brush.linearGradient(
                    colors = listOf(animatedStart, animatedMid, animatedEnd),
                ),
            ),
    )
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun ShortcutsVisualGridQuickPicksSection(
    distinctHeroItems: List<HeroCardItem>,
    mediaMetadata: MediaMetadata?,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    onShuffle: () -> Unit,
    latestVersionName: () -> String,
    onOpenUpdatePrompt: () -> Unit,
    onUpdateBadgePositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    val gridItems = remember(distinctHeroItems) { distinctHeroItems.take(9) }

    CompactHomeSectionContainer(
        title = stringResource(R.string.home_layout_title),
        navController = navController,
        onShuffle = onShuffle,
        latestVersionName = latestVersionName,
        onOpenUpdatePrompt = onOpenUpdatePrompt,
        onUpdateBadgePositioned = onUpdateBadgePositioned,
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState())
                .padding(horizontal = 16.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            HomeShortcutPill(
                iconRes = R.drawable.history,
                label = stringResource(R.string.history),
                onClick = { navController.navigate("history") },
            )
            HomeShortcutPill(
                iconRes = R.drawable.trending_up,
                label = stringResource(R.string.replay),
                onClick = { navController.navigate("stats") },
            )
            HomeShortcutPill(
                iconRes = R.drawable.star,
                label = stringResource(R.string.new_release_albums),
                onClick = { navController.navigate("new_release") },
            )
            HomeShortcutPill(
                iconRes = R.drawable.shuffle,
                label = stringResource(R.string.shuffle),
                onClick = onShuffle,
            )
        }

        Spacer(Modifier.height(14.dp))

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            gridItems.chunked(3).forEach { rowItems ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    rowItems.forEach { item ->
                        val itemActive = isHeroItemActive(item, mediaMetadata)
                        val tileShape = RoundedCornerShape(14.dp)
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .aspectRatio(1f)
                                .clip(tileShape)
                                .background(Color(0xFF1A1A1E))
                                .border(0.75.dp, Color.White.copy(alpha = 0.12f), tileShape)
                                .combinedClickable(
                                    onClick = { handleHeroItemClick(item, itemActive, playerConnection) },
                                    onLongClick = { showHeroItemMenu(item, haptic, menuState, navController) },
                                ),
                        ) {
                            AsyncImage(
                                model = item.thumbnailUrl,
                                contentDescription = item.title,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(
                                        Brush.verticalGradient(
                                            0.45f to Color.Transparent,
                                            1.0f to Color.Black.copy(alpha = 0.85f),
                                        ),
                                    ),
                            )
                            Text(
                                text = item.title,
                                style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                                color = Color.White,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier
                                    .align(Alignment.BottomStart)
                                    .padding(horizontal = 8.dp, vertical = 7.dp),
                            )
                        }
                    }
                    repeat(3 - rowItems.size) {
                        Spacer(Modifier.weight(1f))
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeShortcutPill(
    iconRes: Int,
    label: String,
    onClick: () -> Unit,
) {
    Row(
        modifier = Modifier
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.surfaceContainer)
            .border(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.50f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}

private val SpiderWebSessionSeed: Long = System.currentTimeMillis()

private data class SpiderWebSlot(
    val ring: Int,
    val angleDegrees: Float,
    val base: Offset,
)

private data class SpiderWebNode(
    val item: HeroCardItem,
    val ring: Int,
    val angleDegrees: Float,
    val base: Offset,
)

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpiderWebQuickPicksSection(
    distinctHeroItems: List<HeroCardItem>,
    isRefreshing: Boolean = false,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    onShuffle: () -> Unit,
    latestVersionName: () -> String,
    onOpenUpdatePrompt: () -> Unit,
    onUpdateBadgePositioned: (Offset) -> Unit,
    modifier: Modifier = Modifier,
) {
    var orderedItems by remember(distinctHeroItems) {
        mutableStateOf(distinctHeroItems.take(11))
    }
    var nextPoolCursor by remember(distinctHeroItems) { mutableIntStateOf(11) }
    val scope = rememberCoroutineScope()
    val density = LocalDensity.current

    fun pickReplacementItem(excludeIndex: Int): HeroCardItem? {
        if (distinctHeroItems.size <= 1) return null
        val currentIds = orderedItems.map { it.id }.toSet()
        for (offset in 0 until distinctHeroItems.size) {
            val candidate = distinctHeroItems[(nextPoolCursor + offset) % distinctHeroItems.size]
            if (candidate.id !in currentIds) {
                nextPoolCursor = (nextPoolCursor + offset + 1) % distinctHeroItems.size
                return candidate
            }
        }
        val fallback = distinctHeroItems[nextPoolCursor % distinctHeroItems.size]
        nextPoolCursor = (nextPoolCursor + 1) % distinctHeroItems.size
        return if (fallback.id != orderedItems.getOrNull(excludeIndex)?.id) fallback else null
    }

    // If the currently playing queue song is already in the outer/inner ring,
    // replace that outer/inner slot so it only appears in the center hub.
    LaunchedEffect(mediaMetadata?.id) {
        mediaMetadata?.id ?: return@LaunchedEffect
        val idx = orderedItems.indexOfFirst { isHeroItemActive(it, mediaMetadata) }
        if (idx > 0) {
            val replacement = pickReplacementItem(idx)
            val mutable = orderedItems.toMutableList()
            if (replacement != null) {
                mutable[idx] = replacement
            } else {
                mutable.removeAt(idx)
            }
            orderedItems = mutable
        }
    }

    CompactHomeSectionContainer(
        title = stringResource(R.string.home_layout_title),
        navController = navController,
        onShuffle = onShuffle,
        latestVersionName = latestVersionName,
        onOpenUpdatePrompt = onOpenUpdatePrompt,
        onUpdateBadgePositioned = onUpdateBadgePositioned,
        modifier = modifier,
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxWidth()
                .aspectRatio(0.95f),
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val center = Offset(widthPx / 2f, heightPx * 0.48f)
            val half = minOf(widthPx, heightPx) * 0.48f
            val sigma = half * 0.88f
            val captureRadiusPx = with(density) { 48.dp.toPx() }
            val maxFreePullPx = with(density) { 140.dp.toPx() }

            // Random organic spider-web geometry + slot positions generated once per app launch
            val webLayout = remember(widthPx, heightPx, orderedItems.size) {
                val rng = kotlin.random.Random(SpiderWebSessionSeed)
                val spokeCount = 9
                val spokeBaseAngles = List(spokeCount) { i ->
                    (i * (360f / spokeCount)) + (rng.nextFloat() * 14f - 7f)
                }
                val ringFractions = listOf(0.22f, 0.37f, 0.53f, 0.70f, 0.87f)
                val ringSag = List(ringFractions.size) {
                    List(spokeCount) { 0.92f + rng.nextFloat() * 0.16f }
                }

                val innerCount = (orderedItems.size - 1).coerceIn(0, 4)
                val outerCount = (orderedItems.size - 1 - innerCount).coerceAtLeast(0)
                val innerRotation = rng.nextFloat() * 360f
                val outerRotation = rng.nextFloat() * 360f

                val slots = buildList {
                    add(SpiderWebSlot(ring = 0, angleDegrees = 0f, base = center))
                    for (i in 0 until innerCount) {
                        val angle = innerRotation + i * (360f / innerCount.coerceAtLeast(1)) + (rng.nextFloat() * 22f - 11f)
                        val rad = angle * PI.toFloat() / 180f
                        val r = half * (0.46f + rng.nextFloat() * 0.10f)
                        add(
                            SpiderWebSlot(
                                ring = 1,
                                angleDegrees = angle,
                                base = center + Offset(cos(rad), sin(rad)) * r,
                            ),
                        )
                    }
                    for (i in 0 until outerCount) {
                        val angle = outerRotation + i * (360f / outerCount.coerceAtLeast(1)) + (rng.nextFloat() * 18f - 9f)
                        val rad = angle * PI.toFloat() / 180f
                        val r = half * (0.80f + rng.nextFloat() * 0.10f)
                        add(
                            SpiderWebSlot(
                                ring = 2,
                                angleDegrees = angle,
                                base = center + Offset(cos(rad), sin(rad)) * r,
                            ),
                        )
                    }
                }
                val spokeUnitVecs = spokeBaseAngles.map { deg ->
                    val rad = deg * PI.toFloat() / 180f
                    Offset(cos(rad), sin(rad))
                }
                // Precompute static resting ring points (5 rings x 9 spokes x 6 segments = 270 pts total, zero trig in Canvas)
                val ringBasePoints = ringFractions.mapIndexed { rIdx, fraction ->
                    val sagList = ringSag[rIdx]
                    val stepsPerSpoke = 6
                    buildList {
                        for (s in spokeBaseAngles.indices) {
                            val a0 = spokeBaseAngles[s]
                            val a1 = if (s == spokeBaseAngles.lastIndex) spokeBaseAngles[0] + 360f else spokeBaseAngles[s + 1]
                            val sag = sagList[s]
                            for (step in 0 until stepsPerSpoke) {
                                val t = step / stepsPerSpoke.toFloat()
                                val angle = (a0 + (a1 - a0) * t) * PI.toFloat() / 180f
                                val catenary = 1f - 0.09f * sin(t * PI.toFloat())
                                val radius = half * fraction * sag * catenary
                                add(center + Offset(cos(angle), sin(angle)) * radius)
                            }
                        }
                    }
                }
                Triple(spokeUnitVecs, ringBasePoints, slots)
            }

            val spokeUnitVecs = webLayout.first
            val ringBasePoints = webLayout.second
            val slots = webLayout.third
            val nodes = remember(slots, orderedItems) {
                slots.mapIndexedNotNull { idx, slot ->
                    orderedItems.getOrNull(idx)?.let { item ->
                        SpiderWebNode(item = item, ring = slot.ring, angleDegrees = slot.angleDegrees, base = slot.base)
                    }
                }
            }

            val connectionIndices = remember(slots) {
                buildList {
                    val innerIndices = slots.indices.filter { slots[it].ring == 1 }
                    val outerIndices = slots.indices.filter { slots[it].ring == 2 }
                    innerIndices.indices.forEach { i ->
                        add(innerIndices[i] to innerIndices[(i + 1) % innerIndices.size])
                    }
                    outerIndices.indices.forEach { i ->
                        add(outerIndices[i] to outerIndices[(i + 1) % outerIndices.size])
                    }
                    innerIndices.forEach { iIdx ->
                        outerIndices.forEach { oIdx ->
                            var diff = abs(slots[iIdx].angleDegrees - slots[oIdx].angleDegrees) % 360f
                            if (diff > 180f) diff = 360f - diff
                            if (diff <= 65f) add(iIdx to oIdx)
                        }
                    }
                }
            }

            val lifecycleOwner = androidx.lifecycle.compose.LocalLifecycleOwner.current
            var isWebResumed by remember {
                mutableStateOf(
                    lifecycleOwner.lifecycle.currentState.isAtLeast(androidx.lifecycle.Lifecycle.State.RESUMED),
                )
            }
            DisposableEffect(lifecycleOwner) {
                val observer = androidx.lifecycle.LifecycleEventObserver { _, event ->
                    when (event) {
                        androidx.lifecycle.Lifecycle.Event.ON_RESUME -> isWebResumed = true
                        androidx.lifecycle.Lifecycle.Event.ON_PAUSE -> isWebResumed = false
                        else -> Unit
                    }
                }
                lifecycleOwner.lifecycle.addObserver(observer)
                onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
            }

            val currentBackStackEntry by navController.currentBackStackEntryAsState()
            val isHomeRoute = currentBackStackEntry?.destination?.route == Screens.Home.route
            val isWindowFocused = androidx.compose.ui.platform.LocalWindowInfo.current.isWindowFocused
            val isSpiderActive = isWebResumed && isHomeRoute && isWindowFocused

            var pull by remember { mutableStateOf(Offset.Zero) }
            var grabPoint by remember(widthPx, heightPx) { mutableStateOf(center) }
            var grabbedIndex by remember { mutableIntStateOf(-1) }
            var lastUserInteractionAt by remember { mutableStateOf(0L) }
            var isOverCenterTarget by remember { mutableStateOf(false) }
            var springJob by remember { mutableStateOf<Job?>(null) }

            // Web-weaving spider state:
            // 1. Crawls out & spins a new silk line over 30 seconds, then adds a fresh song there
            // 2. Spends 10 seconds on the newly added song, then jumps back to the center song
            // 3. Holds on the center song for 10 seconds, cuts a random web line that drops with gravity & fades out, then repeats
            var weavingIndex by remember { mutableIntStateOf(-1) }
            var cuttingIndex by remember { mutableIntStateOf(-1) }
            var restingIndex by remember { mutableIntStateOf(0) }
            val weaveProgress = remember { Animatable(0f) }
            val cutDropT = remember { Animatable(0f) }
            val spiderJumpFrom = remember(widthPx, heightPx) { mutableStateOf(center) }
            val spiderJumpTo = remember(widthPx, heightPx) { mutableStateOf(center) }
            val spiderJumpT = remember { Animatable(1f) }
            val spiderAngle = remember { Animatable(0f) }
            val spiderLegPhase = remember { Animatable(0f) }

            // Staggered GPU-accelerated pull-down refresh drop (outer/inner songs only; center stays anchored)
            val refreshDropT = remember { Animatable(0f) }
            LaunchedEffect(isRefreshing) {
                if (isRefreshing) {
                    refreshDropT.animateTo(1f, tween(durationMillis = 750))
                } else if (refreshDropT.value > 0f) {
                    refreshDropT.animateTo(0f, tween(durationMillis = 650))
                }
            }

            LaunchedEffect(slots.size, isSpiderActive) {
                if (!isSpiderActive || slots.size <= 1) return@LaunchedEffect
                val rng = kotlin.random.Random(System.currentTimeMillis())
                var nextWeaveIdx = (1 until slots.size).randomOrNull(rng) ?: 1

                while (true) {
                    // Wait calmly while user is holding/stretching a song
                    while (grabbedIndex >= 0) {
                        kotlinx.coroutines.delay(250L)
                    }

                    val targetIdx = if (nextWeaveIdx in 1 until slots.size && nextWeaveIdx != grabbedIndex) {
                        nextWeaveIdx
                    } else {
                        (1 until slots.size).filter { it != grabbedIndex }.randomOrNull(rng) ?: 1
                    }

                    // 1. Spin a new silk line from center to targetIdx over 30 seconds
                    val targetBase = slots[targetIdx].base
                    val dxOut = targetBase.x - center.x
                    val dyOut = targetBase.y - center.y
                    spiderAngle.animateTo(atan2(dyOut, dxOut) * 180f / PI.toFloat() + 90f, tween(180))

                    weavingIndex = targetIdx
                    weaveProgress.snapTo(0f)
                    val weaveLegJob = launch {
                        spiderLegPhase.animateTo(
                            targetValue = spiderLegPhase.value + 75f,
                            animationSpec = tween(30_000),
                        )
                    }
                    weaveProgress.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 30_000),
                    )
                    weaveLegJob.cancel()

                    // Add fresh recommended song at the completed web line
                    if (grabbedIndex != targetIdx) {
                        pickReplacementItem(targetIdx)?.let { replacement ->
                            val mutable = orderedItems.toMutableList()
                            if (targetIdx in mutable.indices) {
                                mutable[targetIdx] = replacement
                                orderedItems = mutable
                            }
                        }
                    }
                    restingIndex = targetIdx
                    weavingIndex = -1

                    // Spend 10 seconds on the newly added song before jumping back to center
                    val baseOutAngle = atan2(dyOut, dxOut) * 180f / PI.toFloat() + 90f
                    repeat(5) { step ->
                        val idleAngle = baseOutAngle + ((step % 2) * 2 - 1) * 28f + rng.nextFloat() * 18f - 9f
                        spiderAngle.animateTo(idleAngle, tween(500))
                        spiderLegPhase.animateTo(spiderLegPhase.value + 3f, tween(450))
                        kotlinx.coroutines.delay(1050L)
                    }

                    // 2. Jump back to the middle song
                    val dxIn = center.x - targetBase.x
                    val dyIn = center.y - targetBase.y
                    spiderAngle.animateTo(atan2(dyIn, dxIn) * 180f / PI.toFloat() + 90f, tween(160))

                    spiderJumpFrom.value = targetBase
                    spiderJumpTo.value = center
                    restingIndex = 0
                    spiderJumpT.snapTo(0f)
                    val jumpLegJob = launch {
                        spiderLegPhase.animateTo(
                            targetValue = spiderLegPhase.value + 14f,
                            animationSpec = tween(650),
                        )
                    }
                    spiderJumpT.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 650),
                    )
                    jumpLegJob.cancel()

                    // Hold on the middle song for 10 seconds with gentle life-like turns before cutting
                    repeat(5) { step ->
                        val idleAngle = ((step % 2) * 2 - 1) * 28f + rng.nextFloat() * 18f - 9f
                        spiderAngle.animateTo(idleAngle, tween(500))
                        spiderLegPhase.animateTo(spiderLegPhase.value + 3f, tween(450))
                        kotlinx.coroutines.delay(1050L)
                    }

                    // 3. Cut a random web line -> rope-like gravity drop + fade out
                    val cutCandidates = (1 until slots.size).filter { it != targetIdx && it != grabbedIndex }
                    val cutIdx = cutCandidates.randomOrNull(rng) ?: targetIdx
                    cuttingIndex = cutIdx
                    cutDropT.snapTo(0f)
                    cutDropT.animateTo(
                        targetValue = 1f,
                        animationSpec = tween(durationMillis = 1_500),
                    )
                    // Hand off seamlessly to weavingIndex before clearing cuttingIndex so the cut song never pops back
                    weaveProgress.snapTo(0f)
                    weavingIndex = cutIdx
                    cuttingIndex = -1
                    nextWeaveIdx = cutIdx
                    kotlinx.coroutines.delay(800L)
                }
            }

            fun displaced(base: Offset): Offset {
                if (pull == Offset.Zero) return base
                val d = (base - grabPoint).getDistance()
                val influence = exp(-(d * d) / (2f * sigma * sigma))
                return base + pull * influence
            }

            fun nodePosition(node: SpiderWebNode, index: Int): Offset =
                if (index == grabbedIndex && index > 0) {
                    node.base + pull
                } else {
                    displaced(node.base)
                }

            val latestNodes by rememberUpdatedState(nodes)
            val latestOrderedItems by rememberUpdatedState(orderedItems)
            val latestMediaMetadata by rememberUpdatedState(mediaMetadata)

            fun nearestNodeIndex(pos: Offset, maxDistPx: Float): Int {
                var bestIdx = -1
                var bestDist = Float.MAX_VALUE
                latestNodes.forEachIndexed { idx, node ->
                    val d = (nodePosition(node, idx) - pos).getDistance()
                    if (d < bestDist) {
                        bestDist = d
                        bestIdx = idx
                    }
                }
                return if (bestDist <= maxDistPx) bestIdx else -1
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(slots, widthPx, heightPx) {
                        awaitEachGesture {
                            val down = awaitFirstDown(requireUnconsumed = false)
                            springJob?.cancel()
                            down.consume()
                            lastUserInteractionAt = System.currentTimeMillis()

                            grabPoint = down.position
                            val hitIdx = nearestNodeIndex(down.position, 44.dp.toPx())
                            grabbedIndex = hitIdx
                            isOverCenterTarget = false
                            if (hitIdx >= 0) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                            }

                            var dragging = false
                            var upPos = down.position

                            while (true) {
                                val event = awaitPointerEvent()
                                val change = event.changes.firstOrNull { it.id == down.id } ?: break
                                upPos = change.position
                                if (!change.pressed) {
                                    change.consume()
                                    lastUserInteractionAt = System.currentTimeMillis()
                                    break
                                }
                                val total = change.position - down.position
                                if (!dragging && total.getDistance() > viewConfiguration.touchSlop) {
                                    dragging = true
                                }
                                if (dragging) {
                                    change.consume()
                                    lastUserInteractionAt = System.currentTimeMillis()
                                    val dist = total.getDistance()
                                    pull = if (dist > maxFreePullPx && dist > 0f) {
                                        total / dist * maxFreePullPx
                                    } else {
                                        total
                                    }
                                    if (hitIdx > 0 && hitIdx < latestNodes.size) {
                                        val movedNodePos = latestNodes[hitIdx].base + pull
                                        val nowOverCenter = (movedNodePos - center).getDistance() <= captureRadiusPx
                                        if (nowOverCenter && !isOverCenterTarget) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        isOverCenterTarget = nowOverCenter
                                    }
                                }
                            }

                            if (!dragging) {
                                val tappedIdx = nearestNodeIndex(upPos, 46.dp.toPx())
                                if (tappedIdx == 0 && latestNodes.isNotEmpty()) {
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                    if (latestMediaMetadata != null) {
                                        playerConnection.player.togglePlayPause()
                                    } else {
                                        val centerItem = latestNodes[0].item
                                        handleHeroItemClick(centerItem, false, playerConnection)
                                    }
                                }
                            } else if (hitIdx > 0 && isOverCenterTarget && hitIdx < latestOrderedItems.size) {
                                // Dropped an outer/inner song into the center hub:
                                // 1. Dismiss old center song
                                // 2. Move dragged song to center & start playing
                                // 3. Fill the vacated outer/inner slot with a new recommended song
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                val chosenItem = latestOrderedItems[hitIdx]
                                val replacement = pickReplacementItem(hitIdx)
                                val mutable = latestOrderedItems.toMutableList()
                                mutable[0] = chosenItem
                                if (replacement != null) {
                                    mutable[hitIdx] = replacement
                                } else {
                                    mutable.removeAt(hitIdx)
                                }
                                orderedItems = mutable
                                handleHeroItemClick(chosenItem, isItemActive = false, playerConnection = playerConnection)
                            }

                            isOverCenterTarget = false
                            springJob = scope.launch {
                                Animatable(pull, Offset.VectorConverter).animateTo(
                                    targetValue = Offset.Zero,
                                    animationSpec = spring(
                                        dampingRatio = 0.44f,
                                        stiffness = Spring.StiffnessMediumLow,
                                    ),
                                ) {
                                    pull = value
                                }
                                grabbedIndex = -1
                            }
                        }
                    },
            ) {
                val isDarkWebTheme = MaterialTheme.colorScheme.background.luminance() < 0.5f
                val webInk = if (isDarkWebTheme) Color.White else Color.Black
                val nodeBgColor = MaterialTheme.colorScheme.surfaceContainer

                Canvas(modifier = Modifier.fillMaxSize()) {
                    val isPulled = pull != Offset.Zero
                    fun strandPath(from: Offset, to: Offset, segments: Int = 12): Path =
                        Path().apply {
                            val start = displaced(from)
                            moveTo(start.x, start.y)
                            for (i in 1..segments) {
                                val t = i / segments.toFloat()
                                val p = displaced(from + (to - from) * t)
                                lineTo(p.x, p.y)
                            }
                        }

                    // Soft ambient glow behind center hub
                    val displacedCenter = displaced(center)
                    drawCircle(
                        brush = Brush.radialGradient(
                            colors = listOf(
                                webInk.copy(alpha = if (isOverCenterTarget) 0.20f else 0.08f),
                                Color.Transparent,
                            ),
                            center = displacedCenter,
                            radius = half,
                        ),
                        radius = half,
                        center = displacedCenter,
                    )

                    // Precomputed organic concentric spider-web silk rings
                    ringBasePoints.forEachIndexed { rIdx, basePts ->
                        val path = Path().apply {
                            basePts.forEachIndexed { i, basePt ->
                                val pt = if (isPulled) displaced(basePt) else basePt
                                if (i == 0) moveTo(pt.x, pt.y) else lineTo(pt.x, pt.y)
                            }
                            close()
                        }
                        drawPath(
                            path = path,
                            color = webInk.copy(alpha = if (rIdx % 2 == 0) 0.20f else 0.12f),
                            style = Stroke(width = 0.9.dp.toPx(), cap = StrokeCap.Round),
                        )
                    }

                    // Radial anchor spokes of the spider web
                    val spokeLen = half * 0.94f
                    val spokeStroke = 0.9.dp.toPx()
                    val spokeColor = webInk.copy(alpha = 0.14f)
                    spokeUnitVecs.forEach { vec ->
                        val outerEnd = center + vec * spokeLen
                        if (isPulled) {
                            drawPath(
                                path = strandPath(center, outerEnd, segments = 12),
                                color = spokeColor,
                                style = Stroke(width = spokeStroke, cap = StrokeCap.Round),
                            )
                        } else {
                            drawLine(spokeColor, center, outerEnd, strokeWidth = spokeStroke, cap = StrokeCap.Round)
                        }
                    }

                    // Cross-strands between neighboring song nodes
                    connectionIndices.forEach { (aIdx, bIdx) ->
                        val highlighted = aIdx == grabbedIndex || bIdx == grabbedIndex || aIdx == 0 || bIdx == 0
                        val color = webInk.copy(alpha = if (highlighted) 0.34f else 0.14f)
                        val width = (if (highlighted) 1.2f else 0.8f).dp.toPx()
                        val aBase = nodes[aIdx].base
                        val bBase = nodes[bIdx].base
                        if (isPulled) {
                            drawPath(
                                path = strandPath(aBase, bBase, segments = 10),
                                color = color,
                                style = Stroke(width = width, cap = StrokeCap.Round),
                            )
                        } else {
                            drawLine(color, aBase, bBase, strokeWidth = width, cap = StrokeCap.Round)
                        }
                    }

                    // Direct silk threads from center hub to every song node
                    val rDrop = refreshDropT.value
                    nodes.forEachIndexed { idx, node ->
                        if (idx == 0) return@forEachIndexed
                        val stagger = ((idx - 1) * 0.055f).coerceAtMost(0.55f)
                        val nodeRefreshT = if (rDrop > 0f) ((rDrop - stagger) / 0.45f).coerceIn(0f, 1f) else 0f
                        val refreshFade = 1f - nodeRefreshT
                        if (refreshFade <= 0.01f) return@forEachIndexed

                        val isGrabbed = idx == grabbedIndex
                        val start = displacedCenter
                        val refreshDropY = with(density) { 120.dp.toPx() } * nodeRefreshT * nodeRefreshT
                        val end = nodePosition(node, idx) + Offset(0f, refreshDropY)
                        when (idx) {
                            weavingIndex -> {
                                val tip = start + (end - start) * weaveProgress.value
                                drawLine(
                                    color = webInk.copy(alpha = 0.24f * refreshFade),
                                    start = start,
                                    end = tip,
                                    strokeWidth = 1.dp.toPx(),
                                    cap = StrokeCap.Round,
                                )
                            }
                            cuttingIndex -> {
                                val t = cutDropT.value
                                val dropPx = with(density) { 125.dp.toPx() }
                                val swayPx = with(density) { 26.dp.toPx() }
                                val detachedStart = start + Offset(
                                    x = sin(t * PI.toFloat() * 2.2f) * swayPx * t,
                                    y = dropPx * t * t,
                                )
                                val fallenEnd = end + Offset(
                                    x = -sin(t * PI.toFloat() * 1.5f) * swayPx * 0.4f * t,
                                    y = dropPx * 0.75f * t * t,
                                )
                                // Single cubic Bezier curve for realistic bending/whipping rope physics at minimal GPU cost
                                val ctrl1 = detachedStart + (fallenEnd - detachedStart) * 0.33f + Offset(
                                    x = sin(t * PI.toFloat() * 3.0f) * swayPx,
                                    y = dropPx * 0.22f * t,
                                )
                                val ctrl2 = detachedStart + (fallenEnd - detachedStart) * 0.68f + Offset(
                                    x = -cos(t * PI.toFloat() * 2.4f) * swayPx * 0.85f,
                                    y = dropPx * 0.30f * t,
                                )
                                val ropePath = Path().apply {
                                    moveTo(detachedStart.x, detachedStart.y)
                                    cubicTo(ctrl1.x, ctrl1.y, ctrl2.x, ctrl2.y, fallenEnd.x, fallenEnd.y)
                                }
                                val alpha = (1f - t).coerceIn(0f, 1f) * 0.24f * refreshFade
                                drawPath(
                                    path = ropePath,
                                    color = webInk.copy(alpha = alpha),
                                    style = Stroke(width = 1.dp.toPx(), cap = StrokeCap.Round),
                                )
                            }
                            else -> {
                                val path = Path().apply {
                                    moveTo(start.x, start.y)
                                    val mid = (start + end) * 0.5f
                                    val sagOffset = if (isGrabbed) Offset.Zero else Offset(0f, 4.dp.toPx())
                                    quadraticTo(mid.x + sagOffset.x, mid.y + sagOffset.y, end.x, end.y)
                                }
                                drawPath(
                                    path = path,
                                    color = webInk.copy(alpha = (if (isGrabbed) 0.78f else 0.24f) * refreshFade),
                                    style = Stroke(
                                        width = if (isGrabbed) 1.6.dp.toPx() else 1.dp.toPx(),
                                        cap = StrokeCap.Round,
                                    ),
                                )
                            }
                        }
                    }

                    // (Capture ring removed: clean center song art with pop-out + haptic)
                }

                // Song nodes directly on the background
                val maxRefreshDropPx = with(density) { 120.dp.toPx() }
                val maxCutDropPx = with(density) { 95.dp.toPx() }
                nodes.forEachIndexed { idx, node ->
                    if (idx == weavingIndex) return@forEachIndexed
                    val pos = nodePosition(node, idx)
                    val nodeSize = when (node.ring) {
                        0 -> 82.dp
                        1 -> 54.dp
                        else -> 46.dp
                    }
                    val cutT = if (idx == cuttingIndex) cutDropT.value else 0f
                    val nodeSizePx = with(density) { nodeSize.toPx() }
                    val isCenter = node.ring == 0
                    val centerTitle = if (isCenter && mediaMetadata != null) mediaMetadata.title else node.item.title
                    val centerThumb = if (isCenter && mediaMetadata != null) mediaMetadata.thumbnailUrl else node.item.thumbnailUrl
                    val isGrabbed = idx == grabbedIndex

                    val centerPopScale by animateFloatAsState(
                        targetValue = if (isCenter && isOverCenterTarget) 1.14f else 1f,
                        animationSpec = spring(
                            dampingRatio = Spring.DampingRatioMediumBouncy,
                            stiffness = Spring.StiffnessMedium,
                        ),
                        label = "spiderCenterPopScale",
                    )

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (pos.x - nodeSizePx / 2f).roundToInt(),
                                    y = (pos.y - nodeSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(nodeSize)
                            .graphicsLayer {
                                if (isCenter) {
                                    scaleX = centerPopScale
                                    scaleY = centerPopScale
                                    alpha = 1f
                                } else {
                                    val rDrop = refreshDropT.value
                                    val stagger = ((idx - 1) * 0.055f).coerceAtMost(0.55f)
                                    val localT = if (rDrop > 0f) ((rDrop - stagger) / 0.45f).coerceIn(0f, 1f) else 0f
                                    translationY = maxRefreshDropPx * localT * localT + maxCutDropPx * cutT * cutT
                                    alpha = (1f - localT) * (1f - cutT)
                                    val pop = (1f - 0.15f * localT) * (1f - 0.55f * cutT)
                                    scaleX = pop
                                    scaleY = pop
                                }
                            },
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .clip(CircleShape)
                                .background(nodeBgColor)
                                .border(
                                    width = if (isGrabbed || (isCenter && isOverCenterTarget)) 2.dp else 1.dp,
                                    color = webInk.copy(
                                        alpha = when {
                                            isGrabbed || (isCenter && isOverCenterTarget) -> 0.95f
                                            else -> 0.36f
                                        },
                                    ),
                                    shape = CircleShape,
                                ),
                        ) {
                            AsyncImage(
                                model = centerThumb,
                                contentDescription = centerTitle,
                                contentScale = ContentScale.Crop,
                                modifier = Modifier.fillMaxSize(),
                            )
                        }

                        Text(
                            text = centerTitle,
                            color = webInk.copy(alpha = if (isCenter) 0.95f else 0.78f),
                            fontSize = if (isCenter) 10.sp else 9.sp,
                            fontWeight = if (isCenter) FontWeight.SemiBold else FontWeight.Normal,
                            textAlign = TextAlign.Center,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .offset(y = 16.dp)
                                .width(84.dp),
                        )
                    }
                }

                // Cute small red jumping spider drawn ABOVE the song nodes
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val jumpT = spiderJumpT.value
                    val isJumping = jumpT < 1f
                    val displacedCenterTop = displaced(center)
                    val spiderDrawPos = when {
                        weavingIndex in nodes.indices -> {
                            val endPt = nodePosition(nodes[weavingIndex], weavingIndex)
                            displacedCenterTop + (endPt - displacedCenterTop) * weaveProgress.value
                        }
                        isJumping -> {
                            val arcHeight = with(density) { 36.dp.toPx() } * sin(jumpT * PI.toFloat())
                            val lerpPt = spiderJumpFrom.value + (spiderJumpTo.value - spiderJumpFrom.value) * jumpT
                            displaced(lerpPt) + Offset(0f, -arcHeight)
                        }
                        else -> if (restingIndex in nodes.indices) {
                            nodePosition(nodes[restingIndex], restingIndex)
                        } else {
                            displaced(center)
                        }
                    }
                    val hopScale = if (isJumping) 1f + 0.30f * sin(jumpT * PI.toFloat()) else 1f
                    drawCuteRedSpider(
                        center = spiderDrawPos,
                        angleDegrees = spiderAngle.value,
                        legPhase = spiderLegPhase.value,
                        bodyRadiusPx = with(density) { 5.5.dp.toPx() } * hopScale,
                    )
                }
            }
        }
    }
}

private fun DrawScope.drawCuteRedSpider(
    center: Offset,
    angleDegrees: Float,
    legPhase: Float,
    bodyRadiusPx: Float,
) {
    val rad = angleDegrees * PI.toFloat() / 180f
    val cosA = cos(rad)
    val sinA = sin(rad)

    fun rot(localX: Float, localY: Float): Offset =
        Offset(
            x = center.x + localX * cosA - localY * sinA,
            y = center.y + localX * sinA + localY * cosA,
        )

    val redMain = Color(0xFFE53935)
    val redDark = Color(0xFFB71C1C)
    val outline = Color(0xFF1A0808)
    val legStroke = bodyRadiusPx * 0.42f

    // 8 short stubby cute jumping-spider legs (4 left, 4 right)
    val legYOffsets = floatArrayOf(-0.42f, -0.05f, 0.30f, 0.65f)
    for (side in intArrayOf(-1, 1)) {
        legYOffsets.forEachIndexed { idx, yOff ->
            val wiggle = sin(legPhase + idx * 1.5f + (if (side > 0) 0f else 1.6f)) * bodyRadiusPx * 0.16f
            val root = rot(side * bodyRadiusPx * 0.68f, yOff * bodyRadiusPx)
            val tip = rot(
                side * bodyRadiusPx * (1.42f - idx * 0.06f),
                (yOff + 0.18f) * bodyRadiusPx + wiggle,
            )
            drawLine(outline, root, tip, strokeWidth = legStroke + 1.5f, cap = StrokeCap.Round)
            drawLine(redDark, root, tip, strokeWidth = legStroke, cap = StrokeCap.Round)
        }
    }

    // Round abdomen (top/back) with black ladybug-like spots
    val abdomenCenter = rot(0f, -bodyRadiusPx * 0.48f)
    drawCircle(redDark, radius = bodyRadiusPx * 0.92f, center = abdomenCenter)
    drawCircle(outline, radius = bodyRadiusPx * 0.92f, center = abdomenCenter, style = Stroke(width = 1.4f))

    // Black dots on abdomen
    listOf(
        Offset(-0.34f, -0.62f) to 0.18f,
        Offset(0.32f, -0.58f) to 0.18f,
        Offset(0.0f, -0.82f) to 0.14f,
        Offset(-0.20f, -0.28f) to 0.13f,
        Offset(0.24f, -0.26f) to 0.13f,
    ).forEach { (pos, rScale) ->
        drawCircle(
            color = outline,
            radius = bodyRadiusPx * rScale,
            center = rot(pos.x * bodyRadiusPx, pos.y * bodyRadiusPx),
        )
    }

    // Cute front head (cephalothorax)
    val headCenter = rot(0f, bodyRadiusPx * 0.36f)
    drawCircle(redMain, radius = bodyRadiusPx * 0.78f, center = headCenter)
    drawCircle(outline, radius = bodyRadiusPx * 0.78f, center = headCenter, style = Stroke(width = 1.4f))

    // Cute big shiny black eyes + small outer eyes
    for (side in intArrayOf(-1, 1)) {
        val mainEye = rot(side * bodyRadiusPx * 0.28f, bodyRadiusPx * 0.48f)
        drawCircle(Color.Black, radius = bodyRadiusPx * 0.22f, center = mainEye)
        drawCircle(
            Color.White.copy(alpha = 0.92f),
            radius = bodyRadiusPx * 0.07f,
            center = rot(side * bodyRadiusPx * 0.24f, bodyRadiusPx * 0.43f),
        )

        val sideEye = rot(side * bodyRadiusPx * 0.56f, bodyRadiusPx * 0.30f)
        drawCircle(Color.Black, radius = bodyRadiusPx * 0.11f, center = sideEye)
    }

    // Tiny cute front fangs/pedipalps
    for (side in intArrayOf(-1, 1)) {
        val pCenter = rot(side * bodyRadiusPx * 0.14f, bodyRadiusPx * 0.86f)
        drawCircle(redDark, radius = bodyRadiusPx * 0.18f, center = pCenter)
        drawCircle(outline, radius = bodyRadiusPx * 0.18f, center = pCenter, style = Stroke(width = 1.1f))
    }
}

private const val SpeedDialGridRows = 3
private const val SpeedDialGridColumns = 3
private const val SpeedDialItemsPerPage = SpeedDialGridRows * SpeedDialGridColumns

@OptIn(ExperimentalFoundationApi::class, ExperimentalMaterial3ExpressiveApi::class)
@Composable
fun SpeedDialSection(
    speedDialItems: List<LocalItem>,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    val context = LocalContext.current

    data class SpeedDialTile(
        val key: String,
        val localItem: LocalItem?,
        val ytItem: YTItem?,
    )

    val distinctSpeedDial =
        remember(speedDialItems) {
            speedDialItems
                .distinctBy {
                    when (it) {
                        is Song -> "song_${it.id}"
                        is Album -> "album_${it.id}"
                        is Artist -> "artist_${it.id}"
                        is Playlist -> "playlist_${it.id}"
                    }
                }.take(24)
        }
    val speedDialSongs = remember(distinctSpeedDial) { distinctSpeedDial.filterIsInstance<Song>() }
    val speedDialSongIndexById =
        remember(speedDialSongs) {
            speedDialSongs.mapIndexed { index, song -> song.id to index }.toMap()
        }
    val spacing = 10.dp

    val tiles =
        remember(distinctSpeedDial) {
            buildList {
                distinctSpeedDial.forEach { localItem ->
                    val key =
                        when (localItem) {
                            is Song -> "song_${localItem.id}"
                            is Album -> "album_${localItem.id}"
                            is Artist -> "artist_${localItem.id}"
                            is Playlist -> "playlist_${localItem.id}"
                        }
                    val ytItem =
                        when (localItem) {
                            is Song -> {
                                SongItem(
                                    id = localItem.id,
                                    title = localItem.title,
                                    artists =
                                        localItem.artists.map {
                                            moe.rgsekai.sekaitune.innertube.models
                                                .Artist(name = it.name, id = it.id)
                                        },
                                    thumbnail = localItem.song.thumbnailUrl.orEmpty(),
                                    explicit = localItem.song.explicit,
                                )
                            }

                            is Album -> {
                                AlbumItem(
                                    browseId = localItem.id,
                                    playlistId = localItem.album.playlistId.orEmpty(),
                                    title = localItem.title,
                                    artists =
                                        localItem.artists.map {
                                            moe.rgsekai.sekaitune.innertube.models
                                                .Artist(name = it.name, id = it.id)
                                        },
                                    year = localItem.album.year,
                                    thumbnail = localItem.album.thumbnailUrl.orEmpty(),
                                )
                            }

                            is Artist -> {
                                ArtistItem(
                                    id = localItem.id,
                                    title = localItem.title,
                                    thumbnail = localItem.artist.thumbnailUrl,
                                    channelId = localItem.artist.channelId,
                                    playEndpoint = null,
                                    shuffleEndpoint = null,
                                    radioEndpoint = null,
                                )
                            }

                            is Playlist -> {
                                PlaylistItem(
                                    id = localItem.id,
                                    title = localItem.title,
                                    author = null,
                                    songCountText = localItem.songCount.toString(),
                                    thumbnail = localItem.thumbnails.firstOrNull(),
                                    playEndpoint = null,
                                    shuffleEndpoint = null,
                                    radioEndpoint = null,
                                    isEditable = localItem.playlist.isEditable,
                                )
                            }
                        }
                    add(SpeedDialTile(key = key, localItem = localItem, ytItem = ytItem))
                }
                add(SpeedDialTile(key = "random", localItem = null, ytItem = null))
            }
        }
    val tilePages =
        remember(tiles) {
            tiles.chunked(SpeedDialItemsPerPage)
        }
    val visibleGridRows =
        remember(tilePages) {
            if (tilePages.size == 1) {
                ((tilePages.first().size + SpeedDialGridColumns - 1) / SpeedDialGridColumns)
                    .coerceIn(1, SpeedDialGridRows)
            } else {
                SpeedDialGridRows
            }
        }
    val pagerState =
        rememberPagerState(
            pageCount = { tilePages.size },
        )

    fun playSpeedDialQueue(startIndex: Int) {
        if (speedDialSongs.isEmpty()) return
        playerConnection.playQueue(
            ListQueue(
                title = context.getString(R.string.speed_dial),
                items = speedDialSongs.map { it.toMediaItem() },
                startIndex = startIndex,
            ),
        )
    }

    val selectedDotIndex by
        remember(pagerState, tilePages) {
            derivedStateOf {
                (pagerState.currentPage + pagerState.currentPageOffsetFraction)
                    .roundToInt()
                    .coerceIn(0, (tilePages.size - 1).coerceAtLeast(0))
            }
        }
    val motionScheme = MaterialTheme.motionScheme

    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 1.dp,
        modifier =
            modifier
                .padding(horizontal = 12.dp)
                .fillMaxWidth(),
    ) {
        Column(modifier = Modifier.padding(vertical = 12.dp)) {
            BoxWithConstraints(
                modifier =
                    Modifier
                        .padding(horizontal = 12.dp)
                        .fillMaxWidth(),
            ) {
                val tileSize = (maxWidth - spacing * (SpeedDialGridColumns - 1)) / SpeedDialGridColumns
                val gridHeight = (tileSize * visibleGridRows) + (spacing * (visibleGridRows - 1))

                HorizontalPager(
                    state = pagerState,
                    pageSize = PageSize.Fill,
                    pageSpacing = spacing,
                    key = { page -> tilePages[page].firstOrNull()?.key ?: "speed_dial_page_$page" },
                    verticalAlignment = Alignment.Top,
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .height(gridHeight),
                ) { page ->
                    Column(
                        verticalArrangement = Arrangement.spacedBy(spacing),
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        tilePages[page]
                            .chunked(SpeedDialGridColumns)
                            .forEach { rowTiles ->
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(spacing),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    rowTiles.forEach { tile ->
                                        val localItem = tile.localItem
                                        val ytItem = tile.ytItem
                                        if (localItem == null || ytItem == null) {
                                            SpeedDialRandomTile(
                                                onClick = {
                                                    if (speedDialSongs.isNotEmpty()) {
                                                        playSpeedDialQueue(Random.nextInt(speedDialSongs.size))
                                                    }
                                                },
                                                modifier = Modifier.size(tileSize),
                                            )
                                        } else {
                                            val isActive =
                                                when (localItem) {
                                                    is Song -> localItem.id == mediaMetadata?.id
                                                    is Album -> localItem.id == mediaMetadata?.album?.id
                                                    is Artist -> false
                                                    is Playlist -> false
                                                }
                                            val songIndex =
                                                if (localItem is Song) speedDialSongIndexById[localItem.id] ?: 0 else 0

                                            Box(
                                                modifier =
                                                    Modifier
                                                        .size(tileSize)
                                                        .clip(MaterialTheme.shapes.large)
                                                        .focusable()
                                                        .combinedClickable(
                                                            onClick = {
                                                                when (localItem) {
                                                                    is Song -> {
                                                                        if (isActive) {
                                                                            playerConnection.player.togglePlayPause()
                                                                        } else {
                                                                            playSpeedDialQueue(songIndex)
                                                                        }
                                                                    }

                                                                    is Album -> {
                                                                        navController.navigate("album/${localItem.id}")
                                                                    }

                                                                    is Artist -> {
                                                                        navController.navigate("artist/${localItem.id}")
                                                                    }

                                                                    is Playlist -> {
                                                                        navController.navigate("local_playlist/${localItem.id}")
                                                                    }
                                                                }
                                                            },
                                                            onLongClick = {
                                                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                                                menuState.show {
                                                                    when (localItem) {
                                                                        is Song -> {
                                                                            SongMenu(
                                                                                originalSong = localItem,
                                                                                navController = navController,
                                                                                onDismiss = menuState::dismiss,
                                                                            )
                                                                        }

                                                                        is Album -> {
                                                                            AlbumMenu(
                                                                                originalAlbum = localItem,
                                                                                navController = navController,
                                                                                onDismiss = menuState::dismiss,
                                                                            )
                                                                        }

                                                                        is Artist -> {
                                                                            ArtistMenu(
                                                                                originalArtist = localItem,
                                                                                coroutineScope = scope,
                                                                                onDismiss = menuState::dismiss,
                                                                            )
                                                                        }

                                                                        is Playlist -> {
                                                                            PlaylistMenu(
                                                                                playlist = localItem,
                                                                                coroutineScope = scope,
                                                                                onDismiss = menuState::dismiss,
                                                                            )
                                                                        }
                                                                    }
                                                                }
                                                            },
                                                        ),
                                            ) {
                                                SpeedDialGridItem(
                                                    item = ytItem,
                                                    isPinned = true,
                                                    isActive = isActive,
                                                    isPlaying = isPlaying,
                                                )
                                            }
                                        }
                                    }
                                    repeat(SpeedDialGridColumns - rowTiles.size) {
                                        Spacer(modifier = Modifier.size(tileSize))
                                    }
                                }
                            }
                    }
                }
            }

            if (tilePages.size > 1) {
                Spacer(modifier = Modifier.height(12.dp))
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.align(Alignment.CenterHorizontally),
                ) {
                    repeat(tilePages.size) { index ->
                        val isSelected = index == selectedDotIndex
                        val dotColor by animateColorAsState(
                            targetValue =
                                if (isSelected) {
                                    MaterialTheme.colorScheme.primary
                                } else {
                                    MaterialTheme.colorScheme.surfaceContainerHighest
                                },
                            animationSpec = motionScheme.defaultEffectsSpec(),
                            label = "speedDialDotColor",
                        )
                        val dotWidth by animateDpAsState(
                            targetValue = if (isSelected) 22.dp else 8.dp,
                            animationSpec = motionScheme.defaultSpatialSpec(),
                            label = "speedDialDotWidth",
                        )
                        Surface(
                            color = dotColor,
                            shape = MaterialTheme.shapes.extraLarge,
                            modifier =
                                Modifier
                                    .width(dotWidth)
                                    .height(8.dp),
                        ) {}
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpeedDialRandomTile(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        contentColor = MaterialTheme.colorScheme.onSurfaceVariant,
        shape = MaterialTheme.shapes.large,
        tonalElevation = 2.dp,
        modifier =
            modifier
                .aspectRatio(1f)
                .combinedClickable(onClick = onClick),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                repeat(3) {
                    Surface(
                        color = MaterialTheme.colorScheme.primary,
                        shape = CircleShape,
                        modifier = Modifier.size(18.dp),
                    ) {}
                }
            }
        }
    }
}

/**
 * Keep Listening section - horizontal grid of local items
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun KeepListeningSection(
    keepListening: List<LocalItem>,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    val rows = if (keepListening.size > 6) 2 else 1
    val gridHeight =
        (
            GridThumbnailHeight +
                with(LocalDensity.current) {
                    MaterialTheme.typography.bodyLarge.lineHeight
                        .toDp() * 2 +
                        MaterialTheme.typography.bodyMedium.lineHeight
                            .toDp() * 2
                }
        ) * rows

    LazyHorizontalGrid(
        state = rememberLazyGridState(),
        rows = GridCells.Fixed(rows),
        modifier =
            modifier
                .fillMaxWidth()
                .height(gridHeight),
    ) {
        items(
            items = keepListening,
            key = { item ->
                when (item) {
                    is Song -> "song_${item.id}"
                    is Album -> "album_${item.id}"
                    is Artist -> "artist_${item.id}"
                    is Playlist -> "playlist_${item.id}"
                }
            },
            contentType = { item -> item::class },
        ) { item ->
            LocalGridItem(
                item = item,
                mediaMetadata = mediaMetadata,
                isPlaying = isPlaying,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                scope = scope,
            )
        }
    }
}

/**
 * Forgotten Favorites section - horizontal grid of songs
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun ForgottenFavoritesSection(
    forgottenFavorites: List<Song>,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    horizontalLazyGridItemWidth: Dp,
    lazyGridState: LazyGridState,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    modifier: Modifier = Modifier,
) {
    val rows = min(4, forgottenFavorites.size)
    val distinctForgottenFavorites = remember(forgottenFavorites) { forgottenFavorites.distinctBy { it.id } }

    LazyHorizontalGrid(
        state = lazyGridState,
        rows = GridCells.Fixed(rows),
        flingBehavior = rememberSnapFlingBehavior(lazyGridState),
        contentPadding =
            WindowInsets.systemBars
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues(),
        modifier =
            modifier
                .fillMaxWidth()
                .height(ListItemHeight * rows),
    ) {
        items(
            items = distinctForgottenFavorites,
            key = { it.id },
            contentType = { "forgotten_favorite_song" },
        ) { song ->
            val songInteractionSource = remember { MutableInteractionSource() }
            SongListItem(
                song = song,
                showInLibraryIcon = true,
                isActive = song.id == mediaMetadata?.id,
                isPlaying = isPlaying,
                isSwipeable = false,
                trailingContent = {
                    IconButton(
                        onClick = {
                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            menuState.show {
                                SongMenu(
                                    originalSong = song,
                                    navController = navController,
                                    onDismiss = menuState::dismiss,
                                )
                            }
                        },
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.more_vert),
                            contentDescription = null,
                        )
                    }
                },
                modifier =
                    Modifier
                        .width(horizontalLazyGridItemWidth)
                        .pressScale(songInteractionSource, targetScale = 0.97f)
                        .focusable()
                        .combinedClickable(
                            interactionSource = songInteractionSource,
                            indication = ripple(bounded = true),
                            onClick = {
                                if (song.id == mediaMetadata?.id) {
                                    playerConnection.player.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(
                                        if (song.song.isLocal) {
                                            ListQueue(items = listOf(song.toMediaItem()))
                                        } else {
                                            YouTubeQueue.radio(song.toMediaMetadata())
                                        },
                                    )
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    SongMenu(
                                        originalSong = song,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                        ),
            )
        }
    }
}

/**
 * Account Playlists section - horizontal row of YouTube playlists
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun AccountPlaylistsSection(
    accountPlaylists: List<PlaylistItem>,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    val distinctPlaylists = remember(accountPlaylists) { accountPlaylists.distinctBy { it.id } }
    val prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    val rowState = rememberLazyListState(prefetchStrategy = prefetchStrategy)

    LazyRow(
        state = rowState,
        contentPadding =
            WindowInsets.systemBars
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues(),
        modifier = modifier,
    ) {
        items(
            items = distinctPlaylists,
            key = { it.id },
            contentType = { "account_playlist" },
        ) { item ->
            YouTubeGridItemWrapper(
                item = item,
                mediaMetadata = mediaMetadata,
                isPlaying = isPlaying,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                scope = scope,
            )
        }
    }
}

/**
 * Similar Recommendations section
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun SimilarRecommendationsSection(
    recommendation: SimilarRecommendation,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    val prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    val rowState = rememberLazyListState(prefetchStrategy = prefetchStrategy)

    LazyRow(
        state = rowState,
        contentPadding =
            WindowInsets.systemBars
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues(),
        modifier = modifier,
    ) {
        items(
            items = recommendation.items,
            key = { it.id },
            contentType = { item -> item::class },
        ) { item ->
            YouTubeGridItemWrapper(
                item = item,
                mediaMetadata = mediaMetadata,
                isPlaying = isPlaying,
                navController = navController,
                playerConnection = playerConnection,
                menuState = menuState,
                haptic = haptic,
                scope = scope,
            )
        }
    }
}

/**
 * HomePage Section - a single section from YouTube home page
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun HomePageSectionContent(
    section: HomePage.Section,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
    revealSeen: RevealSeenState = rememberRevealSeenState(),
) {
    val prefetchStrategy = remember { LazyListPrefetchStrategy(nestedPrefetchItemCount = 4) }
    val rowState = rememberLazyListState(prefetchStrategy = prefetchStrategy)

    LazyRow(
        state = rowState,
        contentPadding =
            WindowInsets.systemBars
                .only(WindowInsetsSides.Horizontal)
                .asPaddingValues(),
        modifier = modifier,
    ) {
        itemsIndexed(
            items = section.items,
            key = { _, item -> item.id },
            contentType = { _, item -> item::class },
        ) { index, item ->
            Box(
                modifier = Modifier.revealOnAppear(
                    key = "row_${section.title}_${item.id}",
                    seenState = revealSeen,
                    delayMillis = kotlin.math.min(index, 4) * 60,
                ),
            ) {
                YouTubeGridItemWrapper(
                    item = item,
                    mediaMetadata = mediaMetadata,
                    isPlaying = isPlaying,
                    navController = navController,
                    playerConnection = playerConnection,
                    menuState = menuState,
                    haptic = haptic,
                    scope = scope,
                )
            }
        }
    }
}

// ============== Helper Composables ==============

/**
 * Wrapper for YouTube grid items with click handling
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun YouTubeGridItemWrapper(
    item: YTItem,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    val interactionSource = remember { MutableInteractionSource() }
    YouTubeGridItem(
        item = item,
        isActive = item.id in listOf(mediaMetadata?.album?.id, mediaMetadata?.id),
        isPlaying = isPlaying,
        coroutineScope = scope,
        thumbnailRatio = 1f,
        modifier =
            modifier
                .pressScale(interactionSource, targetScale = 0.97f)
                .focusable()
                .combinedClickable(
                    interactionSource = interactionSource,
                    indication = ripple(bounded = true),
                    onClick = {
                        when (item) {
                            is SongItem -> {
                                playerConnection.playQueue(
                                    YouTubeQueue(
                                        item.endpoint ?: WatchEndpoint(videoId = item.id),
                                        item.toMediaMetadata(),
                                    ),
                                )
                            }

                            is AlbumItem -> {
                                navController.navigate("album/${item.id}")
                            }

                            is ArtistItem -> {
                                navController.navigate("artist/${item.id}")
                            }

                            is PlaylistItem -> {
                                navController.navigate("online_playlist/${item.id}")
                            }
                        }
                    },
                    onLongClick = {
                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                        menuState.show {
                            when (item) {
                                is SongItem -> {
                                    YouTubeSongMenu(
                                        song = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }

                                is AlbumItem -> {
                                    YouTubeAlbumMenu(
                                        albumItem = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }

                                is ArtistItem -> {
                                    YouTubeArtistMenu(
                                        artist = item,
                                        onDismiss = menuState::dismiss,
                                    )
                                }

                                is PlaylistItem -> {
                                    YouTubePlaylistMenu(
                                        playlist = item,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            }
                        }
                    },
                ),
    )
}

/**
 * Local item grid item for songs, albums, artists
 */
@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun LocalGridItem(
    item: LocalItem,
    mediaMetadata: MediaMetadata?,
    isPlaying: Boolean,
    navController: NavController,
    playerConnection: PlayerConnection,
    menuState: MenuState,
    haptic: HapticFeedback,
    scope: CoroutineScope,
    modifier: Modifier = Modifier,
) {
    when (item) {
        is Song -> {
            SongGridItem(
                song = item,
                modifier =
                    modifier
                        .fillMaxWidth()
                        .focusable()
                        .combinedClickable(
                            onClick = {
                                if (item.id == mediaMetadata?.id) {
                                    playerConnection.player.togglePlayPause()
                                } else {
                                    playerConnection.playQueue(YouTubeQueue.radio(item.toMediaMetadata()))
                                }
                            },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    SongMenu(
                                        originalSong = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                        ),
                isActive = item.id == mediaMetadata?.id,
                isPlaying = isPlaying,
            )
        }

        is Album -> {
            AlbumGridItem(
                album = item,
                isActive = item.id == mediaMetadata?.album?.id,
                isPlaying = isPlaying,
                coroutineScope = scope,
                modifier =
                    modifier
                        .fillMaxWidth()
                        .focusable()
                        .combinedClickable(
                            onClick = { navController.navigate("album/${item.id}") },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    AlbumMenu(
                                        originalAlbum = item,
                                        navController = navController,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                        ),
            )
        }

        is Artist -> {
            ArtistGridItem(
                artist = item,
                modifier =
                    modifier
                        .fillMaxWidth()
                        .focusable()
                        .combinedClickable(
                            onClick = { navController.navigate("artist/${item.id}") },
                            onLongClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                menuState.show {
                                    ArtistMenu(
                                        originalArtist = item,
                                        coroutineScope = scope,
                                        onDismiss = menuState::dismiss,
                                    )
                                }
                            },
                        ),
            )
        }

        is Playlist -> { /* Not displayed */ }
    }
}

/**
 * Account playlist navigation title with image
 */
@Composable
fun AccountPlaylistsTitle(
    accountName: String,
    accountImageUrl: String?,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    HomeSectionHeader(
        label = stringResource(R.string.your_youtube_playlists),
        title = accountName.ifBlank { stringResource(R.string.account) },
        thumbnail = {
            if (accountImageUrl != null) {
                val context = LocalContext.current
                val avatarSizePx =
                    with(LocalDensity.current) {
                        ListThumbnailSize.roundToPx().coerceAtLeast(1)
                    }
                val imageRequest =
                    remember(accountImageUrl, avatarSizePx) {
                        ImageRequest
                            .Builder(context)
                            .data(accountImageUrl)
                            .size(Size(avatarSizePx, avatarSizePx))
                            .diskCachePolicy(CachePolicy.ENABLED)
                            .diskCacheKey(accountImageUrl)
                            .crossfade(true)
                            .build()
                    }
                AsyncImage(
                    model = imageRequest,
                    placeholder = painterResource(id = R.drawable.person),
                    error = painterResource(id = R.drawable.person),
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier =
                        Modifier
                            .size(ListThumbnailSize)
                            .clip(CircleShape),
                )
            } else {
                Icon(
                    painter = painterResource(id = R.drawable.person),
                    contentDescription = null,
                    modifier = Modifier.size(ListThumbnailSize),
                )
            }
        },
        onClick = onClick,
        modifier = modifier,
    )
}

/**
 * Similar recommendations navigation title
 */
@Composable
fun SimilarRecommendationsTitle(
    recommendation: SimilarRecommendation,
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    HomeSectionHeader(
        label = stringResource(R.string.similar_to),
        title = recommendation.title.title,
        thumbnail =
            recommendation.title.thumbnailUrl?.let { thumbnailUrl ->
                {
                    val shape =
                        if (recommendation.title is Artist) {
                            CircleShape
                        } else {
                            RoundedCornerShape(ThumbnailCornerRadius)
                        }
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(ListThumbnailSize)
                                .clip(shape),
                    )
                }
            },
        onClick = {
            when (recommendation.title) {
                is Song -> {
                    navController.navigate("album/${recommendation.title.album!!.id}")
                }

                is Album -> {
                    navController.navigate("album/${recommendation.title.id}")
                }

                is Artist -> {
                    navController.navigate("artist/${recommendation.title.id}")
                }

                is Playlist -> {}
            }
        },
        modifier = modifier,
    )
}

/**
 * HomePage section navigation title
 */
@Composable
fun HomePageSectionTitle(
    section: HomePage.Section,
    navController: NavController,
    modifier: Modifier = Modifier,
) {
    HomeSectionHeader(
        title = section.title,
        label = section.label,
        thumbnail =
            section.thumbnail?.let { thumbnailUrl ->
                {
                    val shape =
                        if (section.endpoint?.isArtistEndpoint == true) {
                            CircleShape
                        } else {
                            RoundedCornerShape(ThumbnailCornerRadius)
                        }
                    AsyncImage(
                        model = thumbnailUrl,
                        contentDescription = null,
                        modifier =
                            Modifier
                                .size(ListThumbnailSize)
                                .clip(shape),
                    )
                }
            },
        onClick =
            section.endpoint?.browseId?.let { browseId ->
                {
                    if (browseId == "FEmusic_moods_and_genres") {
                        navController.navigate(Screens.MoodAndGenres.route)
                    } else {
                        navController.navigate("browse/$browseId")
                    }
                }
            },
        modifier = modifier,
    )
}


