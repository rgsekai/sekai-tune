/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.radio

import io.ktor.client.HttpClient
import io.ktor.client.engine.okhttp.OkHttp
import io.ktor.client.plugins.HttpTimeout
import io.ktor.client.plugins.defaultRequest
import io.ktor.client.request.get
import io.ktor.client.request.header
import io.ktor.client.request.parameter
import io.ktor.client.statement.bodyAsText
import io.ktor.http.HttpHeaders
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.Json
import moe.rgsekai.sekaitune.BuildConfig
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class RadioBrowserApi @Inject constructor() {

    private val jsonConfig = Json {
        ignoreUnknownKeys = true
        isLenient = true
        coerceInputValues = true
    }

    private val client = HttpClient(OkHttp) {
        expectSuccess = true
        engine {
            config {
                connectTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                readTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                writeTimeout(TIMEOUT_MS, TimeUnit.MILLISECONDS)
                retryOnConnectionFailure(true)
            }
        }
        install(HttpTimeout) {
            requestTimeoutMillis = TIMEOUT_MS
            connectTimeoutMillis = TIMEOUT_MS
            socketTimeoutMillis = TIMEOUT_MS
        }
        defaultRequest {
            header(HttpHeaders.UserAgent, "SekaiTune/${BuildConfig.VERSION_NAME}")
        }
    }

    private val mirrorMutex = Mutex()
    private val filterCacheMutex = Mutex()

    @Volatile
    private var cachedMirrors: List<String> = emptyList()

    @Volatile
    private var activeMirrorIndex: Int = 0

    @Volatile
    private var cachedCountries: List<RadioFilterOption>? = null

    @Volatile
    private var cachedLanguages: List<RadioFilterOption>? = null

    @Volatile
    private var cachedTags: List<RadioFilterOption>? = null

    suspend fun search(
        name: String? = null,
        country: String? = null,
        countryCode: String? = null,
        tag: String? = null,
        language: String? = null,
        order: String = "clickcount",
        reverse: Boolean = true,
        limit: Int = DEFAULT_LIMIT,
        offset: Int = 0,
        hideBroken: Boolean = true,
    ): Result<List<RadioStation>> = withContext(Dispatchers.IO) {
        executeWithMirrorFallback { baseUrl ->
            val bodyText = client.get("$baseUrl/json/stations/search") {
                parameter("order", order)
                parameter("reverse", reverse.toString())
                parameter("hidebroken", hideBroken.toString())
                parameter("limit", limit.coerceIn(1, MAX_LIMIT))
                parameter("offset", offset.coerceAtLeast(0))
                name?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("name", it) }
                countryCode?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    parameter("countrycode", it)
                } ?: country?.trim()?.takeIf { it.isNotEmpty() }?.let {
                    parameter("country", it)
                }
                tag?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("tag", it) }
                language?.trim()?.takeIf { it.isNotEmpty() }?.let { parameter("language", it) }
            }.bodyAsText()
            val response: List<RadioStationDto> = jsonConfig.decodeFromString(bodyText)
            response
                .asSequence()
                .filter { it.stationuuid.isNotBlank() && (it.url.isNotBlank() || !it.urlResolved.isNullOrBlank()) }
                .map { it.toDomain() }
                .toList()
        }
    }

    suspend fun topStations(
        limit: Int = DEFAULT_LIMIT,
        offset: Int = 0,
    ): Result<List<RadioStation>> = search(
        limit = limit,
        offset = offset,
        hideBroken = true,
    )

    suspend fun getCountries(): Result<List<RadioFilterOption>> = withContext(Dispatchers.IO) {
        cachedCountries?.let { return@withContext Result.success(it) }
        filterCacheMutex.withLock {
            cachedCountries?.let { return@withContext Result.success(it) }
            executeWithMirrorFallback { baseUrl ->
                val bodyText = client.get("$baseUrl/json/countries") {
                    parameter("order", "stationcount")
                    parameter("reverse", "true")
                    parameter("hidebroken", "true")
                }.bodyAsText()
                val dtoList: List<RadioCountryDto> = jsonConfig.decodeFromString(bodyText)
                dtoList
                    .asSequence()
                    .filter { it.name.isNotBlank() && it.stationcount > 0 }
                    .map {
                        RadioFilterOption(
                            name = it.name.trim(),
                            code = it.iso3166_1?.trim()?.takeIf { c -> c.isNotEmpty() },
                            stationCount = it.stationcount,
                        )
                    }
                    .sortedByDescending { it.stationCount }
                    .toList()
            }.onSuccess { cachedCountries = it }
        }
    }

    suspend fun getLanguages(): Result<List<RadioFilterOption>> = withContext(Dispatchers.IO) {
        cachedLanguages?.let { return@withContext Result.success(it) }
        filterCacheMutex.withLock {
            cachedLanguages?.let { return@withContext Result.success(it) }
            executeWithMirrorFallback { baseUrl ->
                val bodyText = client.get("$baseUrl/json/languages") {
                    parameter("order", "stationcount")
                    parameter("reverse", "true")
                    parameter("hidebroken", "true")
                }.bodyAsText()
                val dtoList: List<RadioLanguageDto> = jsonConfig.decodeFromString(bodyText)
                dtoList
                    .asSequence()
                    .filter { it.name.isNotBlank() && it.stationcount > 0 }
                    .map {
                        RadioFilterOption(
                            name = it.name.trim(),
                            stationCount = it.stationcount,
                        )
                    }
                    .sortedByDescending { it.stationCount }
                    .toList()
            }.onSuccess { cachedLanguages = it }
        }
    }

    suspend fun getTopTags(limit: Int = 100): Result<List<RadioFilterOption>> = withContext(Dispatchers.IO) {
        cachedTags?.let { return@withContext Result.success(it) }
        filterCacheMutex.withLock {
            cachedTags?.let { return@withContext Result.success(it) }
            executeWithMirrorFallback { baseUrl ->
                val bodyText = client.get("$baseUrl/json/tags") {
                    parameter("order", "stationcount")
                    parameter("reverse", "true")
                    parameter("hidebroken", "true")
                    parameter("limit", limit.coerceIn(1, MAX_LIMIT))
                }.bodyAsText()
                val dtoList: List<RadioTagDto> = jsonConfig.decodeFromString(bodyText)
                dtoList
                    .asSequence()
                    .filter { it.name.isNotBlank() && it.stationcount > 0 }
                    .map {
                        RadioFilterOption(
                            name = it.name.trim(),
                            stationCount = it.stationcount,
                        )
                    }
                    .sortedByDescending { it.stationCount }
                    .take(limit)
                    .toList()
            }.onSuccess { cachedTags = it }
        }
    }

    suspend fun resolveStationUrl(stationUuid: String): Result<String> = withContext(Dispatchers.IO) {
        val cleanUuid = stationUuid.trim()
        if (cleanUuid.isEmpty()) {
            return@withContext Result.failure(IllegalArgumentException("Blank stationUuid"))
        }
        executeWithMirrorFallback { baseUrl ->
            val bodyText = client.get("$baseUrl/json/url/$cleanUuid").bodyAsText()
            val click: RadioStationClickDto = jsonConfig.decodeFromString(bodyText)
            val resolved = click.url?.trim()?.takeIf { it.isNotEmpty() }
                ?: error(click.message ?: "Radio Browser returned empty stream URL")
            resolved
        }
    }

    private suspend fun <T> executeWithMirrorFallback(block: suspend (baseUrl: String) -> T): Result<T> {
        val mirrors = getMirrors()
        var lastError: Throwable? = null
        val startIndex = activeMirrorIndex.coerceIn(0, (mirrors.size - 1).coerceAtLeast(0))

        for (step in mirrors.indices) {
            val index = (startIndex + step) % mirrors.size
            val baseUrl = mirrors[index]
            try {
                val result = block(baseUrl)
                activeMirrorIndex = index
                return Result.success(result)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
            }
        }

        // Refresh mirror list once in case cached mirrors went stale
        val refreshed = refreshMirrors(forceRefresh = true)
        for (index in refreshed.indices) {
            val baseUrl = refreshed[index]
            if (baseUrl in mirrors) continue
            try {
                val result = block(baseUrl)
                activeMirrorIndex = index
                return Result.success(result)
            } catch (ce: CancellationException) {
                throw ce
            } catch (t: Throwable) {
                lastError = t
            }
        }

        return Result.failure(lastError ?: IllegalStateException("No Radio Browser mirrors reachable"))
    }

    private suspend fun getMirrors(): List<String> {
        val existing = cachedMirrors
        if (existing.isNotEmpty()) return existing
        return refreshMirrors()
    }

    private suspend fun refreshMirrors(forceRefresh: Boolean = false): List<String> = mirrorMutex.withLock {
        val existing = cachedMirrors
        if (!forceRefresh && existing.isNotEmpty()) return existing

        val discovered = runCatching {
            val bodyText = client.get(SERVERS_DISCOVERY_URL).bodyAsText()
            val servers: List<RadioServerDto> = jsonConfig.decodeFromString(bodyText)
            servers
                .asSequence()
                .map { it.name.trim() }
                .filter { it.isNotEmpty() && !it.startsWith("all.", ignoreCase = true) }
                .distinct()
                .map { host -> if (host.startsWith("http")) host.trimEnd('/') else "https://$host" }
                .toList()
                .shuffled()
        }.getOrElse { emptyList() }

        val resolved = (discovered + FALLBACK_MIRRORS).distinct()
        cachedMirrors = resolved
        activeMirrorIndex = 0
        resolved
    }

    private companion object {
        const val SERVERS_DISCOVERY_URL = "https://all.api.radio-browser.info/json/servers"
        const val TIMEOUT_MS = 5_000L
        const val DEFAULT_LIMIT = 50
        const val MAX_LIMIT = 200
        val FALLBACK_MIRRORS = listOf(
            "https://de1.api.radio-browser.info",
            "https://nl1.api.radio-browser.info",
            "https://at1.api.radio-browser.info",
        )
    }
}
