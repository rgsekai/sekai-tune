/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.TouchApp
import androidx.compose.material.icons.rounded.WbSunny
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.aod.LockScreenAccess
import moe.rgsekai.sekaitune.constants.LockScreenAnimatedArtworkKey
import moe.rgsekai.sekaitune.constants.LockScreenKeepAwakeKey
import moe.rgsekai.sekaitune.constants.LockScreenLargeClockKey
import moe.rgsekai.sekaitune.constants.LockScreenQuickActionsKey
import moe.rgsekai.sekaitune.constants.LockScreenShowWhenPausedKey
import moe.rgsekai.sekaitune.constants.LockScreenTallArtworkKey
import moe.rgsekai.sekaitune.constants.LockscreenAodEnabledKey
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.component.PreferenceEntry
import moe.rgsekai.sekaitune.ui.component.PreferenceGroup
import moe.rgsekai.sekaitune.ui.component.SwitchPreference
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.utils.rememberPreference

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LockScreenSettings(navController: NavController) {
    val context = LocalContext.current
    val lifecycle = LocalLifecycleOwner.current.lifecycle

    val (lockScreenEnabled, onLockScreenEnabledChange) =
        rememberPreference(LockscreenAodEnabledKey, defaultValue = false)
    val (showWhenPaused, onShowWhenPausedChange) =
        rememberPreference(LockScreenShowWhenPausedKey, defaultValue = false)
    val (largeClock, onLargeClockChange) =
        rememberPreference(LockScreenLargeClockKey, defaultValue = true)
    val (animatedArtwork, onAnimatedArtworkChange) =
        rememberPreference(LockScreenAnimatedArtworkKey, defaultValue = true)
    val (tallArtwork, onTallArtworkChange) =
        rememberPreference(LockScreenTallArtworkKey, defaultValue = true)
    val (quickActions, onQuickActionsChange) =
        rememberPreference(LockScreenQuickActionsKey, defaultValue = true)
    val (keepAwake, onKeepAwakeChange) =
        rememberPreference(LockScreenKeepAwakeKey, defaultValue = false)

    var lockAccess by remember { mutableStateOf(LockScreenAccess.granted(context)) }
    var enableOnReturn by rememberSaveable { mutableStateOf(false) }

    DisposableEffect(lifecycle) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                lockAccess = LockScreenAccess.granted(context)
                if (enableOnReturn) {
                    enableOnReturn = false
                    if (lockAccess) {
                        onLockScreenEnabledChange(true)
                    }
                }
            }
        }
        lifecycle.addObserver(observer)
        onDispose { lifecycle.removeObserver(observer) }
    }

    val setLockScreenPlayer: (Boolean) -> Unit = { on ->
        when {
            !on -> onLockScreenEnabledChange(false)
            lockAccess -> onLockScreenEnabledChange(true)
            else -> {
                enableOnReturn = true
                LockScreenAccess.openNextMissing(context)
            }
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.lock_screen_title)) },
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
                .verticalScroll(rememberScrollState()),
        ) {
            PreferenceGroup {
                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.lock_screen_player)) },
                        description = stringResource(R.string.lock_screen_player_subtitle),
                        icon = { Icon(painterResource(R.drawable.lock), null) },
                        checked = lockScreenEnabled,
                        onCheckedChange = setLockScreenPlayer,
                    )
                }

                item(visible = lockScreenEnabled && !lockAccess) {
                    PreferenceEntry(
                        title = { Text(stringResource(R.string.lock_screen_player_permission)) },
                        description = stringResource(R.string.lock_screen_player_permission_subtitle),
                        icon = { Icon(painterResource(R.drawable.lock_open), null) },
                        onClick = { LockScreenAccess.openNextMissing(context) },
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.lock_screen_when_paused)) },
                        description = stringResource(R.string.lock_screen_when_paused_subtitle),
                        icon = { Icon(painterResource(R.drawable.play), null) },
                        checked = showWhenPaused,
                        onCheckedChange = onShowWhenPausedChange,
                        isEnabled = lockScreenEnabled,
                    )
                }

                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .alpha(if (lockScreenEnabled) 1f else 0.5f),
                    ) {
                        PreferenceEntry(
                            title = { Text(stringResource(R.string.lock_screen_clock)) },
                            description = stringResource(R.string.lock_screen_clock_subtitle),
                            icon = { Icon(painterResource(R.drawable.timer), null) },
                            onClick = {},
                        )
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 20.dp)
                                .padding(bottom = 12.dp)
                                .clip(RoundedCornerShape(18.dp))
                                .background(MaterialTheme.colorScheme.surfaceContainerHighest)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                        ) {
                            listOf(
                                true to R.string.lock_screen_clock_large,
                                false to R.string.lock_screen_clock_compact,
                            ).forEach { (isLargeOption, labelRes) ->
                                val selected = largeClock == isLargeOption
                                Box(
                                    modifier = Modifier
                                        .weight(1f)
                                        .clip(RoundedCornerShape(14.dp))
                                        .background(
                                            if (selected) {
                                                MaterialTheme.colorScheme.primary.copy(alpha = 0.22f)
                                            } else {
                                                MaterialTheme.colorScheme.surfaceContainerHighest
                                            },
                                        )
                                        .clickable(enabled = lockScreenEnabled) {
                                            onLargeClockChange(isLargeOption)
                                        }
                                        .padding(vertical = 10.dp),
                                    contentAlignment = Alignment.Center,
                                ) {
                                    Text(
                                        text = stringResource(labelRes),
                                        style = MaterialTheme.typography.labelLarge,
                                        fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium,
                                        color = if (selected) {
                                            MaterialTheme.colorScheme.onSurface
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        },
                                        textAlign = TextAlign.Center,
                                    )
                                }
                            }
                        }
                    }
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.lock_screen_animated_artwork)) },
                        description = stringResource(R.string.lock_screen_animated_artwork_subtitle),
                        icon = { Icon(painterResource(R.drawable.motion_photos_on), null) },
                        checked = animatedArtwork,
                        onCheckedChange = onAnimatedArtworkChange,
                        isEnabled = lockScreenEnabled,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.lock_screen_tall_artwork)) },
                        description = stringResource(R.string.lock_screen_tall_artwork_subtitle),
                        icon = { Icon(painterResource(R.drawable.fullscreen), null) },
                        checked = tallArtwork,
                        onCheckedChange = onTallArtworkChange,
                        isEnabled = lockScreenEnabled,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.lock_screen_quick_actions)) },
                        description = stringResource(R.string.lock_screen_quick_actions_subtitle),
                        icon = { Icon(Icons.Rounded.TouchApp, null) },
                        checked = quickActions,
                        onCheckedChange = onQuickActionsChange,
                        isEnabled = lockScreenEnabled,
                    )
                }

                item {
                    SwitchPreference(
                        title = { Text(stringResource(R.string.lock_screen_keep_awake)) },
                        description = stringResource(R.string.lock_screen_keep_awake_subtitle),
                        icon = { Icon(Icons.Rounded.WbSunny, null) },
                        checked = keepAwake,
                        onCheckedChange = onKeepAwakeChange,
                        isEnabled = lockScreenEnabled,
                    )
                }
            }

            Spacer(Modifier.height(12.dp))
            Text(
                text = stringResource(R.string.lock_screen_footer),
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp),
            )
            Spacer(Modifier.height(SettingsDimensions.ScreenBottomPadding))
        }
    }
}
