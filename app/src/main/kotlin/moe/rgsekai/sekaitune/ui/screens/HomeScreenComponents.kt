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
import androidx.compose.foundation.gestures.detectDragGestures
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
import androidx.compose.ui.draw.blur
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size as GeometrySize
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInWindow
import androidx.compose.ui.graphics.BlendMode
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.clipRect
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.platform.LocalConfiguration
import android.os.Build
import kotlinx.coroutines.delay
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import coil3.imageLoader
import coil3.request.CachePolicy
import coil3.request.ImageRequest
import coil3.request.crossfade
import coil3.size.Size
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
import kotlin.math.roundToInt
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
private fun heroScrimBlack(gradient: Float): Color =
    Color.Black.copy(alpha = 1f - (1f - HeroDim) * (1f - gradient))

@Composable
private fun HeroScrims(modifier: Modifier = Modifier) {
    Box(
        modifier =
            modifier
                .fillMaxSize()
                .drawWithCache {
                    val bottomStart = 0.68f
                    val bottomEnd = 0.99f
                    val scrim =
                        Brush.verticalGradient(
                            0f to Color.Transparent,
                            bottomStart to Color.Transparent,
                            bottomStart + 0.457f * (bottomEnd - bottomStart) to heroScrimBlack(0.50f),
                            bottomEnd to heroScrimBlack(1f),
                            1f to heroScrimBlack(1f),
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
                                            0.5f to Color.Black.copy(alpha = 0.35f),
                                            1f to Color.Black.copy(alpha = 0.85f),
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
                                    color = Color.White,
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
                                        color = Color.White.copy(alpha = 0.70f),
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
    var isMenuExpanded by rememberSaveable { mutableStateOf(false) }
    val pillShape = RoundedCornerShape(24.dp)
    val pillRimColor = Color.White.copy(alpha = 0.18f)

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
                                            surfaceTintColor = Color.Black,
                                        ),
                                        shape = CircleShape,
                                        applyEdgeEffects = true,
                                    )
                                    .border(BorderStroke(1.dp, pillRimColor), CircleShape)
                            } else {
                                Modifier
                                    .background(Color.Black.copy(alpha = 0.45f), CircleShape)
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
                                        surfaceTintColor = Color.Black,
                                    ),
                                    shape = pillShape,
                                    applyEdgeEffects = true,
                                )
                                .border(BorderStroke(1.dp, pillRimColor), pillShape)
                        } else {
                            Modifier
                                .background(Color.Black.copy(alpha = 0.45f), pillShape)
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
                    tint = Color.White,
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
                                tint = Color.White,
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
                            tint = Color.White,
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
                    color = Color.White,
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
                        Row(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(tileShape)
                                .background(Color(0xFF1A1A1E))
                                .border(1.dp, Color.White.copy(alpha = 0.10f), tileShape)
                                .combinedClickable(
                                    onClick = { handleHeroItemClick(item, itemActive, playerConnection) },
                                    onLongClick = { showHeroItemMenu(item, haptic, menuState, navController) },
                                )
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
                                        color = Color.White.copy(alpha = 0.65f),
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
            .background(Color(0xFF1C1C20))
            .border(1.dp, Color.White.copy(alpha = 0.14f), CircleShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 14.dp, vertical = 9.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(7.dp),
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(16.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.Medium),
            color = Color.White,
            maxLines = 1,
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun SpiderWebQuickPicksSection(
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
    val webItems = remember(distinctHeroItems) { distinctHeroItems.take(9) }
    if (webItems.isEmpty()) return

    val scope = rememberCoroutineScope()
    val pullOffset = remember { Animatable(Offset.Zero, Offset.VectorConverter) }
    var pulledNodeIndex by remember { mutableIntStateOf(-1) }
    var focusedNodeIndex by remember { mutableIntStateOf(0) }
    val density = LocalDensity.current

    val activeIndex = remember(webItems, mediaMetadata) {
        webItems.indexOfFirst { isHeroItemActive(it, mediaMetadata) }.takeIf { it >= 0 }
    }
    val displayItem = webItems.getOrElse(
        if (pulledNodeIndex in webItems.indices) pulledNodeIndex else (activeIndex ?: focusedNodeIndex.coerceIn(webItems.indices)),
    ) { webItems.first() }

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
                .padding(horizontal = 16.dp)
                .height(344.dp)
                .clip(RoundedCornerShape(24.dp))
                .background(
                    Brush.radialGradient(
                        colors = listOf(
                            Color(0xFF1A1D28),
                            Color(0xFF0B0C10),
                        ),
                    ),
                )
                .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(24.dp)),
        ) {
            val widthPx = with(density) { maxWidth.toPx() }
            val heightPx = with(density) { maxHeight.toPx() }
            val center = Offset(widthPx / 2f, (heightPx - with(density) { 42.dp.toPx() }) / 2f)
            val innerRadiusPx = with(density) { 78.dp.toPx() }
            val outerRadiusPx = with(density) { 134.dp.toPx() }

            // Compute resting positions for up to 9 nodes: 0=hub, 1..4=inner ring, 5..8=outer ring
            val basePositions = remember(widthPx, heightPx, webItems.size) {
                webItems.indices.map { idx ->
                    when {
                        idx == 0 -> center
                        idx <= 4 -> {
                            val angle = ((idx - 1) * 90.0 - 45.0) * kotlin.math.PI / 180.0
                            Offset(
                                x = center.x + (innerRadiusPx * kotlin.math.cos(angle)).toFloat(),
                                y = center.y + (innerRadiusPx * kotlin.math.sin(angle)).toFloat(),
                            )
                        }
                        else -> {
                            val angle = ((idx - 5) * 90.0) * kotlin.math.PI / 180.0
                            Offset(
                                x = center.x + (outerRadiusPx * kotlin.math.cos(angle)).toFloat(),
                                y = center.y + (outerRadiusPx * kotlin.math.sin(angle)).toFloat(),
                            )
                        }
                    }
                }
            }

            // Compute live elastic positions when a strand/node is pulled
            val currentPull = pullOffset.value
            val livePositions = basePositions.mapIndexed { idx, base ->
                if (pulledNodeIndex < 0) {
                    base
                } else {
                    val influence = when {
                        idx == pulledNodeIndex -> 1f
                        idx == 0 || pulledNodeIndex == 0 -> 0.42f
                        kotlin.math.abs(idx - pulledNodeIndex) == 1 -> 0.36f
                        else -> 0.18f
                    }
                    base + currentPull * influence
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(basePositions) {
                        detectDragGestures(
                            onDragStart = { startOffset ->
                                val nearest = basePositions.indices.minByOrNull { idx ->
                                    val p = basePositions[idx]
                                    kotlin.math.hypot((p.x - startOffset.x).toDouble(), (p.y - startOffset.y).toDouble())
                                } ?: 0
                                pulledNodeIndex = nearest
                                focusedNodeIndex = nearest
                                scope.launch { pullOffset.snapTo(Offset.Zero) }
                            },
                            onDrag = { change, dragAmount ->
                                change.consume()
                                val maxStretch = with(density) { 88.dp.toPx() }
                                val next = pullOffset.value + dragAmount
                                val dist = kotlin.math.hypot(next.x.toDouble(), next.y.toDouble()).toFloat()
                                val clamped = if (dist > maxStretch && dist > 0f) {
                                    next * (maxStretch / dist)
                                } else {
                                    next
                                }
                                scope.launch { pullOffset.snapTo(clamped) }
                            },
                            onDragEnd = {
                                scope.launch {
                                    pullOffset.animateTo(
                                        targetValue = Offset.Zero,
                                        animationSpec = spring(
                                            dampingRatio = 0.52f,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                    pulledNodeIndex = -1
                                }
                            },
                            onDragCancel = {
                                scope.launch {
                                    pullOffset.animateTo(
                                        targetValue = Offset.Zero,
                                        animationSpec = spring(
                                            dampingRatio = 0.55f,
                                            stiffness = Spring.StiffnessMediumLow,
                                        ),
                                    )
                                    pulledNodeIndex = -1
                                }
                            },
                        )
                    },
            ) {
                val primaryColor = MaterialTheme.colorScheme.primary
                // Spider silk web canvas
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val silkColor = Color.White.copy(alpha = 0.16f)
                    val activeSilkColor = primaryColor.copy(alpha = 0.55f)
                    val strokePx = with(density) { 1.25.dp.toPx() }

                    // Radial silk threads from center hub to every outer/inner node
                    for (i in 1 until livePositions.size) {
                        val isHighlighted = pulledNodeIndex == i || pulledNodeIndex == 0 || activeIndex == i
                        drawLine(
                            color = if (isHighlighted) activeSilkColor else silkColor,
                            start = livePositions[0],
                            end = livePositions[i],
                            strokeWidth = if (isHighlighted) strokePx * 1.6f else strokePx,
                        )
                    }

                    // Inner ring silk connections (1..4)
                    val innerCount = (livePositions.size - 1).coerceAtMost(4)
                    if (innerCount >= 2) {
                        for (i in 1..innerCount) {
                            val next = if (i == innerCount) 1 else i + 1
                            drawLine(
                                color = silkColor,
                                start = livePositions[i],
                                end = livePositions[next],
                                strokeWidth = strokePx,
                            )
                        }
                    }

                    // Outer ring silk connections (5..8) + cross-strands to inner ring
                    if (livePositions.size > 5) {
                        for (i in 5 until livePositions.size) {
                            val next = if (i == livePositions.lastIndex) 5 else i + 1
                            drawLine(
                                color = silkColor,
                                start = livePositions[i],
                                end = livePositions[next],
                                strokeWidth = strokePx,
                            )
                            val innerAnchor = ((i - 5) % innerCount) + 1
                            drawLine(
                                color = silkColor.copy(alpha = 0.12f),
                                start = livePositions[i],
                                end = livePositions[innerAnchor],
                                strokeWidth = strokePx,
                            )
                        }
                    }
                }

                // Song nodes placed on the web intersections
                webItems.forEachIndexed { idx, item ->
                    val pos = livePositions[idx]
                    val nodeSize = when {
                        idx == 0 -> 68.dp
                        idx <= 4 -> 48.dp
                        else -> 42.dp
                    }
                    val nodeSizePx = with(density) { nodeSize.toPx() }
                    val isItemActive = isHeroItemActive(item, mediaMetadata)
                    val isPulled = pulledNodeIndex == idx

                    Box(
                        modifier = Modifier
                            .offset {
                                IntOffset(
                                    x = (pos.x - nodeSizePx / 2f).roundToInt(),
                                    y = (pos.y - nodeSizePx / 2f).roundToInt(),
                                )
                            }
                            .size(nodeSize)
                            .clip(CircleShape)
                            .background(Color(0xFF1F222D))
                            .border(
                                width = if (isItemActive || isPulled) 2.2.dp else 1.2.dp,
                                color = when {
                                    isItemActive -> MaterialTheme.colorScheme.primary
                                    isPulled -> Color.White
                                    else -> Color.White.copy(alpha = 0.28f)
                                },
                                shape = CircleShape,
                            )
                            .combinedClickable(
                                onClick = {
                                    focusedNodeIndex = idx
                                    handleHeroItemClick(item, isItemActive, playerConnection)
                                },
                                onLongClick = {
                                    showHeroItemMenu(item, haptic, menuState, navController)
                                },
                            ),
                    ) {
                        AsyncImage(
                            model = item.thumbnailUrl,
                            contentDescription = item.title,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize(),
                        )
                        if (isItemActive && isPlaying) {
                            Box(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .background(Color.Black.copy(alpha = 0.32f)),
                                contentAlignment = Alignment.Center,
                            ) {
                                Icon(
                                    painter = painterResource(R.drawable.equalizer),
                                    contentDescription = null,
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp),
                                )
                            }
                        }
                    }
                }

                // Bottom info bar inside web
                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .background(Color.Black.copy(alpha = 0.55f))
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    Text(
                        text = if (displayItem.artistNames.isNotEmpty()) {
                            "${displayItem.title} · ${displayItem.artistNames}"
                        } else {
                            displayItem.title
                        },
                        style = MaterialTheme.typography.labelMedium.copy(fontWeight = FontWeight.SemiBold),
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f),
                    )
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = stringResource(R.string.home_spider_web_hint),
                        style = MaterialTheme.typography.labelSmall,
                        color = Color.White.copy(alpha = 0.55f),
                        maxLines = 1,
                    )
                }
            }
        }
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


