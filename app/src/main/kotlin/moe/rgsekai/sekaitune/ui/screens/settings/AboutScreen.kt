/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rgsekai.sekaitune.ui.screens.settings

import androidx.compose.foundation.Image
import android.content.Intent
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Badge
import androidx.compose.material3.Card
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BugReport
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarOutline
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import moe.rgsekai.sekaitune.ui.component.GlassDropdownMenu
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.LargeFlexibleTopAppBar
import androidx.compose.material3.ListItem
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.LoadingIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.TopAppBar
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.TopAppBarScrollBehavior
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.window.DialogProperties
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.repeatOnLifecycle
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlin.math.sin
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.about.GitHubProfile
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.LocalTvSettingsCategoryFocusRequester
import moe.rgsekai.sekaitune.ui.component.LocalTvSettingsInSubScreen
import moe.rgsekai.sekaitune.ui.component.tvSettingsItemFocus
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.ui.utils.appBarScrollBehavior
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.ui.utils.safeRequestFocus
import moe.rgsekai.sekaitune.ui.utils.tvFocusOutline
import moe.rgsekai.sekaitune.viewmodels.AboutDependencyLicenseUiCollection
import moe.rgsekai.sekaitune.viewmodels.AboutDependencyLicensesUiState
import moe.rgsekai.sekaitune.viewmodels.AboutDialog
import moe.rgsekai.sekaitune.viewmodels.AboutLinkCollection
import moe.rgsekai.sekaitune.viewmodels.AboutScreenEffect
import moe.rgsekai.sekaitune.viewmodels.AboutScreenState
import moe.rgsekai.sekaitune.viewmodels.AboutTranslationContributorUiCollection
import moe.rgsekai.sekaitune.viewmodels.AboutTranslationContributorsUiState
import moe.rgsekai.sekaitune.viewmodels.AboutUiModel
import moe.rgsekai.sekaitune.viewmodels.AboutViewModel
import moe.rgsekai.sekaitune.viewmodels.TeamMember
import moe.rgsekai.sekaitune.viewmodels.TeamMemberCollection

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AboutScreen(
    navController: NavController,
    viewModel: AboutViewModel = hiltViewModel(),
) {
    val state by viewModel.state.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val uriHandler = LocalUriHandler.current
    val scrollBehavior = appBarScrollBehavior()

    LaunchedEffect(viewModel, uriHandler) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AboutScreenEffect.OpenUri -> {
                    runCatching {
                        uriHandler.openUri(effect.uri)
                    }
                }
            }
        }
    }

    AboutScreenContent(
        state = state,
        scrollBehavior = scrollBehavior,
        onNavigateUp = navController::navigateUp,
        onNavigateHome = navController::backToMain,
        onOpenUri = viewModel::openUri,
        onShareApp = {
            val shareIntent =
                Intent(Intent.ACTION_SEND).apply {
                    type = "text/plain"
                    putExtra(Intent.EXTRA_TEXT, ABOUT_GITHUB_REPO_URL)
                }
            runCatching {
                context.startActivity(Intent.createChooser(shareIntent, context.getString(R.string.share)))
            }
        },
        onOpenLogs = { navController.navigate("settings/logcat") },
        onRetryContributors = viewModel::retryContributors,
        onShowOverflowMenu = viewModel::showOverflowMenu,
        onDismissOverflowMenu = viewModel::dismissOverflowMenu,
        onOpenTranslationContributors = viewModel::openTranslationContributors,
        onOpenDependencyLicenses = viewModel::openDependencyLicenses,
        onDismissDialog = viewModel::dismissDialog,
        onRetryTranslationContributors = viewModel::retryTranslationContributors,
        onRetryDependencyLicenses = viewModel::retryDependencyLicenses,
    )
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AboutScreenContent(
    state: AboutScreenState,
    scrollBehavior: TopAppBarScrollBehavior,
    onNavigateUp: () -> Unit,
    onNavigateHome: () -> Unit,
    onOpenUri: (String) -> Unit,
    onShareApp: () -> Unit,
    onOpenLogs: () -> Unit,
    onRetryContributors: () -> Unit,
    onShowOverflowMenu: () -> Unit,
    onDismissOverflowMenu: () -> Unit,
    onOpenTranslationContributors: () -> Unit,
    onOpenDependencyLicenses: () -> Unit,
    onDismissDialog: () -> Unit,
    onRetryTranslationContributors: () -> Unit,
    onRetryDependencyLicenses: () -> Unit,
) {
    val listState = rememberLazyListState()

    Scaffold(
        modifier =
            Modifier
                .fillMaxSize()
                .nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = MaterialTheme.colorScheme.surface,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            val isTv = LocalIsTv.current
            val inSubScreen = LocalTvSettingsInSubScreen.current
            TopAppBar(
                title = {
                    Text(
                        text = stringResource(R.string.about),
                        fontWeight = FontWeight.Bold,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onNavigateUp,
                        onLongClick = onNavigateHome,
                        modifier = if (isTv && inSubScreen) Modifier.focusProperties { canFocus = false } else Modifier,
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
                actions = {
                    if (state is AboutScreenState.Success) {
                        AboutOverflowMenu(
                            expanded = state.model.isOverflowMenuExpanded,
                            onShowMenu = onShowOverflowMenu,
                            onDismissMenu = onDismissOverflowMenu,
                            onOpenTranslationContributors = onOpenTranslationContributors,
                            onOpenDependencyLicenses = onOpenDependencyLicenses,
                            modifier = if (isTv && inSubScreen) Modifier.focusProperties { canFocus = false } else Modifier,
                        )
                    }
                },
                scrollBehavior = scrollBehavior,
            )
        },
    ) { innerPadding ->
        val stateModifier =
            Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(
                        WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                    ),
                )

        when (state) {
            AboutScreenState.Loading -> {
                AboutLoadingContent(modifier = stateModifier)
            }

            AboutScreenState.Empty -> {
                AboutMessageContent(
                    message = stringResource(R.string.no_results_found),
                    modifier = stateModifier,
                )
            }

            is AboutScreenState.Error -> {
                AboutMessageContent(
                    message = stringResource(state.messageResId),
                    modifier = stateModifier,
                )
            }

            is AboutScreenState.Success -> {
                AboutSuccessContent(
                    model = state.model,
                    onOpenUri = onOpenUri,
                    onShareApp = onShareApp,
                    onOpenLogs = onOpenLogs,
                    modifier =
                        Modifier
                            .fillMaxSize()
                            .windowInsetsPadding(
                                LocalPlayerAwareWindowInsets.current.only(
                                    WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                                ),
                            ),
                    contentPadding =
                        PaddingValues(
                            top = innerPadding.calculateTopPadding() + 8.dp,
                            bottom = SettingsDimensions.ScreenBottomPadding,
                        ),
                    listState = listState,
                )
            }
        }
    }

    if (state is AboutScreenState.Success) {
        AboutFullScreenDialogs(
            model = state.model,
            onDismiss = onDismissDialog,
            onRetryTranslationContributors = onRetryTranslationContributors,
            onRetryDependencyLicenses = onRetryDependencyLicenses,
        )
    }
}

@Composable
private fun AboutOverflowMenu(
    expanded: Boolean,
    onShowMenu: () -> Unit,
    onDismissMenu: () -> Unit,
    onOpenTranslationContributors: () -> Unit,
    onOpenDependencyLicenses: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Box(modifier = modifier) {
        IconButton(
            onClick = onShowMenu,
            onLongClick = {},
            modifier = modifier,
        ) {
            Icon(
                painter = painterResource(R.drawable.more_vert),
                contentDescription = stringResource(R.string.more_options),
            )
        }

        GlassDropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissMenu,
        ) {
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.about_contributor_translation)) },
                onClick = onOpenTranslationContributors,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.translate),
                        contentDescription = null,
                    )
                },
            )
            DropdownMenuItem(
                text = { Text(text = stringResource(R.string.about_license)) },
                onClick = onOpenDependencyLicenses,
                leadingIcon = {
                    Icon(
                        painter = painterResource(R.drawable.info),
                        contentDescription = null,
                    )
                },
            )
        }
    }
}

@Composable
private fun AboutLoadingContent(modifier: Modifier = Modifier) {
    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center,
    ) {
        LoadingIndicator(modifier = Modifier.size(40.dp))
    }
}

@Composable
private fun AboutMessageContent(
    message: String,
    modifier: Modifier = Modifier,
) {
    Box(
        modifier = modifier.padding(24.dp),
        contentAlignment = Alignment.Center,
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutFullScreenDialogs(
    model: AboutUiModel,
    onDismiss: () -> Unit,
    onRetryTranslationContributors: () -> Unit,
    onRetryDependencyLicenses: () -> Unit,
) {
    when (model.activeDialog) {
        AboutDialog.NONE -> {
            Unit
        }

        AboutDialog.TRANSLATION_CONTRIBUTORS -> {
            AboutFullScreenDialog(
                title = stringResource(R.string.about_contributor_translation),
                onDismiss = onDismiss,
            ) { modifier ->
                TranslationContributorsDialogContent(
                    state = model.translationContributorsState,
                    onRetry = onRetryTranslationContributors,
                    modifier = modifier,
                )
            }
        }

        AboutDialog.DEPENDENCY_LICENSES -> {
            AboutFullScreenDialog(
                title = stringResource(R.string.about_license),
                onDismiss = onDismiss,
            ) { modifier ->
                DependencyLicensesDialogContent(
                    state = model.dependencyLicensesState,
                    onRetry = onRetryDependencyLicenses,
                    modifier = modifier,
                )
            }
        }
    }
}

@Composable
private fun AboutFullScreenDialog(
    title: String,
    onDismiss: () -> Unit,
    content: @Composable (Modifier) -> Unit,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties =
            DialogProperties(
                usePlatformDefaultWidth = false,
                decorFitsSystemWindows = false,
            ),
    ) {
        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.surface,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                TopAppBar(
                    title = {
                        Text(
                            text = title,
                            fontWeight = FontWeight.SemiBold,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                    },
                    navigationIcon = {
                        androidx.compose.material3.IconButton(onClick = onDismiss) {
                            Icon(
                                painter = painterResource(R.drawable.close),
                                contentDescription = stringResource(R.string.close_dialog),
                            )
                        }
                    },
                    colors =
                        TopAppBarDefaults.topAppBarColors(
                            containerColor = MaterialTheme.colorScheme.surface,
                            scrolledContainerColor = MaterialTheme.colorScheme.surfaceContainer,
                        ),
                )
            },
        ) { innerPadding ->
            content(
                Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
                    .windowInsetsPadding(
                        WindowInsets.safeDrawing.only(
                            WindowInsetsSides.Horizontal + WindowInsetsSides.Bottom,
                        ),
                    ),
            )
        }
    }
}

@Composable
private fun TranslationContributorsDialogContent(
    state: AboutTranslationContributorsUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        AboutTranslationContributorsUiState.Loading -> {
            DialogStatusContent(
                message = stringResource(R.string.loading),
                showRetry = false,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        AboutTranslationContributorsUiState.Empty -> {
            DialogStatusContent(
                message = stringResource(R.string.no_results_found),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutTranslationContributorsUiState.Error -> {
            DialogStatusContent(
                message = stringResource(state.messageResId),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutTranslationContributorsUiState.Success -> {
            TranslationContributorList(
                contributors = state.contributors,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DependencyLicensesDialogContent(
    state: AboutDependencyLicensesUiState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    when (state) {
        AboutDependencyLicensesUiState.Loading -> {
            DialogStatusContent(
                message = stringResource(R.string.loading),
                showRetry = false,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        AboutDependencyLicensesUiState.Empty -> {
            DialogStatusContent(
                message = stringResource(R.string.no_results_found),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutDependencyLicensesUiState.Error -> {
            DialogStatusContent(
                message = stringResource(state.messageResId),
                showRetry = true,
                onRetry = onRetry,
                modifier = modifier,
            )
        }

        is AboutDependencyLicensesUiState.Success -> {
            DependencyLicenseList(
                licenses = state.licenses,
                modifier = modifier,
            )
        }
    }
}

@Composable
private fun DialogStatusContent(
    message: String,
    showRetry: Boolean,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier.padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center,
    ) {
        if (!showRetry) {
            LoadingIndicator(modifier = Modifier.size(40.dp))
        }
        Text(
            text = message,
            style = MaterialTheme.typography.bodyLarge,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(top = 12.dp),
        )
        if (showRetry) {
            TextButton(
                onClick = onRetry,
                modifier = Modifier.padding(top = 12.dp),
            ) {
                Text(text = stringResource(R.string.retry))
            }
        }
    }
}

@Composable
private fun TranslationContributorList(
    contributors: AboutTranslationContributorUiCollection,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(
            count = contributors.size,
            key = { index -> contributors[index].language },
            contentType = { "translation_contributor" },
        ) { index ->
            val contributor = contributors[index]
            SegmentedListItemSurface(
                index = index,
                itemCount = contributors.size,
            ) {
                TranslationContributorListItem(
                    language = contributor.language,
                    contributors = contributor.contributors,
                )
            }
        }
    }
}

@Composable
private fun TranslationContributorListItem(
    language: String,
    contributors: String?,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier = modifier.heightIn(min = if (contributors == null) 56.dp else 72.dp),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.language),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        headlineContent = {
            Text(
                text = language,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent =
            contributors?.let { contributorNames ->
                {
                    Text(
                        text = contributorNames,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
            },
    )
}

@Composable
private fun DependencyLicenseList(
    licenses: AboutDependencyLicenseUiCollection,
    modifier: Modifier = Modifier,
) {
    LazyColumn(
        modifier = modifier,
        contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
        items(
            count = licenses.size,
            key = { index -> "${licenses[index].name}:${licenses[index].version.orEmpty()}:$index" },
            contentType = { "dependency_license" },
        ) { index ->
            val dependency = licenses[index]
            SegmentedListItemSurface(
                index = index,
                itemCount = licenses.size,
            ) {
                DependencyLicenseListItem(
                    name = dependency.name,
                    version = dependency.version,
                    licenses = dependency.licenses,
                )
            }
        }
    }
}

@Composable
private fun DependencyLicenseListItem(
    name: String,
    version: String?,
    licenses: String?,
    modifier: Modifier = Modifier,
) {
    ListItem(
        modifier = modifier.heightIn(min = 72.dp),
        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
        leadingContent = {
            Icon(
                painter = painterResource(R.drawable.info),
                contentDescription = null,
                tint = MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(32.dp),
            )
        },
        headlineContent = {
            Text(
                text = name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                version?.let { versionName ->
                    Text(
                        text = versionName,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                }
                Text(
                    text = licenses ?: stringResource(R.string.about_license_unknown),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        },
    )
}

@Composable
private fun SegmentedListItemSurface(
    index: Int,
    itemCount: Int,
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = modifier.fillMaxWidth(),
        shape =
            segmentedListItemShape(
                index = index,
                itemCount = itemCount,
            ),
        color = MaterialTheme.colorScheme.surfaceContainerLow,
        content = content,
    )
}

private fun segmentedListItemShape(
    index: Int,
    itemCount: Int,
): Shape {
    val outerCorner = 24.dp
    val innerCorner = 4.dp
    return when {
        itemCount <= 1 -> {
            RoundedCornerShape(outerCorner)
        }

        index == 0 -> {
            RoundedCornerShape(
                topStart = outerCorner,
                topEnd = outerCorner,
                bottomEnd = innerCorner,
                bottomStart = innerCorner,
            )
        }

        index == itemCount - 1 -> {
            RoundedCornerShape(
                topStart = innerCorner,
                topEnd = innerCorner,
                bottomEnd = outerCorner,
                bottomStart = outerCorner,
            )
        }

        else -> {
            RoundedCornerShape(innerCorner)
        }
    }
}

@Composable
private fun AboutSuccessContent(
    model: AboutUiModel,
    onOpenUri: (String) -> Unit,
    onShareApp: () -> Unit,
    onOpenLogs: () -> Unit,
    modifier: Modifier = Modifier,
    contentPadding: PaddingValues,
    listState: LazyListState,
) {
    val isTv = LocalIsTv.current
    LazyColumn(
        state = listState,
        modifier = modifier,
        contentPadding = if (isTv) PaddingValues(top = 16.dp, bottom = 48.dp) else contentPadding,
        verticalArrangement = Arrangement.spacedBy(16.dp),
    ) {
        item(key = "creator", contentType = "about_creator") {
            AboutContentContainer {
                AboutCreatorSection(
                    model = model,
                    profile = model.gitHubProfile,
                    onOpenUri = onOpenUri,
                    onShareApp = onShareApp,
                    onOpenLogs = onOpenLogs,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
        item(key = "downloads", contentType = "about_downloads") {
            AboutContentContainer {
                AboutDownloadsCard(
                    downloads = model.totalDownloadsFormatted,
                    downloadsCount = model.totalDownloadsCount,
                    onOpenUri = onOpenUri,
                    modifier = Modifier.fillMaxWidth(),
                )
            }
        }
    }
}

@Composable
private fun AboutContentContainer(
    modifier: Modifier = Modifier,
    content: @Composable () -> Unit,
) {
    Box(
        modifier =
            modifier
                .fillMaxWidth()
                .padding(horizontal = SettingsDimensions.ScreenHorizontalPadding),
        contentAlignment = Alignment.Center,
    ) {
        Box(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .widthIn(max = 840.dp),
        ) {
            content()
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun AboutIdentityCard(
    model: AboutUiModel,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Column(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            SurfaceAppIcon()

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Text(
                    text = stringResource(model.appNameResId),
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    AboutMetadataBadge(text = model.versionName)
                    model.buildHash?.let { buildHash ->
                        AboutMetadataBadge(text = buildHash)
                    }
                    AboutMetadataBadge(text = model.buildVariant)
                }
            }

            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

            LinkChipRow(
                links = model.primaryLinks,
                onOpenUri = onOpenUri,
            )
        }
    }
}

private const val ABOUT_GITHUB_REPO_URL = "https://github.com/rgsekai/sekai-tune"
private const val ABOUT_BUY_ME_A_COFFEE_URL = "https://buymeacoffee.com/rgsekai"

@Composable
private fun AboutCreatorSection(
    model: AboutUiModel,
    profile: GitHubProfile?,
    onOpenUri: (String) -> Unit,
    onShareApp: () -> Unit,
    onOpenLogs: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val appName = stringResource(model.appNameResId)
    val displayName = profile?.name ?: appName
    val profileHandle = profile?.login ?: "rgsekai"
    val profileUrl = profile?.profileUrl ?: "https://github.com/rgsekai"

    Column(modifier = modifier) {
        Text(
            text = "Creator",
            style = MaterialTheme.typography.titleSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 4.dp, bottom = 10.dp),
        )

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column(
                modifier =
                    Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    modifier =
                        Modifier
                            .clip(RoundedCornerShape(20.dp))
                            .clickable { onOpenUri(profileUrl) }
                            .padding(horizontal = 16.dp, vertical = 6.dp),
                ) {
                    if (profile != null) {
                        AsyncImage(
                            model = profile.avatarUrl,
                            contentDescription = displayName,
                            contentScale = ContentScale.Crop,
                            modifier =
                                Modifier
                                    .size(96.dp)
                                    .clip(CircleShape)
                                    .border(
                                        width = 1.5.dp,
                                        color = MaterialTheme.colorScheme.outlineVariant,
                                        shape = CircleShape,
                                    ),
                        )
                    } else {
                        Surface(
                            shape = CircleShape,
                            color = MaterialTheme.colorScheme.surfaceContainerHighest,
                            border = BorderStroke(1.5.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.size(96.dp),
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    painter = painterResource(R.drawable.github),
                                    contentDescription = displayName,
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(44.dp),
                                )
                            }
                        }
                    }

                    Spacer(modifier = Modifier.height(8.dp))

                    Text(
                        text = displayName,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Spacer(modifier = Modifier.height(4.dp))

                    Surface(
                        shape = CircleShape,
                        color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    ) {
                        Text(
                            text = "github.com/$profileHandle",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 6.dp),
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                val lifecycleOwner = LocalLifecycleOwner.current
                var dotStep by remember { mutableIntStateOf(0) }

                LaunchedEffect(lifecycleOwner) {
                    lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
                        while (isActive) {
                            dotStep = 0 // all 3 on
                            delay(700L)
                            dotStep = 1 // 1st off
                            delay(240L)
                            dotStep = 2 // 2nd off
                            delay(240L)
                            dotStep = 3 // all 3 off
                            delay(450L)
                            dotStep = 4 // 1st on
                            delay(240L)
                            dotStep = 5 // 2nd on
                            delay(240L)
                        }
                    }
                }

                val dotColors =
                    listOf(
                        Color(0xFFFF5F56),
                        Color(0xFFFFBD2E),
                        Color(0xFF27C93F),
                    )
                val dotStates =
                    when (dotStep) {
                        1 -> listOf(false, true, true)
                        2 -> listOf(false, false, true)
                        3 -> listOf(false, false, false)
                        4 -> listOf(true, false, false)
                        5 -> listOf(true, true, false)
                        else -> listOf(true, true, true)
                    }

                Surface(
                    onClick = { onOpenUri(ABOUT_GITHUB_REPO_URL) },
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(16.dp),
                    color = Color(0xFF0D1117),
                    border = BorderStroke(1.dp, Color(0xFF21262D)),
                ) {
                    Column(
                        modifier =
                            Modifier
                                .fillMaxWidth()
                                .padding(16.dp),
                    ) {
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            dotColors.forEachIndexed { index, dotColor ->
                                val dotAlpha by animateFloatAsState(
                                    targetValue = if (dotStates[index]) 1f else 0.18f,
                                    animationSpec = tween(durationMillis = 200),
                                    label = "terminalDotAlpha_$index",
                                )
                                Box(
                                    modifier =
                                        Modifier
                                            .size(8.dp)
                                            .alpha(dotAlpha)
                                            .clip(CircleShape)
                                            .background(dotColor),
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        val promptGreen = Color(0xFF3FB950)
                        val terminalText = Color(0xFFE6EDF3)
                        val terminalMuted = Color(0xFF8B949E)
                        val terminalLink = Color(0xFF58A6FF)

                        val lastActiveText =
                            remember(profile?.lastActiveAt) {
                                profile?.lastActiveAt?.let(::formatGitHubLastActive) ?: "syncing..."
                            }

                        Text(
                            text =
                                buildAnnotatedString {
                                    withStyle(SpanStyle(color = promptGreen)) { append("$ ") }
                                    withStyle(SpanStyle(color = terminalText)) { append("sekaitune --info\n") }
                                    withStyle(SpanStyle(color = terminalText)) {
                                        append("  app: $appName | v${model.versionName} (${model.buildVariant})\n")
                                    }
                                    withStyle(SpanStyle(color = terminalText)) { append("  repo: ") }
                                    withStyle(SpanStyle(color = terminalLink)) { append("github.com/rgsekai/sekai-tune\n") }
                                    withStyle(SpanStyle(color = terminalText)) { append("  ads: 0 | sponsors: skipped\n") }
                                    withStyle(SpanStyle(color = terminalMuted)) { append("// last active: $lastActiveText\n") }
                                    withStyle(SpanStyle(color = promptGreen)) { append("$") }
                                },
                            fontFamily = FontFamily.Monospace,
                            fontSize = 12.5.sp,
                            lineHeight = 19.sp,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                Surface(
                    onClick = { onOpenUri(ABOUT_BUY_ME_A_COFFEE_URL) },
                    shape = CircleShape,
                    color = MaterialTheme.colorScheme.surfaceContainerHighest,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f)),
                ) {
                    Row(
                        modifier = Modifier.padding(start = 8.dp, end = 16.dp, top = 8.dp, bottom = 8.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                    ) {
                        Box(
                            modifier =
                                Modifier
                                    .size(30.dp)
                                    .clip(CircleShape)
                                    .background(Color(0xFFFFDD00)),
                            contentAlignment = Alignment.Center,
                        ) {
                            CoffeeSteamAnimation(
                                lifecycleOwner = lifecycleOwner,
                                modifier = Modifier.fillMaxSize(),
                            )
                            Icon(
                                painter = painterResource(R.drawable.coffee),
                                contentDescription = null,
                                tint = Color(0xFF1A1A1A),
                                modifier =
                                    Modifier
                                        .size(15.dp)
                                        .padding(top = 2.dp),
                            )
                        }
                        Text(
                            text = stringResource(R.string.buy_me_a_coffee),
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Medium,
                            color = MaterialTheme.colorScheme.onSurface,
                        )
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(28.dp, Alignment.CenterHorizontally),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    AboutCreatorActionButton(
                        icon = Icons.Outlined.StarOutline,
                        label = "Star",
                        onClick = { onOpenUri(ABOUT_GITHUB_REPO_URL) },
                    )
                    AboutCreatorActionButton(
                        icon = Icons.Outlined.Share,
                        label = stringResource(R.string.share),
                        onClick = onShareApp,
                    )
                    AboutCreatorActionButton(
                        icon = Icons.Outlined.BugReport,
                        label = "Send log",
                        onClick = onOpenLogs,
                    )
                }
            }
        }
    }
}

@Composable
private fun CoffeeSteamAnimation(
    lifecycleOwner: androidx.lifecycle.LifecycleOwner,
    modifier: Modifier = Modifier,
) {
    val steamProgress = remember { Animatable(0f) }

    LaunchedEffect(lifecycleOwner) {
        lifecycleOwner.lifecycle.repeatOnLifecycle(Lifecycle.State.RESUMED) {
            while (isActive) {
                steamProgress.snapTo(0f)
                steamProgress.animateTo(
                    targetValue = 1f,
                    animationSpec = tween(durationMillis = 1800, easing = LinearEasing),
                )
            }
        }
    }

    val p = steamProgress.value
    Canvas(modifier = modifier) {
        val w = size.width
        val h = size.height
        val baseY = h * 0.34f
        val rise = h * 0.24f
        val offsets = listOf(-w * 0.12f, 0f, w * 0.12f)
        val phases = listOf(0f, 0.33f, 0.66f)

        offsets.forEachIndexed { index, xOffset ->
            val t = (p + phases[index]) % 1f
            val alpha = sin(t * Math.PI).toFloat().coerceIn(0f, 1f) * 0.65f
            val startX = w * 0.5f + xOffset
            val yBottom = baseY - t * (rise * 0.4f)
            val yTop = yBottom - rise * 0.65f
            val sway = sin((t * 2f * Math.PI) + index).toFloat() * (w * 0.05f)

            val path =
                Path().apply {
                    moveTo(startX, yBottom)
                    quadraticTo(
                        startX + sway,
                        (yBottom + yTop) * 0.5f,
                        startX - sway * 0.6f,
                        yTop,
                    )
                }
            drawPath(
                path = path,
                color = Color(0xFF1A1A1A).copy(alpha = alpha),
                style =
                    Stroke(
                        width = 1.3.dp.toPx(),
                        cap = StrokeCap.Round,
                    ),
            )
        }
    }
}

private fun formatGitHubLastActive(isoTimestamp: String): String =
    runCatching {
        val instant = Instant.parse(isoTimestamp)
        val duration = Duration.between(instant, Instant.now())
        val minutes = duration.toMinutes().coerceAtLeast(0L)
        val hours = duration.toHours().coerceAtLeast(0L)
        val days = duration.toDays().coerceAtLeast(0L)
        when {
            minutes < 1L -> "just now"
            minutes < 60L -> "${minutes}m ago"
            hours < 24L -> "${hours}h ago"
            days < 30L -> "${days}d ago"
            else ->
                DateTimeFormatter
                    .ofPattern("MMM d, yyyy", Locale.US)
                    .withZone(ZoneId.systemDefault())
                    .format(instant)
        }
    }.getOrDefault(isoTimestamp)

@Composable
private fun AboutCreatorActionButton(
    icon: ImageVector,
    label: String,
    onClick: () -> Unit,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        Surface(
            onClick = onClick,
            shape = CircleShape,
            color = Color.Transparent,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.size(52.dp),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = MaterialTheme.colorScheme.onSurface,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

@Composable
private fun AboutDownloadsCard(
    downloads: String?,
    downloadsCount: Int?,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Card(
        onClick = { onOpenUri("https://github.com/rgsekai/sekai-tune/releases") },
        modifier = modifier,
        shape = MaterialTheme.shapes.extraLarge,
        colors =
            CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
            ),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
    ) {
        Row(
            modifier =
                Modifier
                    .fillMaxWidth()
                    .padding(20.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Surface(
                shape = CircleShape,
                color = MaterialTheme.colorScheme.primaryContainer,
                modifier = Modifier.size(48.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        painter = painterResource(R.drawable.download),
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onPrimaryContainer,
                        modifier = Modifier.size(24.dp),
                    )
                }
            }

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                Text(
                    text = stringResource(R.string.github_downloads_title),
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = MaterialTheme.colorScheme.onSurface,
                )
                Text(
                    text =
                        if (downloadsCount != null && downloadsCount > 0) {
                            stringResource(
                                R.string.github_downloads_count_desc,
                                java.text.NumberFormat.getNumberInstance(java.util.Locale.US).format(downloadsCount),
                            )
                        } else {
                            stringResource(R.string.github_downloads_desc)
                        },
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }

            if (downloads != null) {
                Badge(
                    containerColor = MaterialTheme.colorScheme.primaryContainer,
                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                    modifier = Modifier.heightIn(min = 32.dp),
                ) {
                    Text(
                        text = downloads,
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                    )
                }
            } else {
                LoadingIndicator(modifier = Modifier.size(20.dp))
            }
        }
    }
}

@Composable
private fun SurfaceAppIcon(modifier: Modifier = Modifier) {
    Image(
        painter = painterResource(id = R.drawable.sekai_tune),
        contentDescription = null,
        modifier = modifier
            .padding(16.dp)
            .size(72.dp)
            .clip(CircleShape)
    )
}

@Composable
private fun AboutMetadataBadge(
    text: String,
    modifier: Modifier = Modifier,
) {
    Badge(
        modifier = modifier.heightIn(min = 32.dp),
        containerColor = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
    ) {
        Text(
            text = text,
            style = MaterialTheme.typography.labelMedium,
            maxLines = 1,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
        )
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun LinkChipRow(
    links: AboutLinkCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    val isTv = LocalIsTv.current
    val leftCategoryFocusRequester = LocalTvSettingsCategoryFocusRequester.current
    val chipRequesters = remember(links.size) { List(links.size) { FocusRequester() } }

    FlowRow(
        modifier = modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp, Alignment.CenterHorizontally),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        for (i in 0 until links.size) {
            val link = links[i]
            val label = stringResource(link.labelResId)
            val onClick =
                remember(link.url, onOpenUri) {
                    { onOpenUri(link.url) }
                }

            val chipModifier = if (isTv) {
                Modifier
                    .tvSettingsItemFocus(
                        shape = RoundedCornerShape(8.dp),
                        customFocusRequester = chipRequesters.getOrNull(i),
                        isFirstItem = (i == 0),
                        onClick = onClick,
                        onMoveLeft = {
                            when (i) {
                                0, 4 -> leftCategoryFocusRequester?.safeRequestFocus()
                                else -> chipRequesters.getOrNull(i - 1)?.safeRequestFocus()
                            }
                        },
                        onMoveRight = {
                            when (i) {
                                0, 1, 2 -> chipRequesters.getOrNull(i + 1)?.safeRequestFocus()
                                else -> { /* rightmost on row, stay put */ }
                            }
                        },
                        onMoveUp = {
                            when (i) {
                                4 -> chipRequesters.getOrNull(1)?.safeRequestFocus()
                                else -> { /* top row, stay put */ }
                            }
                        },
                        onMoveDown = {
                            when (i) {
                                0, 1, 2, 3 -> chipRequesters.getOrNull(4)?.safeRequestFocus()
                                else -> { /* bottom row, stay put */ }
                            }
                        },
                    )
            } else {
                Modifier
            }

            AssistChip(
                onClick = onClick,
                modifier = chipModifier,
                leadingIcon = {
                    Icon(
                        painter = painterResource(link.iconResId),
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                },
                label = {
                    Text(
                        text = label,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )
                },
            )
        }
    }
}

@Composable
private fun LeadDeveloperSection(
    member: TeamMember,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AboutSectionHeader(title = stringResource(R.string.about_lead_developer))

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.extraLarge,
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainer,
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            TeamMemberListItem(
                member = member,
                onOpenUri = onOpenUri,
                containerColor = MaterialTheme.colorScheme.surfaceContainer,
                avatarSize = 72.dp,
                minHeight = 104.dp,
            )
        }
    }
}

@Composable
private fun TeamMemberSection(
    title: String,
    members: TeamMemberCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(
        modifier = modifier,
        verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
        AboutSectionHeader(title = title)

        Card(
            modifier = Modifier.fillMaxWidth(),
            shape = MaterialTheme.shapes.large,
            colors =
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                ),
            elevation = CardDefaults.cardElevation(defaultElevation = 0.dp),
        ) {
            Column {
                repeat(members.size) { index ->
                    TeamMemberListItem(
                        member = members[index],
                        onOpenUri = onOpenUri,
                        containerColor = MaterialTheme.colorScheme.surfaceContainerLow,
                    )

                    if (index < members.size - 1) {
                        HorizontalDivider(
                            modifier = Modifier.padding(start = 88.dp),
                            thickness = SettingsDimensions.DividerThickness,
                            color = MaterialTheme.colorScheme.outlineVariant,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun AboutSectionHeader(
    title: String,
    modifier: Modifier = Modifier,
) {
    Text(
        text = title.uppercase(),
        style = MaterialTheme.typography.labelSmall,
        fontWeight = FontWeight.SemiBold,
        color = MaterialTheme.colorScheme.onSurfaceVariant,
        letterSpacing = MaterialTheme.typography.labelSmall.letterSpacing,
        modifier =
            modifier.padding(
                horizontal = SettingsDimensions.SectionHeaderHorizontalPadding,
                vertical = SettingsDimensions.SectionHeaderBottomPadding,
            ),
    )
}

@Composable
private fun TeamMemberListItem(
    member: TeamMember,
    onOpenUri: (String) -> Unit,
    containerColor: Color,
    modifier: Modifier = Modifier,
    avatarSize: Dp = 56.dp,
    minHeight: Dp = 88.dp,
) {
    val profileUrl = member.profileUrl
    val itemClickModifier =
        remember(profileUrl, onOpenUri) {
            if (profileUrl.isNullOrBlank()) {
                Modifier
            } else {
                Modifier.clickable { onOpenUri(profileUrl) }
            }
        }

    ListItem(
        modifier =
            modifier
                .fillMaxWidth()
                .heightIn(min = minHeight)
                .then(itemClickModifier),
        colors = ListItemDefaults.colors(containerColor = containerColor),
        leadingContent = {
            AsyncImage(
                model = member.avatarUrl,
                contentDescription = member.name,
                modifier =
                    Modifier
                        .size(avatarSize)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
            )
        },
        headlineContent = {
            Text(
                text = member.name,
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.SemiBold,
                color = MaterialTheme.colorScheme.onSurface,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = {
            Text(
                text = stringResource(member.positionResId),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        trailingContent = {
            MemberLinkActions(
                links = member.links,
                onOpenUri = onOpenUri,
            )
        },
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun MemberLinkActions(
    links: AboutLinkCollection,
    onOpenUri: (String) -> Unit,
    modifier: Modifier = Modifier,
) {
    FlowRow(
        modifier = modifier.widthIn(max = 160.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
        verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
        repeat(links.size) { index ->
            val link = links[index]
            val onClick =
                remember(link.url, onOpenUri) {
                    { onOpenUri(link.url) }
                }

            FilledTonalIconButton(
                onClick = onClick,
                modifier = Modifier.size(48.dp),
            ) {
                Icon(
                    painter = painterResource(link.iconResId),
                    contentDescription = stringResource(link.labelResId),
                    modifier = Modifier.size(18.dp),
                )
            }
        }
    }
}


