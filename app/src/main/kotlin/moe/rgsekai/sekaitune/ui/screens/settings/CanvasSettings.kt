/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)

package moe.rgsekai.sekaitune.ui.screens.settings

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.annotation.DrawableRes
import androidx.annotation.StringRes
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import timber.log.Timber
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.mutableStateListOf
import sh.calvin.reorderable.ReorderableItem
import sh.calvin.reorderable.rememberReorderableLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.ui.focus.focusProperties
import moe.rgsekai.sekaitune.ui.component.DefaultDialog
import moe.rgsekai.sekaitune.ui.component.LocalTvSettingsInSubScreen
import moe.rgsekai.sekaitune.ui.component.tvSettingsItemFocus
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.ui.utils.tvFocusOutline
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.canvas.CanvasSource
import moe.rgsekai.sekaitune.viewmodels.CanvasCacheOption
import moe.rgsekai.sekaitune.viewmodels.CanvasSettingsAction
import moe.rgsekai.sekaitune.viewmodels.CanvasSettingsDialog
import moe.rgsekai.sekaitune.viewmodels.CanvasSettingsState
import moe.rgsekai.sekaitune.viewmodels.CanvasSettingsUiModel
import moe.rgsekai.sekaitune.viewmodels.CanvasSettingsViewModel

@Composable
fun CanvasSettings(
    navController: NavController,
    viewModel: CanvasSettingsViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val onAction = remember(viewModel) { viewModel::onAction }
    val onBack: () -> Unit = remember(navController) {
        {
            navController.navigateUp()
            Unit
        }
    }
    CanvasSettingsContent(state = state, onAction = onAction, onBack = onBack)
}

@Composable
private fun CanvasSettingsContent(
    state: CanvasSettingsState,
    onAction: (CanvasSettingsAction) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTv.current
    val inSubScreen = LocalTvSettingsInSubScreen.current
    Scaffold(
        modifier = modifier,
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.SekaiTune_canvas)) },
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = if (isTv && inSubScreen) Modifier.focusProperties { canFocus = false } else Modifier,
                    ) {
                        Icon(painterResource(R.drawable.arrow_back), null)
                    }
                },
            )
        },
    ) { padding ->
        val topPadding = padding.calculateTopPadding()
        val insets = LocalPlayerAwareWindowInsets.current
        val contentModifier = remember(topPadding, insets) {
            Modifier.padding(top = topPadding)
                .windowInsetsPadding(insets.only(WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom))
        }
        when (state) {
            CanvasSettingsState.Loading -> Box(contentModifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            is CanvasSettingsState.Success -> CanvasSettingsBody(state.model, onAction, contentModifier)
            CanvasSettingsState.Empty -> CanvasSettingsFailure(R.string.canvas_settings_load_failed, onAction, contentModifier)
            is CanvasSettingsState.Error -> CanvasSettingsFailure(state.messageRes, onAction, contentModifier)
        }
    }
}

@Composable
private fun CanvasSettingsBody(
    model: CanvasSettingsUiModel,
    onAction: (CanvasSettingsAction) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTv.current
    val onEnabled: (Boolean) -> Unit = remember(onAction) { { onAction(CanvasSettingsAction.SetEnabled(it)) } }
    val onWifiOnly: (Boolean) -> Unit = remember(onAction) { { onAction(CanvasSettingsAction.SetWifiOnly(it)) } }
    val onCacheLimit = remember(onAction) { { onAction(CanvasSettingsAction.ShowCacheLimit) } }
    val onClear = remember(onAction) { { onAction(CanvasSettingsAction.ShowClearCache) } }

    LaunchedEffect(isTv, model.configuration.source) {
        if (isTv && model.configuration.source != CanvasSource.ALL) {
            onAction(CanvasSettingsAction.SelectSource(CanvasSource.ALL))
        }
    }

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding)
            .padding(
                top = SettingsDimensions.SectionSpacing,
                bottom = if (isTv) 64.dp else SettingsDimensions.ScreenBottomPadding,
            ),
        verticalArrangement = remember { Arrangement.spacedBy(SettingsDimensions.SectionSpacing) },
    ) {
        Surface(
            shape = MaterialTheme.shapes.large,
            color = MaterialTheme.colorScheme.primaryContainer,
            modifier = Modifier
                .tvSettingsItemFocus(
                    shape = MaterialTheme.shapes.large,
                    isFirstItem = true,
                    onClick = { if (!model.busy) onEnabled(!model.configuration.enabled) },
                )
                .then(
                    if (isTv) {
                        Modifier.clickable(
                            enabled = true,
                            indication = null,
                            interactionSource = remember { MutableInteractionSource() },
                            onClick = { if (!model.busy) onEnabled(!model.configuration.enabled) },
                        )
                    } else {
                        Modifier
                    }
                ),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .then(
                        if (isTv) {
                            Modifier.focusProperties { canFocus = false }
                        } else {
                            Modifier.toggleable(
                                value = model.configuration.enabled,
                                enabled = !model.busy,
                                role = Role.Switch,
                                onValueChange = onEnabled,
                            )
                        }
                    )
                    .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
            ) {
                Column(modifier = remember { Modifier.weight(1f) }) {
                    Text(
                        text = stringResource(R.string.canvas_enable),
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onPrimaryContainer,
                    )
                    Text(
                        text = stringResource(R.string.SekaiTune_canvas_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer.copy(alpha = 0.8f),
                    )
                }
                Switch(
                    checked = model.configuration.enabled,
                    onCheckedChange = null,
                    enabled = if (isTv) true else !model.busy,
                    modifier = if (isTv) Modifier.focusProperties { canFocus = false } else Modifier,
                )
            }
        }

        if (!isTv) {
            val priorityOrder = model.configuration.priorityOrder
            val providers = remember { mutableStateListOf(*priorityOrder.toTypedArray()) }
            val lazyListState = rememberLazyListState()
            val reorderableState = rememberReorderableLazyListState(lazyListState) { from, to ->
                val item = providers.removeAt(from.index)
                providers.add(to.index, item)
            }
            LaunchedEffect(priorityOrder) {
                if (!reorderableState.isAnyItemDragging && providers.toList() != priorityOrder) {
                    providers.clear()
                    providers.addAll(priorityOrder)
                }
            }
            LaunchedEffect(reorderableState.isAnyItemDragging) {
                if (!reorderableState.isAnyItemDragging) {
                    val updated = providers.toList()
                    if (updated != priorityOrder) {
                        onAction(CanvasSettingsAction.SetPriorityOrder(updated))
                    }
                }
            }
            CanvasSettingsGroup(title = stringResource(R.string.canvas_priority_order)) {
                LazyColumn(
                    state = lazyListState,
                    userScrollEnabled = false,
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = 420.dp),
                ) {
                    itemsIndexed(providers, key = { _, source -> source.name }) { index, source ->
                        ReorderableItem(reorderableState, key = source.name) { isDragging ->
                            CanvasPriorityRow(
                                rank = index + 1,
                                title = stringResource(source.labelResource()),
                                subtitle = when (source) {
                                    CanvasSource.SPOTIFY -> stringResource(R.string.canvas_spotify_desc)
                                    CanvasSource.YOUTUBE_VIDEO -> stringResource(R.string.canvas_youtube_video_desc)
                                    else -> null
                                },
                                isDragging = isDragging,
                                shape = itemShape(index, providers.size),
                                rowDragModifier = if (!model.busy) Modifier.longPressDraggableHandle() else Modifier,
                                handleDragModifier = if (!model.busy) Modifier.draggableHandle() else Modifier,
                            )
                        }
                    }
                }
            }

            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                val (videoQuality, setVideoQuality) = moe.rgsekai.sekaitune.utils.rememberEnumPreference(
                    moe.rgsekai.sekaitune.constants.VideoQualityKey,
                    moe.rgsekai.sekaitune.constants.VideoQuality.AUTO,
                )
                VideoQualityPreference(
                    selectedQuality = videoQuality,
                    onQualitySelected = setVideoQuality,
                    isEnabled = !model.busy,
                )
            }
        }

        if (isTv) {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                modifier = Modifier
                    .tvSettingsItemFocus(
                        shape = MaterialTheme.shapes.large,
                        onClick = { if (!model.busy) onWifiOnly(!model.configuration.wifiOnly) },
                    )
                    .clickable(
                        enabled = true,
                        indication = null,
                        interactionSource = remember { MutableInteractionSource() },
                        onClick = { if (!model.busy) onWifiOnly(!model.configuration.wifiOnly) },
                    ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .focusProperties { canFocus = false }
                        .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
                ) {
                    Column(modifier = remember { Modifier.weight(1f) }) {
                        Text(
                            text = stringResource(R.string.canvas_wifi_only),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.canvas_wifi_only_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = model.configuration.wifiOnly,
                        onCheckedChange = null,
                        enabled = true,
                        modifier = Modifier.focusProperties { canFocus = false },
                    )
                }
            }
        } else {
            Surface(
                shape = MaterialTheme.shapes.large,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .toggleable(
                            value = model.configuration.wifiOnly,
                            enabled = !model.busy,
                            role = Role.Switch,
                            onValueChange = onWifiOnly,
                        )
                        .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
                ) {
                    Column(modifier = remember { Modifier.weight(1f) }) {
                        Text(
                            text = stringResource(R.string.canvas_wifi_only),
                            style = MaterialTheme.typography.bodyLarge,
                        )
                        Text(
                            text = stringResource(R.string.canvas_wifi_only_desc),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Switch(
                        checked = model.configuration.wifiOnly,
                        onCheckedChange = null,
                        enabled = !model.busy,
                    )
                }
            }
        }

        if (isTv) {
            Spacer(Modifier.height(48.dp))
        }
    }
    CanvasSettingsDialogs(model = model, onAction = onAction)
}

@Composable
private fun CanvasSettingsGroup(
    title: String,
    action: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit,
) {
    Column(
        modifier = remember { Modifier.fillMaxWidth() },
        verticalArrangement = remember { Arrangement.spacedBy(8.dp) },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.semantics { heading() },
            )
            action?.invoke()
        }
        content()
    }
}

@Composable
private fun CanvasChoiceRow(
    title: String,
    subtitle: String? = null,
    selected: Boolean,
    enabled: Boolean,
    shape: Shape = MaterialTheme.shapes.small,
    inDialog: Boolean = false,
    onClick: () -> Unit,
) {
    val isTv = LocalIsTv.current
    Surface(
        shape = shape,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        modifier = if (isTv && !inDialog) {
            Modifier
                .tvSettingsItemFocus(
                    shape = shape,
                    onClick = { if (enabled) onClick() },
                )
                .clickable(
                    enabled = true,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = { if (enabled) onClick() },
                )
        } else if (isTv && inDialog) {
            Modifier
                .tvFocusOutline(shape = shape)
                .clickable(
                    enabled = enabled,
                    indication = null,
                    interactionSource = remember { MutableInteractionSource() },
                    onClick = onClick,
                )
        } else {
            Modifier
        },
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .then(
                    if (isTv) {
                        Modifier.focusProperties { canFocus = false }
                    } else {
                        Modifier.selectable(
                            selected = selected,
                            enabled = enabled,
                            role = Role.RadioButton,
                            onClick = onClick,
                        )
                    }
                )
                .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
        ) {
            RadioButton(
                selected = selected,
                onClick = null,
                enabled = enabled,
                modifier = if (isTv) Modifier.focusProperties { canFocus = false } else Modifier,
            )
            Column(modifier = remember { Modifier.weight(1f) }) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasCacheCard(
    model: CanvasSettingsUiModel,
    onCacheLimit: () -> Unit,
    onClear: () -> Unit,
) {
    val isTv = LocalIsTv.current
    Surface(
        shape = MaterialTheme.shapes.large,
        color = MaterialTheme.colorScheme.surfaceContainerLow,
    ) {
        Column(
            modifier = remember { Modifier.fillMaxWidth() }
                .then(if (isTv) Modifier.padding(bottom = 8.dp) else Modifier),
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 16.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
            ) {
                CanvasSectionIcon(iconRes = R.drawable.storage, tint = MaterialTheme.colorScheme.primary)
                Column(
                    modifier = remember { Modifier.weight(1f) },
                    verticalArrangement = remember { Arrangement.spacedBy(6.dp) },
                ) {
                    Text(
                        text = "${model.cacheSize} used",
                        style = MaterialTheme.typography.titleMedium,
                    )
                    LinearProgressIndicator(
                        progress = { model.cacheProgress },
                        modifier = Modifier.fillMaxWidth().heightIn(min = 6.dp),
                    )
                    Text(
                        text = stringResource(R.string.canvas_cache_desc),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                onClick = onCacheLimit,
                enabled = if (LocalIsTv.current) true else !model.busy,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.tvSettingsItemFocus(
                    shape = RoundedCornerShape(12.dp),
                    onClick = { if (!model.busy) onCacheLimit() },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 60.dp)
                        .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
                ) {
                    Column(modifier = remember { Modifier.weight(1f) }) {
                        Text(stringResource(R.string.max_cache_size), style = MaterialTheme.typography.bodyLarge)
                        Text(
                            text = when (model.configuration.cacheLimitMb) {
                                0 -> stringResource(R.string.disable)
                                -1 -> stringResource(R.string.unlimited)
                                else -> model.cacheLimit
                            },
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                    Icon(
                        painterResource(R.drawable.edit), null,
                        modifier = Modifier.size(20.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Surface(
                onClick = onClear,
                enabled = if (LocalIsTv.current) true else !model.busy,
                color = MaterialTheme.colorScheme.surfaceContainerLow,
                contentColor = MaterialTheme.colorScheme.error,
                shape = RoundedCornerShape(12.dp),
                modifier = Modifier.tvSettingsItemFocus(
                    shape = RoundedCornerShape(12.dp),
                    onClick = { if (!model.busy) onClear() },
                ),
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(min = 54.dp)
                        .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = remember { Arrangement.spacedBy(16.dp) },
                ) {
                    Icon(painterResource(R.drawable.delete), null, modifier = Modifier.size(20.dp))
                    Text(
                        text = stringResource(R.string.clear_canvas_cache),
                        modifier = Modifier.weight(1f),
                        style = MaterialTheme.typography.labelLarge,
                    )
                }
            }
        }
    }
}

@Composable
private fun CanvasSectionIcon(@DrawableRes iconRes: Int, tint: Color) {
    Surface(
        modifier = Modifier.size(40.dp),
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.surfaceContainerHigh,
        contentColor = tint,
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(painterResource(iconRes), null, modifier = Modifier.size(20.dp))
        }
    }
}

@Composable
private fun itemShape(index: Int, total: Int): Shape = when {
    total <= 1 -> MaterialTheme.shapes.large
    index == 0 -> RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 4.dp, bottomEnd = 4.dp)
    index == total - 1 -> RoundedCornerShape(topStart = 4.dp, topEnd = 4.dp, bottomStart = 16.dp, bottomEnd = 16.dp)
    else -> RoundedCornerShape(4.dp)
}

@Composable
private fun CanvasSettingsDialogs(model: CanvasSettingsUiModel, onAction: (CanvasSettingsAction) -> Unit) {
    val isTv = LocalIsTv.current
    val onDismiss = remember(onAction) { { onAction(CanvasSettingsAction.DismissDialog) } }
    val onConfirmClear = remember(onAction) { { onAction(CanvasSettingsAction.ClearCache) } }
    when (model.dialog) {
        CanvasSettingsDialog.CACHE_LIMIT -> DefaultDialog(
            onDismiss = onDismiss,
            title = { Text(stringResource(R.string.max_cache_size)) },
            buttons = {
                TextButton(
                    onClick = onDismiss,
                    modifier = if (isTv) Modifier.tvFocusOutline() else Modifier,
                ) {
                    Text(stringResource(R.string.cancel))
                }
            },
        ) {
            LazyColumn(modifier = Modifier.heightIn(max = 420.dp).selectableGroup()) {
                items(model.cacheOptions.values, key = CanvasCacheOption::limitMb, contentType = { "cache_limit" }) { option ->
                    val onSelect = remember(onAction, option.limitMb) {
                        { onAction(CanvasSettingsAction.SetCacheLimit(option.limitMb)) }
                    }
                    CanvasChoiceRow(
                        title = when (option.limitMb) {
                            0 -> stringResource(R.string.disable)
                            -1 -> stringResource(R.string.unlimited)
                            else -> option.formattedSize
                        },
                        selected = model.configuration.cacheLimitMb == option.limitMb,
                        enabled = !model.busy,
                        inDialog = true,
                        onClick = onSelect,
                    )
                }
            }
        }
        CanvasSettingsDialog.CLEAR_CACHE -> DefaultDialog(
            onDismiss = onDismiss,
            title = { Text(stringResource(R.string.clear_canvas_cache)) },
            buttons = {
                TextButton(
                    onClick = onDismiss,
                    modifier = if (isTv) Modifier.tvFocusOutline() else Modifier,
                ) {
                    Text(stringResource(R.string.cancel))
                }
                TextButton(
                    onClick = onConfirmClear,
                    enabled = !model.busy,
                    modifier = if (isTv) Modifier.tvFocusOutline() else Modifier,
                ) {
                    Text(stringResource(android.R.string.ok))
                }
            },
        ) {
            Text(stringResource(R.string.clear_canvas_cache_dialog))
        }
        null -> Unit
    }
}

@Composable
private fun CanvasSettingsFailure(@StringRes messageRes: Int, onAction: (CanvasSettingsAction) -> Unit, modifier: Modifier) {
    val onRetry = remember(onAction) { { onAction(CanvasSettingsAction.Retry) } }
    Column(
        modifier = modifier.fillMaxSize().padding(SettingsDimensions.ScreenHorizontalPadding),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        Text(stringResource(messageRes))
        TextButton(onClick = onRetry) { Text(stringResource(R.string.retry)) }
    }
}

@Composable
private fun CanvasPriorityRow(
    rank: Int,
    title: String,
    subtitle: String?,
    isDragging: Boolean,
    shape: Shape,
    rowDragModifier: Modifier,
    handleDragModifier: Modifier,
) {
    Surface(
        shape = shape,
        color = if (isDragging) {
            MaterialTheme.colorScheme.surfaceContainerHigh
        } else {
            MaterialTheme.colorScheme.surfaceContainerLow
        },
        shadowElevation = if (isDragging) 6.dp else 0.dp,
        modifier = rowDragModifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsDimensions.RowHorizontalPadding, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Text(
                text = "$rank",
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.primary,
            )
            Column(modifier = Modifier.weight(1f)) {
                Text(text = title, style = MaterialTheme.typography.bodyLarge)
                if (subtitle != null) {
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                }
            }
            Icon(
                painter = painterResource(R.drawable.drag_handle),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = handleDragModifier.size(20.dp),
            )
        }
    }
}

@StringRes
private fun CanvasSource.labelResource(): Int = when (this) {
    CanvasSource.BETTER_LYRICS -> R.string.canvas_better_lyrics
    CanvasSource.APPLE_MUSIC -> R.string.canvas_apple_music
    CanvasSource.TIDAL -> R.string.canvas_tidal
    CanvasSource.SPOTIFY -> R.string.canvas_spotify
    CanvasSource.YOUTUBE_VIDEO -> R.string.canvas_youtube_video
    CanvasSource.ALL -> R.string.canvas_source_all
}
