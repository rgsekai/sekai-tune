/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AppWrapperPreset
import moe.rgsekai.sekaitune.constants.AppWrapperPresetKey
import moe.rgsekai.sekaitune.constants.DarkModeKey
import moe.rgsekai.sekaitune.constants.PureBlackKey
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.PreferenceGroup
import moe.rgsekai.sekaitune.ui.theme.wrapper.AppWrapperRegistry
import moe.rgsekai.sekaitune.ui.theme.wrapper.AppWrapperSkinSpec
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WrappersSettings(navController: NavController) {
    val (selectedWrapper, onWrapperChange) = rememberEnumPreference(
        key = AppWrapperPresetKey,
        defaultValue = AppWrapperPreset.MODERN,
    )
    val (darkMode) = rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val (pureBlackPref) = rememberPreference(PureBlackKey, defaultValue = false)
    val isDark = darkMode == DarkMode.ON || (darkMode == DarkMode.AUTO && isSystemInDarkTheme())
    val pureBlack = pureBlackPref && isDark

    val activeSpec = AppWrapperRegistry.specFor(selectedWrapper)

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.wrappers_title)) },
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
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                )
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Text(
                text = stringResource(R.string.wrappers_preview),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )

            WrapperLivePreview(
                spec = activeSpec,
                pureBlack = pureBlack,
            )

            PreferenceGroup(title = stringResource(R.string.wrappers_style_section)) {
                AppWrapperRegistry.all.forEach { spec ->
                    item {
                        WrapperOptionRow(
                            spec = spec,
                            selected = selectedWrapper == spec.preset,
                            onClick = { onWrapperChange(spec.preset) },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrapperLivePreview(
    spec: AppWrapperSkinSpec,
    pureBlack: Boolean,
) {
    val tokens = spec.tokens
    val surfaces = tokens.surfaces
    val icons = tokens.icons
    val navbar = tokens.navbar

    val accent = icons.accentOverride ?: MaterialTheme.colorScheme.primary
    val previewShape = RoundedCornerShape(surfaces.cardCornerRadius)
    val bgTop = MaterialTheme.colorScheme.surfaceContainerHighest
    val bgBottom = if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface
    val cardBg = if (pureBlack) Color(0xFF141418) else MaterialTheme.colorScheme.surfaceContainerLow
    val borderColor = MaterialTheme.colorScheme.outlineVariant.copy(alpha = surfaces.borderAlpha.coerceIn(0.15f, 1f))

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(228.dp)
            .clip(previewShape)
            .background(Brush.verticalGradient(0f to bgTop, 1f to bgBottom))
            .border(
                width = surfaces.borderWidth,
                color = borderColor,
                shape = previewShape,
            )
            .padding(14.dp),
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            verticalArrangement = Arrangement.SpaceBetween,
        ) {
            // Mini app header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(RoundedCornerShape(icons.containerCornerRadius))
                            .background(
                                if (icons.useBadgeContainer) accent.copy(alpha = icons.containerAlpha)
                                else Color.Transparent,
                            ),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.music_note),
                            contentDescription = null,
                            tint = accent,
                            modifier = Modifier.size(16.dp),
                        )
                    }
                    Text(
                        text = stringResource(spec.titleRes),
                        style = MaterialTheme.typography.titleSmall.copy(
                            fontFamily = tokens.typography.fontFamilyOverride
                                ?: MaterialTheme.typography.titleSmall.fontFamily,
                            letterSpacing = tokens.typography.headingLetterSpacing,
                        ),
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                    )
                }

                // Chip preview
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(surfaces.pillCornerRadius))
                        .background(accent.copy(alpha = 0.14f))
                        .border(
                            width = surfaces.borderWidth,
                            color = accent.copy(alpha = 0.35f),
                            shape = RoundedCornerShape(surfaces.pillCornerRadius),
                        )
                        .padding(horizontal = 10.dp, vertical = 4.dp),
                ) {
                    Text(
                        text = if (tokens.typography.uppercaseLabels) "ACTIVE" else "Active",
                        fontSize = 10.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = accent,
                    )
                }
            }

            // Sample card + tiles
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                // Sample primary tile with optional hard shadow offset for future skins
                Box(modifier = Modifier.weight(1.3f)) {
                    if (surfaces.hardShadowOffset > 0.dp) {
                        Box(
                            modifier = Modifier
                                .matchParentSize()
                                .offset(x = surfaces.hardShadowOffset, y = surfaces.hardShadowOffset)
                                .clip(RoundedCornerShape(surfaces.tileCornerRadius))
                                .background(MaterialTheme.colorScheme.onSurface),
                        )
                    }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(surfaces.tileCornerRadius))
                            .background(cardBg)
                            .border(
                                width = surfaces.borderWidth,
                                color = borderColor,
                                shape = RoundedCornerShape(surfaces.tileCornerRadius),
                            )
                            .padding(10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(38.dp)
                                .clip(RoundedCornerShape(icons.containerCornerRadius))
                                .background(
                                    Brush.linearGradient(
                                        listOf(accent.copy(alpha = 0.85f), accent.copy(alpha = 0.35f)),
                                    ),
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.favorite),
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(18.dp),
                            )
                        }
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = "Liked Songs",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Text(
                                text = "1,069 tracks",
                                fontSize = 10.sp,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                    }
                }

                // Secondary quick tile
                Box(
                    modifier = Modifier
                        .weight(0.7f)
                        .height(58.dp)
                        .clip(RoundedCornerShape(surfaces.tileCornerRadius))
                        .background(cardBg)
                        .border(
                            width = surfaces.borderWidth,
                            color = borderColor,
                            shape = RoundedCornerShape(surfaces.tileCornerRadius),
                        )
                        .padding(10.dp),
                    contentAlignment = Alignment.CenterStart,
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .clip(RoundedCornerShape(icons.containerCornerRadius))
                                .background(accent.copy(alpha = icons.containerAlpha)),
                            contentAlignment = Alignment.Center,
                        ) {
                            Icon(
                                painter = painterResource(R.drawable.play),
                                contentDescription = null,
                                tint = accent,
                                modifier = Modifier.size(13.dp),
                            )
                        }
                        Text(
                            text = "Mix",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }
            }

            // Mini bottom navbar preview
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(navbar.cornerRadius))
                    .background(cardBg.copy(alpha = 0.92f))
                    .border(
                        width = navbar.borderWidth,
                        color = borderColor,
                        shape = RoundedCornerShape(navbar.cornerRadius),
                    )
                    .padding(horizontal = 12.dp, vertical = 7.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                listOf(
                    R.drawable.home_outlined to true,
                    R.drawable.library_music to false,
                    R.drawable.search to false,
                ).forEach { (iconRes, active) ->
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(navbar.indicatorCornerRadius))
                            .background(if (active) accent.copy(alpha = 0.16f) else Color.Transparent)
                            .padding(horizontal = 12.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Icon(
                            painter = painterResource(iconRes),
                            contentDescription = null,
                            tint = if (active) accent else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(15.dp),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun WrapperOptionRow(
    spec: AppWrapperSkinSpec,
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
        label = "wrapperOptionBg",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .background(containerColor)
            .clickable(onClick = onClick)
            .padding(horizontal = 18.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        // Swatch preview
        Row(
            horizontalArrangement = Arrangement.spacedBy((-6).dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            spec.previewSwatches.take(3).forEach { swatch ->
                Box(
                    modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(swatch)
                        .border(1.dp, MaterialTheme.colorScheme.surface, CircleShape),
                )
            }
        }
        Spacer(Modifier.width(14.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = stringResource(spec.titleRes),
                style = MaterialTheme.typography.titleMedium,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                color = MaterialTheme.colorScheme.onSurface,
            )
            Spacer(Modifier.height(3.dp))
            Text(
                text = stringResource(spec.descriptionRes),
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
