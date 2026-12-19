/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.utils

import io.ktor.client.HttpClient
import io.ktor.client.request.get
import io.ktor.client.request.headers
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import io.ktor.http.isSuccess
import org.json.JSONObject

data class RemoteAnnouncement(
    val id: String,
    val enabled: Boolean,
    val title: String,
    val message: String,
    val dismissText: String,
    val actionText: String,
    val actionUrl: String,
    val createdAt: Long,
    val expiresAt: Long,
)

object AnnouncementChecker {
    private const val ANNOUNCEMENT_URL = "https://sekaitune.vercel.app/announcement.json"
    private val client = HttpClient()

    var lastCheckTime = -1L
        private set

    suspend fun fetchActiveAnnouncement(nowMs: Long = System.currentTimeMillis()): Result<RemoteAnnouncement?> =
        runCatching {
            val response =
                client.get(ANNOUNCEMENT_URL) {
                    headers {
                        append(HttpHeaders.CacheControl, "no-cache")
                    }
                }
            lastCheckTime = nowMs
            if (!response.status.isSuccess()) return@runCatching null
            parseAnnouncement(response.bodyAsText(), nowMs)
        }

    internal fun parseAnnouncement(
        jsonText: String,
        nowMs: Long = System.currentTimeMillis(),
    ): RemoteAnnouncement? {
        val obj = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val enabled = obj.optBoolean("enabled", false)
        val id = obj.optString("id", "").trim()
        val title = obj.optString("title", "").trim().ifEmpty { "Sekai Tune" }
        val message = obj.optString("message", "").trim()
        val dismissText = obj.optString("dismissText", "").trim().ifEmpty { "Dismiss" }
        val actionText = obj.optString("actionText", "").trim()
        val actionUrl = obj.optString("actionUrl", "").trim()
        val createdAt = obj.optLong("createdAt", 0L)
        val expiresAt = obj.optLong("expiresAt", 0L)

        if (!enabled || id.isEmpty() || message.isEmpty()) return null
        if (expiresAt > 0L && nowMs >= expiresAt) return null

        return RemoteAnnouncement(
            id = id,
            enabled = enabled,
            title = title,
            message = message,
            dismissText = dismissText,
            actionText = actionText,
            actionUrl = actionUrl,
            createdAt = createdAt,
            expiresAt = expiresAt,
        )
    }
}
