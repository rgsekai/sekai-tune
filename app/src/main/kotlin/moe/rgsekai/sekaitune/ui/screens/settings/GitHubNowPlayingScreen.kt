/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:OptIn(ExperimentalMaterial3Api::class)

package moe.rgsekai.sekaitune.ui.screens.settings

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.credentials.exceptions.GetCredentialCancellationException
import androidx.hilt.lifecycle.viewmodel.compose.hiltViewModel
import androidx.lifecycle.ViewModel
import androidx.navigation.NavController
import coil3.compose.AsyncImage
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.LocalPlayerAwareWindowInsets
import moe.rgsekai.sekaitune.LocalPlayerConnection
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.auth.GoogleAuthHelper
import moe.rgsekai.sekaitune.constants.FirebaseGoogleEmailKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingCustomApiKeyKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingCustomEnabledKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingCustomUrlKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingEnabledKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingThemeKey
import moe.rgsekai.sekaitune.github.GitHubNowPlayingClient
import moe.rgsekai.sekaitune.ui.component.IconButton
import moe.rgsekai.sekaitune.ui.utils.LocalIsTv
import moe.rgsekai.sekaitune.ui.utils.backToMain
import moe.rgsekai.sekaitune.ui.utils.tvFocusOutline
import moe.rgsekai.sekaitune.utils.rememberPreference
import javax.inject.Inject

@HiltViewModel
class GitHubNowPlayingViewModel @Inject constructor(
    val client: GitHubNowPlayingClient,
) : ViewModel()

@Composable
fun GitHubNowPlayingScreen(
    navController: NavController,
    viewModel: GitHubNowPlayingViewModel = hiltViewModel(),
) {
    val context = LocalContext.current
    val isTv = LocalIsTv.current
    val playerInsets = LocalPlayerAwareWindowInsets.current
    val playerConnection = LocalPlayerConnection.current
    val currentMedia by playerConnection?.mediaMetadata?.collectAsState() ?: remember { mutableStateOf(null) }
    val isPlayingNow by playerConnection?.isPlaying?.collectAsState() ?: remember { mutableStateOf(false) }
    val coroutineScope = rememberCoroutineScope()

    val (enabled, onEnabledChange) = rememberPreference(GitHubNowPlayingEnabledKey, false)
    val (theme, onThemeChange) = rememberPreference(GitHubNowPlayingThemeKey, "dark")
    val (cachedGoogleEmail, onCachedGoogleEmailChange) = rememberPreference(FirebaseGoogleEmailKey, "")
    val (customEnabled, onCustomEnabledChange) = rememberPreference(GitHubNowPlayingCustomEnabledKey, false)
    val (customUrlPref, onCustomUrlPrefChange) = rememberPreference(GitHubNowPlayingCustomUrlKey, "")
    val (customApiKeyPref, onCustomApiKeyPrefChange) = rememberPreference(GitHubNowPlayingCustomApiKeyKey, "")

    var customUrlInput by remember(customUrlPref) { mutableStateOf(customUrlPref) }
    var customApiKeyInput by remember(customApiKeyPref) { mutableStateOf(customApiKeyPref) }
    val activeCustomUrl = if (customEnabled) GitHubNowPlayingClient.normalizeBaseUrl(customUrlPref).ifBlank { null } else null
    val isServiceConfigured = viewModel.client.isRelayConfigured || activeCustomUrl != null

    val firebaseAuth = remember { FirebaseAuth.getInstance() }
    var currentUser by remember {
        mutableStateOf(firebaseAuth.currentUser?.takeUnless { it.isAnonymous })
    }
    DisposableEffect(firebaseAuth) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser?.takeUnless { it.isAnonymous }
        }
        firebaseAuth.addAuthStateListener(listener)
        onDispose { firebaseAuth.removeAuthStateListener(listener) }
    }

    var profileId by remember { mutableStateOf("") }
    LaunchedEffect(currentUser?.uid) {
        profileId = viewModel.client.getOrCreateProfileId()
    }
    val quotaStatus by viewModel.client.quotaStatus.collectAsState()
    val ownerStats by viewModel.client.ownerStats.collectAsState()
    LaunchedEffect(enabled, profileId) {
        if (enabled && profileId.isNotBlank() && viewModel.client.isRelayConfigured) {
            viewModel.client.refreshQuotaStatus(profileId)
        }
    }
    LaunchedEffect(quotaStatus?.isOwner, profileId) {
        if (quotaStatus?.isOwner == true && profileId.isNotBlank() && viewModel.client.isRelayConfigured) {
            viewModel.client.refreshOwnerStats(profileId)
        }
    }

    val markdownSnippet = remember(profileId, theme, activeCustomUrl) {
        if (profileId.isBlank()) "" else viewModel.client.buildMarkdownSnippet(profileId, theme, activeCustomUrl)
    }
    val cardUrl = remember(profileId, theme, activeCustomUrl) {
        if (profileId.isBlank()) "" else viewModel.client.buildCardUrl(profileId, theme, activeCustomUrl)
    }

    fun copyToClipboard(label: String, text: String) {
        if (text.isBlank()) return
        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        clipboard.setPrimaryClip(ClipData.newPlainText(label, text))
        Toast.makeText(context, context.getString(R.string.github_now_playing_copied), Toast.LENGTH_SHORT).show()
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            TopAppBar(
                title = { Text(stringResource(R.string.github_now_playing_title)) },
                navigationIcon = {
                    IconButton(
                        onClick = navController::navigateUp,
                        onLongClick = navController::backToMain,
                        modifier = if (isTv) Modifier.tvFocusOutline() else Modifier,
                    ) {
                        Icon(
                            painter = painterResource(R.drawable.arrow_back),
                            contentDescription = null,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(playerInsets.only(WindowInsetsSides.Horizontal)),
            contentPadding = PaddingValues(
                start = 16.dp,
                top = innerPadding.calculateTopPadding() + 8.dp,
                end = 16.dp,
                bottom = SettingsDimensions.ScreenBottomPadding + playerInsets.asPaddingValues().calculateBottomPadding(),
            ),
            verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
            item {
                ExpressiveSectionCard(title = stringResource(R.string.github_now_playing_preview_title)) {
                    Box(modifier = Modifier.padding(16.dp)) {
                        GitHubCardPreview(
                            title = currentMedia?.title?.takeIf { it.isNotBlank() } ?: "Sekai Tune",
                            subtitle = currentMedia?.let { meta ->
                                listOfNotNull(
                                    meta.artists.joinToString(", ") { it.name }.takeIf { it.isNotBlank() },
                                    meta.album?.title?.takeIf { it.isNotBlank() },
                                ).joinToString(" • ").ifBlank { "Playing on Sekai Tune" }
                            } ?: "Play a track to see live preview",
                            artworkUrl = currentMedia?.thumbnailUrl,
                            isPlaying = currentMedia != null && isPlayingNow,
                            hasTrack = currentMedia != null,
                            isLightTheme = theme == "light",
                        )
                    }
                }
            }

            if (!isServiceConfigured) {
                item {
                    ExpressiveSectionCard(title = stringResource(R.string.scrobble_not_configured_title)) {
                        Text(
                            text = stringResource(R.string.github_now_playing_unconfigured),
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(16.dp),
                        )
                    }
                }
            }

            item {
                ExpressiveSectionCard(title = stringResource(R.string.settings)) {
                    ExpressiveSwitchRow(
                        icon = painterResource(R.drawable.github),
                        title = stringResource(R.string.github_now_playing_toggle_title),
                        subtitle = stringResource(R.string.github_now_playing_toggle_desc),
                        checked = enabled,
                        onCheckedChange = onEnabledChange,
                    )

                    ExpressiveDivider()

                    ExpressiveSwitchRow(
                        icon = painterResource(R.drawable.dark_mode),
                        title = stringResource(R.string.github_now_playing_theme_title),
                        subtitle = stringResource(R.string.github_now_playing_theme_desc),
                        checked = theme == "light",
                        onCheckedChange = { isLight ->
                            onThemeChange(if (isLight) "light" else "dark")
                        },
                    )

                    if (enabled && isServiceConfigured) {
                        ExpressiveDivider()

                        val statusSubtitle = when (val status = quotaStatus) {
                            null -> stringResource(R.string.github_now_playing_status_checking)
                            else -> when {
                                status.isOwner || status.tier == "unlimited" ->
                                    stringResource(R.string.github_now_playing_status_unlimited)
                                status.tier == "limit_reached" ->
                                    stringResource(R.string.github_now_playing_status_limit)
                                status.tier == "cooldown_5m" || status.tier == "cooldown_2m" ->
                                    stringResource(
                                        R.string.github_now_playing_status_throttled,
                                        status.usedPercent,
                                        (status.cooldownSec / 60).coerceAtLeast(1),
                                    )
                                else ->
                                    stringResource(R.string.github_now_playing_status_active)
                            }
                        }

                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.sync),
                            title = stringResource(R.string.github_now_playing_status_title),
                            subtitle = statusSubtitle,
                            onClick = {
                                if (profileId.isNotBlank()) {
                                    coroutineScope.launch {
                                        viewModel.client.refreshQuotaStatus(profileId)
                                        if (quotaStatus?.isOwner == true) {
                                            viewModel.client.refreshOwnerStats(profileId)
                                        }
                                    }
                                }
                            },
                        )
                    }
                }
            }

            if (quotaStatus?.isOwner == true) {
                item {
                    ExpressiveSectionCard(title = stringResource(R.string.github_now_playing_owner_section)) {
                        val stats = ownerStats
                        if (stats != null) {
                            Text(
                                text = stringResource(
                                    R.string.github_now_playing_owner_summary,
                                    stats.dayKey,
                                    stats.uptimeMinutes,
                                    stats.dailyNonOwnerWrites,
                                    stats.dailyBudget,
                                    stats.usedPercent,
                                    stats.dailyOwnerWrites,
                                    stats.cacheHits,
                                    stats.cacheMisses,
                                    stats.cacheEntries,
                                    stats.svgRequests,
                                    stats.jsonRequests,
                                ),
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                            )
                            ExpressiveDivider()
                        }
                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.sync),
                            title = stringResource(R.string.github_now_playing_owner_refresh),
                            onClick = {
                                if (profileId.isNotBlank()) {
                                    coroutineScope.launch {
                                        viewModel.client.refreshOwnerStats(profileId)
                                    }
                                }
                            },
                        )
                    }
                }
            }

            item {
                ExpressiveSectionCard(title = stringResource(R.string.github_now_playing_account_section)) {
                    val user = currentUser
                    if (user == null) {
                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.ic_google_logo_color),
                            title = stringResource(R.string.github_now_playing_google_sign_in),
                            subtitle = stringResource(R.string.github_now_playing_google_sign_in_desc),
                            tintIcon = false,
                            onClick = {
                                coroutineScope.launch {
                                    GoogleAuthHelper.signInWithGoogle(
                                        context = context,
                                        onSuccess = {
                                            currentUser = firebaseAuth.currentUser?.takeUnless { it.isAnonymous }
                                        },
                                        onError = { e ->
                                            if (e !is GetCredentialCancellationException) {
                                                Toast.makeText(
                                                    context,
                                                    e.localizedMessage ?: context.getString(R.string.auth_sign_in_failed),
                                                    Toast.LENGTH_SHORT,
                                                ).show()
                                            }
                                        },
                                    )
                                }
                            },
                        )
                    } else {
                        val displayName = user.displayName?.takeIf { it.isNotBlank() }
                            ?: stringResource(R.string.account_google_user)
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            if (user.photoUrl != null) {
                                AsyncImage(
                                    model = user.photoUrl,
                                    placeholder = painterResource(R.drawable.person),
                                    error = painterResource(R.drawable.person),
                                    fallback = painterResource(R.drawable.person),
                                    contentDescription = stringResource(R.string.account_profile_picture),
                                    contentScale = ContentScale.Crop,
                                    modifier = Modifier
                                        .size(42.dp)
                                        .clip(CircleShape),
                                )
                            } else {
                                Icon(
                                    painter = painterResource(R.drawable.person),
                                    contentDescription = stringResource(R.string.account_profile_picture),
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(42.dp),
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(
                                modifier = Modifier.weight(1f),
                                verticalArrangement = Arrangement.Center,
                            ) {
                                Text(
                                    text = displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                )
                                val displayEmail = cachedGoogleEmail.ifBlank { user.email.orEmpty() }
                                if (displayEmail.isNotBlank()) {
                                    Text(
                                        text = displayEmail,
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                    )
                                }
                            }
                        }

                        ExpressiveDivider()

                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.logout),
                            title = stringResource(R.string.action_logout),
                            accent = MaterialTheme.colorScheme.error,
                            onClick = {
                                onCachedGoogleEmailChange("")
                                firebaseAuth.signOut()
                            },
                        )
                    }

                    ExpressiveDivider()

                    Text(
                        text = stringResource(R.string.github_now_playing_google_note),
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                    )
                }
            }

            item {
                ExpressiveSectionCard(title = stringResource(R.string.github_now_playing_custom_section)) {
                    ExpressiveSwitchRow(
                        icon = painterResource(R.drawable.link),
                        title = stringResource(R.string.github_now_playing_custom_toggle),
                        subtitle = stringResource(R.string.github_now_playing_custom_toggle_desc),
                        checked = customEnabled,
                        onCheckedChange = onCustomEnabledChange,
                    )

                    if (customEnabled) {
                        ExpressiveDivider()

                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp),
                        ) {
                            OutlinedTextField(
                                value = customUrlInput,
                                onValueChange = { customUrlInput = it },
                                label = { Text(stringResource(R.string.github_now_playing_custom_url_label)) },
                                placeholder = { Text(stringResource(R.string.github_now_playing_custom_url_hint)) },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            OutlinedTextField(
                                value = customApiKeyInput,
                                onValueChange = { customApiKeyInput = it },
                                label = { Text(stringResource(R.string.github_now_playing_custom_key_label)) },
                                singleLine = true,
                                visualTransformation = PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password),
                                modifier = Modifier.fillMaxWidth(),
                            )

                            Button(
                                onClick = {
                                    val normalized = GitHubNowPlayingClient.normalizeBaseUrl(customUrlInput)
                                    if (normalized.isBlank()) {
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.github_now_playing_custom_invalid_url),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    } else {
                                        onCustomUrlPrefChange(normalized)
                                        onCustomApiKeyPrefChange(customApiKeyInput.trim())
                                        Toast.makeText(
                                            context,
                                            context.getString(R.string.github_now_playing_custom_saved),
                                            Toast.LENGTH_SHORT,
                                        ).show()
                                    }
                                },
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(stringResource(R.string.github_now_playing_custom_save))
                            }
                        }
                    }
                }
            }

            if (markdownSnippet.isNotBlank()) {
                item {
                    ExpressiveSectionCard(title = stringResource(R.string.github_now_playing_markdown_section)) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp),
                        ) {
                            Surface(
                                color = MaterialTheme.colorScheme.surfaceContainerHighest,
                                shape = MaterialTheme.shapes.medium,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Text(
                                    text = markdownSnippet,
                                    style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(12.dp),
                                )
                            }
                        }

                        ExpressiveDivider()

                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.copy),
                            title = stringResource(R.string.github_now_playing_copy_markdown),
                            subtitle = stringResource(R.string.github_now_playing_desc),
                            onClick = { copyToClipboard("Sekai Tune GitHub Markdown", markdownSnippet) },
                        )

                        ExpressiveDivider()

                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.link),
                            title = stringResource(R.string.github_now_playing_copy_url),
                            subtitle = cardUrl,
                            onClick = { copyToClipboard("Sekai Tune SVG URL", cardUrl) },
                        )

                        ExpressiveDivider()

                        ExpressiveActionRow(
                            icon = painterResource(R.drawable.info),
                            title = stringResource(R.string.github_now_playing_guide_title),
                            subtitle = stringResource(R.string.github_now_playing_guide_desc),
                            onClick = {
                                val intent = Intent(
                                    Intent.ACTION_VIEW,
                                    Uri.parse("https://github.com/rgsekai/sekai-tune/blob/main/docs/GITHUB_NOW_PLAYING.md"),
                                )
                                context.startActivity(intent)
                            },
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun GitHubCardPreview(
    title: String,
    subtitle: String,
    artworkUrl: String?,
    isPlaying: Boolean,
    hasTrack: Boolean,
    isLightTheme: Boolean,
) {
    val bgColor = if (isLightTheme) Color(0xFFFFFFFF) else Color(0xFF0D1117)
    val borderColor = if (isLightTheme) Color(0xFFD0D7DE) else Color(0xFF30363D)
    val artBgColor = if (isLightTheme) Color(0xFFF6F8FA) else Color(0xFF161B22)
    val titleColor = if (isLightTheme) Color(0xFF1F2328) else Color(0xFFF0F6FC)
    val subtitleColor = if (isLightTheme) Color(0xFF656D76) else Color(0xFF8B949E)
    val mutedColor = if (isLightTheme) Color(0xFF8C959F) else Color(0xFF6E7681)
    val accentGreen = Color(0xFF1DB954)

    val statusText = when {
        !hasTrack -> "SEKAI TUNE"
        isPlaying -> "NOW PLAYING"
        else -> "LAST PLAYED"
    }

    Surface(
        color = bgColor,
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, borderColor),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Box(
                modifier = Modifier
                    .size(80.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .background(artBgColor),
                contentAlignment = Alignment.Center,
            ) {
                if (!artworkUrl.isNullOrBlank()) {
                    AsyncImage(
                        model = artworkUrl,
                        contentDescription = title,
                        contentScale = ContentScale.Crop,
                        modifier = Modifier.fillMaxSize(),
                    )
                } else {
                    Icon(
                        painter = painterResource(R.drawable.music_note),
                        contentDescription = null,
                        tint = subtitleColor,
                        modifier = Modifier.size(32.dp),
                    )
                }
            }

            Spacer(modifier = Modifier.width(14.dp))

            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(4.dp),
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    Box(
                        modifier = Modifier
                            .size(7.dp)
                            .clip(CircleShape)
                            .background(if (isPlaying) accentGreen else subtitleColor),
                    )
                    Text(
                        text = statusText,
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 0.8.sp,
                        color = if (isPlaying) accentGreen else subtitleColor,
                    )
                }

                Text(
                    text = title,
                    fontSize = 16.sp,
                    lineHeight = 20.sp,
                    fontWeight = FontWeight.Bold,
                    color = titleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Text(
                    text = subtitle,
                    fontSize = 12.sp,
                    lineHeight = 16.sp,
                    color = subtitleColor,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )

                Box(modifier = Modifier.fillMaxWidth()) {
                    Text(
                        text = "Sekai Tune",
                        fontSize = 10.sp,
                        lineHeight = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = mutedColor,
                        modifier = Modifier.align(Alignment.CenterEnd),
                    )
                }
            }
        }
    }
}
