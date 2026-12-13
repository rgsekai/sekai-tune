/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(
    ExperimentalMaterial3Api::class,
    ExperimentalMaterial3ExpressiveApi::class,
)

package moe.rgsekai.sekaitune.ui.screens.settings

import android.app.Activity
import android.app.ActivityManager
import android.content.Context
import android.content.ContextWrapper
import android.graphics.Bitmap
import android.graphics.Canvas
import android.os.Build
import androidx.annotation.DrawableRes
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import moe.rgsekai.sekaitune.ui.component.GlassDropdownMenu
import androidx.compose.material3.ElevatedCard
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton as MaterialIconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.MediumFlexibleTopAppBar
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SearchBar
import androidx.compose.material3.SearchBarDefaults
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.LinkAnnotation
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withLink
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.viewmodels.AppIconSortOrder
import moe.rgsekai.sekaitune.viewmodels.AppIconUiModel
import moe.rgsekai.sekaitune.viewmodels.IconScreenEffect
import moe.rgsekai.sekaitune.viewmodels.IconScreenState
import moe.rgsekai.sekaitune.viewmodels.IconScreenUiModel
import moe.rgsekai.sekaitune.viewmodels.IconViewModel

@Composable
fun IconScreen(
    navController: NavController,
    viewModel: IconViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val activity = remember(context) { context.findActivity() }
    val uriHandler = LocalUriHandler.current
    val selectedTaskIconResId =
        (state as? IconScreenState.Success)
            ?.model
            ?.selectedIcon
            ?.previewDrawableResId

    LaunchedEffect(activity, selectedTaskIconResId) {
        if (activity != null && selectedTaskIconResId != null) {
            activity.updateTaskIcon(selectedTaskIconResId)
        }
    }
    LaunchedEffect(viewModel, uriHandler) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is IconScreenEffect.OpenUri -> uriHandler.openUri(effect.uri)
            }
        }
    }
    val navigateUp: () -> Unit =
        remember(navController) {
            {
                navController.navigateUp()
                Unit
            }
        }
    val navigateHome: () -> Unit =
        remember(navController) {
            {
                navController.backToMain()
            }
        }
    val retry = remember(viewModel) { { viewModel.retry() } }
    val selectIcon =
        remember(viewModel) {
            { iconId: String -> viewModel.selectIcon(iconId) }
        }
    val openAuthorProfile =
        remember(viewModel) {
            { iconId: String -> viewModel.openAuthorProfile(iconId) }
        }
    val updateSearchQuery =
        remember(viewModel) {
            { query: String -> viewModel.updateSearchQuery(query) }
        }
    val showSortMenu = remember(viewModel) { { viewModel.showSortMenu() } }
    val dismissSortMenu = remember(viewModel) { { viewModel.dismissSortMenu() } }
    val updateSortOrder =
        remember(viewModel) {
            { order: AppIconSortOrder -> viewModel.updateSortOrder(order) }
        }

    IconScreenContent(
        state = state,
        onNavigateUp = navigateUp,
        onNavigateHome = navigateHome,
        onRetry = retry,
        onSelectIcon = selectIcon,
        onOpenAuthorProfile = openAuthorProfile,
        onSearchQueryChange = updateSearchQuery,
        onShowSortMenu = showSortMenu,
        onDismissSortMenu = dismissSortMenu,
        onSortOrderChange = updateSortOrder,
    )
}

@Composable
private fun IconScreenContent(
    state: IconScreenState,
    onNavigateUp: () -> Unit,
    onNavigateHome: () -> Unit,
    onRetry: () -> Unit,
    onSelectIcon: (String) -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onShowSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSortOrderChange: (AppIconSortOrder) -> Unit,
) {
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior()

    Scaffold(
        modifier =
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            MediumFlexibleTopAppBar(
                title = {
                    Text(text = stringResource(R.string.app_icon))
                },
                subtitle = {
                    Text(text = stringResource(R.string.app_icon_subtitle))
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateUp,
                        onLongClick = onNavigateHome,
                        modifier = Modifier.padding(start = 5.dp),
                        colors = IconButtonDefaults.filledTonalIconButtonColors(),
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = stringResource(R.string.back_button_desc),
                        )
                    }
                },
                colors =
                    TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                    ),
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        when (state) {
            IconScreenState.Loading -> {
                IconScreenLoading(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .playerAwareInsets(),
                )
            }

            IconScreenState.Empty -> {
                IconScreenMessage(
                    message = stringResource(R.string.app_icon_empty),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .playerAwareInsets(),
                )
            }

            is IconScreenState.Error -> {
                IconScreenMessage(
                    message = stringResource(state.messageResId),
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .playerAwareInsets(),
                    action = onRetry,
                )
            }

            is IconScreenState.Success -> {
                AppIconList(
                    model = state.model,
                    contentPadding =
                        PaddingValues(
                            start = SettingsDimensions.ScreenHorizontalPadding,
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            end = SettingsDimensions.ScreenHorizontalPadding,
                            bottom = SettingsDimensions.ScreenBottomPadding,
                        ),
                    onSelectIcon = onSelectIcon,
                    onOpenAuthorProfile = onOpenAuthorProfile,
                    onSearchQueryChange = onSearchQueryChange,
                    onShowSortMenu = onShowSortMenu,
                    onDismissSortMenu = onDismissSortMenu,
                    onSortOrderChange = onSortOrderChange,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .playerAwareInsets(),
                )
            }
        }
    }
}

@Composable
private fun AppIconList(
    model: IconScreenUiModel,
    contentPadding: PaddingValues,
    onSelectIcon: (String) -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
    onSearchQueryChange: (String) -> Unit,
    onShowSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSortOrderChange: (AppIconSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val officialIcons =
        remember(model.icons) {
            (0 until model.icons.size)
                .map { index -> model.icons[index] }
                .filterNot { it.isCommunity }
        }
    val communityIcons =
        remember(model.icons) {
            (0 until model.icons.size)
                .map { index -> model.icons[index] }
                .filter { it.isCommunity }
        }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.TopCenter,
    ) {
        LazyVerticalGrid(
            columns = GridCells.Fixed(3),
            modifier =
                Modifier
                    .widthIn(max = IconListMaxWidth)
                    .fillMaxSize()
                    .selectableGroup(),
            contentPadding = contentPadding,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            items(
                count = officialIcons.size,
                key = { index -> officialIcons[index].id },
                contentType = { AppIconContentType },
            ) { index ->
                val icon = officialIcons[index]
                AppIconLogoTile(
                    icon = icon,
                    enabled = model.selectionInProgressId == null,
                    isApplying = model.selectionInProgressId == icon.id,
                    onClick = { onSelectIcon(icon.id) },
                )
            }
            item(
                key = "submit_custom_icon_card",
                span = { GridItemSpan(3) },
                contentType = CommunityNoticeContentType,
            ) {
                val uriHandler = LocalUriHandler.current
                SubmitCustomIconCard(
                    onOpenGuide = {
                        runCatching { uriHandler.openUri(ICON_GUIDE_URL) }
                    },
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(top = 8.dp),
                )
            }
            if (communityIcons.isNotEmpty()) {
                item(
                    key = "community_icons_header",
                    span = { GridItemSpan(3) },
                    contentType = IconSectionHeaderContentType,
                ) {
                    Text(
                        text = stringResource(R.string.app_icon_community),
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(top = 8.dp),
                    )
                }
                items(
                    count = communityIcons.size,
                    key = { index -> communityIcons[index].id },
                    contentType = { AppIconContentType },
                ) { index ->
                    val icon = communityIcons[index]
                    AppIconLogoTile(
                        icon = icon,
                        enabled = model.selectionInProgressId == null,
                        isApplying = model.selectionInProgressId == icon.id,
                        onClick = { onSelectIcon(icon.id) },
                    )
                }
            }
        }
    }
}

private const val ICON_GUIDE_URL = "https://github.com/rgsekai/sekai-tune/blob/main/CONTRIBUTING_ICONS.md"

@Composable
private fun SubmitCustomIconCard(
    onOpenGuide: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        onClick = onOpenGuide,
        modifier = modifier,
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.45f)),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
                Icon(
                    painter = painterResource(R.drawable.sparkles),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(20.dp),
                )
                Text(
                    text = "Submit your custom icon",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onSurface,
                )
            }
            Text(
                text = "Users can submit their own custom launcher icon for Sekai Tune.",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                modifier = Modifier.padding(top = 2.dp),
            ) {
                Text(
                    text = "Read icon submission guide",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Icon(
                    painter = painterResource(R.drawable.arrow_forward),
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp),
                )
            }
        }
    }
}

@Composable
private fun AppIconLogoTile(
    icon: AppIconUiModel,
    enabled: Boolean,
    isApplying: Boolean,
    onClick: () -> Unit,
) {
    val tileShape = RoundedCornerShape(22.dp)
    val borderColor =
        if (icon.isSelected) {
            MaterialTheme.colorScheme.primary
        } else {
            MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f)
        }
    val borderWidth = if (icon.isSelected) 2.5.dp else 1.dp

    Surface(
        onClick = onClick,
        enabled = enabled,
        shape = tileShape,
        color = Color.Transparent,
        border = BorderStroke(borderWidth, borderColor),
        modifier =
            Modifier
                .fillMaxWidth()
                .aspectRatio(1f),
    ) {
        val isLegacyPaddedPreview = icon.id.startsWith("liquid_glass")
        Box(contentAlignment = Alignment.Center) {
            AsyncImage(
                model = icon.previewDrawableResId,
                contentDescription = appIconName(icon),
                contentScale = ContentScale.Crop,
                modifier =
                    Modifier
                        .fillMaxSize()
                        .clip(tileShape)
                        .then(
                            if (isLegacyPaddedPreview) {
                                Modifier.graphicsLayer {
                                    scaleX = 1.35f
                                    scaleY = 1.35f
                                }
                            } else {
                                Modifier
                            },
                        ),
            )
            if (isApplying) {
                Box(
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .clip(tileShape),
                    contentAlignment = Alignment.Center,
                ) {
                    LoadingIndicator(modifier = Modifier.size(28.dp))
                }
            }
        }
    }
}

@Composable
private fun AppIconSearchBar(
    query: String,
    sortOrder: AppIconSortOrder,
    isSortMenuExpanded: Boolean,
    onQueryChange: (String) -> Unit,
    onShowSortMenu: () -> Unit,
    onDismissSortMenu: () -> Unit,
    onSortOrderChange: (AppIconSortOrder) -> Unit,
    modifier: Modifier = Modifier,
) {
    val keyboardController = LocalSoftwareKeyboardController.current
    val submitSearch =
        remember(keyboardController) {
            { _: String ->
                keyboardController?.hide()
                Unit
            }
        }
    val clearSearch = remember(onQueryChange) { { onQueryChange("") } }

    SearchBar(
        inputField = {
            SearchBarDefaults.InputField(
                query = query,
                onQueryChange = onQueryChange,
                onSearch = submitSearch,
                expanded = false,
                onExpandedChange = {},
                placeholder = {
                    Text(text = stringResource(R.string.search))
                },
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.search),
                        contentDescription = null,
                    )
                },
                trailingIcon = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (query.isNotEmpty()) {
                            MaterialIconButton(onClick = clearSearch) {
                                Icon(
                                    painter = painterResource(R.drawable.close),
                                    contentDescription = stringResource(R.string.clear),
                                )
                            }
                        }
                        Box {
                            MaterialIconButton(onClick = onShowSortMenu) {
                                Icon(
                                    painter = painterResource(R.drawable.filter_alt),
                                    contentDescription = null,
                                )
                            }
                            GlassDropdownMenu(
                                expanded = isSortMenuExpanded,
                                onDismissRequest = onDismissSortMenu,
                                modifier = Modifier.widthIn(min = 184.dp),
                            ) {
                                AppIconSortOrder.entries.forEach { order ->
                                    val selectOrder =
                                        remember(order, onSortOrderChange) {
                                            { onSortOrderChange(order) }
                                        }
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                text =
                                                    stringResource(
                                                        when (order) {
                                                            AppIconSortOrder.NEW_ADDED ->
                                                                R.string.recently_added

                                                            AppIconSortOrder.ALPHABETICAL ->
                                                                R.string.sort_a_to_z
                                                        },
                                                    ),
                                            )
                                        },
                                        trailingIcon = {
                                            Icon(
                                                painter =
                                                    painterResource(
                                                        if (sortOrder == order) {
                                                            R.drawable.radio_button_checked
                                                        } else {
                                                            R.drawable.radio_button_unchecked
                                                        },
                                                    ),
                                                contentDescription = null,
                                            )
                                        },
                                        onClick = selectOrder,
                                    )
                                }
                            }
                        }
                    }
                },
            )
        },
        expanded = false,
        onExpandedChange = {},
        modifier = modifier,
        windowInsets = WindowInsets(0.dp, 0.dp, 0.dp, 0.dp),
    ) {}
}

@Composable
private fun CurrentIconCard(
    icon: AppIconUiModel,
    modifier: Modifier = Modifier,
) {
    val name = appIconName(icon)

    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 2.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(20.dp),
        ) {
            AppIconPreview(
                icon = icon,
                size = 88.dp,
                imagePadding = if (icon.isDefault) 6.dp else 0.dp,
            )
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Text(
                    text = stringResource(R.string.app_icon_current),
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    text = name,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                if (icon.isDefault) {
                    Text(
                        text = stringResource(R.string.app_icon_builtin_description),
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                } else {
                    Text(
                        text = stringResource(R.string.app_icon_identifier, icon.id),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        fontFamily = FontFamily.Monospace,
                    )
                }
            }
        }
    }
}

@Composable
private fun IconListHeader(
    iconCount: Int,
    modifier: Modifier = Modifier,
) {
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        Text(
            text = stringResource(R.string.app_icon_available),
            modifier = Modifier.weight(1f),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
        )
        Text(
            text = pluralStringResource(R.plurals.app_icon_count, iconCount, iconCount),
            style = MaterialTheme.typography.labelLarge,
            color = MaterialTheme.colorScheme.primary,
        )
    }
}

@Composable
private fun AppIconRow(
    icon: AppIconUiModel,
    index: Int,
    count: Int,
    enabled: Boolean,
    isApplying: Boolean,
    onClick: (String) -> Unit,
    onOpenAuthorProfile: (String) -> Unit,
) {
    val name = appIconName(icon)
    val author = icon.author
    val select = remember(icon.id, onClick) { { onClick(icon.id) } }
    val rowShapes = ListItemDefaults.segmentedShapes(index = index, count = count)
    val selectedBorderColor = MaterialTheme.colorScheme.primary
    val selectedBorderShape = rowShapes.selectedShape
    val selectedBorder =
        remember(icon.isSelected, selectedBorderColor, selectedBorderShape) {
            if (icon.isSelected) {
                Modifier.border(
                    width = 1.dp,
                    color = selectedBorderColor,
                    shape = selectedBorderShape,
                )
            } else {
                Modifier
            }
        }

    SegmentedListItem(
        selected = icon.isSelected,
        onClick = select,
        enabled = enabled,
        shapes = rowShapes,
        modifier =
            Modifier
                .widthIn(max = IconListMaxWidth)
                .fillMaxWidth()
                .heightIn(min = 104.dp)
                .then(selectedBorder),
        colors =
            ListItemDefaults.segmentedColors(
                containerColor =
                    if (icon.isSelected) {
                        MaterialTheme.colorScheme.secondaryContainer
                    } else {
                        MaterialTheme.colorScheme.surfaceContainerLow
                    },
            ),
        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 10.dp),
        leadingContent = {
            AppIconPreview(
                icon = icon,
                size = 72.dp,
                imagePadding = if (icon.isDefault) 4.dp else 0.dp,
            )
        },
        overlineContent = {
            IconTypeBadge(
                isDefault = icon.isDefault,
            )
        },
        supportingContent =
            {
                Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                    if (icon.isDefault) {
                        Text(
                            text = stringResource(R.string.app_icon_builtin_description),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    } else {
                        Text(
                            text = stringResource(R.string.app_icon_identifier, icon.id),
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            fontFamily = FontFamily.Monospace,
                        )
                    }
                    if (author != null) {
                        AuthorAttribution(
                            icon = icon,
                            onOpenAuthorProfile = onOpenAuthorProfile,
                        )
                    }
                }
            },
        trailingContent = {
            if (isApplying) {
                LoadingIndicator(modifier = Modifier.size(32.dp))
            } else {
                RadioButton(
                    selected = icon.isSelected,
                    onClick = null,
                    enabled = enabled,
                )
            }
        },
    ) {
        Text(
            text = name,
            style = MaterialTheme.typography.titleMedium,
        )
    }
}

@Composable
private fun IconTypeBadge(
    isDefault: Boolean,
    modifier: Modifier = Modifier,
) {
    val containerColor =
        if (isDefault) {
            MaterialTheme.colorScheme.primaryContainer
        } else {
            MaterialTheme.colorScheme.tertiaryContainer
        }
    val contentColor =
        if (isDefault) {
            MaterialTheme.colorScheme.onPrimaryContainer
        } else {
            MaterialTheme.colorScheme.onTertiaryContainer
        }

    Surface(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        color = containerColor,
        contentColor = contentColor,
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter =
                    painterResource(
                        if (isDefault) {
                            R.drawable.auto_awesome
                        } else {
                            R.drawable.person
                        },
                    ),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
            )
            Text(
                text =
                    stringResource(
                        if (isDefault) {
                            R.string.app_icon_builtin
                        } else {
                            R.string.app_icon_community
                        },
                    ),
                style = MaterialTheme.typography.labelMedium,
            )
        }
    }
}

@Composable
private fun AuthorAttribution(
    icon: AppIconUiModel,
    onOpenAuthorProfile: (String) -> Unit,
) {
    val author = icon.author ?: return
    val githubAuthorUrl = icon.githubAuthorUrl
    if (githubAuthorUrl != null) {
        val openProfile =
            remember(icon.id, onOpenAuthorProfile) {
                { onOpenAuthorProfile(icon.id) }
            }
        val linkedAuthor =
            remember(author, githubAuthorUrl, openProfile) {
                buildAnnotatedString {
                    withLink(
                        LinkAnnotation.Clickable(githubAuthorUrl) { openProfile() },
                    ) {
                        append(author)
                    }
                }
            }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
            Icon(
                painter = painterResource(R.drawable.github),
                contentDescription = null,
                modifier = Modifier.size(14.dp),
                tint = MaterialTheme.colorScheme.primary,
            )
            Text(
                text = linkedAuthor,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.primary,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        }
    } else {
        Text(
            text = author,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
        )
    }
}

@Composable
private fun CommunityIconNotice(modifier: Modifier = Modifier) {
    ElevatedCard(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.elevatedCardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
            ),
        elevation = CardDefaults.elevatedCardElevation(defaultElevation = 1.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Surface(
                modifier = Modifier.size(48.dp),
                shape = MaterialTheme.shapes.extraLarge,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.primary,
                border =
                    BorderStroke(
                        width = 1.dp,
                        color = MaterialTheme.colorScheme.outlineVariant,
                    ),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.auto_awesome),
                        contentDescription = null,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }
            Text(
                text = stringResource(R.string.app_icon_community_notice),
                modifier = Modifier.weight(1f),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun AppIconPreview(
    icon: AppIconUiModel,
    size: Dp,
    imagePadding: Dp,
) {
    Surface(
        modifier = Modifier.size(size),
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerHighest,
        tonalElevation = 1.dp,
    ) {
        AsyncImage(
            model = icon.previewDrawableResId,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .fillMaxSize()
                .clip(RoundedCornerShape(16.dp)),
        )
    }
}

@Composable
private fun appIconName(icon: AppIconUiModel): String =
    icon.nameResId?.let { nameResId ->
        stringResource(nameResId)
    } ?: icon.name.orEmpty()

@Composable
private fun IconScreenLoading(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator(modifier = Modifier.size(48.dp))
    }
}

@Composable
private fun IconScreenMessage(
    message: String,
    modifier: Modifier = Modifier,
    action: (() -> Unit)? = null,
) {
    Column(
        modifier =
            modifier.padding(
                horizontal = SettingsDimensions.ScreenHorizontalPadding,
                vertical = 24.dp,
            ),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(16.dp, Alignment.CenterVertically),
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        if (action != null) {
            FilledTonalButton(
                onClick = action,
                shapes = ButtonDefaults.shapes(),
            ) {
                Text(text = stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun Modifier.playerAwareInsets(): Modifier =
    windowInsetsPadding(
        LocalPlayerAwareWindowInsets.current.only(
            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
        ),
    )

private tailrec fun Context.findActivity(): Activity? =
    when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

@Suppress("DEPRECATION")
private suspend fun Activity.updateTaskIcon(
    @DrawableRes drawableResId: Int,
) {
    val description =
        withContext(Dispatchers.Default) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                ActivityManager.TaskDescription
                    .Builder()
                    .setIcon(drawableResId)
                    .build()
            } else {
                val iconSize =
                    getSystemService(ActivityManager::class.java)
                        ?.launcherLargeIconSize
                        ?.coerceIn(1, MaximumLegacyTaskIconSize)
                        ?: DefaultLegacyTaskIconSize
                val drawable = getDrawable(drawableResId) ?: return@withContext null
                val bitmap =
                    Bitmap.createBitmap(
                        iconSize,
                        iconSize,
                        Bitmap.Config.ARGB_8888,
                    )
                drawable.setBounds(0, 0, iconSize, iconSize)
                drawable.draw(Canvas(bitmap))
                ActivityManager.TaskDescription(null, bitmap)
            }
        } ?: return
    setTaskDescription(description)
}

private const val AppIconContentType = "app_icon"
private const val CurrentIconContentKey = "current_icon"
private const val CurrentIconContentType = "current_icon_summary"
private const val IconSearchContentKey = "icon_search"
private const val IconSearchContentType = "icon_search"
private const val IconSectionHeaderKey = "icon_section_header"
private const val IconSectionHeaderContentType = "icon_section_header"
private const val CommunityNoticeContentKey = "community_icon_notice"
private const val CommunityNoticeContentType = "community_icon_notice"
private const val DefaultLegacyTaskIconSize = 192
private const val MaximumLegacyTaskIconSize = 512
private val IconListMaxWidth = 720.dp




