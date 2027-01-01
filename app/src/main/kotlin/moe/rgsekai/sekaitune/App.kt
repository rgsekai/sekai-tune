/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune

import android.app.ActivityManager
import android.app.Application
import android.content.Context
import android.content.Intent
import android.os.Build
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.disk.directory
import coil3.request.CachePolicy
import coil3.request.allowHardware
import coil3.request.crossfade
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.DelicateCoroutinesApi
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.constants.*
import moe.rgsekai.sekaitune.extensions.*
import moe.rgsekai.sekaitune.innertube.YouTube
import moe.rgsekai.sekaitune.innertube.models.YouTubeLocale
import moe.rgsekai.sekaitune.kugou.KuGou
import moe.rgsekai.sekaitune.morideobfuscator.MoriCipherConfig
import moe.rgsekai.sekaitune.morideobfuscator.MoriCipherRuntime
import moe.rgsekai.sekaitune.paxsenix.PaxsenixLyrics
import moe.rgsekai.sekaitune.storage.StorageFolderKind
import moe.rgsekai.sekaitune.storage.StorageLocationRepository
import moe.rgsekai.sekaitune.ui.player.CanvasArtworkPlaybackCache
import moe.rgsekai.sekaitune.utils.ColdStartTimer
import moe.rgsekai.sekaitune.utils.PreferenceStore
import moe.rgsekai.sekaitune.utils.ProxyUtils
import moe.rgsekai.sekaitune.utils.YTPlayerUtils
import moe.rgsekai.sekaitune.utils.MoriCipherUpdateScheduler
import moe.rgsekai.sekaitune.utils.clearPlaybackAuthSession
import moe.rgsekai.sekaitune.utils.clearPlaybackWebAuthSession
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.get
import moe.rgsekai.sekaitune.utils.potoken.BotGuardTokenGenerator
import moe.rgsekai.sekaitune.utils.isTvDevice
import moe.rgsekai.sekaitune.utils.reportException
import moe.rgsekai.sekaitune.utils.toPlaybackAuthState
import okhttp3.Dns
import timber.log.Timber
import java.io.PrintWriter
import java.io.StringWriter
import java.net.Proxy
import java.io.File
import java.util.*
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.system.exitProcess

@HiltAndroidApp
class App :
    Application(),
    SingletonImageLoader.Factory {
    private val applicationScope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    @Volatile private var isInitialized = false
    private val didRunImageCacheTrim = AtomicBoolean(false)

    private fun currentProcessName(): String? =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            Application.getProcessName()
        } else {
            val pid = android.os.Process.myPid()
            val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as? ActivityManager
            activityManager
                ?.runningAppProcesses
                ?.firstOrNull { it.pid == pid }
                ?.processName
        }

    @OptIn(DelicateCoroutinesApi::class)
    override fun onCreate() {
        ColdStartTimer.start()
        super.onCreate()
        instance = this
        moe.rgsekai.sekaitune.discord.SuperProperties.init(this)
        moe.rgsekai.sekaitune.utils.AppLifecycleTracker.register(this)
        if (currentProcessName()?.endsWith(":crash") == true) {
            Timber.plant(Timber.DebugTree())
            return
        }
        BotGuardTokenGenerator.initialize(this)
        PreferenceStore.start(this)
        moe.rgsekai.sekaitune.data.stats.ListeningStats.init(this)
        moe.rgsekai.sekaitune.data.stats.ArtistFacts.init(this)
        Timber.plant(Timber.DebugTree())
        try {
            Timber.plant(
                moe.rgsekai.sekaitune.utils
                    .GlobalLogTree(),
            )
        } catch (_: Exception) {
        }

        initializeCriticalSync()
        initializeDeferredAsync()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        // WebView cleanup happens automatically on process death
    }

    private fun initializeCriticalSync() {
        MoriCipherRuntime.initialize(
            MoriCipherConfig(
                cacheDirectory = File(noBackupFilesDir, "mori_cipher"),
                proxyProvider = { YouTube.streamProxy },
            ),
        )
        MoriCipherUpdateScheduler.schedule(this)
        CanvasArtworkPlaybackCache.init(this)
        moe.rgsekai.sekaitune.canvas.AndroidPersistentTokenStore.initialize(this)
        moe.rgsekai.sekaitune.playback.stream.PersistentVideoClientCache.initialize(this)
        moe.rgsekai.sekaitune.buddy.BuddyNotificationManager.createNotificationChannel(this)
        moe.rgsekai.sekaitune.utils.FollowedReleaseNotificationManager.createNotificationChannel(this)
        runCatching { moe.rgsekai.sekaitune.playback.sources.webdav.WebDavCredentialStore(this).refreshAuth() }

        PaxsenixLyrics.setUserAgent("SekaiTune", BuildConfig.VERSION_NAME)

        moe.rgsekai.sekaitune.spotify.Spotify.onTokenExpired = {
            runCatching {
                val repository = moe.rgsekai.sekaitune.spotify.SpotifyLibraryRepository(this@App)
                val session = repository.restoreSession(forceRefresh = false)
                if (session.isAuthenticated && !moe.rgsekai.sekaitune.spotify.Spotify.accessToken.isNullOrBlank()) {
                    true
                } else {
                    repository.restoreSession(forceRefresh = true).isAuthenticated
                }
            }.getOrDefault(false)
        }

        YouTube.onStageReached = { name -> ColdStartTimer.addStage(name) }
        MoriCipherRuntime.onStageReached = { name -> ColdStartTimer.addStage(name) }

        val locale = Locale.getDefault()
        val languageTag = locale.toLanguageTag().replace("-Hant", "")
        YouTube.locale =
            YouTubeLocale(
                gl = locale.country.takeIf { it in CountryCodeToName } ?: "US",
                hl =
                    locale.language.takeIf { it in LanguageCodeToName }
                        ?: languageTag.takeIf { it in LanguageCodeToName }
                        ?: "en",
            )
        if (languageTag == "zh-TW") {
            KuGou.useTraditionalChinese = true
        }
    }

    private fun initializeDeferredAsync() {
        applicationScope.launch(Dispatchers.IO) {
            launch {
                runCatching {
                    moe.rgsekai.sekaitune.backup.AutoBackupScheduler.syncFromPreferences(this@App)
                }
            }
            launch {
                runCatching {
                    val notifyEnabled = dataStore.data.first()[moe.rgsekai.sekaitune.constants.NotifyFollowedReleasesKey] ?: false
                    if (notifyEnabled) {
                        moe.rgsekai.sekaitune.utils.FollowedReleaseNotificationManager.schedulePeriodicCheck(this@App)
                    }
                }
            }
            launch {
                runCatching {
                    YTPlayerUtils.preWarm()
                }.onFailure {
                    if (it !is kotlinx.coroutines.CancellationException) {
                        Timber.tag("YTPlayerPreWarm").w(it, "YTPlayerUtils prewarm failed")
                    }
                }
            }
            launch {
                runCatching {
                    val visitorData = YouTube.visitorData ?: YouTube.visitorData().getOrNull()
                    if (visitorData != null) {
                        BotGuardTokenGenerator.preWarm(visitorData)
                    }
                }.onFailure {
                    if (it !is kotlinx.coroutines.CancellationException) {
                        Timber.tag("BotGuardPreWarm").w(it, "BotGuardTokenGenerator prewarm failed")
                    }
                }
            }
            launch {
                val preWarmStart = System.currentTimeMillis()
                Timber.tag("MoriPreWarm").i("MoriCipherRuntime.preWarm() START at timestamp: %d ms", preWarmStart)
                runCatching {
                    MoriCipherRuntime.preWarm()
                }.onSuccess {
                    val preWarmEnd = System.currentTimeMillis()
                    Timber.tag("MoriPreWarm").i("MoriCipherRuntime.preWarm() COMPLETED in %d ms (at %d ms)", preWarmEnd - preWarmStart, preWarmEnd)
                }.onFailure { Timber.tag("MoriPreWarm").w(it, "Mori cipher runtime prewarm failed") }
                MoriCipherRuntime
                    .refresh(force = false)
                    .onFailure { Timber.w(it, "Mori cipher background initialization failed") }
            }
        }
        applicationScope.launch(Dispatchers.IO) {
            @OptIn(FlowPreview::class)
            dataStore.data
                .map { prefs ->
                    Triple(
                        prefs[SmartTrimmerKey] ?: isTvDevice(),
                        prefs[MaxImageCacheSizeKey],
                        (prefs[SmartTrimmerPercentKey] ?: 20).coerceIn(0, 60),
                    )
                }.distinctUntilChanged()
                .debounce(300)
                .collectLatest { (enabled, maxImageCacheSizeMb, trimPercent) ->
                    if (!enabled) return@collectLatest
                    val imageCacheConfig = resolveImageDiskCacheConfig(maxImageCacheSizeMb)
                    if (imageCacheConfig.policy != CachePolicy.ENABLED) return@collectLatest
                    val imageDir = StorageLocationRepository.cacheDirectory(this@App, StorageFolderKind.IMAGE_CACHE)
                    trimDirectoryToBytes(
                        dir = imageDir,
                        limitBytes = imageCacheConfig.maxSizeBytes,
                        trimPercent = trimPercent,
                        skipJournalFiles = true,
                    )
                }
        }
        applicationScope.launch(Dispatchers.IO) {
            @OptIn(FlowPreview::class)
            dataStore.data
                .map { prefs ->
                    Triple(
                        prefs[SmartTrimmerKey] ?: isTvDevice(),
                        prefs[MaxCanvasCacheSizeKey] ?: 256,
                        (prefs[SmartTrimmerPercentKey] ?: 20).coerceIn(0, 60),
                    )
                }.distinctUntilChanged()
                .debounce(300)
                .collectLatest { (enabled, maxCanvasCacheSizeMb, trimPercent) ->
                    if (!enabled) return@collectLatest
                    if (maxCanvasCacheSizeMb <= 0 || maxCanvasCacheSizeMb == -1) return@collectLatest
                    val bytesPerMb = 1024L * 1024L
                    val safeSizeMb = maxCanvasCacheSizeMb.toLong().coerceAtMost(Long.MAX_VALUE / bytesPerMb)
                    val limitBytes = safeSizeMb * bytesPerMb
                    val canvasDir = StorageLocationRepository.cacheDirectory(this@App, StorageFolderKind.CANVAS_CACHE)
                    trimDirectoryToBytes(
                        dir = canvasDir,
                        limitBytes = limitBytes,
                        trimPercent = trimPercent,
                        skipJournalFiles = true,
                    )
                }
        }
        applicationScope.launch(Dispatchers.IO) {
            runCatching {
                val prefs = dataStore.data.first()
                val spDc = prefs[SpotifySpDcKey].orEmpty()
                val accessToken = prefs[SpotifyAccessTokenKey].orEmpty()
                if (spDc.isNotBlank() || accessToken.isNotBlank()) {
                    Timber.tag("SpotifyInit").i("Auto-initializing Spotify session on app start...")
                    val repository = moe.rgsekai.sekaitune.spotify.SpotifyLibraryRepository(this@App)
                    val session = repository.restoreSession()
                    Timber.tag("SpotifyInit").i("Spotify session initialized: authenticated=%b, user=%s", session.isAuthenticated, session.accountName)
                    if (spDc.isNotBlank()) {
                        moe.rgsekai.sekaitune.canvas.SpotifyCanvasProvider.preWarm(spDc)
                    }
                }
            }.onFailure {
                if (it !is kotlinx.coroutines.CancellationException) {
                    Timber.tag("SpotifyInit").w(it, "Spotify session auto-initialization failed")
                }
            }
        }
        applicationScope.launch(Dispatchers.IO) {
            try {
                val prefs = dataStore.data.first()

                prefs[ContentCountryKey]?.takeIf { it != SYSTEM_DEFAULT }?.let { country ->
                    YouTube.locale = YouTube.locale.copy(gl = country)
                }
                prefs[ContentLanguageKey]?.takeIf { it != SYSTEM_DEFAULT }?.let { lang ->
                    YouTube.locale = YouTube.locale.copy(hl = lang)
                }

                ProxyUtils.applyYouTubeProxy(
                    enabled = prefs[ProxyEnabledKey] == true,
                    type = prefs[ProxyTypeKey].toEnum(defaultValue = Proxy.Type.HTTP),
                    host = prefs[ProxyHostKey],
                    port = prefs[ProxyPortKey],
                    username = prefs[ProxyUsernameKey],
                    password = prefs[ProxyPasswordKey],
                )
                YouTube.streamBypassProxy = YouTube.proxy != null && prefs[StreamBypassProxyKey] == true

                if (prefs[IpRotationEnabledKey] == true) {
                    try {
                        YouTube.enableIpRotation()
                    } catch (e: Exception) {
                        reportException(e)
                    }
                }

                YouTube.useLoginForBrowse = true

                isInitialized = true
                ColdStartTimer.addStage("App Init Complete")
            } catch (e: Exception) {
                Timber.e(e, "Error during deferred initialization")
                reportException(e)
            }
        }

        val ytAddrPrefs = getSharedPreferences("youtube_address_family", Context.MODE_PRIVATE)
        moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.install(
            object : moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.Store {
                override fun read(): String? = ytAddrPrefs.getString("ipv4_networks", null)
                override fun write(value: String) {
                    ytAddrPrefs.edit().putString("ipv4_networks", value).apply()
                }
            },
        )
        val cm = getSystemService(Context.CONNECTIVITY_SERVICE) as? android.net.ConnectivityManager
        moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.networkKey = {
            runCatching { cm?.activeNetwork?.networkHandle?.toString() }
                .getOrNull()
                ?.takeIf { it.isNotBlank() }
                ?: moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.UNKNOWN_NETWORK
        }
        moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.onEvictConnections = {
            YouTube.evictConnections()
        }

        applicationScope.launch(Dispatchers.IO) {
            dataStore.data
                .map {
                    Triple(
                        it[EnableDnsOverHttpsKey] ?: false,
                        it[DnsOverHttpsProviderKey] ?: "Cloudflare",
                        it[stringPreferencesKey("customDnsUrl")] ?: "https://",
                    )
                }.distinctUntilChanged()
                .collect { (enabled, provider, customUrl) ->
                    if (enabled) {
                        val dnsProviderUrls =
                            mapOf(
                                "Google" to "https://dns.google/dns-query",
                                "Cloudflare" to "https://cloudflare-dns.com/dns-query",
                                "AdGuard" to "https://dns.adguard.com/dns-query",
                                "Quad9" to "https://dns.quad9.net/dns-query",
                            )
                        val url = if (provider == "Custom") customUrl else dnsProviderUrls[provider]
                        if (!url.isNullOrBlank() && url.startsWith("https://")) {
                            runCatching {
                                YouTube.dns = YouTube.createDnsOverHttps(url)
                            }
                        } else {
                            YouTube.dns = Dns.SYSTEM
                        }
                    } else {
                        YouTube.dns = Dns.SYSTEM
                    }
                }
        }

        applicationScope.launch(Dispatchers.IO) {
            dataStore.data
                .map { it.toPlaybackAuthState() }
                .distinctUntilChanged()
                .collect { authState ->
                    val previousFingerprint = YouTube.currentPlaybackAuthState().fingerprint
                    YouTube.authState = authState
                    if (previousFingerprint != authState.fingerprint) {
                        YTPlayerUtils.clearPlaybackAuthCaches()
                        val visitorData = authState.visitorData
                        if (!visitorData.isNullOrBlank()) {
                            BotGuardTokenGenerator.preWarm(visitorData)
                        }
                    }
                }
        }

        applicationScope.launch(Dispatchers.IO) {
            dataStore.data
                .map { it.toPlaybackAuthState().visitorData }
                .distinctUntilChanged()
                .collect { visitorData ->
                    if (!visitorData.isNullOrBlank()) return@collect
                    YouTube
                        .visitorData()
                        .onFailure {
                            reportException(it)
                        }.getOrNull()
                        ?.also { newVisitorData ->
                            dataStore.edit { settings ->
                                settings[VisitorDataKey] = newVisitorData
                            }
                        }
                }
        }

        try {
            Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
                try {
                    android.util.Log.e("SEKAI_CRASH", "FATAL UNCAUGHT EXCEPTION in thread ${thread.name}", throwable)
                    val sw = StringWriter()
                    val pw = PrintWriter(sw)
                    throwable.printStackTrace(pw)
                    val stack = moe.rgsekai.sekaitune.webdav.WebDavConfig.sanitizeForLogging(sw.toString())
                    val safeStack = if (stack.length > 30000) stack.take(30000) + "\n...[truncated]" else stack

                    val intent =
                        Intent(this@App, DebugActivity::class.java).apply {
                            putExtra(DebugActivity.EXTRA_STACK_TRACE, safeStack)
                            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK)
                        }
                    startActivity(intent)
                    try {
                        Thread.sleep(100)
                    } catch (_: InterruptedException) {
                    }
                } catch (e: Exception) {
                    reportException(e)
                } finally {
                    android.os.Process.killProcess(android.os.Process.myPid())
                    exitProcess(2)
                }
            }
        } catch (e: Exception) {
            reportException(e)
        }
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader {
        val smartTrimmer = dataStore[SmartTrimmerKey] ?: isTvDevice()
        val smartTrimmerPercent = (dataStore[SmartTrimmerPercentKey] ?: 20).coerceIn(0, 60)
        val imageCacheConfig = resolveImageDiskCacheConfig(dataStore[MaxImageCacheSizeKey])

        val diskCache =
            DiskCache
                .Builder()
                .directory(StorageLocationRepository.cacheDirectory(this, StorageFolderKind.IMAGE_CACHE))
                .maxSizeBytes(imageCacheConfig.maxSizeBytes)
                .build()

        if (smartTrimmer && imageCacheConfig.policy == CachePolicy.ENABLED && didRunImageCacheTrim.compareAndSet(false, true)) {
            applicationScope.launch(Dispatchers.IO) { trimImageDiskCache(diskCache, smartTrimmerPercent) }
        }

        val baseOkHttpClient = okhttp3.OkHttpClient.Builder()
            .build()

        val coilCallFactory = okhttp3.Call.Factory { request ->
            val client = moe.rgsekai.sekaitune.webdav.WebDavAuth.createWebDavHttpClient(baseOkHttpClient)
            client.newCall(request)
        }

        return ImageLoader
            .Builder(this)
            .components {
                add(coil3.network.okhttp.OkHttpNetworkFetcherFactory(callFactory = { coilCallFactory }))
                add(coil3.svg.SvgDecoder.Factory())
            }
            .crossfade(true)
            .allowHardware(Build.VERSION.SDK_INT >= Build.VERSION_CODES.P)
            .diskCache(diskCache)
            .diskCachePolicy(imageCacheConfig.policy)
            .build()
    }

    private fun trimImageDiskCache(
        diskCache: DiskCache,
        trimPercent: Int,
    ) {
        trimDirectoryToBytes(
            dir = File(diskCache.directory.toString()),
            limitBytes = diskCache.maxSize,
            trimPercent = trimPercent,
            skipJournalFiles = true,
        )
    }

    private fun trimDirectoryToBytes(
        dir: File,
        limitBytes: Long,
        trimPercent: Int,
        skipJournalFiles: Boolean,
    ) {
        try {
            if (limitBytes <= 0L || limitBytes == Long.MAX_VALUE) return
            if (!dir.exists()) return

            val safePercent = trimPercent.coerceIn(0, 60)
            val triggerBytes = if (safePercent > 0) (limitBytes * 95L) / 100L else limitBytes
            val targetBytes = (limitBytes * (100L - safePercent)) / 100L

            val files =
                dir
                    .walkTopDown()
                    .filter { file ->
                        file.isFile && (!skipJournalFiles || !file.name.startsWith("journal"))
                    }.sortedBy { it.lastModified() }
                    .toList()
            var currentSize = files.sumOf { it.length() }
            if (safePercent > 0 && currentSize < triggerBytes) return
            if (safePercent == 0 && currentSize <= limitBytes) return

            for (file in files) {
                if (currentSize <= targetBytes) break
                val size = file.length()
                if (runCatching { file.delete() }.getOrDefault(false)) currentSize -= size
            }
        } catch (_: Exception) {
        }
    }

    companion object {
        lateinit var instance: App
            private set

        fun forgetAccount(
            context: Context,
            clearWebAuthSession: Boolean = true,
        ) {
            if (clearWebAuthSession) {
                clearPlaybackWebAuthSession(context)
            }
            CoroutineScope(Dispatchers.IO).launch {
                context.dataStore.edit { settings ->
                    settings.clearPlaybackAuthSession()
                }
            }
        }
    }
}

internal data class ImageDiskCacheConfig(
    val policy: CachePolicy,
    val maxSizeBytes: Long,
)

internal fun resolveImageDiskCacheConfig(maxImageCacheSizeMb: Int?): ImageDiskCacheConfig {
    val sizeMb = maxImageCacheSizeMb ?: 512
    if (sizeMb == 0) return ImageDiskCacheConfig(policy = CachePolicy.DISABLED, maxSizeBytes = 1L)
    if (sizeMb < 0) return ImageDiskCacheConfig(policy = CachePolicy.ENABLED, maxSizeBytes = Long.MAX_VALUE)
    val bytesPerMb = 1024L * 1024L
    val safeSizeMb = sizeMb.toLong().coerceAtMost(Long.MAX_VALUE / bytesPerMb)
    return ImageDiskCacheConfig(policy = CachePolicy.ENABLED, maxSizeBytes = safeSizeMb * bytesPerMb)
}




