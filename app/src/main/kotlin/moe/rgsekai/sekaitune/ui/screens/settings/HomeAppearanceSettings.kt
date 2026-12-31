/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.settings

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.DarkModeKey
import moe.rgsekai.sekaitune.constants.HomeLayoutStyle
import moe.rgsekai.sekaitune.constants.HomeLayoutStyleKey
import moe.rgsekai.sekaitune.constants.PureBlackKey
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.PreferenceGroup
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun HomeAppearanceSettings(navController: NavController) {
    val (homeLayoutStyle, onHomeLayoutStyleChange) = rememberEnumPreference(
        key = HomeLayoutStyleKey,
        defaultValue = HomeLayoutStyle.HERO_CARD,
    )
    val (darkMode) = rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val (pureBlackPref) = rememberPreference(PureBlackKey, defaultValue = false)
    val isDark = darkMode == DarkMode.ON || (darkMode == DarkMode.AUTO && isSystemInDarkTheme())
    val pureBlack = pureBlackPref && isDark

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.home_layout_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                    ) {
                        Icon(
                            painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .padding(top = innerPadding.calculateTopPadding())
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.home_layout_preview),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )

            HomeLayoutLivePreview(
                style = homeLayoutStyle,
                pureBlack = pureBlack,
            )

            val options = remember {
                listOf(
                    Triple(
                        HomeLayoutStyle.HERO_CARD,
                        R.string.home_layout_hero_card,
                        R.string.home_layout_hero_card_desc,
                    ),
                    Triple(
                        HomeLayoutStyle.LIST_GRID,
                        R.string.home_layout_list_grid,
                        R.string.home_layout_list_grid_desc,
                    ),
                    Triple(
                        HomeLayoutStyle.BENTO_GRID,
                        R.string.home_layout_bento_grid,
                        R.string.home_layout_bento_grid_desc,
                    ),
                    Triple(
                        HomeLayoutStyle.SHORTCUTS_GRID,
                        R.string.home_layout_shortcuts_grid,
                        R.string.home_layout_shortcuts_grid_desc,
                    ),
                    Triple(
                        HomeLayoutStyle.SPIDER_WEB,
                        R.string.home_layout_spider_web,
                        R.string.home_layout_spider_web_desc,
                    ),
                )
            }

            PreferenceGroup(title = stringResource(R.string.home_layout_style_section)) {
                options.forEach { (style, titleRes, descRes) ->
                    item {
                        HomeLayoutOptionRow(
                            title = stringResource(titleRes),
                            description = stringResource(descRes),
                            selected = homeLayoutStyle == style,
                            onClick = { onHomeLayoutStyleChange(style) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun HomeLayoutOptionRow(
    title: String,
    description: String,
    selected: Boolean,
    onClick: () -> Unit,
) {
    val containerColor by animateColorAsState(
        targetValue = if (selected) {
            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.24f)
        } else {
            Color.Transparent
        },
        animationSpec = tween(180),
        label = "homeLayoutOptionBg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = description,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
        Spacer(Modifier.width(12.dp))
        Box(
            modifier = Modifier
                .size(22.dp)
                .clip(CircleShape)
                .border(
                    width = if (selected) 6.dp else 1.75.dp,
                    color = if (selected) {
                        MaterialTheme.colorScheme.primary
                    } else {
                        MaterialTheme.colorScheme.outline
                    },
                    shape = CircleShape,
                ),
        )
    }
}

@Composable
private fun HomeLayoutLivePreview(
    style: HomeLayoutStyle,
    pureBlack: Boolean,
) {
    val previewShape = RoundedCornerShape(24.dp)
    val bgTop = MaterialTheme.colorScheme.surfaceContainerHighest
    val bgBottom = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .clip(previewShape)
            .background(Brush.verticalGradient(0f to bgTop, 1f to bgBottom))
            .border(
                width = 1.dp,
                color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                shape = previewShape,
            ),
    ) {
        AnimatedContent(
            targetState = style,
            transitionSpec = { fadeIn(tween(200)) togetherWith fadeOut(tween(150)) },
            label = "homeLayoutLivePreview",
        ) { target ->
            when (target) {
                HomeLayoutStyle.HERO_CARD -> PreviewHeroCard()
                HomeLayoutStyle.LIST_GRID -> PreviewListGrid()
                HomeLayoutStyle.BENTO_GRID -> PreviewBentoGrid()
                HomeLayoutStyle.SHORTCUTS_GRID -> PreviewShortcutsGrid()
                HomeLayoutStyle.SPIDER_WEB -> PreviewSpiderWeb()
            }
        }
    }
}

@Composable
private fun PreviewHeroCard() {
    val primary = MaterialTheme.colorScheme.primary
    val tertiary = MaterialTheme.colorScheme.tertiary
    Column(modifier = Modifier.fillMaxSize()) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(148.dp)
                .background(
                    Brush.linearGradient(
                        listOf(
                            primary.copy(alpha = 0.45f),
                            tertiary.copy(alpha = 0.35f),
                            Color.Black.copy(alpha = 0.85f),
                        ),
                    ),
                )
                .padding(14.dp),
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .size(22.dp)
                    .clip(CircleShape)
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, Color.White.copy(alpha = 0.2f), CircleShape),
            )
            Column(modifier = Modifier.align(Alignment.BottomStart)) {
                Box(
                    modifier = Modifier
                        .width(130.dp)
                        .height(14.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.9f)),
                )
                Spacer(Modifier.height(5.dp))
                Box(
                    modifier = Modifier
                        .width(78.dp)
                        .height(9.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.55f)),
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        PreviewBottomShelfRow()
    }
}

@Composable
private fun PreviewListGrid() {
    val accent = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PreviewTopHeaderRow(label = "Quick picks")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            repeat(2) { col ->
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(7.dp),
                ) {
                    repeat(4) { row ->
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(26.dp)
                                    .clip(RoundedCornerShape(6.dp))
                                    .background(accent.copy(alpha = if ((col + row) % 2 == 0) 0.45f else 0.26f)),
                            )
                            Column(verticalArrangement = Arrangement.spacedBy(3.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.78f)
                                        .height(7.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(onSurface.copy(alpha = 0.72f)),
                                )
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(0.48f)
                                        .height(5.dp)
                                        .clip(RoundedCornerShape(3.dp))
                                        .background(onSurface.copy(alpha = 0.35f)),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewBentoGrid() {
    val primary = MaterialTheme.colorScheme.primary
    val secondary = MaterialTheme.colorScheme.secondary
    val tertiary = MaterialTheme.colorScheme.tertiary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        PreviewTopHeaderRow(label = "Home")
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(124.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight()
                    .clip(RoundedCornerShape(16.dp))
                    .background(
                        Brush.verticalGradient(
                            listOf(primary.copy(alpha = 0.48f), Color.Black.copy(alpha = 0.65f)),
                        ),
                    )
                    .padding(10.dp),
            ) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .clip(RoundedCornerShape(6.dp))
                        .background(Color.White.copy(alpha = 0.2f))
                        .padding(horizontal = 6.dp, vertical = 2.dp),
                ) {
                    Text("TOP PICK", fontSize = 8.sp, fontWeight = FontWeight.Bold, color = Color.White)
                }
                Box(
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .width(76.dp)
                        .height(10.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .background(Color.White.copy(alpha = 0.85f)),
                )
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxHeight(),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                listOf(secondary, tertiary).forEach { tint ->
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(14.dp))
                            .background(onSurface.copy(alpha = 0.08f))
                            .padding(8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(34.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(tint.copy(alpha = 0.42f)),
                        )
                        Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                            Box(
                                modifier = Modifier
                                    .width(58.dp)
                                    .height(7.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(onSurface.copy(alpha = 0.72f)),
                            )
                            Box(
                                modifier = Modifier
                                    .width(38.dp)
                                    .height(5.dp)
                                    .clip(RoundedCornerShape(3.dp))
                                    .background(onSurface.copy(alpha = 0.35f)),
                            )
                        }
                    }
                }
            }
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(34.dp)
                .clip(RoundedCornerShape(12.dp))
                .background(onSurface.copy(alpha = 0.08f))
                .padding(horizontal = 8.dp),
            contentAlignment = Alignment.CenterStart,
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(20.dp)
                        .clip(RoundedCornerShape(6.dp))
                        .background(primary.copy(alpha = 0.35f)),
                )
                Box(
                    modifier = Modifier
                        .width(90.dp)
                        .height(6.dp)
                        .clip(RoundedCornerShape(3.dp))
                        .background(onSurface.copy(alpha = 0.65f)),
                )
            }
        }
    }
}

@Composable
private fun PreviewShortcutsGrid() {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PreviewTopHeaderRow(label = "Home")
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            listOf("History", "Replay", "New", "Shuffle").forEach { chip ->
                Box(
                    modifier = Modifier
                        .clip(CircleShape)
                        .background(onSurface.copy(alpha = 0.1f))
                        .border(0.75.dp, onSurface.copy(alpha = 0.14f), CircleShape)
                        .padding(horizontal = 9.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = chip,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Medium,
                        color = onSurface.copy(alpha = 0.85f),
                    )
                }
            }
        }
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            repeat(3) { col ->
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    repeat(2) { row ->
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(primary.copy(alpha = if ((col + row) % 2 == 0) 0.4f else 0.22f)),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun PreviewSpiderWeb() {
    val primary = MaterialTheme.colorScheme.primary
    val onSurface = MaterialTheme.colorScheme.onSurface
    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        PreviewTopHeaderRow(label = "Home")
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .clip(RoundedCornerShape(16.dp))
                .background(Color(0xFF0E1015))
                .border(0.75.dp, onSurface.copy(alpha = 0.12f), RoundedCornerShape(16.dp)),
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val cx = size.width / 2f
                val cy = size.height / 2f
                val rInner = size.minDimension * 0.28f
                val rOuter = size.minDimension * 0.44f
                val strandColor = Color.White.copy(alpha = 0.22f)
                drawCircle(strandColor, radius = rInner, center = androidx.compose.ui.geometry.Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
                drawCircle(strandColor, radius = rOuter, center = androidx.compose.ui.geometry.Offset(cx, cy), style = androidx.compose.ui.graphics.drawscope.Stroke(1.2f))
                for (i in 0 until 6) {
                    val angle = (i * 60.0) * kotlin.math.PI / 180.0
                    val ex = cx + (rOuter * kotlin.math.cos(angle)).toFloat()
                    val ey = cy + (rOuter * kotlin.math.sin(angle)).toFloat()
                    drawLine(strandColor, androidx.compose.ui.geometry.Offset(cx, cy), androidx.compose.ui.geometry.Offset(ex, ey), strokeWidth = 1.2f)
                    drawCircle(primary.copy(alpha = 0.7f), radius = 10f, center = androidx.compose.ui.geometry.Offset(ex, ey))
                }
                drawCircle(primary, radius = 15f, center = androidx.compose.ui.geometry.Offset(cx, cy))
            }
        }
    }
}

@Composable
private fun PreviewTopHeaderRow(label: String) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(
            text = label,
            fontSize = 13.sp,
            fontWeight = FontWeight.Bold,
            color = onSurface,
        )
        Box(
            modifier = Modifier
                .size(18.dp)
                .clip(CircleShape)
                .background(onSurface.copy(alpha = 0.14f)),
        )
    }
}

@Composable
private fun PreviewBottomShelfRow(horizontalPadding: androidx.compose.ui.unit.Dp = 14.dp) {
    val onSurface = MaterialTheme.colorScheme.onSurface
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = horizontalPadding),
        horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
        repeat(4) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(10.dp))
                    .background(onSurface.copy(alpha = 0.1f)),
            )
        }
    }
}
