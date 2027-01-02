/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.ui.screens.settings

import android.content.Context
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavController
import moe.rgsekai.sekaitune.BuildConfig
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.constants.AccountChannelHandleKey
import moe.rgsekai.sekaitune.constants.AccountEmailKey
import moe.rgsekai.sekaitune.constants.AccountNameKey
import moe.rgsekai.sekaitune.constants.InnerTubeCookieKey
import moe.rgsekai.sekaitune.innertube.utils.hasYouTubeLoginCookie
import moe.rgsekai.sekaitune.utils.rememberPreference
import moe.rgsekai.sekaitune.viewmodels.HomeViewModel

@Composable
fun buildSettingsGroups(
    navController: NavController,
    isAndroid12OrLater: Boolean,
    hasUpdate: Boolean,
    context: Context,
): List<SettingsGroup> {
    val homeViewModel: HomeViewModel = hiltViewModel()
    val accountNameFromViewModel by homeViewModel.accountName.collectAsStateWithLifecycle()
    val accountImageUrl by homeViewModel.accountImageUrl.collectAsStateWithLifecycle()
    val (accountNamePref) = rememberPreference(AccountNameKey, "")
    val (accountEmail) = rememberPreference(AccountEmailKey, "")
    val (accountChannelHandle) = rememberPreference(AccountChannelHandleKey, "")
    val (innerTubeCookie) = rememberPreference(InnerTubeCookieKey, "")
    val isLoggedIn = remember(innerTubeCookie) { hasYouTubeLoginCookie(innerTubeCookie) }

    val accountTitle =
        if (isLoggedIn) {
            accountNameFromViewModel
                .ifBlank { accountNamePref }
                .ifBlank { stringResource(R.string.account) }
        } else {
            stringResource(R.string.account)
        }
    val accountSubtitle =
        if (isLoggedIn) {
            accountChannelHandle
                .ifBlank { accountEmail }
                .ifBlank { stringResource(R.string.settings_account_subtitle) }
        } else {
            stringResource(R.string.settings_account_subtitle)
        }
    val accountAvatarUrl =
        if (isLoggedIn) {
            accountImageUrl?.takeIf { it.isNotBlank() }
        } else {
            null
        }

    return buildList {
        // 1. Account & Activity Pair
        add(
            SettingsGroup(
                title = stringResource(R.string.account),
                items =
                    listOf(
                        SettingsItem(
                            key = "account",
                            icon = painterResource(R.drawable.account),
                            avatarUrl = accountAvatarUrl,
                            title = accountTitle,
                            subtitle = accountSubtitle,
                            accentColor = Color(0xFF4F8DFD),
                            onClick = { navController.navigate("settings/account") },
                        ),
                        SettingsItem(
                            key = "music_together",
                            icon = painterResource(R.drawable.fire),
                            title = stringResource(R.string.music_together),
                            subtitle = stringResource(R.string.music_together_subtitle),
                            accentColor = Color(0xFF10B981),
                            onClick = { navController.navigate("settings/music_together") },
                        ),
                    ),
            ),
        )

        // 2. Appearance & Visuals Pair
        add(
            SettingsGroup(
                title = stringResource(R.string.appearance),
                items =
                    listOf(
                        SettingsItem(
                            key = "appearance",
                            icon = painterResource(R.drawable.palette),
                            title = stringResource(R.string.appearance),
                            subtitle = stringResource(R.string.settings_appearance_subtitle),
                            accentColor = Color(0xFFEC4899),
                            onClick = { navController.navigate("settings/appearance") },
                        ),
                        SettingsItem(
                            key = "canvas",
                            icon = painterResource(R.drawable.slow_motion_video),
                            title = stringResource(R.string.SekaiTune_canvas),
                            subtitle = stringResource(R.string.canvas_settings_subtitle),
                            accentColor = Color(0xFF8B5CF6),
                            onClick = { navController.navigate("settings/canvas") },
                        ),
                    ),
            ),
        )

        // 3. Audio & Lyrics Pair
        add(
            SettingsGroup(
                title = stringResource(R.string.settings_playback_title),
                items =
                    listOf(
                        SettingsItem(
                            key = "playback",
                            icon = painterResource(R.drawable.music_note),
                            title = stringResource(R.string.settings_playback_title),
                            subtitle = stringResource(R.string.settings_playback_subtitle),
                            accentColor = Color(0xFFFF4D6D),
                            onClick = { navController.navigate("settings/player") },
                        ),
                        SettingsItem(
                            key = "audio_effects",
                            icon = painterResource(R.drawable.waves),
                            title = stringResource(R.string.audio_effects_title),
                            subtitle = stringResource(R.string.audio_effects_desc),
                            accentColor = Color(0xFF06B6D4),
                            onClick = { navController.navigate("settings/audio_effects") },
                        ),
                        SettingsItem(
                            key = "lyrics",
                            icon = painterResource(R.drawable.lyrics),
                            title = stringResource(R.string.lyrics),
                            subtitle = stringResource(R.string.settings_lyrics_subtitle),
                            accentColor = Color(0xFFF59E0B),
                            onClick = { navController.navigate("settings/lyrics") },
                        ),
                    ),
            ),
        )

        // 4. Data & Storage Pair
        add(
            SettingsGroup(
                title = stringResource(R.string.storage),
                items =
                    listOf(
                        SettingsItem(
                            key = "backup_restore",
                            icon = painterResource(R.drawable.backup),
                            title = stringResource(R.string.backup_restore),
                            subtitle = stringResource(R.string.settings_backup_restore_subtitle),
                            accentColor = Color(0xFF3B82F6),
                            onClick = { navController.navigate("settings/backup_restore") },
                        ),
                        SettingsItem(
                            key = "storage",
                            icon = painterResource(R.drawable.storage),
                            title = stringResource(R.string.storage),
                            subtitle = stringResource(R.string.settings_storage_subtitle),
                            accentColor = Color(0xFF6366F1),
                            onClick = { navController.navigate("settings/storage") },
                        ),
                    ),
            ),
        )

        // 5. Intelligence & Advanced Pair
        add(
            SettingsGroup(
                title = stringResource(R.string.advanced),
                items =
                    listOf(
                        SettingsItem(
                            key = "ai_integration",
                            icon = painterResource(R.drawable.ai),
                            title = stringResource(R.string.ai_integration),
                            subtitle = stringResource(R.string.ai_integration_desc),
                            accentColor = Color(0xFFA855F7),
                            onClick = { navController.navigate("settings/ai_integration") },
                        ),
                        SettingsItem(
                            key = "device_integration",
                            icon = painterResource(R.drawable.cast),
                            title = stringResource(R.string.devices_title),
                            subtitle = stringResource(R.string.devices_row_detail),
                            accentColor = Color(0xFF14B8A6),
                            onClick = { navController.navigate("settings/device_integration") },
                        ),
                        SettingsItem(
                            key = "advanced",
                            icon = painterResource(R.drawable.tune),
                            title = stringResource(R.string.advanced),
                            subtitle = stringResource(R.string.settings_advanced_subtitle),
                            accentColor = Color(0xFFF97316),
                            onClick = { navController.navigate("settings/advanced") },
                        ),
                    ),
            ),
        )

        // 6. About & Support Group
        add(
            SettingsGroup(
                title = stringResource(R.string.about),
                items =
                    buildList {
                        if (BuildConfig.UPDATER_AVAILABLE) {
                            add(
                                SettingsItem(
                                    key = "updates",
                                    icon = painterResource(R.drawable.update),
                                    title = stringResource(R.string.updates),
                                    subtitle =
                                        if (hasUpdate) {
                                             stringResource(R.string.new_version_available)
                                        } else {
                                            stringResource(R.string.settings_updates_subtitle)
                                        },
                                    showUpdateIndicator = hasUpdate,
                                    accentColor =
                                        if (hasUpdate) {
                                            Color(0xFFEF4444)
                                        } else {
                                            Color(0xFF22C55E)
                                        },
                                    badge = if (hasUpdate) "v${BuildConfig.VERSION_NAME}" else BuildConfig.VERSION_NAME,
                                    onClick = { navController.navigate("settings/update") },
                                ),
                            )
                        }
                        add(
                            SettingsItem(
                                key = "support",
                                icon = painterResource(R.drawable.attach_money),
                                title = stringResource(R.string.support),
                                subtitle = stringResource(R.string.settings_support_subtitle),
                                accentColor = Color(0xFFEAB308),
                                onClick = { navController.navigate("settings/support") },
                            ),
                        )
                        add(
                            SettingsItem(
                                key = "about",
                                icon = painterResource(R.drawable.info),
                                title = stringResource(R.string.about),
                                subtitle = stringResource(R.string.settings_about_subtitle),
                                accentColor = Color(0xFF64748B),
                                onClick = { navController.navigate("settings/about") },
                            ),
                        )
                    },
            ),
        )
    }
}
