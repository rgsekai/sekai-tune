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
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpHeaders
import io.ktor.http.contentType
import io.ktor.http.isSuccess
import org.json.JSONArray
import org.json.JSONObject

data class RemotePoll(
    val id: String,
    val title: String,
    val question: String,
    val options: List<String>,
    val createdAt: Long,
    val expiresAt: Long,
    val counts: List<Int>,
    val totalVotes: Int,
)

data class PollVoteResult(
    val counts: List<Int>,
    val totalVotes: Int,
    val alreadyVoted: Boolean,
)

object PollChecker {
    private const val POLL_URL = "https://sekaitune.vercel.app/api/poll"
    private val client = HttpClient()

    var lastCheckTime = -1L
        private set

    suspend fun fetchActivePoll(nowMs: Long = System.currentTimeMillis()): Result<RemotePoll?> =
        runCatching {
            val response =
                client.get(POLL_URL) {
                    headers {
                        append(HttpHeaders.CacheControl, "no-cache")
                    }
                }
            lastCheckTime = nowMs
            if (!response.status.isSuccess()) return@runCatching null
            parsePollResponse(response.bodyAsText(), nowMs)
        }

    suspend fun submitVote(
        pollId: String,
        optionIndex: Int,
        installId: String,
    ): Result<PollVoteResult> =
        runCatching {
            val bodyJson =
                JSONObject().apply {
                    put("pollId", pollId)
                    put("optionIndex", optionIndex)
                    put("installId", installId)
                }.toString()

            val response =
                client.post(POLL_URL) {
                    contentType(ContentType.Application.Json)
                    setBody(bodyJson)
                }
            val parsed = JSONObject(response.bodyAsText())
            if (!response.status.isSuccess() || !parsed.optBoolean("ok", false)) {
                throw IllegalStateException(parsed.optString("error", "Vote failed (${response.status.value})"))
            }
            val countsArray = parsed.optJSONArray("counts") ?: JSONArray()
            val counts = List(countsArray.length()) { idx -> countsArray.optInt(idx, 0) }
            PollVoteResult(
                counts = counts,
                totalVotes = parsed.optInt("totalVotes", counts.sum()),
                alreadyVoted = parsed.optBoolean("alreadyVoted", false),
            )
        }

    internal fun parsePollResponse(
        jsonText: String,
        nowMs: Long = System.currentTimeMillis(),
    ): RemotePoll? {
        val root = runCatching { JSONObject(jsonText) }.getOrNull() ?: return null
        val pollObj = root.optJSONObject("poll") ?: return null
        val enabled = pollObj.optBoolean("enabled", false)
        val id = pollObj.optString("id", "").trim()
        val title = pollObj.optString("title", "").trim().ifEmpty { "Community Poll" }
        val question = pollObj.optString("question", "").trim()
        val createdAt = pollObj.optLong("createdAt", 0L)
        val expiresAt = pollObj.optLong("expiresAt", 0L)

        val optionsJson = pollObj.optJSONArray("options") ?: return null
        val options =
            buildList {
                for (i in 0 until optionsJson.length()) {
                    val opt = optionsJson.optString(i, "").trim()
                    if (opt.isNotEmpty()) add(opt)
                }
            }

        if (!enabled || id.isEmpty() || question.isEmpty() || options.size < 2) return null
        if (expiresAt > 0L && nowMs >= expiresAt) return null

        val countsJson = root.optJSONArray("counts")
        val counts =
            List(options.size) { idx ->
                countsJson?.optInt(idx, 0) ?: 0
            }
        val totalVotes = root.optInt("totalVotes", counts.sum())

        return RemotePoll(
            id = id,
            title = title,
            question = question,
            options = options,
            createdAt = createdAt,
            expiresAt = expiresAt,
            counts = counts,
            totalVotes = totalVotes,
        )
    }
}
