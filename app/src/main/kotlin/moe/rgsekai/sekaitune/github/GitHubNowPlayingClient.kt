/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.github

import android.content.Context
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

    val baseUrl: String
        get() = BuildConfig.RELAY_SERVICE_URL.trim().trimEnd('/')

    private val apiKey: String
        get() = BuildConfig.RELAY_SERVICE_API_KEY.trim()

    val isRelayConfigured: Boolean
        get() = baseUrl.isNotBlank() && apiKey.isNotBlank()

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
        if (!isRelayConfigured || uid.isBlank()) return@withContext
        try {
            val request = Request.Builder()
                .url("$baseUrl/owner-stats?uid=$uid")
                .addHeader("X-Relay-Key", apiKey)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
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
        if (!isRelayConfigured || uid.isBlank()) return@withContext
        try {
            val request = Request.Builder()
                .url("$baseUrl/now-playing-status?uid=$uid")
                .addHeader("X-Relay-Key", apiKey)
                .get()
                .build()
            httpClient.newCall(request).execute().use { response ->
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

    fun buildCardUrl(uid: String, theme: String = "dark"): String {
        val cleanBase = baseUrl.ifBlank { "https://your-relay-service.onrender.com" }
        val cleanTheme = if (theme == "light") "light" else "dark"
        return "$cleanBase/now-playing/$uid.svg?theme=$cleanTheme"
    }

    fun buildMarkdownSnippet(uid: String, theme: String = "dark"): String {
        val url = buildCardUrl(uid, theme)
        return "![Sekai Tune Now Playing]($url)"
    }

    suspend fun updatePlayback(
        metadata: MediaMetadata?,
        durationSec: Int,
        isPlaying: Boolean,
    ) = withContext(Dispatchers.IO) {
        if (metadata == null || metadata.title.isBlank()) return@withContext
        if (!isRelayConfigured) return@withContext

        val prefs = context.dataStore.data.first()
        val enabled = prefs[GitHubNowPlayingEnabledKey] ?: false
        if (!enabled) return@withContext

        val artist = metadata.artists.joinToString(", ") { it.name }.trim()
        val album = metadata.album?.title?.trim().orEmpty()
        val signature = "${metadata.id}|${metadata.title}|$artist|$isPlaying"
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

            val request = Request.Builder()
                .url("$baseUrl/now-playing")
                .addHeader("X-Relay-Key", apiKey)
                .post(payload.toRequestBody(jsonMediaType))
                .build()

            httpClient.newCall(request).execute().use { response ->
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
}
