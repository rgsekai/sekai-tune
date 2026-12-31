/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package moe.rgsekai.sekaitune.ui.screens.settings

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.net.toUri
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.foundation.Image
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AppFontPreference
import moe.rgsekai.sekaitune.constants.BackdropBlurAmountKey
import moe.rgsekai.sekaitune.constants.BackdropEnabledKey
import moe.rgsekai.sekaitune.constants.BouncyOverscrollKey
import moe.rgsekai.sekaitune.constants.CropThumbnailToSquareKey
import moe.rgsekai.sekaitune.constants.CustomFontNameKey
import moe.rgsekai.sekaitune.constants.CustomFontUriKey
import moe.rgsekai.sekaitune.constants.DarkModeKey
import moe.rgsekai.sekaitune.constants.FontPreferenceKey
import moe.rgsekai.sekaitune.constants.GridItemSize
import moe.rgsekai.sekaitune.constants.GridItemsSizeKey
import moe.rgsekai.sekaitune.constants.HomeLayoutStyle
import moe.rgsekai.sekaitune.constants.AppWrapperPreset
import moe.rgsekai.sekaitune.constants.AppWrapperPresetKey
import moe.rgsekai.sekaitune.constants.HomeLayoutStyleKey
import moe.rgsekai.sekaitune.ui.theme.wrapper.AppWrapperRegistry
import moe.rgsekai.sekaitune.constants.MiniPlayerBackgroundStyle
import moe.rgsekai.sekaitune.constants.MiniPlayerBackgroundStyleKey
import moe.rgsekai.sekaitune.constants.NavbarStyle
import moe.rgsekai.sekaitune.constants.NavbarStyleKey
import moe.rgsekai.sekaitune.constants.PureBlackKey
import moe.rgsekai.sekaitune.constants.ThemeBackdropMode
import moe.rgsekai.sekaitune.constants.ThemeBackdropModeKey
import moe.rgsekai.sekaitune.constants.ThemeBackdropBlurEnabledKey
import moe.rgsekai.sekaitune.constants.ThemeBackdropBlurStrengthKey
import moe.rgsekai.sekaitune.constants.LiquidGlassGlobalEnabledKey
import moe.rgsekai.sekaitune.constants.LiquidGlassNavBarEnabledKey
import moe.rgsekai.sekaitune.constants.LockscreenAodEnabledKey
import moe.rgsekai.sekaitune.constants.ShowOneLineLyricsKey
import moe.rgsekai.sekaitune.constants.SwipeThumbnailKey
import moe.rgsekai.sekaitune.constants.SwipeToSongKey
import moe.rgsekai.sekaitune.constants.ThumbnailCornerRadiusKey
import moe.rgsekai.sekaitune.ui.component.DefaultDialog
import moe.rgsekai.sekaitune.ui.component.EnumListPreference
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.PreferenceEntry
import moe.rgsekai.sekaitune.ui.component.PreferenceGroup
import moe.rgsekai.sekaitune.ui.component.SwitchPreference
import moe.rgsekai.sekaitune.ui.component.ThumbnailCornerRadiusSelectorButton
import moe.rgsekai.sekaitune.ui.theme.CustomFontLoader
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.rememberEnumPreference
import moe.rgsekai.sekaitune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppearanceSettings(navController: NavController) {
    val context = LocalContext.current
    val (darkMode, onDarkModeChange) =
        rememberEnumPreference(
            DarkModeKey,
            defaultValue = DarkMode.AUTO,
        )
    val (pureBlack, onPureBlackChange) =
        rememberPreference(
            PureBlackKey,
            defaultValue = true,
        )
    val isSystemInDark = isSystemInDarkTheme()
    val useDarkTheme = remember(darkMode, isSystemInDark) {
        if (darkMode == DarkMode.AUTO) isSystemInDark else darkMode == DarkMode.ON
    }
    val (showOneLineLyrics, onShowOneLineLyricsChange) =
        rememberPreference(
            ShowOneLineLyricsKey,
            defaultValue = true,
        )
    val (thumbnailCornerRadius, onThumbnailCornerRadiusChange) =
        rememberPreference(
            key = ThumbnailCornerRadiusKey,
            defaultValue = 16f, // default dp
        )
    val (cropThumbnailToSquare, onCropThumbnailToSquareChange) =
        rememberPreference(
            CropThumbnailToSquareKey,
            defaultValue = false,
        )
    val (miniPlayerBackground, onMiniPlayerBackgroundChange) =
        rememberEnumPreference(
            MiniPlayerBackgroundStyleKey,
            defaultValue = MiniPlayerBackgroundStyle.GLOW,
        )
    val (lockscreenAodEnabled, onLockscreenAodEnabledChange) =
        rememberPreference(LockscreenAodEnabledKey, defaultValue = false)
    var canDrawOverlays by remember { mutableStateOf(Settings.canDrawOverlays(context)) }
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                canDrawOverlays = Settings.canDrawOverlays(context)
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val onLockscreenAodToggle: (Boolean) -> Unit = { enabled ->
        onLockscreenAodEnabledChange(enabled)
        if (enabled && !Settings.canDrawOverlays(context)) {
            Toast.makeText(context, R.string.lockscreen_aod_permission, Toast.LENGTH_LONG).show()
            val ask = Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION, "package:${context.packageName}".toUri())
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            runCatching { context.startActivity(ask) }.recoverCatching {
                context.startActivity(
                    Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri())
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
                )
            }
        }
    }
    val (backdropEnabled, onBackdropEnabledChange) = rememberPreference(BackdropEnabledKey, defaultValue = true)
    val (backdropBlurAmount, onBackdropBlurAmountChange) = rememberPreference(BackdropBlurAmountKey, defaultValue = 60)
    val (themeBackdropMode, onThemeBackdropModeChange) =
        rememberEnumPreference(
            ThemeBackdropModeKey,
            defaultValue = ThemeBackdropMode.GLOW_ANIMATED,
        )
    val (themeBackdropBlurEnabled, onThemeBackdropBlurEnabledChange) =
        rememberPreference(
            ThemeBackdropBlurEnabledKey,
            defaultValue = false,
        )
    val (themeBackdropBlurStrength, onThemeBackdropBlurStrengthChange) =
        rememberPreference(
            ThemeBackdropBlurStrengthKey,
            defaultValue = 60,
        )
    val (fontPreference, onFontPreferenceChange) =
        rememberEnumPreference(
            FontPreferenceKey,
            defaultValue = AppFontPreference.DEFAULT,
        )
    val (customFontUri, onCustomFontUriChange) = rememberPreference(CustomFontUriKey, defaultValue = "")
    val (customFontName, onCustomFontNameChange) = rememberPreference(CustomFontNameKey, defaultValue = "")
    val (swipeThumbnail, onSwipeThumbnailChange) =
        rememberPreference(
            SwipeThumbnailKey,
            defaultValue = true,
        )
    val (gridItemSize, onGridItemSizeChange) =
        rememberEnumPreference(
            GridItemsSizeKey,
            defaultValue = GridItemSize.SMALL,
        )

    val (swipeToSong, onSwipeToSongChange) =
        rememberPreference(
            SwipeToSongKey,
            defaultValue = false,
        )

    val customFontPickerLauncher =
        rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
            if (uri == null) return@rememberLauncherForActivityResult
            if (!CustomFontLoader.isSupportedTtf(context, uri)) {
                Toast.makeText(context, context.getString(R.string.custom_font_invalid), Toast.LENGTH_SHORT).show()
                return@rememberLauncherForActivityResult
            }

            runCatching {
                context.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION,
                )
            }
            if (customFontUri.isNotBlank() && customFontUri != uri.toString()) {
                runCatching {
                    context.contentResolver.releasePersistableUriPermission(
                        Uri.parse(customFontUri),
                        Intent.FLAG_GRANT_READ_URI_PERMISSION,
                    )
                }
            }

            onCustomFontUriChange(uri.toString())
            onCustomFontNameChange(CustomFontLoader.displayName(context, uri))
            onFontPreferenceChange(AppFontPreference.CUSTOM)
        }
    val pickCustomFont =
        remember(customFontPickerLauncher) {
            {
                customFontPickerLauncher.launch(CustomFontLoader.supportedMimeTypes)
            }
        }
    val onFontPreferenceSelected =
        remember(customFontUri, onFontPreferenceChange, pickCustomFont) {
            { value: AppFontPreference ->
                onFontPreferenceChange(value)
                if (value == AppFontPreference.CUSTOM && customFontUri.isBlank()) {
                    pickCustomFont()
                }
            }
        }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.appearance)) },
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
        val topPadding = innerPadding.calculateTopPadding()

        Column(
            Modifier
                .padding(top = topPadding)
                .windowInsetsPadding(LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Horizontal))
                .verticalScroll(rememberScrollState()),
        ) {
            PreferenceGroup(title = stringResource(R.string.theme)) {
                item {
                    EnumListPreference(
                        title = { Text(stringResource(R.string.dark_theme)) },
                        icon = { Icon(painterResource(R.drawable.dark_mode), null) },
                        selectedValue = darkMode,
                        onValueSelected = onDarkModeChange,
                        valueText = {
                            when (it) {
                                DarkMode.ON -> stringResource(R.string.dark_theme_on)
                                DarkMode.OFF -> stringResource(R.string.dark_theme_off)
                                DarkMode.AUTO -> stringResource(R.string.dark_theme_follow_system)
                            }
                        },
                    )
                }

                item(visible = useDarkTheme) {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.pure_black)) },
                        icon = { Icon(painterResource(R.drawable.contrast), null) },
                        checked = pureBlack,
                        onCheckedChange = onPureBlackChange,
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.liquid_glass)) },
                        description = stringResource(R.string.liquid_glass_performance_warning),
                        icon = { Icon(painterResource(R.drawable.tune), null) },
                        onClick = { navController.navigate("settings/appearance/liquid_glass") },
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.app_icon)) },
                        description = stringResource(R.string.app_icon_description),
                        icon = {
                            Image(
                                painter = painterResource(id = R.drawable.sekai_tune),
                                contentDescription = null,
                                modifier = Modifier.size(24.dp).clip(CircleShape),
                            )
                        },
                        onClick = { navController.navigate(route = "settings/appearance/icon") },
                    )
                }

                item {
                    val (selectedWrapper) = rememberEnumPreference(
                        key = AppWrapperPresetKey,
                        defaultValue = AppWrapperPreset.MODERN,
                    )
                    val wrapperLabel = stringResource(AppWrapperRegistry.specFor(selectedWrapper).titleRes)
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.wrappers_title)) },
                        description = wrapperLabel,
                        icon = { Icon(painterResource(R.drawable.layers), null) },
                        onClick = { navController.navigate("settings/appearance/wrappers") },
                    )
                }

                item {
                    val (homeLayoutStyle) = rememberEnumPreference(
                        key = HomeLayoutStyleKey,
                        defaultValue = HomeLayoutStyle.HERO_CARD,
                    )
                    val homeLayoutLabel = when (homeLayoutStyle) {
                        HomeLayoutStyle.HERO_CARD -> stringResource(R.string.home_layout_hero_card)
                        HomeLayoutStyle.LIST_GRID -> stringResource(R.string.home_layout_list_grid)
                        HomeLayoutStyle.BENTO_GRID -> stringResource(R.string.home_layout_bento_grid)
                        HomeLayoutStyle.SHORTCUTS_GRID -> stringResource(R.string.home_layout_shortcuts_grid)
                        HomeLayoutStyle.SPIDER_WEB -> stringResource(R.string.home_layout_spider_web)
                    }
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.home_layout_title)) },
                        description = homeLayoutLabel,
                        icon = { Icon(painterResource(R.drawable.home_outlined), null) },
                        onClick = { navController.navigate("settings/appearance/home") },
                    )
                }

                item {
                    val (navbarStyle) = rememberEnumPreference(
                        key = NavbarStyleKey,
                        defaultValue = NavbarStyle.DEFAULT,
                    )
                    val navbarStyleLabel = when (navbarStyle) {
                        NavbarStyle.DEFAULT -> stringResource(R.string.navbar_style_default)
                        NavbarStyle.EDGE_TO_EDGE -> stringResource(R.string.navbar_style_edge_to_edge)
                        NavbarStyle.GRADIENT -> stringResource(R.string.navbar_style_gradient)
                    }
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.navbar_style)) },
                        description = navbarStyleLabel,
                        icon = { Icon(painterResource(R.drawable.nav_bar), null) },
                        onClick = { navController.navigate("settings/appearance/navbar_style") },
                    )
                }

                item {
                    val (bouncyOverscroll, onBouncyOverscrollChange) =
                        rememberPreference(
                            key = BouncyOverscrollKey,
                            defaultValue = true,
                        )
                    SwitchPreference(
                        title = { Text(stringResource(R.string.bouncy_overscroll)) },
                        description = stringResource(R.string.bouncy_overscroll_desc),
                        icon = { Icon(painterResource(R.drawable.animation), null) },
                        checked = bouncyOverscroll,
                        onCheckedChange = onBouncyOverscrollChange,
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.appearance_section_typography)) {
                item {
                    EnumListPreference(
                        title = { Text(stringResource(R.string.font_preference)) },
                        description = stringResource(R.string.font_preference_desc),
                        icon = { Icon(painterResource(R.drawable.text_fields), null) },
                        selectedValue = fontPreference,
                        onValueSelected = onFontPreferenceSelected,
                        valueText = {
                            when (it) {
                                AppFontPreference.DEFAULT -> stringResource(R.string.font_preference_default)
                                AppFontPreference.SYSTEM -> stringResource(R.string.font_preference_system)
                                AppFontPreference.CUSTOM -> stringResource(R.string.font_preference_custom)
                            }
                        },
                    )
                }

                item(visible = fontPreference == AppFontPreference.CUSTOM) {
                    val customFontDescription =
                        if (customFontName.isNotBlank()) {
                            customFontName
                        } else if (customFontUri.isBlank()) {
                            stringResource(R.string.custom_font_desc)
                        } else {
                            customFontUri
                        }
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.custom_font)) },
                        description = customFontDescription,
                        icon = { Icon(painterResource(R.drawable.text_fields), null) },
                        onClick = pickCustomFont,
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.player)) {
                item {
                    val (savedStyleId) = rememberPreference(
                        key = moe.rgsekai.sekaitune.constants.PlayerDesignStyleKey,
                        defaultValue = moe.rgsekai.sekaitune.ui.player.styles.PlayerStyle.DEFAULT.id,
                    )
                    val activeStyle = remember(savedStyleId) {
                        moe.rgsekai.sekaitune.ui.player.styles.PlayerStyle.fromPreference(savedStyleId)
                    }

                    PreferenceEntry(
                        title = { Text(stringResource(R.string.player_styles_title)) },
                        description = stringResource(activeStyle.displayNameRes),
                        icon = { Icon(painterResource(R.drawable.palette), null) },
                        onClick = { navController.navigate("settings/appearance/styles") },
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.show_one_line_lyrics)) },
                        description = stringResource(R.string.show_one_line_lyrics_desc),
                        icon = { Icon(painterResource(R.drawable.lyrics), null) },
                        checked = showOneLineLyrics,
                        onCheckedChange = onShowOneLineLyricsChange,
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.appearance_section_player_artwork)) {
                item {
                    ThumbnailCornerRadiusSelectorButton(
                        onRadiusSelected = {},
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.crop_thumbnail_to_square)) },
                        description = stringResource(R.string.crop_thumbnail_to_square_desc),
                        icon = { Icon(painterResource(R.drawable.image), null) },
                        checked = cropThumbnailToSquare,
                        onCheckedChange = onCropThumbnailToSquareChange,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.enable_swipe_thumbnail)) },
                        icon = { Icon(painterResource(R.drawable.swipe), null) },
                        checked = swipeThumbnail,
                        onCheckedChange = onSwipeThumbnailChange,
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.appearance_section_mini_player)) {
                item {
                    EnumListPreference(
                        title = { Text(stringResource(R.string.mini_player_background_style)) },
                        icon = { Icon(painterResource(R.drawable.gradient), null) },
                        selectedValue = miniPlayerBackground,
                        onValueSelected = onMiniPlayerBackgroundChange,
                        valueText = {
                            when (it) {
                                MiniPlayerBackgroundStyle.THEME -> stringResource(R.string.follow_theme)
                                MiniPlayerBackgroundStyle.GRADIENT -> stringResource(R.string.gradient)
                                MiniPlayerBackgroundStyle.GLOW -> stringResource(R.string.glow)
                                MiniPlayerBackgroundStyle.LIVE_MESH -> stringResource(R.string.live_mesh)
                                MiniPlayerBackgroundStyle.LIQUID_GLASS -> stringResource(R.string.player_background_liquid_glass)
                            }
                        },
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.appearance_section_ambient)) {
                item {
                    val desc = if (lockscreenAodEnabled && !canDrawOverlays) {
                        stringResource(R.string.lockscreen_aod_permission_needed)
                    } else {
                        stringResource(R.string.lock_screen_subtitle)
                    }
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.lock_screen_title)) },
                        description = desc,
                        icon = { Icon(painterResource(R.drawable.lock), null) },
                        onClick = { navController.navigate("settings/appearance/lock_screen") },
                    )
                }

                item {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.ambient_mode_settings)) },
                        description = stringResource(R.string.ambient_mode_settings_desc),
                        icon = { Icon(painterResource(R.drawable.fullscreen), null) },
                        onClick = { navController.navigate("settings/appearance/ambient_mode") },
                    )
                }
            }

            PreferenceGroup(title = stringResource(R.string.appearance_section_navigation_layout)) {
                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.swipe_song_to_add)) },
                        icon = { Icon(painterResource(R.drawable.swipe), null) },
                        checked = swipeToSong,
                        onCheckedChange = onSwipeToSongChange,
                    )
                }
            }

            Spacer(
                Modifier.windowInsetsPadding(
                    LocalPlayerAwareWindowInsets.current.only(WindowInsetsSides.Bottom)
                ).padding(bottom = SettingsDimensions.ScreenBottomPadding)
            )
        }
    }
}


enum class DarkMode {
    ON,
    OFF,
    AUTO,
}

enum class NavigationTab {
    HOME,
    SEARCH,
    MOODANDGENRES,
    LIBRARY,
}

enum class PlayerTextAlignment {
    SIDED,
    CENTER,
}

enum class LyricsPosition {
    LEFT,
    CENTER,
    RIGHT,
}




