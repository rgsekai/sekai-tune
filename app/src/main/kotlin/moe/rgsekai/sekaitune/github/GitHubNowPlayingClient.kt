/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.github

import android.content.Context
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import com.google.firebase.auth.FirebaseAuth
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.BuildConfig
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingCustomApiKeyKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingCustomEnabledKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingCustomUrlKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingEnabledKey
import moe.rgsekai.sekaitune.constants.GitHubNowPlayingUserIdKey
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.utils.dataStore
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import timber.log.Timber
import java.util.UUID
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

data class NowPlayingQuotaStatus(
    val tier: String,
    val usedPercent: Int,
    val cooldownSec: Int,
    val retryAfterSec: Int,
    val isOwner: Boolean,
)

data class OwnerRelayStats(
    val dayKey: String,
    val dailyNonOwnerWrites: Int,
    val dailyBudget: Int,
    val usedPercent: Int,
    val dailyOwnerWrites: Int,
    val cacheHits: Int,
    val cacheMisses: Int,
    val cacheEntries: Int,
    val svgRequests: Int,
    val jsonRequests: Int,
    val uptimeMinutes: Int,
)

@Singleton
class GitHubNowPlayingClient @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val httpClient: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(15, TimeUnit.SECONDS)
            .writeTimeout(15, TimeUnit.SECONDS)
            .build()
    }

    private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

    data class ResolvedEndpoint(
        val baseUrl: String,
        val apiKey: String,
        val isCustom: Boolean,
    )

    val defaultBaseUrl: String
        get() = BuildConfig.RELAY_SERVICE_URL.trim().trimEnd('/')

    private val defaultApiKey: String
        get() = BuildConfig.RELAY_SERVICE_API_KEY.trim()

    val isRelayConfigured: Boolean
        get() = defaultBaseUrl.isNotBlank() && defaultApiKey.isNotBlank()

    fun resolveEndpoint(prefs: Preferences): ResolvedEndpoint {
        val useCustom = prefs[GitHubNowPlayingCustomEnabledKey] ?: false
        if (useCustom) {
            val customUrl = normalizeBaseUrl(prefs[GitHubNowPlayingCustomUrlKey].orEmpty())
            val customKey = prefs[GitHubNowPlayingCustomApiKeyKey]?.trim().orEmpty()
            if (customUrl.isNotBlank()) {
                return ResolvedEndpoint(baseUrl = customUrl, apiKey = customKey, isCustom = true)
            }
        }
        return ResolvedEndpoint(baseUrl = defaultBaseUrl, apiKey = defaultApiKey, isCustom = false)
    }

    @Volatile
    private var lastSignature: String? = null

    private val _quotaStatus = MutableStateFlow<NowPlayingQuotaStatus?>(null)
    val quotaStatus: StateFlow<NowPlayingQuotaStatus?> = _quotaStatus.asStateFlow()

    private val _ownerStats = MutableStateFlow<OwnerRelayStats?>(null)
    val ownerStats: StateFlow<OwnerRelayStats?> = _ownerStats.asStateFlow()

    private fun parseQuotaFromBody(rawBody: String) {
        if (rawBody.isBlank()) return
        runCatching {
            val root = JSONObject(rawBody)
            val q = root.optJSONObject("quota") ?: return@runCatching
            _quotaStatus.value = NowPlayingQuotaStatus(
                tier = q.optString("tier", "open"),
                usedPercent = q.optInt("usedPercent", 0),
                cooldownSec = q.optInt("cooldownSec", 0),
                retryAfterSec = q.optInt("retryAfterSec", 0),
                isOwner = q.optBoolean("isOwner", false),
            )
        }
    }

    suspend fun refreshOwnerStats(uid: String) = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext
        val prefs = context.dataStore.data.first()
        val endpoint = resolveEndpoint(prefs)
        if (endpoint.baseUrl.isBlank()) return@withContext
        try {
            val requestBuilder = Request.Builder()
                .url("${endpoint.baseUrl}/owner-stats?uid=$uid")
                .get()
            if (endpoint.apiKey.isNotBlank()) {
                requestBuilder.addHeader("X-Relay-Key", endpoint.apiKey)
            }
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful && body.isNotBlank()) {
                    val json = JSONObject(body)
                    _ownerStats.value = OwnerRelayStats(
                        dayKey = json.optString("dayKey", ""),
                        dailyNonOwnerWrites = json.optInt("dailyNonOwnerWrites", 0),
                        dailyBudget = json.optInt("dailyBudget", 12000),
                        usedPercent = json.optInt("usedPercent", 0),
                        dailyOwnerWrites = json.optInt("dailyOwnerWrites", 0),
                        cacheHits = json.optInt("cacheHits", 0),
                        cacheMisses = json.optInt("cacheMisses", 0),
                        cacheEntries = json.optInt("cacheEntries", 0),
                        svgRequests = json.optInt("svgRequests", 0),
                        jsonRequests = json.optInt("jsonRequests", 0),
                        uptimeMinutes = json.optInt("uptimeMinutes", 0),
                    )
                } else if (response.code == 403) {
                    _ownerStats.value = null
                }
            }
        } catch (t: Throwable) {
            Timber.tag("GitHubNowPlaying").w(t, "Failed to fetch owner relay stats")
        }
    }

    suspend fun refreshQuotaStatus(uid: String) = withContext(Dispatchers.IO) {
        if (uid.isBlank()) return@withContext
        val prefs = context.dataStore.data.first()
        val endpoint = resolveEndpoint(prefs)
        if (endpoint.baseUrl.isBlank() || (!endpoint.isCustom && endpoint.apiKey.isBlank())) return@withContext
        try {
            val requestBuilder = Request.Builder()
                .url("${endpoint.baseUrl}/now-playing-status?uid=$uid")
                .get()
            if (endpoint.apiKey.isNotBlank()) {
                requestBuilder.addHeader("X-Relay-Key", endpoint.apiKey)
            }
            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                if (response.isSuccessful) {
                    parseQuotaFromBody(body)
                }
            }
        } catch (t: Throwable) {
            Timber.tag("GitHubNowPlaying").w(t, "Failed to fetch GitHub Now Playing quota status")
        }
    }

    suspend fun getOrCreateProfileId(): String {
        val firebaseUser = FirebaseAuth.getInstance().currentUser
        val firebaseUid = firebaseUser?.takeUnless { it.isAnonymous }?.uid?.trim()
        if (!firebaseUid.isNullOrBlank()) {
            return firebaseUid
        }
        val prefs = context.dataStore.data.first()
        val existing = prefs[GitHubNowPlayingUserIdKey]?.trim()
        if (!existing.isNullOrBlank()) {
            return existing
        }
        val generated = "st_${UUID.randomUUID().toString().replace("-", "").take(16)}"
        context.dataStore.edit { it[GitHubNowPlayingUserIdKey] = generated }
        return generated
    }

    fun buildCardUrl(uid: String, theme: String = "dark", customBaseUrl: String? = null): String {
        val customNormalized = customBaseUrl?.let(::normalizeBaseUrl).orEmpty()
        val cleanBase = customNormalized.ifBlank { defaultBaseUrl }.ifBlank { "https://your-relay-service.onrender.com" }
        val cleanTheme = if (theme == "light") "light" else "dark"
        return "$cleanBase/now-playing/$uid.svg?theme=$cleanTheme"
    }

    fun buildMarkdownSnippet(uid: String, theme: String = "dark", customBaseUrl: String? = null): String {
        val url = buildCardUrl(uid, theme, customBaseUrl)
        return "![Sekai Tune Now Playing]($url)"
    }

    suspend fun updatePlayback(
        metadata: MediaMetadata?,
        durationSec: Int,
        isPlaying: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (metadata == null || metadata.title.isBlank()) return@withContext

        val prefs = context.dataStore.data.first()
        val enabled = prefs[GitHubNowPlayingEnabledKey] ?: false
        if (!enabled) return@withContext

        val endpoint = resolveEndpoint(prefs)
        if (endpoint.baseUrl.isBlank() || (!endpoint.isCustom && endpoint.apiKey.isBlank())) return@withContext

        val artist = metadata.artists.joinToString(", ") { it.name }.trim()
        val album = metadata.album?.title?.trim().orEmpty()
        val signature = "${endpoint.baseUrl}|${metadata.id}|${metadata.title}|$artist|$isPlaying"
        if (signature == lastSignature) return@withContext
        lastSignature = signature

        val uid = getOrCreateProfileId()
        try {
            val payload = JSONObject().apply {
                put("uid", uid)
                put("title", metadata.title.trim())
                put("artist", artist)
                put("album", album)
                put("artworkUrl", metadata.thumbnailUrl.orEmpty())
                put("durationSec", durationSec.coerceAtLeast(0))
                put("isPlaying", isPlaying)
            }.toString()

            val requestBuilder = Request.Builder()
                .url("${endpoint.baseUrl}/now-playing")
                .post(payload.toRequestBody(jsonMediaType))
            if (endpoint.apiKey.isNotBlank()) {
                requestBuilder.addHeader("X-Relay-Key", endpoint.apiKey)
            }

            httpClient.newCall(requestBuilder.build()).execute().use { response ->
                val body = response.body?.string().orEmpty()
                parseQuotaFromBody(body)
                if (!response.isSuccessful) {
                    Timber.tag("GitHubNowPlaying").w(
                        "Failed to update now playing (HTTP ${response.code}): $body"
                    )
                }
            }
        } catch (t: Throwable) {
            Timber.tag("GitHubNowPlaying").w(t, "Error updating GitHub Now Playing")
        }
    }

    companion object {
        fun normalizeBaseUrl(rawUrl: String): String {
            val trimmed = rawUrl.trim().trimEnd('/')
            return if (trimmed.startsWith("https://") || trimmed.startsWith("http://")) {
                trimmed
            } else {
                ""
            }
        }
    }
}
