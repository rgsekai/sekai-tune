/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.DarkModeKey
import moe.rgsekai.sekaitune.constants.FloatingToolbarBottomPadding
import moe.rgsekai.sekaitune.constants.FloatingToolbarHeight
import moe.rgsekai.sekaitune.constants.FloatingToolbarHorizontalPadding
import moe.rgsekai.sekaitune.constants.NavbarStyle
import moe.rgsekai.sekaitune.constants.NavbarStyleKey
import moe.rgsekai.sekaitune.constants.PureBlackKey
import moe.rgsekai.sekaitune.ui.component.FloatingNavigationToolbar
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.screens.Screens
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NavbarStyleSettings(navController: NavController) {
    val (navbarStyle, onNavbarStyleChange) = rememberEnumPreference(
        key = NavbarStyleKey,
        defaultValue = NavbarStyle.DEFAULT,
    )
    val (darkMode) = rememberEnumPreference(DarkModeKey, defaultValue = DarkMode.AUTO)
    val (pureBlackPref) = rememberPreference(PureBlackKey, defaultValue = false)
    val isDark = darkMode == DarkMode.ON || (darkMode == DarkMode.AUTO && isSystemInDarkTheme())
    val pureBlack = pureBlackPref && isDark

    val previewItems = remember {
        listOf(Screens.Home, Screens.NewRelease, Screens.Library, Screens.Search)
    }
    var previewSelected by remember { mutableStateOf<Screens>(Screens.Home) }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.navbar_style)) },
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
                text = stringResource(R.string.navbar_style_preview),
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary,
                fontWeight = FontWeight.SemiBold,
            )

            // Live preview card of the selected navbar style
            val previewShape = RoundedCornerShape(24.dp)
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(210.dp)
                    .clip(previewShape)
                    .background(
                        Brush.verticalGradient(
                            0.0f to MaterialTheme.colorScheme.surfaceContainerHighest,
                            0.55f to MaterialTheme.colorScheme.surfaceContainer,
                            1.0f to if (pureBlack) Color.Black else MaterialTheme.colorScheme.surface,
                        ),
                    )
                    .border(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.55f),
                        shape = previewShape,
                    ),
            ) {
                // Mockup content cards behind the navbar so translucent/gradient styles are clearly visible
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(46.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(MaterialTheme.colorScheme.secondary.copy(alpha = 0.14f)),
                        )
                    }
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.tertiary.copy(alpha = 0.16f)),
                        )
                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .height(84.dp)
                                .clip(RoundedCornerShape(16.dp))
                                .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f)),
                        )
                    }
                }

                FloatingNavigationToolbar(
                    items = previewItems,
                    pureBlack = pureBlack,
                    navbarStyle = navbarStyle,
                    bottomInset = 0.dp,
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .then(
                            if (navbarStyle == NavbarStyle.DEFAULT) {
                                Modifier.padding(
                                    start = FloatingToolbarHorizontalPadding,
                                    end = FloatingToolbarHorizontalPadding,
                                    bottom = FloatingToolbarBottomPadding,
                                )
                            } else {
                                Modifier
                            },
                        )
                        .height(FloatingToolbarHeight),
                    isSelected = { it == previewSelected },
                    onItemClick = { screen, _ -> previewSelected = screen },
                )
            }

            Spacer(Modifier.height(4.dp))

            val options = remember {
                listOf(
                    Triple(
                        NavbarStyle.DEFAULT,
                        R.string.navbar_style_default,
                        R.string.navbar_style_default_desc,
                    ),
                    Triple(
                        NavbarStyle.EDGE_TO_EDGE,
                        R.string.navbar_style_edge_to_edge,
                        R.string.navbar_style_edge_to_edge_desc,
                    ),
                    Triple(
                        NavbarStyle.GRADIENT,
                        R.string.navbar_style_gradient,
                        R.string.navbar_style_gradient_desc,
                    ),
                )
            }

            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                options.forEach { (style, titleRes, descRes) ->
                    val selected = navbarStyle == style
                    val cardShape = RoundedCornerShape(18.dp)
                    val borderColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f)
                        },
                        animationSpec = tween(180),
                        label = "navbarOptionBorder",
                    )
                    val containerColor by animateColorAsState(
                        targetValue = if (selected) {
                            MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        } else {
                            MaterialTheme.colorScheme.surfaceContainer
                        },
                        animationSpec = tween(180),
                        label = "navbarOptionContainer",
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(cardShape)
                            .background(containerColor)
                            .border(
                                width = if (selected) 1.75.dp else 1.dp,
                                color = borderColor,
                                shape = cardShape,
                            )
                            .clickable { onNavbarStyleChange(style) }
                            .padding(horizontal = 18.dp, vertical = 16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(titleRes),
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                color = MaterialTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = stringResource(descRes),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }
                        Spacer(Modifier.width(14.dp))
                        Box(
                            modifier = Modifier
                                .size(22.dp)
                                .border(
                                    width = 2.dp,
                                    color = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outline,
                                    shape = CircleShape,
                                ),
                            contentAlignment = Alignment.Center,
                        ) {
                            if (selected) {
                                Box(
                                    modifier = Modifier
                                        .size(11.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.primary),
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
