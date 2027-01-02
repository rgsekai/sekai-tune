/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

@file:Suppress("DEPRECATION")

package moe.rgsekai.sekaitune.playback

import moe.rgsekai.sekaitune.data.model.toStatsSong
import moe.rgsekai.sekaitune.data.stats.ListeningRecorder

import moe.rgsekai.sekaitune.constants.MediaSessionConstants
import moe.rgsekai.sekaitune.webdav.WebDavAuth
import android.app.ActivityManager
import android.app.ActivityOptions
import android.app.KeyguardManager
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.bluetooth.BluetoothClass
import android.bluetooth.BluetoothDevice
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.content.res.AssetFileDescriptor
import android.database.ContentObserver
import android.database.SQLException
import android.media.AudioDeviceCallback
import android.media.AudioDeviceInfo
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaCodecList
import android.media.audiofx.AudioEffect
import android.media.audiofx.BassBoost
import android.media.audiofx.Equalizer
import android.media.audiofx.LoudnessEnhancer
import android.media.audiofx.Virtualizer
import android.net.ConnectivityManager
import android.net.Uri
import android.os.Binder
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.os.PowerManager
import android.os.SystemClock
import android.provider.DocumentsContract
import android.provider.Settings
import android.util.Log
import android.graphics.Color
import android.graphics.PixelFormat
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.widget.Toast
import java.io.FileInputStream
import java.io.FileNotFoundException
import java.io.InputStream
import androidx.core.app.NotificationCompat
import androidx.core.content.getSystemService
import androidx.core.net.toUri
import moe.rgsekai.sekaitune.aod.AodLockscreenActivity
import moe.rgsekai.sekaitune.aod.AodLogger
import moe.rgsekai.sekaitune.constants.LockScreenShowWhenPausedKey
import moe.rgsekai.sekaitune.constants.LockscreenAodEnabledKey
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.edit
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.ParserException
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.Player.EVENT_POSITION_DISCONTINUITY
import androidx.media3.common.Player.EVENT_TIMELINE_CHANGED
import androidx.media3.common.Player.REPEAT_MODE_ALL
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.REPEAT_MODE_ONE
import androidx.media3.common.Player.STATE_IDLE
import androidx.media3.common.Timeline
import androidx.media3.common.Tracks
import androidx.media3.common.audio.SonicAudioProcessor
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.ResolvingDataSource
import androidx.media3.datasource.TransferListener
import androidx.media3.datasource.cache.Cache
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheDataSource.FLAG_IGNORE_CACHE_ON_ERROR
import androidx.media3.datasource.cache.ContentMetadata
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.DefaultRenderersFactory
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.analytics.AnalyticsListener
import androidx.media3.exoplayer.analytics.PlaybackStats
import androidx.media3.exoplayer.analytics.PlaybackStatsListener
import androidx.media3.exoplayer.audio.AudioSink
import androidx.media3.exoplayer.audio.DefaultAudioSink
import androidx.media3.exoplayer.audio.SilenceSkippingAudioProcessor
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.ShuffleOrder.DefaultShuffleOrder
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.extractor.DefaultExtractorsFactory
import androidx.media3.session.CommandButton
import androidx.media3.session.MediaLibraryService
import androidx.media3.session.MediaSession
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.Job
import kotlinx.coroutines.async
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.distinctUntilChangedBy
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.plus
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeout
import moe.rgsekai.sekaitune.MainActivity
import moe.rgsekai.sekaitune.R
import moe.rgsekai.sekaitune.utils.isWifiConnected
import moe.rgsekai.sekaitune.cast.CastMediaItemResolver
import moe.rgsekai.sekaitune.cast.CastPlaybackRepository
import moe.rgsekai.sekaitune.cast.CastPlaybackRepositoryLocator
import moe.rgsekai.sekaitune.constants.AudioNormalizationKey
import moe.rgsekai.sekaitune.constants.AudioOffload
import moe.rgsekai.sekaitune.constants.AudioQuality
import moe.rgsekai.sekaitune.constants.AudioQualityKey
import moe.rgsekai.sekaitune.constants.AutoDownloadOnLikeKey
import moe.rgsekai.sekaitune.constants.AutoLoadMoreKey
import moe.rgsekai.sekaitune.constants.AutoSkipNextOnErrorKey
import moe.rgsekai.sekaitune.constants.AutoStartOnBluetoothKey
import moe.rgsekai.sekaitune.constants.AutomixEnabledKey
import moe.rgsekai.sekaitune.constants.AutomixMixAlbumTracksKey
import moe.rgsekai.sekaitune.constants.AutomixStyleKey
import moe.rgsekai.sekaitune.constants.AutomixTempoMatchKey
import moe.rgsekai.sekaitune.constants.CrossfadeDurationKey
import moe.rgsekai.sekaitune.constants.CrossfadeEnabledKey
import moe.rgsekai.sekaitune.constants.CrossfadeGaplessKey
import moe.rgsekai.sekaitune.constants.DeviceMutePlaybackRecoveryVolumeKey
import moe.rgsekai.sekaitune.constants.DontRepeatSongsInSessionKey
import moe.rgsekai.sekaitune.constants.EqualizerBandLevelsMbKey
import moe.rgsekai.sekaitune.constants.EqualizerBassBoostEnabledKey
import moe.rgsekai.sekaitune.constants.EqualizerBassBoostStrengthKey
import moe.rgsekai.sekaitune.constants.EqualizerEnabledKey
import moe.rgsekai.sekaitune.constants.EqualizerOutputGainEnabledKey
import moe.rgsekai.sekaitune.constants.EqualizerOutputGainMbKey
import moe.rgsekai.sekaitune.constants.EqualizerSelectedProfileIdKey
import moe.rgsekai.sekaitune.constants.EqualizerVirtualizerEnabledKey
import moe.rgsekai.sekaitune.constants.EqualizerVirtualizerStrengthKey
import moe.rgsekai.sekaitune.constants.HISTORY_DURATION_DEFAULT
import moe.rgsekai.sekaitune.constants.HISTORY_DURATION_MAX
import moe.rgsekai.sekaitune.constants.HISTORY_DURATION_MIN
import moe.rgsekai.sekaitune.constants.HideExplicitKey
import moe.rgsekai.sekaitune.constants.HideVideoKey
import moe.rgsekai.sekaitune.constants.FilterAiSongsKey
import moe.rgsekai.sekaitune.constants.HistoryDuration
import moe.rgsekai.sekaitune.constants.MaxSongCacheSizeKey
import moe.rgsekai.sekaitune.constants.MediaSessionConstants.CommandToggleLike
import moe.rgsekai.sekaitune.constants.MediaSessionConstants.CommandToggleRepeatMode
import moe.rgsekai.sekaitune.constants.MediaSessionConstants.CommandToggleShuffle
import moe.rgsekai.sekaitune.constants.MediaSessionConstants.CommandToggleStartRadio
import moe.rgsekai.sekaitune.constants.ActiveQueueTypeKey
import moe.rgsekai.sekaitune.constants.PauseListenHistoryKey
import moe.rgsekai.sekaitune.constants.PauseOnDeviceMuteKey
import moe.rgsekai.sekaitune.constants.PermanentShuffleKey
import moe.rgsekai.sekaitune.constants.PersistentQueueKey
import moe.rgsekai.sekaitune.constants.PlayAlongsideOtherAppsKey
import moe.rgsekai.sekaitune.constants.PlayerStreamClient
import moe.rgsekai.sekaitune.constants.PlayerStreamClientKey
import moe.rgsekai.sekaitune.constants.PlayerVolumeKey
import moe.rgsekai.sekaitune.constants.RepeatModeKey
import moe.rgsekai.sekaitune.models.QueueFilter
import moe.rgsekai.sekaitune.playback.queues.ActiveQueueType
import moe.rgsekai.sekaitune.playback.queues.LocalAlbumRadio
import moe.rgsekai.sekaitune.playback.queues.LocalMixQueue
import moe.rgsekai.sekaitune.playback.queues.QueueFilterProvider
import moe.rgsekai.sekaitune.playback.sources.CandidateQualityRank
import moe.rgsekai.sekaitune.playback.stream.ResolveAudioStreamUseCase
import moe.rgsekai.sekaitune.playback.stream.AddonStreamResult
import moe.rgsekai.sekaitune.constants.ShowLyricsKey
import moe.rgsekai.sekaitune.constants.SkipSilenceKey
import moe.rgsekai.sekaitune.constants.SleepTimerFadeOutDurationSecondsKey
import moe.rgsekai.sekaitune.constants.SleepTimerFadeOutEnabledKey
import moe.rgsekai.sekaitune.constants.SmartTrackBufferingKey
import moe.rgsekai.sekaitune.constants.SpatialAudioDisableOnPhoneSpeakerKey
import moe.rgsekai.sekaitune.constants.SpatialAudioEnabledKey
import moe.rgsekai.sekaitune.playback.audio.AudioOutputDetector
import moe.rgsekai.sekaitune.playback.audio.SpatialAudioProcessor
import moe.rgsekai.sekaitune.constants.SmartTrimmerKey
import moe.rgsekai.sekaitune.constants.SmartTrimmerPercentKey
import moe.rgsekai.sekaitune.utils.isTvDevice
import moe.rgsekai.sekaitune.constants.StopMusicOnTaskClearKey
import moe.rgsekai.sekaitune.constants.SyncLikesToSpotifyKey
import moe.rgsekai.sekaitune.constants.TogetherClientIdKey
import moe.rgsekai.sekaitune.constants.WakelockKey
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.db.entities.AlbumEntity
import moe.rgsekai.sekaitune.db.entities.ArtistEntity
import moe.rgsekai.sekaitune.db.entities.Event
import moe.rgsekai.sekaitune.db.entities.FormatEntity
import moe.rgsekai.sekaitune.db.entities.RelatedSongMap
import moe.rgsekai.sekaitune.db.entities.Song
import moe.rgsekai.sekaitune.db.entities.SongEntity
import moe.rgsekai.sekaitune.di.DownloadCache
import moe.rgsekai.sekaitune.di.PlayerCache
import moe.rgsekai.sekaitune.extensions.RadioMediaIdPrefix
import moe.rgsekai.sekaitune.extensions.SilentHandler
import moe.rgsekai.sekaitune.extensions.collect
import moe.rgsekai.sekaitune.extensions.collectLatest
import moe.rgsekai.sekaitune.extensions.currentMetadata
import moe.rgsekai.sekaitune.extensions.directorySizeBytes
import moe.rgsekai.sekaitune.extensions.findNextMediaItemById
import moe.rgsekai.sekaitune.extensions.isRadio
import moe.rgsekai.sekaitune.extensions.mediaItems
import moe.rgsekai.sekaitune.extensions.metadata
import moe.rgsekai.sekaitune.extensions.radioStationUuid
import moe.rgsekai.sekaitune.extensions.setOffloadEnabled
import moe.rgsekai.sekaitune.extensions.toContinuationQueue
import moe.rgsekai.sekaitune.extensions.toMediaItem
import moe.rgsekai.sekaitune.extensions.toPersistQueue
import moe.rgsekai.sekaitune.extensions.toQueue
import moe.rgsekai.sekaitune.innertube.PlaybackAuthState
import moe.rgsekai.sekaitune.innertube.YouTube
import moe.rgsekai.sekaitune.innertube.models.SongItem
import moe.rgsekai.sekaitune.innertube.models.WatchEndpoint
import moe.rgsekai.sekaitune.innertube.models.response.PlayerResponse
import moe.rgsekai.sekaitune.localmedia.LocalSongScanner
import moe.rgsekai.sekaitune.lyrics.LyricsHelper
import moe.rgsekai.sekaitune.lyrics.LyricsPreloadManager
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.models.PersistPlayerState
import moe.rgsekai.sekaitune.models.PersistQueue
import moe.rgsekai.sekaitune.models.toMediaMetadata
import moe.rgsekai.sekaitune.playback.sources.AudioPipelineStatus
import moe.rgsekai.sekaitune.playback.sources.AudioQualityManager
import moe.rgsekai.sekaitune.playback.queues.EmptyQueue
import moe.rgsekai.sekaitune.playback.queues.ListQueue
import moe.rgsekai.sekaitune.playback.queues.Queue
import moe.rgsekai.sekaitune.playback.queues.YouTubeQueue
import moe.rgsekai.sekaitune.playback.queues.filterExplicit
import moe.rgsekai.sekaitune.playback.queues.filterVideo
import moe.rgsekai.sekaitune.playback.queues.filterAiGenerated
import moe.rgsekai.sekaitune.storage.StorageFolderKind
import moe.rgsekai.sekaitune.storage.StorageLocationRepository
import moe.rgsekai.sekaitune.together.TogetherPlaybackSync
import moe.rgsekai.sekaitune.ui.player.resolveCanvasArtworkForPlayback
import moe.rgsekai.sekaitune.ui.utils.YTThumbQuality
import moe.rgsekai.sekaitune.ui.utils.buildYTThumbnailUrl
import moe.rgsekai.sekaitune.utils.AuthScopedCacheValue
import moe.rgsekai.sekaitune.utils.CoilBitmapLoader
import moe.rgsekai.sekaitune.utils.ColdStartTimer
import moe.rgsekai.sekaitune.utils.NetworkConnectivityObserver
import moe.rgsekai.sekaitune.utils.StreamClientUtils
import moe.rgsekai.sekaitune.utils.SyncUtils
import moe.rgsekai.sekaitune.utils.YTPlayerUtils
import moe.rgsekai.sekaitune.utils.PreferenceStore
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.enumPreference
import moe.rgsekai.sekaitune.utils.get
import moe.rgsekai.sekaitune.utils.getAsync
import moe.rgsekai.sekaitune.utils.isLocalMediaId
import moe.rgsekai.sekaitune.utils.isLowDataModeActive
import moe.rgsekai.sekaitune.utils.reportException
import moe.rgsekai.sekaitune.utils.retryWithoutPlaybackLoginContext
import moe.rgsekai.sekaitune.widget.LoadWidgetInsightsUseCase
import okhttp3.OkHttpClient
import timber.log.Timber
import java.io.EOFException
import java.io.FileOutputStream
import java.io.IOException
import java.io.ObjectInputStream
import java.io.ObjectOutputStream
import java.io.Serializable
import java.net.ConnectException
import java.net.Proxy
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import java.time.LocalDateTime
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicLong
import javax.inject.Inject
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.ceil
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.roundToLong
import kotlin.math.sin
import kotlin.time.Duration.Companion.seconds

@OptIn(ExperimentalCoroutinesApi::class, FlowPreview::class, UnstableApi::class)
@AndroidEntryPoint
class MusicService :
    MediaLibraryService(),
    Player.Listener,
    PlaybackStatsListener.Callback {
    @Inject
    lateinit var database: MusicDatabase

    @Inject
    lateinit var lyricsHelper: LyricsHelper

    @Inject
    lateinit var syncUtils: SyncUtils

    @Inject
    lateinit var mediaLibrarySessionCallback: MediaLibrarySessionCallback

    @Inject
    lateinit var persistenceManager: PlaybackPersistenceManager

    @Inject
    internal lateinit var loadWidgetInsightsUseCase: LoadWidgetInsightsUseCase

    @Inject
    internal lateinit var loadWidgetShortcutsUseCase: moe.rgsekai.sekaitune.widget.LoadWidgetShortcutsUseCase

    @Inject
    lateinit var resolveAudioStreamUseCase: moe.rgsekai.sekaitune.playback.stream.ResolveAudioStreamUseCase

    @Inject
    lateinit var nextStreamPreloader: moe.rgsekai.sekaitune.playback.preload.NextStreamPreloader

    @Inject
    lateinit var audioQualityManager: moe.rgsekai.sekaitune.playback.sources.AudioQualityManager

    @Inject
    lateinit var qualityUpgradeManager: moe.rgsekai.sekaitune.playback.stream.QualityUpgradeManager

    @Inject
    lateinit var addonCatalogMatcher: moe.rgsekai.sekaitune.playback.sources.AddonCatalogMatcher

    @Inject
    lateinit var sourceRegistry: moe.rgsekai.sekaitune.playback.sources.SourceRegistry

    @Inject
    lateinit var scrobbleManager: moe.rgsekai.sekaitune.scrobble.ScrobbleManager
    private val scrobbleTracker by lazy {
        moe.rgsekai.sekaitune.scrobble.PlaybackScrobbleTracker(
            scope = { scope },
            scrobbleManager = scrobbleManager,
        )
    }

    @Inject
    lateinit var discordPresence: moe.rgsekai.sekaitune.discord.DiscordPresence

    @Inject
    lateinit var gitHubNowPlayingClient: moe.rgsekai.sekaitune.github.GitHubNowPlayingClient

    @Volatile
    private var lastGitHubNowPlayingMeta: moe.rgsekai.sekaitune.models.MediaMetadata? = null

    @Volatile
    private var lastGitHubNowPlayingDurationSec: Int = 0

    @Inject
    lateinit var radioBrowserApi: moe.rgsekai.sekaitune.radio.RadioBrowserApi

    @Inject
    lateinit var equalizerStore: moe.rgsekai.sekaitune.eq.EqualizerStore

    @Volatile
    private var pendingRestoredRadioStation: moe.rgsekai.sekaitune.radio.PersistedRadioStation? = null

    @Volatile
    private var isResolvingRestoredRadio = false

    @Volatile
    var isQualityUpgradeSwapInProgress = false
    private val customStreamHeaders = ConcurrentHashMap<String, Map<String, String>>()
    val queueMediaMetadataCache = ConcurrentHashMap<String, MediaMetadata>()

    private var lastTransitionTimeMs = 0L
    private var lastTransitionMediaId: String? = null
    private var firstPlaybackLogged = false

    private lateinit var audioManager: AudioManager
    private var audioFocusRequest: AudioFocusRequest? = null
    private var lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
    private var wasPlayingBeforeAudioFocusLoss = false
    private var playAlongsideOtherApps = false
    private var wasPlayingBeforeCall = false
    private val callWatcher by lazy { CallWatcher(this, ::onCallChanged) }
    private var pauseOnDeviceMuteEnabled = false
    var syncLikesToSpotifyEnabled = false
        private set
    private var deviceMutePlaybackRecoveryVolumePercent = 0
    private var wasAutoPausedByDeviceMute = false
    private var muteRecoveryObserver: ContentObserver? = null
    private var lastDeviceMutePlaybackNoticeAtElapsedMs = 0L
    private var hasAudioFocus = false
    private var autoStartOnBluetoothEnabled = false
    private var bluetoothReceiverRegistered = false
    private var wakeLock: PowerManager.WakeLock? = null
    private var wakelockEnabled = false
    private var audioDeviceCallbackRegistered = false
    private var audioRouteRecoveryJob: Job? = null
    private var audiblePlaybackRecoveryJob: Job? = null
    private var lastAudioOutputDeviceSignature: String? = null
    private var lastAudioRouteRecoveryRealtimeMs = 0L

    private lateinit var audioOutputResolver: AudioOutputResolver

    val activeAudioDevice get() = audioOutputResolver.activeAudioDevice

    fun refreshActiveDevice() = audioOutputResolver.refresh()

    private val audioDeviceCallback =
        object : AudioDeviceCallback() {
            override fun onAudioDevicesAdded(addedDevices: Array<AudioDeviceInfo>) {
                if (addedDevices.any { it.isSink }) onAudioOutputDeviceChanged()
            }

            override fun onAudioDevicesRemoved(removedDevices: Array<AudioDeviceInfo>) {
                if (removedDevices.any { it.isSink }) onAudioOutputDeviceChanged()
            }
        }

    private var scopeJob = Job()
    private var scope = CoroutineScope(Dispatchers.Main + scopeJob)
    private var ioScope = CoroutineScope(Dispatchers.IO + scopeJob)
    private val binder = MusicBinder()
    private var hasBoundClients = false
    private var idleStopJob: Job? = null
    private var lastPlayCommandReceivedAtElapsedRealtime = 0L

    private lateinit var connectivityManager: ConnectivityManager
    lateinit var connectivityObserver: NetworkConnectivityObserver
    val waitingForNetworkConnection = MutableStateFlow(false)
    private val isNetworkConnected = MutableStateFlow(false)

    private val audioQuality by enumPreference(
        this,
        AudioQualityKey,
        moe.rgsekai.sekaitune.constants.AudioQuality.MEDIUM,
    )
    private val preferredStreamClient by enumPreference(
        this,
        PlayerStreamClientKey,
        PlayerStreamClient.ANDROID_VR,
    )
    private val playbackUrlCache = ConcurrentHashMap<String, AuthScopedCacheValue>()
    private val remotePlaybackTrackingUrlCache = ConcurrentHashMap<String, String>()
    private val contentLengthCache = ConcurrentHashMap<String, Long>()
    private val mediaOkHttpClient: OkHttpClient by lazy {
        OkHttpClient
            .Builder()
            .proxy(YouTube.streamOkHttpProxy)
            .dns(okhttp3.Dns { host -> moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.addressesFor(host, YouTube.dns.lookup(host)) })
            .addInterceptor(moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.connectGuard)
            .connectionPool(okhttp3.ConnectionPool(15, 10, TimeUnit.MINUTES))
            .followRedirects(true)
            .followSslRedirects(true)
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(30, TimeUnit.SECONDS)
            .addInterceptor(WebDavAuth.authInterceptor)
            .addInterceptor { chain ->
                val request = chain.request()
                val host = request.url.host
                val isYouTubeMediaHost =
                    host.endsWith("googlevideo.com") ||
                        host.endsWith("googleusercontent.com") ||
                        host.endsWith("youtube.com") ||
                        host.endsWith("youtube-nocookie.com") ||
                        host.endsWith("ytimg.com")

                if (!isYouTubeMediaHost) return@addInterceptor chain.proceed(request)

                val requestProfile = StreamClientUtils.resolveRequestProfile(request.url)
                val newRequestBuilder = request.newBuilder()
                StreamClientUtils.applyRequestProfile(newRequestBuilder, requestProfile)
                val builtRequest = newRequestBuilder.build()
                val response = chain.proceed(builtRequest)
                if (!response.isSuccessful) {
                    Timber.tag("MediaOkHttp").e(
                        "Media request FAILED code=%d msg=%s url=%s reqHeaders=%s respHeaders=%s",
                        response.code,
                        response.message,
                        builtRequest.url.toString(),
                        builtRequest.headers.toString(),
                        response.headers.toString(),
                    )
                }
                response
            }.build()
    }
    private var currentQueue: Queue = EmptyQueue
    var queueTitle: String? = null
    private var infiniteQueueJob: Job? = null
    private var infiniteQueueGeneration = 0L

    @Volatile
    private var isRestoringPersistentState = false

    @Volatile
    private var isHydratingRestoredQueue = false
    private val restoredQueueHydrationGeneration = AtomicLong(0L)
    private var restoredQueueBackfillJob: Job? = null

    @Volatile
    private var suppressAutoPlayback = false

    private val toggleLikeMutex = Mutex()

    @Volatile
    private var lastLoginRecoveryPrompt: Pair<String, Long>? = null
    private val playbackStreamRecoveryTracker = PlaybackStreamRecoveryTracker()
    @Volatile
    private var activeIpv4Trial: Pair<String, String>? = null
    private var nextHistorySessionToken = 0L
    private var currentHistorySessionToken = 0L
    private var currentHistoryMediaId: String? = null
    private var currentHistoryAccumulatedPlayMs = 0L
    private var currentHistoryStartedAtElapsedMs: Long? = null
    private var currentHistoryEventId: Long? = null
    private var currentHistoryRemoteRegistered = false
    private var currentHistoryImmediateAttempted = false
    private var currentHistorySessionQueued = false
    private var historyThresholdJob: Job? = null
    private var statsProgressJob: Job? = null
    private val pendingHistoryFinalizations = mutableMapOf<String, MutableList<PendingHistoryFinalization>>()
    private val historyRecordingJobs = ConcurrentHashMap<Long, kotlinx.coroutines.Deferred<ImmediateHistoryResult>>()
    private var floatingLyrics: moe.rgsekai.sekaitune.floating.FloatingLyrics? = null

    val currentMediaMetadata = MutableStateFlow<moe.rgsekai.sekaitune.models.MediaMetadata?>(null)
    val queueRestoreCompleted = MutableStateFlow(false)
    val infiniteQueueLoading = MutableStateFlow(false)
    val currentQueueFilter = MutableStateFlow(QueueFilter.ALL)
    val activeQueueType = MutableStateFlow(ActiveQueueType.ONLINE)
    private var savedOnlineQueueSnapshot: Pair<PersistQueue, PersistPlayerState>? = null
    private var savedLocalQueueSnapshot: Pair<PersistQueue, PersistPlayerState>? = null
    private val playerInitialized = MutableStateFlow(false)
    private val currentSong =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                database.song(mediaMetadata?.id)
            }.flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Lazily, null)
    val currentRadioLiked: StateFlow<Boolean> =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                val uuid = mediaMetadata?.radioStationUuid
                if (uuid == null) {
                    flowOf(false)
                } else {
                    database.radioStationDao.observeFavoriteUuids().map { uuid in it }
                }
            }.flowOn(Dispatchers.IO)
            .stateIn(scope, SharingStarted.Lazily, false)
    private val currentFormat =
        currentMediaMetadata
            .flatMapLatest { mediaMetadata ->
                database.format(mediaMetadata?.id)
            }.flowOn(Dispatchers.IO)

    private val normalizeFactor = MutableStateFlow(1f)
    private val audioNormalizationFactorCache = ConcurrentHashMap<String, Float>()
    private var audioNormalizationEnabled = true

    @Volatile
    private var safePlaybackMediaId: String? = null
    @Volatile
    private var safeIsPlaybackActive: Boolean = false
    @Volatile
    private var safeTrackDurationMs: Long = 0L
    @Volatile
    private var safeLastPlaybackPositionMs: Long = 0L
    @Volatile
    private var safeLastPlaybackPositionElapsedRealtime: Long = 0L

    private fun getSafePlaybackPosition(): Long {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            val pos = try { player.currentPosition.coerceAtLeast(0L) } catch (e: Exception) { safeLastPlaybackPositionMs }
            safeLastPlaybackPositionMs = pos
            safeLastPlaybackPositionElapsedRealtime = SystemClock.elapsedRealtime()
            return pos
        }
        val base = safeLastPlaybackPositionMs
        val baseTime = safeLastPlaybackPositionElapsedRealtime
        if (!safeIsPlaybackActive || baseTime <= 0L) {
            return base
        }
        val elapsed = (SystemClock.elapsedRealtime() - baseTime).coerceAtLeast(0L)
        return base + elapsed
    }
    var playerVolume = MutableStateFlow(1f)
    private val audioFocusVolumeFactor = MutableStateFlow(1f)
    private var effectiveVolumeRampJob: Job? = null
    private var resumeFadeInJob: Job? = null
    private var isResumeFadeInActive = false
    private var isFirstSongStart = true
    private var isUserPaused = true
    private var suppressFadeInForNextTrack = false
    private var crossfadeEnabled = false
    private var crossfadeDurationMs = 0L
    private var crossfadeGapless = false
    private var automixEnabled = false
    private var automixStyle = moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP
    private var automixMixAlbumTracks = false
    private var automixTempoMatch = true
    @Volatile
    private var sleepTimerVolumeFactor = 1f
    private var crossfadeTriggerJob: Job? = null
    private var crossfadeJob: Job? = null
    private var secondaryCrossfadePlayer: ExoPlayer? = null
    private var secondaryCrossfadeTarget: CrossfadeTarget? = null
    private var automixBassSwapController: moe.rgsekai.sekaitune.playback.smart.BassSwapController? = null
    private var isCrossfading = false
    private var crossfadeHandoffInProgress = false
    private var crossfadeBaseVolume = 1f
    private var crossfadeIncomingBaseVolume = 1f
    data class AutomixArtState(
        val active: Boolean = false,
        val outgoingArtworkUrl: String? = null,
        val incomingArtworkUrl: String? = null,
        val progress: Float = 0f,
        val generation: Long = 0L,
    )

    val automixArtState = MutableStateFlow(AutomixArtState())
    private var automixArtGeneration = 0L
    private var crossfadeProgress = 0f
    private var crossfadePlaybackRequested = false
    private var lyricsPreloadManager: LyricsPreloadManager? = null

    private val secondaryCrossfadeListener =
        object : Player.Listener {
            override fun onPlayerError(error: PlaybackException) {
                Timber.tag(TAG).w(error, "Secondary crossfade player failed")
                scope.launch {
                    cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                    scheduleCrossfade()
                }
            }
        }

    private data class CrossfadeConfig(
        val enabled: Boolean,
        val durationSeconds: Float,
        val gapless: Boolean,
        val automix: Boolean,
        val style: moe.rgsekai.sekaitune.playback.smart.AutomixStyle = moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP,
        val mixAlbumTracks: Boolean = false,
        val tempoMatch: Boolean = true,
    )

    private data class Quadruple<A, B, C, D>(
        val first: A,
        val second: B,
        val third: C,
        val fourth: D,
    )

    private data class CrossfadeTarget(
        val index: Int,
        val mediaId: String,
    )

    private data class PendingHistoryFinalization(
        val sessionToken: Long,
        val eventId: Long?,
        val remoteRegistered: Boolean,
    )

    private data class ImmediateHistoryResult(
        val eventId: Long?,
        val remoteRegistered: Boolean,
    )

    private fun PlayerResponse.PlaybackTracking.remotePlaybackTrackingUrl(): String? =
        with(PlaybackServiceHelpers) { remotePlaybackTrackingUrl() }

    private fun isAppInForeground(): Boolean {
        val activityManager = getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager
        val appProcesses = activityManager.runningAppProcesses ?: return false
        return appProcesses.any { processInfo ->
            processInfo.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND &&
                processInfo.processName == packageName
        }
    }

    private fun promptLoginRecovery(
        mediaId: String,
        targetUrl: String,
    ) {
        if (!isAppInForeground()) return

        val now = System.currentTimeMillis()
        val lastPrompt = lastLoginRecoveryPrompt
        if (lastPrompt?.first == mediaId && now - lastPrompt.second < 10000L) return
        lastLoginRecoveryPrompt = mediaId to now

        val deepLink = Uri.parse("SekaiTune://login?url=${Uri.encode(targetUrl)}")
        val intent =
            Intent(Intent.ACTION_VIEW, deepLink, this, MainActivity::class.java).apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP)
                addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP)
            }

        runCatching {
            startActivity(intent)
        }.onFailure {
            Timber.e(it, "Failed to open login recovery for %s", mediaId)
        }
    }

    private fun Throwable.isRequestTimeout(): Boolean =
        with(PlaybackServiceHelpers) { isRequestTimeout() }

    private fun Throwable.isNetworkConnectionFailure(): Boolean =
        with(PlaybackServiceHelpers) { isNetworkConnectionFailure() }

    lateinit var sleepTimer: SleepTimer

    @Inject
    @PlayerCache
    lateinit var playerCache: Cache

    @Inject
    @DownloadCache
    lateinit var downloadCache: Cache

    @Inject
    lateinit var audioEffectsService: moe.rgsekai.sekaitune.eq.AudioEffectsService
    @Inject
    lateinit var audioEffectsStore: moe.rgsekai.sekaitune.eq.AudioEffectsStore

    lateinit var localPlayer: ExoPlayer
        private set
    lateinit var player: Player
        private set
    lateinit var spatialAudioProcessorPrimary: SpatialAudioProcessor
    lateinit var spatialAudioProcessorSecondary: SpatialAudioProcessor
    lateinit var reverbAudioProcessorPrimary: moe.rgsekai.sekaitune.eq.audio.ReverbAudioProcessor
    lateinit var reverbAudioProcessorSecondary: moe.rgsekai.sekaitune.eq.audio.ReverbAudioProcessor
    lateinit var loudnessAudioProcessorPrimary: moe.rgsekai.sekaitune.eq.audio.LoudnessAudioProcessor
    lateinit var loudnessAudioProcessorSecondary: moe.rgsekai.sekaitune.eq.audio.LoudnessAudioProcessor
    var primaryClockSink: moe.rgsekai.sekaitune.playback.audio.AudioEffectsClockSink? = null
    var secondaryClockSink: moe.rgsekai.sekaitune.playback.audio.AudioEffectsClockSink? = null
    val replayGainTags = moe.rgsekai.sekaitune.eq.audio.ReplayGainTags()
    private lateinit var castPlaybackRepository: CastPlaybackRepository
    private lateinit var mediaSession: MediaLibrarySession

    private var isAudioEffectSessionOpened = false
    private var openedAudioSessionId: Int? = null
    val eqCapabilities = MutableStateFlow<EqCapabilities?>(null)
    private val desiredEqSettings =
        MutableStateFlow(
            EqSettings(
                enabled = false,
                bandLevelsMb = emptyList(),
                outputGainEnabled = false,
                outputGainMb = 0,
                bassBoostEnabled = false,
                bassBoostStrength = 0,
                virtualizerEnabled = false,
                virtualizerStrength = 0,
            ),
        )

    private var audioEffectsSessionId: Int? = null
    private var audioEffectsInitializationJob: Job? = null
    private var equalizer: Equalizer? = null
    private var bassBoost: BassBoost? = null
    private var virtualizer: Virtualizer? = null
    private var loudnessEnhancer: LoudnessEnhancer? = null
    private val audioEffectPlayerListener =
        object : Player.Listener {
            override fun onEvents(
                player: Player,
                events: Player.Events,
            ) {
                if (isQualityUpgradeSwapInProgress) return
                if (events.containsAny(
                        Player.EVENT_AUDIO_SESSION_ID,
                        Player.EVENT_PLAYBACK_STATE_CHANGED,
                        Player.EVENT_IS_PLAYING_CHANGED,
                    )
                ) {
                    reconcileAudioEffectSession()
                }
            }
        }

    private lateinit var widgetUpdater: MusicServiceWidgetUpdater

    private fun publishPresence() {
        val metadata = player.currentMetadata
        val state = player.playbackState
        if (metadata == null || state == Player.STATE_IDLE || state == Player.STATE_ENDED) {
            discordPresence.update(null)
            return
        }
        val song = currentSong.value?.takeIf { it.id == metadata.id }
        val durationMs = try {
            player.duration.takeIf { it > 0 } ?: (metadata.duration * 1000L)
        } catch (e: Exception) {
            0L
        }
        discordPresence.update(
            moe.rgsekai.sekaitune.discord.NowPlaying(
                mediaId = metadata.id,
                title = metadata.title,
                artist = metadata.artists.joinToString { it.name },
                album = metadata.album?.title ?: song?.song?.albumName,
                artworkUrl = metadata.thumbnailUrl,
                artistArtworkUrl = song?.artists?.firstNotNullOfOrNull { it.thumbnailUrl },
                durationMs = durationMs,
                positionMs = try { player.currentPosition.coerceAtLeast(0L) } catch (e: Exception) { 0L },
                readAtMs = System.currentTimeMillis(),
                speed = player.playbackParameters.speed,
                isPlaying = player.playWhenReady,
                quality = song?.format?.let { "${it.mimeType?.substringAfter('/')?.uppercase() ?: "AUDIO"} · ${it.bitrate?.div(1000) ?: 0} kbps" },
                isYouTube = song?.song?.isLocal != true && !metadata.id.isLocalMediaId() && !metadata.id.startsWith("content://") && !metadata.id.startsWith("file://") && !metadata.id.startsWith("addon:") && !metadata.id.startsWith("webdav:"),
            ),
        )
    }

    fun isCurrentSongLiked(): Boolean =
        if (currentMediaMetadata.value?.isRadio == true) {
            currentRadioLiked.value
        } else {
            currentSong.value?.song?.liked == true
        }

    val autoAddedMediaIds: MutableSet<String> = java.util.Collections.synchronizedSet(mutableSetOf())
    val sessionDeduplicator = SessionDeduplicator()

    private var consecutivePlaybackErr = 0

    val maxSafeGainFactor = MAX_AUDIO_NORMALIZATION_FACTOR

    @Volatile
    private var hasCalledStartForeground = false

    val togetherSessionState =
        MutableStateFlow<moe.rgsekai.sekaitune.together.TogetherSessionState>(
            moe.rgsekai.sekaitune.together.TogetherSessionState.Idle,
        )
    private var togetherServer: moe.rgsekai.sekaitune.together.TogetherServer? = null
    private var togetherOnlineHost: moe.rgsekai.sekaitune.together.FirestoreTogetherHost? = null
    private var togetherOnlineGuest: moe.rgsekai.sekaitune.together.FirestoreTogetherGuest? = null
    private var togetherClient: moe.rgsekai.sekaitune.together.TogetherClient? = null
    private var togetherBroadcastJob: Job? = null
    private var togetherOnlineConnectJob: Job? = null
    private var togetherClientEventsJob: Job? = null
    private var togetherHeartbeatJob: Job? = null
    private var togetherHostInactivityJob: Job? = null
    private var togetherHostInactivityEndSession: (suspend () -> Unit)? = null
    private var togetherClock: moe.rgsekai.sekaitune.together.TogetherClock? = null
    private var togetherSelfParticipantId: String? = null
    private var togetherAuthorityParticipantId: String? = null
    private var togetherLastAppliedQueueHash: String? = null
    private var togetherIsOnlineSession: Boolean = false

    @Volatile
    private var togetherApplyingRemote: Boolean = false

    @Volatile
    private var togetherSuppressEchoUntilElapsedMs: Long = 0L

    @Volatile
    private var togetherLastAppliedRoomStateSentAtElapsedMs: Long = 0L

    @Volatile
    private var togetherLastRemoteAppliedPlayWhenReady: Boolean? = null

    @Volatile
    private var togetherLastRemoteAppliedIndex: Int = -1

    @Volatile
    private var togetherLastRemoteAppliedRepeatMode: Int? = null

    @Volatile
    private var togetherLastRemoteAppliedShuffleEnabled: Boolean? = null

    @Volatile
    private var togetherLastSentControlAtElapsedMs: Long = 0L

    @Volatile
    private var togetherLastSentControlAction: moe.rgsekai.sekaitune.together.ControlAction? = null

    @Volatile
    private var togetherPendingGuestControl: TogetherPendingGuestControl? = null

    private fun isTogetherApplyingRemote(): Boolean = togetherApplyingRemote

    private val togetherHostId: String = "host"
    private val togetherParticipantNames = ConcurrentHashMap<String, String>()
    private var lastTogetherNoticeAtElapsedMs: Long = 0L
    private var lastTogetherNoticeKey: String? = null

    private data class TogetherPendingGuestControl(
        val desiredIsPlaying: Boolean? = null,
        val desiredIndex: Int? = null,
        val desiredTrackId: String? = null,
        val requestedAtElapsedMs: Long,
        val expiresAtElapsedMs: Long,
    )

    private fun showTogetherNotice(
        message: String,
        key: String? = null,
    ) {
        val now = android.os.SystemClock.elapsedRealtime()
        val normalizedKey = key ?: message
        if (normalizedKey == lastTogetherNoticeKey && now - lastTogetherNoticeAtElapsedMs < 2000L) return
        lastTogetherNoticeKey = normalizedKey
        lastTogetherNoticeAtElapsedMs = now
        scope.launch(SilentHandler) {
            Toast.makeText(this@MusicService, message, Toast.LENGTH_SHORT).show()
        }
    }

    private fun showTogetherParticipantNotification(
        participantName: String,
        joined: Boolean,
    ) {
        val normalizedName = participantName.trim().ifBlank { getString(R.string.together_unknown_participant) }
        val contentText =
            getString(
                if (joined) {
                    R.string.together_participant_joined_notification
                } else {
                    R.string.together_participant_left_notification
                },
                normalizedName,
            )
        val contentIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(this, TOGETHER_NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.small_icon)
                .setContentTitle(getString(R.string.music_together))
                .setContentText(contentText)
                .setContentIntent(contentIntent)
                .setCategory(Notification.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(TOGETHER_PARTICIPANT_NOTIFICATION_ID, notification)
        }.onFailure { error ->
            Timber.tag("Together").v(error, "Unable to show participant notification")
        }
    }

    private fun showTogetherInactivityNotification() {
        val contentIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(this, TOGETHER_NOTIFICATION_CHANNEL_ID)
                .setSmallIcon(R.drawable.small_icon)
                .setContentTitle(getString(R.string.music_together))
                .setContentText(getString(R.string.together_room_closed_inactivity_notification))
                .setContentIntent(contentIntent)
                .setCategory(Notification.CATEGORY_STATUS)
                .setPriority(NotificationCompat.PRIORITY_DEFAULT)
                .setAutoCancel(true)
                .build()

        runCatching {
            getSystemService(NotificationManager::class.java)
                ?.notify(TOGETHER_INACTIVITY_NOTIFICATION_ID, notification)
        }.onFailure { error ->
            Timber.tag("Together").v(error, "Unable to show inactivity notification")
        }
    }

    private fun cancelTogetherHostInactivityTimeout() {
        togetherHostInactivityJob?.cancel()
        togetherHostInactivityJob = null
    }

    private fun scheduleTogetherHostInactivityTimeout(
        sessionId: String,
        endOnlineSession: (suspend () -> Unit)? = togetherHostInactivityEndSession,
    ) {
        cancelTogetherHostInactivityTimeout()
        togetherHostInactivityEndSession = endOnlineSession
        togetherHostInactivityJob =
            ioScope.launch(SilentHandler) {
                delay(TOGETHER_HOST_INACTIVITY_TIMEOUT_MS)

                val currentState = togetherSessionState.value
                val isCurrentHostSession =
                    when (currentState) {
                        is moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting -> {
                            currentState.sessionId == sessionId
                        }

                        is moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline -> {
                            currentState.sessionId == sessionId
                        }

                        is moe.rgsekai.sekaitune.together.TogetherSessionState.Joined -> {
                            currentState.sessionId == sessionId &&
                                currentState.role is moe.rgsekai.sekaitune.together.TogetherRole.Host
                        }

                        else -> {
                            false
                        }
                    }
                val isLocalAuthority =
                    togetherAuthorityParticipantId == null ||
                        togetherAuthorityParticipantId == togetherHostId
                val participants =
                    togetherServer?.currentParticipants()
                        ?: togetherOnlineHost?.currentParticipants()
                        ?: emptyList()
                val hasConnectedGuest =
                    participants.any { participant ->
                        participant.id != togetherHostId &&
                            participant.isConnected &&
                            !participant.isPending
                    }
                if (!isCurrentHostSession ||
                    !isLocalAuthority ||
                    togetherParticipantNames.isNotEmpty() ||
                    hasConnectedGuest
                ) {
                    togetherHostInactivityJob = null
                    return@launch
                }

                togetherHostInactivityJob = null
                runCatching { endOnlineSession?.invoke() }
                    .onFailure { error ->
                        Timber.tag("Together").w(error, "Unable to end inactive online room")
                    }
                stopTogetherInternal()
                togetherSessionState.value = moe.rgsekai.sekaitune.together.TogetherSessionState.Idle
                showTogetherInactivityNotification()
                scheduleStopIfIdle()
            }
    }

    private suspend fun getOrCreateTogetherClientId(): String {
        val existing = dataStore.getAsync(TogetherClientIdKey)?.trim().orEmpty()
        if (existing.isNotBlank()) return existing
        val generated =
            java.util.UUID
                .randomUUID()
                .toString()
        dataStore.edit { prefs -> prefs[TogetherClientIdKey] = generated }
        return generated
    }

    private fun ensureStartedAsForeground() {
        if (hasCalledStartForeground) return

        ColdStartTimer.addStage("ensureStartedAsForeground Start")
        val notification =
            try {
                ColdStartTimer.addStage("Build Foreground Notification Start")
                val contentIntent =
                    PendingIntent.getActivity(
                        this,
                        0,
                        Intent(this, MainActivity::class.java),
                        PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    )

                val result =
                    NotificationCompat
                        .Builder(this, CHANNEL_ID)
                        .setSmallIcon(R.drawable.small_icon)
                        .setContentTitle(getString(R.string.music_player))
                        .setContentText(getString(R.string.app_name))
                        .setContentIntent(contentIntent)
                        .setCategory(Notification.CATEGORY_SERVICE)
                        .setPriority(NotificationCompat.PRIORITY_LOW)
                        .setOngoing(true)
                        .setOnlyAlertOnce(true)
                        .build()
                ColdStartTimer.addStage("Build Foreground Notification End")
                result
            } catch (e: Exception) {
                reportException(e)
                return
            }

        try {
            ColdStartTimer.addStage("startForeground Start")
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                startForeground(
                    NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
                )
            } else {
                startForeground(NOTIFICATION_ID, notification)
            }
            hasCalledStartForeground = true
            ColdStartTimer.addStage("startForeground End")
        } catch (e: Exception) {
            reportException(e)
        }
    }

    private fun promoteToStartedService() {
        runCatching { startService(Intent(this, MusicService::class.java)) }
            .onFailure { reportException(it) }
    }

    private fun cancelIdleStop() {
        idleStopJob?.cancel()
        idleStopJob = null
    }

    private fun hasResumablePlaybackNotification(): Boolean {
        val state = player.playbackState
        return player.mediaItemCount > 0 &&
            player.currentMediaItem != null &&
            state != Player.STATE_IDLE &&
            state != Player.STATE_ENDED
    }

    private fun stopForegroundAndSelf() {
        cancelIdleStop()
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                stopForeground(STOP_FOREGROUND_REMOVE)
            } else {
                stopForeground(true)
            }
        }
        hasCalledStartForeground = false
        stopSelf()
    }

    private fun scheduleStopIfIdle() {
        if (hasBoundClients) return
        if (hasResumablePlaybackNotification()) {
            cancelIdleStop()
            promoteToStartedService()
            ensureStartedAsForeground()
            return
        }
        val togetherIdle = togetherSessionState.value is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle
        if (!togetherIdle) {
            cancelIdleStop()
            return
        }

        val state = player.playbackState
        val delayMs =
            when (state) {
                Player.STATE_ENDED, Player.STATE_IDLE -> 30_000L
                else -> 60_000L
            }

        cancelIdleStop()
        idleStopJob =
            scope.launch {
                delay(delayMs)
                if (hasBoundClients) return@launch
                if (hasResumablePlaybackNotification()) return@launch
                if (togetherSessionState.value !is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle) return@launch
                stopForegroundAndSelf()
            }
    }

    override fun onCreate() {
        ColdStartTimer.addStage("MusicService onCreate Start")
        super.onCreate()
        SmartTrackBuffer.init(this)
        ColdStartTimer.addStage("MusicService super.onCreate Done")
        ensureScopesActive()

        currentBinder = binder

        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                ColdStartTimer.addStage("MusicService: Creating Notification Channels")
                val nm = getSystemService(NotificationManager::class.java)
                nm?.createNotificationChannel(
                    NotificationChannel(
                        CHANNEL_ID,
                        getString(R.string.music_player),
                        NotificationManager.IMPORTANCE_LOW,
                    ),
                )
                nm?.createNotificationChannel(
                    NotificationChannel(
                        TOGETHER_NOTIFICATION_CHANNEL_ID,
                        getString(R.string.music_together),
                        NotificationManager.IMPORTANCE_DEFAULT,
                    ),
                )
            }
        } catch (e: Exception) {
            reportException(e)
        }

        spatialAudioProcessorPrimary = SpatialAudioProcessor(audioEffectsService)
        spatialAudioProcessorSecondary = SpatialAudioProcessor(audioEffectsService)
        reverbAudioProcessorPrimary = moe.rgsekai.sekaitune.eq.audio.ReverbAudioProcessor(audioEffectsService)
        reverbAudioProcessorSecondary = moe.rgsekai.sekaitune.eq.audio.ReverbAudioProcessor(audioEffectsService)
        loudnessAudioProcessorPrimary = moe.rgsekai.sekaitune.eq.audio.LoudnessAudioProcessor(audioEffectsService)
        loudnessAudioProcessorSecondary = moe.rgsekai.sekaitune.eq.audio.LoudnessAudioProcessor(audioEffectsService)

        ColdStartTimer.addStage("MusicService: Initializing ExoPlayer")
        localPlayer =
            ExoPlayer
                .Builder(this)
                .setMediaSourceFactory(createMediaSourceFactory())
                .setRenderersFactory(
                    createRenderersFactory(
                        spatialAudioProcessorPrimary,
                        reverbAudioProcessorPrimary,
                        loudnessAudioProcessorPrimary,
                    ) { primaryClockSink = it },
                )
                .setLoadControl(createPrimaryLoadControl())
                .setTrackSelector(DefaultTrackSelector(this, SafeTrackSelectionFactory()))
                .setHandleAudioBecomingNoisy(true)
                .setWakeMode(C.WAKE_MODE_NETWORK)
                .setAudioAttributes(
                    playbackAudioAttributes(),
                    false,
                ).setSeekBackIncrementMs(5000)
                .setSeekForwardIncrementMs(5000)
                .setDeviceVolumeControlEnabled(true)
                .build()
                .apply {
                    addAnalyticsListener(PlaybackStatsListener(false, this@MusicService))
                    addListener(audioEffectPlayerListener)
                    setOffloadEnabled(false)
                }
        ColdStartTimer.addStage("MusicService: ExoPlayer Built")
        castPlaybackRepository = CastPlaybackRepositoryLocator.get(this)
        ColdStartTimer.addStage("MusicService: Wrapping Player")
        player =
            castPlaybackRepository
                .createPlayer(
                    context = this,
                    localPlayer = localPlayer,
                    mediaItemResolver = CastMediaItemResolver(::resolveMediaItemForCast),
                ).apply {
                    addListener(this@MusicService)
                    sleepTimer =
                        SleepTimer(
                            scope = scope,
                            player = this,
                            isFadeOutEnabled = { dataStore.get(SleepTimerFadeOutEnabledKey, true) },
                            fadeOutDurationSeconds = { dataStore.get(SleepTimerFadeOutDurationSecondsKey, SleepTimer.DEFAULT_FADE_OUT_SECONDS) },
                            onVolumeFactorChanged = { factor ->
                                sleepTimerVolumeFactor = factor
                                applyEffectiveVolumeImmediately()
                            },
                        )
                    addListener(sleepTimer)
                }
        ColdStartTimer.addStage("MusicService: Player Ready")
        playerInitialized.value = true
        widgetUpdater =
            MusicServiceWidgetUpdater(
                service = this,
                player = player,
                scope = scope,
                loadWidgetInsights = loadWidgetInsightsUseCase,
                loadWidgetShortcuts = loadWidgetShortcutsUseCase,
            )

        qualityUpgradeManager.swapCallback = { mediaId, upgradedItem, customHeaders, targetPositionMs, bitrateBps, sampleRateHz ->
            swapToUpgradedStream(mediaId, upgradedItem, customHeaders, targetPositionMs, bitrateBps, sampleRateHz)
        }
        qualityUpgradeManager.revertCallback = { mediaId, positionMs ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                revertToYouTubeStream(mediaId, positionMs)
            } else {
                android.os.Handler(mainLooper).post {
                    revertToYouTubeStream(mediaId, positionMs)
                }
            }
        }
        qualityUpgradeManager.onUpgradeSettled = { settledMediaId ->
            if (Looper.myLooper() == Looper.getMainLooper()) {
                if (player.currentMediaItem?.mediaId?.trim() == settledMediaId.trim()) {
                    updateNextStreamPreload()
                }
            } else {
                android.os.Handler(mainLooper).post {
                    if (player.currentMediaItem?.mediaId?.trim() == settledMediaId.trim()) {
                        updateNextStreamPreload()
                    }
                }
            }
        }
        qualityUpgradeManager.isEligibleForUpgrade = {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                isEligibleForQualityUpgrade()
            } else {
                audioQuality == moe.rgsekai.sekaitune.constants.AudioQuality.MAX &&
                    audioQualityManager.isMaxAllowed() &&
                    !isLowDataModeActive() &&
                    safePlaybackMediaId?.let { id ->
                        id.isNotBlank() && !id.isLocalMediaId() &&
                            !id.startsWith("content://") && !id.startsWith("file://") && !id.startsWith("addon:")
                    } == true &&
                    currentSong.value?.song?.isLocal != true
            }
        }
        qualityUpgradeManager.playerCurrentMediaId = {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                val id = player.currentMediaItem?.mediaId
                safePlaybackMediaId = id
                id
            } else {
                safePlaybackMediaId
            }
        }
        qualityUpgradeManager.playerIsPlaying = {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                val playing = player.isPlaying
                safeIsPlaybackActive = playing
                playing
            } else {
                safeIsPlaybackActive
            }
        }
        qualityUpgradeManager.playerCurrentPosition = {
            getSafePlaybackPosition()
        }
        qualityUpgradeManager.playerDuration = {
            if (Looper.myLooper() == Looper.getMainLooper()) {
                val dur = try { player.duration } catch (e: Exception) { safeTrackDurationMs }
                if (dur > 0L) safeTrackDurationMs = dur
                dur
            } else {
                safeTrackDurationMs
            }
        }

        audioManager = getSystemService(Context.AUDIO_SERVICE) as AudioManager
        audioOutputResolver = AudioOutputResolver(audioManager)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            audioManager.setAllowedCapturePolicy(android.media.AudioAttributes.ALLOW_CAPTURE_BY_ALL)
        }
        wakeLock =
            (getSystemService(Context.POWER_SERVICE) as PowerManager)
                .newWakeLock(PowerManager.PARTIAL_WAKE_LOCK, "SekaiTune:Playback")
                .also { it.setReferenceCounted(false) }
        setupAudioFocusRequest()
        audioManager.registerAudioDeviceCallback(audioDeviceCallback, android.os.Handler(mainLooper))
        audioDeviceCallbackRegistered = true
        lastAudioOutputDeviceSignature = currentAudioOutputDeviceSignature()
        audioOutputResolver.refresh()
        equalizerStore.onActiveOutputDeviceChanged(audioOutputResolver.activeAudioDevice.value)
        setMediaNotificationProvider(
            SekaiTuneMediaNotificationProvider(this, R.drawable.small_icon),
        )

        mediaLibrarySessionCallback.apply {
            toggleLike = ::toggleLike
            toggleStartRadio = ::toggleStartRadio
            toggleLibrary = ::toggleLibrary
            getCustomLayout = ::buildCustomLayout
        }
        ColdStartTimer.addStage("MusicService: Building MediaLibrarySession")
        val initialLayout = buildCustomLayout()
        mediaSession = MediaLibrarySession
            .Builder(this, player, mediaLibrarySessionCallback)
            .setSessionActivity(
                PendingIntent.getActivity(
                    this,
                    0,
                    Intent(this, MainActivity::class.java),
                    PendingIntent.FLAG_IMMUTABLE,
                )
            )
            .setBitmapLoader(CoilBitmapLoader(this, scope))
            .setCustomLayout(initialLayout)
            .setMediaButtonPreferences(initialLayout)
            .build()
        addSession(mediaSession)
        ColdStartTimer.addStage("MusicService: MediaLibrarySession Built")

        floatingLyrics = moe.rgsekai.sekaitune.floating.FloatingLyrics(
            context = this,
            database = database,
            source = moe.rgsekai.sekaitune.car.CarLyricsSource(database, lyricsHelper),
            song = currentMediaMetadata,
            player = kotlinx.coroutines.flow.MutableStateFlow(player),
            scope = scope,
        ).also { it.start() }

        updateNotification()
        player.repeatMode = REPEAT_MODE_OFF
        startStatsProgressTicker()

        ColdStartTimer.addStage("MusicService onCreate End")
        scope.launch(Dispatchers.IO) {
            val prefs = dataStore.data.first()
            val repeatMode = prefs[RepeatModeKey] ?: REPEAT_MODE_OFF
            val volume = (prefs[PlayerVolumeKey] ?: 1f).coerceIn(0f, 1f)
            val offload = prefs[AudioOffload] ?: false
            val crossfadePrefEnabled = prefs[CrossfadeEnabledKey] ?: true
            withContext(Dispatchers.Main) {
                player.repeatMode = repeatMode
                playerVolume.value = volume
                updateAudioOffload(offload && !crossfadePrefEnabled)
            }
        }

        connectivityManager = getSystemService()!!
        connectivityObserver = NetworkConnectivityObserver(this)

        scope.launch {
            connectivityObserver.networkStatus.collect { isConnected ->
                isNetworkConnected.value = isConnected
                if (isConnected) {
                    discordPresence.nudge()
                }
                if (!audioQualityManager.isMaxAllowed()) {
                    qualityUpgradeManager.cancelUpgrade("Network does not permit Max quality")
                }
                if (isConnected && waitingForNetworkConnection.value) {
                    waitingForNetworkConnection.value = false
                    if (player.currentMediaItem != null && player.playWhenReady &&
                        player.playbackState == Player.STATE_IDLE
                    ) {
                        player.prepare()
                        player.play()
                    }
                }
            }
        }

        combine(playerVolume, normalizeFactor, audioFocusVolumeFactor) { playerVolume, normalizeFactor, audioFocusVolumeFactor ->
            calculateEffectivePlayerVolume(playerVolume, normalizeFactor, audioFocusVolumeFactor)
        }.collectLatest(scope) { finalVolume ->
            updateEffectiveVolume(finalVolume)
        }

        playerVolume.debounce(1000).collect(ioScope) { volume ->
            dataStore.edit { settings ->
                settings[PlayerVolumeKey] = volume
            }
        }

        currentSong.collect(scope) { song ->
            updateNotification()
            widgetUpdater.update()
            publishPresence()
        }

        combine(
            currentMediaMetadata.distinctUntilChangedBy { it?.id },
            dataStore.data.map { it[ShowLyricsKey] ?: false }.distinctUntilChanged(),
        ) { mediaMetadata, showLyrics ->
            mediaMetadata to showLyrics
        }.collectLatest(ioScope) { (mediaMetadata, showLyrics) ->
            if (showLyrics && mediaMetadata != null && database
                    .lyrics(mediaMetadata.id)
                    .first() == null
            ) {
                val lyrics = lyricsHelper.getLyrics(mediaMetadata)
                database.query {
                    insertLyricsIfAbsent(
                        id = mediaMetadata.id,
                        lyrics = lyrics,
                    )
                }
            }

            if (mediaMetadata != null) {
                moe.rgsekai.sekaitune.lyrics.translation.SessionTranslationCoordinator.onSongChanged(
                    context = this@MusicService,
                    scope = ioScope,
                    database = database,
                    mediaMetadata = mediaMetadata,
                )
            }
        }

        dataStore.data
            .map { it[SkipSilenceKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) {
                localPlayer.skipSilenceEnabled = it
                secondaryCrossfadePlayer?.skipSilenceEnabled = it
            }

        dataStore.data
            .map { it[PlayAlongsideOtherAppsKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { playAlongside ->
                playAlongsideOtherApps = playAlongside
                if (playAlongside) {
                    startPlayingAlongsideOtherApps()
                } else {
                    stopPlayingAlongsideOtherApps()
                }
            }

        dataStore.data
            .map { it[PauseOnDeviceMuteKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                pauseOnDeviceMuteEnabled = enabled
                if (!enabled) {
                    wasAutoPausedByDeviceMute = false
                    unregisterMuteRecoveryObserver()
                } else {
                    handleDeviceMuteStateChanged()
                }
            }

        dataStore.data
            .map { (it[DeviceMutePlaybackRecoveryVolumeKey] ?: 0).coerceIn(0, 100) }
            .distinctUntilChanged()
            .collectLatest(scope) { percent ->
                deviceMutePlaybackRecoveryVolumePercent = percent
            }

        dataStore.data
            .map { it[AutoStartOnBluetoothKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                autoStartOnBluetoothEnabled = enabled
                if (enabled) {
                    registerBluetoothReceiver()
                } else {
                    unregisterBluetoothReceiver()
                }
            }

        dataStore.data
            .map { it[LockscreenAodEnabledKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                isLockscreenAodEnabled = enabled
                if (enabled) {
                    registerScreenReceiver()
                } else {
                    unregisterScreenReceiver()
                }
                updatePreAttachedOverlay()
            }

        dataStore.data
            .map { it[LockScreenShowWhenPausedKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { showWhenPaused ->
                isLockscreenShowWhenPaused = showWhenPaused
                updatePreAttachedOverlay()
            }

        dataStore.data
            .map { it[SyncLikesToSpotifyKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                syncLikesToSpotifyEnabled = enabled
                updateNotification()
                widgetUpdater.update()
            }

        combine(
            dataStore.data.map { it[AudioOffload] ?: false },
            dataStore.data.map { it[CrossfadeEnabledKey] ?: true },
            dataStore.data.map { it[SpatialAudioEnabledKey] ?: false },
        ) { offloadEnabled, crossfadeEnabled, spatialAudioEnabled ->
            Triple(offloadEnabled, crossfadeEnabled, spatialAudioEnabled)
        }.distinctUntilChanged()
            .collectLatest(scope) { (offloadEnabled, crossfadeEnabled, spatialAudioEnabled) ->
                val effectiveOffload = offloadEnabled && !crossfadeEnabled && !spatialAudioEnabled
                updateAudioOffload(effectiveOffload)
                if (effectiveOffload) {
                    val skipSilenceEnabled = dataStore.get(SkipSilenceKey, false)
                    if (skipSilenceEnabled) {
                        dataStore.edit { it[SkipSilenceKey] = false }
                        localPlayer.skipSilenceEnabled = false
                    }
                }
            }

        combine(
            dataStore.data.map { it[SpatialAudioEnabledKey] ?: false },
            dataStore.data.map { it[SpatialAudioDisableOnPhoneSpeakerKey] ?: true },
        ) { enabled, disableOnSpeaker ->
            enabled to disableOnSpeaker
        }.distinctUntilChanged()
            .collectLatest(scope) { (enabled, disableOnSpeaker) ->
                updateSpatialAudioState(enabled, disableOnSpeaker)
            }

        audioEffectsStore.spatial
            .collectLatest(scope) { spatial ->
                updateSpatialAudioState(spatial.enabled, spatial.disableOnSpeaker)
            }

        audioEffectsStore.playback
            .collectLatest(scope) { playback ->
                val params = androidx.media3.common.PlaybackParameters(playback.speed, playback.pitch)
                if (::player.isInitialized && player.playbackParameters != params) {
                    player.playbackParameters = params
                }
            }

        audioEffectsStore.volume
            .collectLatest(scope) {
                primaryClockSink?.applyVolume()
                secondaryClockSink?.applyVolume()
            }

        audioEffectsStore.normalize
            .collectLatest(scope) {
                primaryClockSink?.applyVolume()
                secondaryClockSink?.applyVolume()
            }

        combine(dataStore.data, togetherSessionState) { prefs, togetherState ->
            val enabled = prefs[CrossfadeEnabledKey] ?: true
            val durationSeconds = prefs[CrossfadeDurationKey] ?: 3f
            val gapless = prefs[CrossfadeGaplessKey] ?: false
            val automix = prefs[AutomixEnabledKey] ?: false
            val styleStr = prefs[AutomixStyleKey]
            val style = runCatching {
                if (styleStr != null) moe.rgsekai.sekaitune.playback.smart.AutomixStyle.valueOf(styleStr)
                else moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP
            }.getOrDefault(moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP)
            val mixAlbumTracks = prefs[AutomixMixAlbumTracksKey] ?: false
            val tempoMatch = prefs[AutomixTempoMatchKey] ?: true
            CrossfadeConfig(
                enabled = enabled && togetherState is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle,
                durationSeconds = durationSeconds,
                gapless = gapless,
                automix = automix,
                style = style,
                mixAlbumTracks = mixAlbumTracks,
                tempoMatch = tempoMatch,
            )
        }.distinctUntilChanged()
            .collectLatest(scope) { config ->
                crossfadeEnabled = config.enabled
                crossfadeDurationMs =
                    (config.durationSeconds.coerceIn(0f, 10f) * 1000f)
                        .roundToLong()
                        .coerceAtLeast(0L)
                crossfadeGapless = config.gapless
                automixEnabled = config.automix
                automixStyle = config.style
                automixMixAlbumTracks = config.mixAlbumTracks
                automixTempoMatch = config.tempoMatch
                if (crossfadeEnabled && crossfadeDurationMs > 0L) {
                    scheduleCrossfade()
                } else {
                    cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                }
            }

        com.google.firebase.auth.FirebaseAuth.getInstance().addAuthStateListener { firebaseAuth ->
            val user = firebaseAuth.currentUser
            if (user != null && !user.isAnonymous) {
                val current = togetherSessionState.value
                if (current is moe.rgsekai.sekaitune.together.TogetherSessionState.Error && current.isSignInRequired) {
                    scope.launch(SilentHandler) {
                        togetherSessionState.value = moe.rgsekai.sekaitune.together.TogetherSessionState.Idle
                    }
                }
            }
        }

        dataStore.data
            .map { it[WakelockKey] ?: false }
            .distinctUntilChanged()
            .collectLatest(scope) { enabled ->
                wakelockEnabled = enabled
                updateWakeLock()
            }

        // Initialize lyrics pre-load manager
        lyricsPreloadManager =
            LyricsPreloadManager(
                context = this,
                database = database,
                networkConnectivity = connectivityObserver,
                lyricsHelper = lyricsHelper,
            )

        dataStore.data
            .map(::readEqSettingsFromPrefs)
            .distinctUntilChanged()
            .collectLatest(scope) { settings ->
                desiredEqSettings.value = settings
                applyEqSettingsToEffects(settings)
            }

        combine(
            currentMediaMetadata
                .map { it?.id }
                .distinctUntilChanged(),
            currentFormat,
            dataStore.data
                .map { it[AudioNormalizationKey] ?: true }
                .distinctUntilChanged(),
        ) { mediaId, format, normalizeAudio ->
            normalizeAudio to resolveAudioNormalizationFactor(mediaId, format, normalizeAudio)
        }.distinctUntilChanged()
            .collectLatest(scope) { (normalizeAudio, factor) ->
                audioNormalizationEnabled = normalizeAudio
                normalizeFactor.value = factor
            }

        combine(
            dataStore.data
                .map { prefs ->
                    Triple(
                        prefs[SmartTrimmerKey] ?: isTvDevice(),
                        prefs[MaxSongCacheSizeKey] ?: 1024,
                        (prefs[SmartTrimmerPercentKey] ?: 20).coerceIn(0, 60),
                    )
                }.distinctUntilChanged(),
            smartTrimmerCheckTrigger,
        ) { settings, _ ->
            settings
        }.debounce(300)
            .collectLatest(ioScope) { (enabled, maxSongCacheSizeMb, trimPercent) ->
                if (!enabled) return@collectLatest
                if (maxSongCacheSizeMb <= 0 || maxSongCacheSizeMb == -1) return@collectLatest
                val bytesPerMb = 1024L * 1024L
                val safeSizeMb = maxSongCacheSizeMb.toLong().coerceAtMost(Long.MAX_VALUE / bytesPerMb)
                val limitBytes = safeSizeMb * bytesPerMb
                trimPlayerCacheToBytes(limitBytes, trimPercent)
            }

        scope.launch(Dispatchers.IO) {
            runCatching {
                val lastRadio = persistenceManager.readValidLastRadioStation()
                if (lastRadio != null) {
                    playerInitialized.first { it }
                    val restoredItem = lastRadio.toDomain().toMediaItem(lastRadio.url)
                    pendingRestoredRadioStation = lastRadio
                    withContext(Dispatchers.Main) {
                        isRestoringPersistentState = true
                        try {
                            player.setMediaItem(restoredItem)
                            player.playWhenReady = false
                            abandonAudioFocus()
                            currentMediaMetadata.value = restoredItem.metadata
                            updateNotification()
                        } finally {
                            isRestoringPersistentState = false
                        }
                    }
                } else if (dataStore.get(PersistentQueueKey, true)) {
                    playerInitialized.first { it }
                    val savedQueueTypeName = dataStore.get(ActiveQueueTypeKey, ActiveQueueType.ONLINE.name)
                    val initialQueueType = if (savedQueueTypeName == ActiveQueueType.LOCAL.name) ActiveQueueType.LOCAL else ActiveQueueType.ONLINE
                    withContext(Dispatchers.Main) {
                        activeQueueType.value = initialQueueType
                    }
                    val onlineQueue = persistenceManager.readPersistentObject<PersistQueue>(PlaybackPersistenceManager.PERSISTENT_QUEUE_FILE)
                    val onlineState = persistenceManager.readPersistentObject<PersistPlayerState>(PlaybackPersistenceManager.PERSISTENT_PLAYER_STATE_FILE)
                    if (onlineQueue != null && onlineState != null) {
                        savedOnlineQueueSnapshot = onlineQueue to onlineState
                    }
                    val localQueue = persistenceManager.readPersistentObject<PersistQueue>(PlaybackPersistenceManager.PERSISTENT_LOCAL_QUEUE_FILE)
                    val localState = persistenceManager.readPersistentObject<PersistPlayerState>(PlaybackPersistenceManager.PERSISTENT_LOCAL_PLAYER_STATE_FILE)
                    if (localQueue != null && localState != null) {
                        savedLocalQueueSnapshot = localQueue to localState
                    }

                    val persistedQueue = if (initialQueueType == ActiveQueueType.LOCAL) localQueue else onlineQueue
                    val persistedPlayerState = if (initialQueueType == ActiveQueueType.LOCAL) localState else onlineState

                    if (persistedQueue != null || persistedPlayerState != null) {
                        isRestoringPersistentState = true
                    }

                    // Parallelize stream pre-warm for the persisted queue target song (for WIDGET_PLAY_PAUSE / auto-resume)
                    val targetMediaId = persistedQueue?.items?.getOrNull(persistedQueue.mediaItemIndex)?.id
                        ?: persistedQueue?.items?.firstOrNull()?.id
                    if (!targetMediaId.isNullOrBlank()) {
                        ColdStartTimer.addStage("Pre-Warm Persisted Target Start: $targetMediaId")
                        preResolveAudioStream(targetMediaId)
                    }

                    var restoredQueue = false
                    try {
                        persistedQueue?.let { queue ->
                            ColdStartTimer.addStage("Restore Queue Start")
                            restorePersistentQueue(queue)
                            ColdStartTimer.addStage("Restore Queue End")
                            restoredQueue = true
                        }
                        persistedPlayerState?.let { playerState ->
                            ColdStartTimer.addStage("Restore State Start")
                            restorePersistentPlayerState(playerState, restoredQueue)
                            ColdStartTimer.addStage("Restore State End")
                        }
                    } finally {
                        isRestoringPersistentState = false
                    }
                }
            }.onFailure { error ->
                if (error is CancellationException) throw error
                Timber.tag(TAG).w(error, "Failed to restore persisted queue, clearing data")
                isRestoringPersistentState = false
                cancelRestoredQueueHydration()
                persistenceManager.clearPersistedQueueFiles()
            }
            withContext(Dispatchers.Main) {
                queueRestoreCompleted.value = true
            }
        }

        scope.launch {
            while (isActive) {
                delay(if (player.isPlaying) 10.seconds else 30.seconds)
                val shouldSave = withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }
                if (shouldSave && player.mediaItemCount > 0) {
                    saveQueueToDisk()
                }
            }
        }
    }

    private fun ensureScopesActive() {
        if (!scopeJob.isActive) {
            scopeJob = Job()
        }
        if (!scope.isActive) {
            scope = CoroutineScope(Dispatchers.Main + scopeJob)
        }
        if (!ioScope.isActive) {
            ioScope = CoroutineScope(Dispatchers.IO + scopeJob)
        }
    }

    private fun cancelRestoredQueueHydration() {
        restoredQueueHydrationGeneration.incrementAndGet()
        restoredQueueBackfillJob?.cancel()
        restoredQueueBackfillJob = null
        isHydratingRestoredQueue = false
    }

    private fun resolveLocalContentUri(uri: Uri): Uri {
        if (uri.scheme?.lowercase(Locale.US) != "content") return uri
        val authority = uri.authority ?: return uri
        val docId =
            runCatching {
                if (DocumentsContract.isDocumentUri(this, uri)) {
                    DocumentsContract.getDocumentId(uri)
                } else if (DocumentsContract.isTreeUri(uri)) {
                    runCatching { DocumentsContract.getDocumentId(uri) }.getOrNull()
                        ?: DocumentsContract.getTreeDocumentId(uri)
                } else {
                    val pathSegments = uri.pathSegments
                    val docIndex = pathSegments.indexOf("document")
                    if (docIndex != -1 && docIndex + 1 < pathSegments.size) {
                        pathSegments[docIndex + 1]
                    } else {
                        null
                    }
                }
            }.getOrNull() ?: return uri

        val persisted = runCatching { contentResolver.persistedUriPermissions }.getOrNull().orEmpty()
        for (perm in persisted) {
            if (!perm.isReadPermission || perm.uri.authority != authority) continue
            val treeDocUri = runCatching { DocumentsContract.buildDocumentUriUsingTree(perm.uri, docId) }.getOrNull()
            if (treeDocUri != null) {
                return treeDocUri
            }
        }
        return uri
    }

    private suspend fun restorePersistentQueue(persistedQueue: PersistQueue) {
        cancelRestoredQueueHydration()
        val hydrationGeneration = restoredQueueHydrationGeneration.incrementAndGet()
        isHydratingRestoredQueue = true

        val itemQueue = persistedQueue.toQueue()
        val continuationQueue = persistedQueue.toContinuationQueue()
        val hideExplicit = dataStore.get(HideExplicitKey, false)
        val hideVideo = dataStore.get(HideVideoKey, false)
        val filterAi = dataStore.get(FilterAiSongsKey, false)
        val initialStatus =
            itemQueue
                .getInitialStatus()
                .filterExplicit(hideExplicit)
                .filterVideo(hideVideo)
                .filterAiGenerated(filterAi)

        withContext(Dispatchers.Main) {
            if (hydrationGeneration != restoredQueueHydrationGeneration.get()) {
                return@withContext
            }
            currentQueue = continuationQueue
            queueTitle = initialStatus.title

            val rawItems = initialStatus.items
            if (rawItems.isEmpty()) {
                if (hydrationGeneration == restoredQueueHydrationGeneration.get()) {
                    isHydratingRestoredQueue = false
                }
                return@withContext
            }

            val items = rawItems.map { mediaItem ->
                val currentUri = mediaItem.localConfiguration?.uri
                if (currentUri != null && currentUri.scheme?.lowercase(Locale.US) == "content") {
                    val resolvedUri = resolveLocalContentUri(currentUri)
                    if (resolvedUri != currentUri) {
                        mediaItem.buildUpon().setUri(resolvedUri).build()
                    } else {
                        mediaItem
                    }
                } else {
                    mediaItem
                }
            }

            val fullIndex = initialStatus.mediaItemIndex.coerceIn(0, items.lastIndex)
            val windowStart = (fullIndex - 20).coerceAtLeast(0)
            val windowEnd = (fullIndex + 50).coerceAtMost(items.size)

            val initialChunk = items.subList(windowStart, windowEnd)
            val relativeIndex = (fullIndex - windowStart).coerceIn(0, initialChunk.lastIndex)

            player.setMediaItems(
                initialChunk,
                relativeIndex,
                initialStatus.position,
            )
            player.prepare()
            player.playWhenReady = false
            currentMediaMetadata.value = player.currentMetadata
            updateNotification()
            resolveArtworkIfMissing(player.currentMediaItem)

            if (items.size > initialChunk.size) {
                restoredQueueBackfillJob =
                    scope.launch(SilentHandler) {
                        try {
                            delay(2000)
                            if (!isActive || player.mediaItemCount == 0) return@launch
                            if (windowStart > 0) {
                                player.addMediaItems(0, items.subList(0, windowStart))
                            }
                            if (windowEnd < items.size) {
                                player.addMediaItems(items.subList(windowEnd, items.size))
                            }
                        } finally {
                            if (hydrationGeneration == restoredQueueHydrationGeneration.get()) {
                                isHydratingRestoredQueue = false
                                restoredQueueBackfillJob = null
                                if (isActive && dataStore.get(PersistentQueueKey, true) && player.mediaItemCount > 0) {
                                    saveQueueToDisk()
                                }
                            }
                        }
                    }
            } else {
                if (hydrationGeneration == restoredQueueHydrationGeneration.get()) {
                    isHydratingRestoredQueue = false
                }
            }
        }
    }

    private suspend fun restorePersistentPlayerState(
        playerState: PersistPlayerState,
        restoredQueue: Boolean,
    ) {
        withContext(Dispatchers.Main) {
            player.repeatMode = playerState.repeatMode
            player.shuffleModeEnabled = playerState.shuffleModeEnabled
            playerVolume.value = playerState.volume.coerceIn(0f, 1f)

            if (player.mediaItemCount > 0) {
                val index =
                    when {
                        restoredQueue -> {
                            player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
                        }

                        playerState.currentMediaItemIndex in 0 until player.mediaItemCount -> {
                            playerState.currentMediaItemIndex
                        }

                        else -> {
                            player.currentMediaItemIndex.coerceIn(0, player.mediaItemCount - 1)
                        }
                    }
                player.seekTo(index, playerState.currentPosition.coerceAtLeast(0L))
            }

            player.playWhenReady = false
            abandonAudioFocus()

            currentMediaMetadata.value = player.currentMetadata.takeIf { player.mediaItemCount > 0 }
            updateNotification()
            resolveArtworkIfMissing(player.currentMediaItem)
        }
    }

    private fun setupAudioFocusRequest() {
        audioFocusRequest =
            AudioFocusRequest
                .Builder(AudioManager.AUDIOFOCUS_GAIN)
                .setAudioAttributes(
                    android.media.AudioAttributes
                        .Builder()
                        .setUsage(android.media.AudioAttributes.USAGE_MEDIA)
                        .setContentType(android.media.AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build(),
                ).setOnAudioFocusChangeListener { focusChange ->
                    handleAudioFocusChange(focusChange)
                }.setAcceptsDelayedFocusGain(true)
                .build()
    }

    private fun onAudioOutputDeviceChanged() {
        if (!::player.isInitialized) return
        val outputSignature = currentAudioOutputDeviceSignature()
        if (outputSignature == lastAudioOutputDeviceSignature) return
        lastAudioOutputDeviceSignature = outputSignature
        audioOutputResolver.refresh()
        equalizerStore.onActiveOutputDeviceChanged(audioOutputResolver.activeAudioDevice.value)
        updateSpatialAudioState()
        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
        player.setAudioAttributes(playbackAudioAttributes(), false)
        audioRouteRecoveryJob?.cancel()
        audioRouteRecoveryJob =
            scope.launch {
                delay(AUDIO_ROUTE_CHANGE_DEBOUNCE_MS)
                recoverAudioRouteAfterDeviceChange()
            }
    }

    private suspend fun recoverAudioRouteAfterDeviceChange() {
        if (!::player.isInitialized) return

        rebindAudioEffectsAfterRouteChange()

        if (!shouldRebuildPlaybackForAudioRouteChange()) return

        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastAudioRouteRecoveryRealtimeMs < AUDIO_ROUTE_RECOVERY_MIN_INTERVAL_MS) return
        lastAudioRouteRecoveryRealtimeMs = now

        val mediaItemIndex = player.currentMediaItemIndex.takeIf { it != C.INDEX_UNSET } ?: return
        val playbackPosition = player.currentPosition.coerceAtLeast(0L)
        val shouldResumePlayback = player.playWhenReady

        Timber.tag("MusicService").i(
            "Recovering audio route after output change at index=$mediaItemIndex position=$playbackPosition resume=$shouldResumePlayback",
        )

        if (shouldResumePlayback && !requestAudioFocus()) {
            wasPlayingBeforeAudioFocusLoss = true
            player.playWhenReady = false
            return
        }

        player.playWhenReady = false
        player.prepare()
        player.seekTo(mediaItemIndex, playbackPosition)
        delay(AUDIO_ROUTE_RECOVERY_RESUME_DELAY_MS)

        if (
            shouldResumePlayback &&
            player.currentMediaItem != null &&
            player.playbackState != Player.STATE_ENDED &&
            requestAudioFocus()
        ) {
            player.playWhenReady = true
        }
    }

    private suspend fun rebindAudioEffectsAfterRouteChange() {
        if (!isAudioEffectSessionOpened) return
        closeAudioEffectSession()
        if (!player.playWhenReady) return
        delay(AUDIO_EFFECT_ROUTE_REBIND_DELAY_MS)
        openAudioEffectSession()
    }

    private fun shouldRebuildPlaybackForAudioRouteChange(): Boolean {
        if (player.currentMediaItem == null) return false
        if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) return false
        return player.playWhenReady || player.playbackState == Player.STATE_BUFFERING
    }

    private fun currentAudioOutputDeviceSignature(): String =
        PlaybackServiceHelpers.currentAudioOutputDeviceSignature(audioManager)

    private fun playbackAudioAttributes(): AudioAttributes =
        PlaybackServiceHelpers.playbackAudioAttributes()

    private fun calculateEffectivePlayerVolume(
        playerVolume: Float,
        normalizeFactor: Float,
        audioFocusVolumeFactor: Float,
    ): Float =
        PlaybackServiceHelpers.calculateEffectivePlayerVolume(
            playerVolume = playerVolume,
            normalizeFactor = normalizeFactor,
            audioFocusVolumeFactor = audioFocusVolumeFactor * sleepTimerVolumeFactor,
            maxSafeGainFactor = maxSafeGainFactor,
        )

    private fun currentEffectivePlayerVolume(): Float =
        calculateEffectivePlayerVolume(playerVolume.value, normalizeFactor.value, audioFocusVolumeFactor.value)

    private fun currentEffectivePlayerVolumeForMediaId(mediaId: String): Float {
        val targetNormalizeFactor =
            if (audioNormalizationEnabled) {
                audioNormalizationFactorCache[mediaId] ?: 1f
            } else {
                1f
            }
        return calculateEffectivePlayerVolume(playerVolume.value, targetNormalizeFactor, audioFocusVolumeFactor.value)
    }

    private fun updateEffectiveVolume(finalVolume: Float) {
        if (!::player.isInitialized || !shouldRampEffectiveVolume(finalVolume)) {
            applyEffectiveVolumeImmediately(finalVolume)
            return
        }

        val startVolume = player.volume.takeIf { it.isFinite() }?.coerceIn(0f, maxSafeGainFactor) ?: finalVolume
        val targetVolume = finalVolume.coerceIn(0f, maxSafeGainFactor)
        if (abs(targetVolume - startVolume) <= EFFECTIVE_VOLUME_RAMP_MIN_DELTA) {
            applyEffectiveVolumeImmediately(targetVolume)
            return
        }

        effectiveVolumeRampJob?.cancel()
        effectiveVolumeRampJob =
            scope.launch {
                val durationMs =
                    if (targetVolume > startVolume) {
                        EFFECTIVE_VOLUME_RAMP_UP_MS
                    } else {
                        EFFECTIVE_VOLUME_RAMP_DOWN_MS
                    }
                val startedAtMs = android.os.SystemClock.elapsedRealtime()
                while (isActive) {
                    val elapsedMs = android.os.SystemClock.elapsedRealtime() - startedAtMs
                    val progress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    val easedProgress = progress * progress * (3f - (2f * progress))
                    val interpolatedVolume = startVolume + ((targetVolume - startVolume) * easedProgress)
                    applyEffectiveVolume(interpolatedVolume)
                    if (progress >= 1f) break
                    delay(EFFECTIVE_VOLUME_RAMP_FRAME_MS)
                }
                applyEffectiveVolume(targetVolume)
                effectiveVolumeRampJob = null
            }
    }

    private fun shouldRampEffectiveVolume(finalVolume: Float): Boolean {
        if (isResumeFadeInActive) return false
        if (isCrossfading || crossfadeHandoffInProgress) return false
        if (!shouldKeepPlaybackAudible()) return false
        if (!finalVolume.isFinite()) return false
        if (player.volume <= STUCK_MUTED_VOLUME_EPSILON) return false
        return true
    }

    private fun startResumeFadeIn(durationMs: Long = 3000L) {
        if (!::player.isInitialized || isCrossfading || crossfadeHandoffInProgress) return
        resumeFadeInJob?.cancel()
        effectiveVolumeRampJob?.cancel()
        effectiveVolumeRampJob = null

        val targetVolume = currentEffectivePlayerVolume().coerceIn(0f, maxSafeGainFactor)
        if (targetVolume <= 0f) {
            applyEffectiveVolumeImmediately(targetVolume)
            return
        }

        Timber.tag("FadeInDebug").i("[FadeIn] Starting resume fade-in: targetVolume=$targetVolume, durationMs=$durationMs")
        isResumeFadeInActive = true
        player.volume = 0f

        resumeFadeInJob = scope.launch {
            try {
                val startedAtMs = android.os.SystemClock.elapsedRealtime()
                while (isActive && player.isPlaying) {
                    val elapsedMs = android.os.SystemClock.elapsedRealtime() - startedAtMs
                    val progress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                    val currentTarget = currentEffectivePlayerVolume().coerceIn(0f, maxSafeGainFactor)
                    player.volume = (currentTarget * progress).coerceIn(0f, maxSafeGainFactor)
                    if (progress >= 1f) break
                    delay(16L)
                }
                if (isActive) {
                    applyEffectiveVolumeImmediately()
                }
            } finally {
                isResumeFadeInActive = false
                resumeFadeInJob = null
            }
        }
    }

    private fun cancelResumeFadeIn(resetToCurrentTarget: Boolean = false) {
        resumeFadeInJob?.cancel()
        resumeFadeInJob = null
        isResumeFadeInActive = false
        if (resetToCurrentTarget && ::player.isInitialized && !isCrossfading && !crossfadeHandoffInProgress) {
            applyEffectiveVolumeImmediately()
        }
    }

    private fun applyEffectiveVolumeImmediately(finalVolume: Float = currentEffectivePlayerVolume()) {
        effectiveVolumeRampJob?.cancel()
        effectiveVolumeRampJob = null
        applyEffectiveVolume(finalVolume)
    }

    private fun applyEffectiveVolume(finalVolume: Float = currentEffectivePlayerVolume()) {
        crossfadeBaseVolume = finalVolume
        val incomingPlayer = secondaryCrossfadePlayer
        if (isCrossfading && incomingPlayer != null) {
            val incomingBaseVolume =
                secondaryCrossfadeTarget?.let { currentEffectivePlayerVolumeForMediaId(it.mediaId) }
                    ?: finalVolume
            crossfadeIncomingBaseVolume = incomingBaseVolume
            applyCrossfadeVolumes(crossfadeProgress, finalVolume, incomingBaseVolume, localPlayer, incomingPlayer)
            return
        }
        if (::player.isInitialized) {
            player.volume = finalVolume
        }
        incomingPlayer?.volume = 0f
    }

    private fun ensureAudiblePlaybackVolume(reason: String) {
        if (!::player.isInitialized) return
        if (isResumeFadeInActive) return
        if (isCrossfading || crossfadeHandoffInProgress) return
        if (!shouldKeepPlaybackAudible()) return
        if (playerVolume.value <= 0f) return

        val expectedVolume = currentEffectivePlayerVolume()
        if (expectedVolume <= MIN_AUDIBLE_EFFECTIVE_VOLUME) return
        if (player.volume > STUCK_MUTED_VOLUME_EPSILON) return

        Timber.tag(TAG).w(
            "Restoring muted primary player volume during active playback: reason=%s expected=%s actual=%s",
            reason,
            expectedVolume,
            player.volume,
        )
        applyEffectiveVolumeImmediately(expectedVolume)
    }

    private fun updateAudiblePlaybackRecovery() {
        if (!::player.isInitialized || !shouldKeepPlaybackAudible()) {
            audiblePlaybackRecoveryJob?.cancel()
            audiblePlaybackRecoveryJob = null
            return
        }

        if (audiblePlaybackRecoveryJob?.isActive == true) return
        audiblePlaybackRecoveryJob =
            scope.launch {
                while (isActive && shouldKeepPlaybackAudible()) {
                    ensureAudiblePlaybackVolume("watchdog")
                    delay(AUDIBLE_PLAYBACK_VOLUME_CHECK_MS)
                }
                audiblePlaybackRecoveryJob = null
            }
    }

    private fun applyCrossfadeVolumes(
        progress: Float,
        outgoingBaseVolume: Float,
        incomingBaseVolume: Float,
        outgoingPlayer: ExoPlayer,
        incomingPlayer: ExoPlayer,
    ) {
        val clampedProgress = progress.coerceIn(0f, 1f)
        val radians = clampedProgress.toDouble() * (PI / 2.0)
        outgoingPlayer.volume = (outgoingBaseVolume * cos(radians).toFloat()).coerceIn(0f, maxSafeGainFactor)
        incomingPlayer.volume = (incomingBaseVolume * sin(radians).toFloat()).coerceIn(0f, maxSafeGainFactor)
    }

    private fun scheduleCrossfade() {
        if (!::player.isInitialized) return
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null

        if (player.currentMediaItem?.isRadio == true) {
            localPlayer.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
            return
        }

        if (isCrossfading) return
        if (!player.playWhenReady) {
            localPlayer.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
            return
        }

        val target = resolveCrossfadeTarget()
        val duration = player.duration
        val effectiveDuration = effectiveCrossfadeDuration(duration)
        if (target == null || effectiveDuration == null) {
            localPlayer.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
            return
        }

        val automixSupported = isAutomixSupported(target)
        val plan = if (automixSupported) {
            moe.rgsekai.sekaitune.playback.smart.AutomixPlanner.planTransition(
                outgoingDurationMs = duration,
                configuredFadeDurationMs = effectiveDuration,
                isAutomixEnabled = true,
                requestedStyle = automixStyle,
            )
        } else null

        if (plan?.style == moe.rgsekai.sekaitune.playback.smart.AutomixStyle.GAPLESS) {
            localPlayer.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
            return
        }

        val currentMediaId = player.currentMediaItem?.mediaId ?: return
        val currentIndex = player.currentMediaItemIndex
        var activePlan = plan
        var triggerAt = activePlan?.transitionStartMs ?: (duration - effectiveDuration - CROSSFADE_END_GUARD_MS)
        var plannedFadeDuration = activePlan?.fadeDurationMs ?: effectiveDuration
        var cueInMs = activePlan?.cueInMs ?: 0L
        var incomingRate = activePlan?.incomingPlaybackRate ?: 1.0f

        crossfadeTriggerJob =
            scope.launch {
                var hasPreparedSecondaryPlayer = false
                var hasAnalyzedAutomix = false
                while (isActive) {
                    if (!crossfadeEnabled || isCrossfading) return@launch
                    if (player.currentMediaItem?.mediaId != currentMediaId || player.currentMediaItemIndex != currentIndex) {
                        return@launch
                    }
                    if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                        return@launch
                    }

                    val remainingToTrigger = triggerAt - player.currentPosition
                    if (!hasPreparedSecondaryPlayer && remainingToTrigger <= CROSSFADE_PREPARE_AHEAD_MS) {
                        prepareSecondaryCrossfadePlayer(target, cueInMs)
                        hasPreparedSecondaryPlayer = true
                    }
                    if (automixSupported && hasPreparedSecondaryPlayer && !hasAnalyzedAutomix) {
                        hasAnalyzedAutomix = true
                        val outUri = player.currentMediaItem?.localConfiguration?.uri
                        val inUri = secondaryCrossfadePlayer?.currentMediaItem?.localConfiguration?.uri
                        val inDuration = secondaryCrossfadePlayer?.duration?.takeIf { it > 0L } ?: 0L
                        val outAnalysis = if (outUri != null) {
                            moe.rgsekai.sekaitune.playback.smart.AutomixAnalyzer.analyze(
                                context = this@MusicService,
                                mediaId = currentMediaId,
                                uri = outUri,
                                durationMs = duration,
                            )
                        } else null
                        val inAnalysis = if (inUri != null && inDuration > 0L) {
                            moe.rgsekai.sekaitune.playback.smart.AutomixAnalyzer.analyze(
                                context = this@MusicService,
                                mediaId = target.mediaId,
                                uri = inUri,
                                durationMs = inDuration,
                            )
                        } else null
                        if (outAnalysis != null || inAnalysis != null) {
                            val refined = moe.rgsekai.sekaitune.playback.smart.AutomixPlanner.planTransition(
                                outgoingDurationMs = duration,
                                configuredFadeDurationMs = effectiveDuration,
                                incomingDurationMs = inDuration,
                                isAutomixEnabled = true,
                                requestedStyle = automixStyle,
                                outgoingAnalysis = outAnalysis,
                                incomingAnalysis = inAnalysis,
                                tempoMatchEnabled = automixTempoMatch,
                            )
                            if (refined.transitionStartMs > player.currentPosition + 200L) {
                                activePlan = refined
                                triggerAt = refined.transitionStartMs
                                plannedFadeDuration = refined.fadeDurationMs
                                cueInMs = refined.cueInMs
                                incomingRate = refined.incomingPlaybackRate
                                if (cueInMs > 0L) {
                                    secondaryCrossfadePlayer?.seekTo(cueInMs)
                                }
                            }
                        }
                    }
                    if (remainingToTrigger <= 0L) {
                        val maxTargetEnd = activePlan?.transitionEndMs ?: (duration - CROSSFADE_END_GUARD_MS)
                        val adjustedDuration =
                            (maxTargetEnd - player.currentPosition)
                                .coerceAtMost(plannedFadeDuration)
                        if (adjustedDuration >= MIN_CROSSFADE_DURATION_MS) {
                            startCrossfade(target, adjustedDuration, cueInMs, incomingRate)
                        }
                        return@launch
                    }

                    val sleepMs =
                        when {
                            remainingToTrigger > 5_000L -> 1_000L
                            remainingToTrigger > 1_000L -> 250L
                            else -> 50L
                        }.coerceAtMost(remainingToTrigger).coerceAtLeast(1L)
                    delay(sleepMs)
                }
            }
    }

    private fun resolveCrossfadeTarget(): CrossfadeTarget? {
        if (!crossfadeEnabled || crossfadeDurationMs <= 0L) return null
        if (player.mediaItemCount == 0 || player.currentTimeline.isEmpty) return null
        if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) return null

        val currentIndex = player.currentMediaItemIndex
        if (currentIndex !in 0 until player.mediaItemCount) return null

        val repeatCurrent = player.repeatMode == REPEAT_MODE_ONE
        val targetIndex = if (repeatCurrent) currentIndex else player.nextMediaItemIndex
        if (targetIndex == C.INDEX_UNSET || targetIndex !in 0 until player.mediaItemCount) return null
        if (!repeatCurrent && targetIndex == currentIndex) return null

        val currentItem = player.getMediaItemAt(currentIndex)
        val targetItem = player.getMediaItemAt(targetIndex)
        if (!repeatCurrent && crossfadeGapless && isGaplessAlbumTransition(currentItem, targetItem)) return null

        return CrossfadeTarget(
            index = targetIndex,
            mediaId = targetItem.mediaId,
        )
    }

    private fun effectiveCrossfadeDuration(duration: Long): Long? {
        if (duration == C.TIME_UNSET || duration <= 0L) return null
        val maxDuration = duration - CROSSFADE_END_GUARD_MS
        if (maxDuration < MIN_CROSSFADE_DURATION_MS) return null
        return crossfadeDurationMs
            .coerceAtLeast(MIN_CROSSFADE_DURATION_MS)
            .coerceAtMost(maxDuration)
    }

    private fun isGaplessAlbumTransition(
        currentItem: MediaItem,
        targetItem: MediaItem,
    ): Boolean {
        val currentAlbum =
            currentItem.metadata
                ?.album
                ?.id
                ?.takeIf { it.isNotBlank() }
                ?: currentItem.metadata
                    ?.album
                    ?.title
                    ?.takeIf { it.isNotBlank() }
                ?: currentItem.mediaMetadata.albumTitle
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
        val targetAlbum =
            targetItem.metadata
                ?.album
                ?.id
                ?.takeIf { it.isNotBlank() }
                ?: targetItem.metadata
                    ?.album
                    ?.title
                    ?.takeIf { it.isNotBlank() }
                ?: targetItem.mediaMetadata.albumTitle
                    ?.toString()
                    ?.takeIf { it.isNotBlank() }
        return currentAlbum != null && currentAlbum == targetAlbum
    }

    private fun prepareSecondaryCrossfadePlayer(target: CrossfadeTarget, cueInMs: Long = 0L): ExoPlayer? {
        val existingPlayer = secondaryCrossfadePlayer
        if (existingPlayer != null && secondaryCrossfadeTarget == target) {
            return existingPlayer
        }

        releaseSecondaryCrossfadePlayer()

        val targetItem =
            runCatching { player.getMediaItemAt(target.index) }
                .getOrNull()
                ?.takeIf { it.mediaId == target.mediaId }
                ?: return null

        return runCatching {
            createSecondaryCrossfadePlayer().also { secondaryPlayer ->
                secondaryCrossfadePlayer = secondaryPlayer
                secondaryCrossfadeTarget = target
                secondaryPlayer.setMediaItem(targetItem)
                secondaryPlayer.playbackParameters = player.playbackParameters
                secondaryPlayer.volume = 0f
                if (cueInMs > 0L) {
                    secondaryPlayer.seekTo(cueInMs)
                }
                secondaryPlayer.prepare()
            }
        }.onFailure { error ->
            Timber.tag(TAG).w(error, "Failed to prepare crossfade player")
            releaseSecondaryCrossfadePlayer()
        }.getOrNull()
    }

    private fun createSecondaryCrossfadePlayer(): ExoPlayer =
        ExoPlayer
            .Builder(this)
            .setMediaSourceFactory(createMediaSourceFactory())
            .setRenderersFactory(
                createRenderersFactory(
                    spatialAudioProcessorSecondary,
                    reverbAudioProcessorSecondary,
                    loudnessAudioProcessorSecondary,
                ) { secondaryClockSink = it },
            )
            .setLoadControl(createCrossfadeLoadControl())
            .setTrackSelector(DefaultTrackSelector(this, SafeTrackSelectionFactory()))
            .setHandleAudioBecomingNoisy(false)
            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setAudioAttributes(playbackAudioAttributes(), false)
            .setSeekBackIncrementMs(5000)
            .setSeekForwardIncrementMs(5000)
            .build()
            .apply {
                addListener(secondaryCrossfadeListener)
                setOffloadEnabled(false)
                skipSilenceEnabled = localPlayer.skipSilenceEnabled
            }

    private fun isAutomixSupported(target: CrossfadeTarget? = null): Boolean {
        if (!::player.isInitialized) return false
        val sameAlbum = if (crossfadeGapless && target != null) {
            val currentItem = player.currentMediaItem
            val targetItem = runCatching { player.getMediaItemAt(target.index) }.getOrNull()
            currentItem != null && targetItem != null && isGaplessAlbumTransition(currentItem, targetItem)
        } else {
            false
        }
        val context = moe.rgsekai.sekaitune.playback.smart.AutomixContext(
            automixEnabled = automixEnabled,
            crossfadeEnabled = crossfadeEnabled,
            isTogetherActive = togetherSessionState.value !is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle,
            isCasting = isCastingActive(),
            repeatMode = player.repeatMode,
            currentDurationMs = if (player.duration != C.TIME_UNSET) player.duration else Long.MAX_VALUE,
            isSameAlbum = sameAlbum,
            mixAlbumTracks = automixMixAlbumTracks,
        )
        return moe.rgsekai.sekaitune.playback.smart.AutomixPolicy.isAutomixSupported(context)
    }

    private fun isCastingActive(): Boolean {
        if (!::castPlaybackRepository.isInitialized) return false
        return (castPlaybackRepository.screenState.value as? moe.rgsekai.sekaitune.cast.CastScreenState.Success)
            ?.uiState?.isConnected == true
    }

    private fun startCrossfade(
        target: CrossfadeTarget,
        durationMs: Long,
        cueInMs: Long = 0L,
        incomingRate: Float = 1.0f,
    ) {
        if (isCrossfading || !crossfadeEnabled) return

        val incomingPlayer = prepareSecondaryCrossfadePlayer(target, cueInMs) ?: return
        val outgoingMediaId = player.currentMediaItem?.mediaId ?: return

        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadeJob?.cancel()
        crossfadeJob =
            scope.launch {
                isCrossfading = true
                crossfadeProgress = 0f
                crossfadeBaseVolume = currentEffectivePlayerVolume()
                crossfadeIncomingBaseVolume = currentEffectivePlayerVolumeForMediaId(target.mediaId)
                crossfadePlaybackRequested = player.playWhenReady
                localPlayer.pauseAtEndOfMediaItems = true

                try {
                    val requiredBufferedMs = requiredCrossfadeStartBufferMs(durationMs)
                    if (!awaitCrossfadePlayerReady(incomingPlayer, CROSSFADE_READY_TIMEOUT_MS, requiredBufferedMs)) {
                        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                        scheduleCrossfade()
                        return@launch
                    }

                    val baseParams = player.playbackParameters
                    incomingPlayer.playbackParameters = if (incomingRate != 1.0f) {
                        androidx.media3.common.PlaybackParameters((baseParams.speed * incomingRate).coerceIn(0.5f, 2f), baseParams.pitch)
                    } else {
                        baseParams
                    }
                    incomingPlayer.playWhenReady = crossfadePlaybackRequested
                    if (crossfadePlaybackRequested) {
                        incomingPlayer.play()
                    }

                    if (isAutomixSupported() && automixStyle == moe.rgsekai.sekaitune.playback.smart.AutomixStyle.BASS_SWAP) {
                        automixBassSwapController?.release()
                        automixBassSwapController = moe.rgsekai.sekaitune.playback.smart.BassSwapController().apply {
                            attach(localPlayer.audioSessionId, incomingPlayer.audioSessionId)
                        }
                    }

                    val automixActive = isAutomixSupported()
                    val outgoingArtUrl = if (automixActive) {
                        player.currentMediaItem?.metadata?.thumbnailUrl
                            ?: player.currentMediaItem?.mediaMetadata?.artworkUri?.toString()
                    } else null
                    val incomingArtUrl = if (automixActive) {
                        runCatching { player.getMediaItemAt(target.index) }.getOrNull()?.let { item ->
                            item.metadata?.thumbnailUrl ?: item.mediaMetadata.artworkUri?.toString()
                        }
                    } else null
                    val artGen = if (automixActive && !outgoingArtUrl.isNullOrBlank() && !incomingArtUrl.isNullOrBlank() && outgoingArtUrl != incomingArtUrl) {
                        ++automixArtGeneration
                    } else 0L

                    var elapsedMs = 0L
                    var lastTickMs = android.os.SystemClock.elapsedRealtime()
                    var hasSwitchedMetadataAtMidpoint = false
                    while (isActive && elapsedMs < durationMs) {
                        if (player.currentMediaItem?.mediaId != outgoingMediaId) {
                            cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                            return@launch
                        }

                        val nowMs = android.os.SystemClock.elapsedRealtime()
                        if (crossfadePlaybackRequested) {
                            incomingPlayer.playWhenReady = true
                            elapsedMs = (elapsedMs + (nowMs - lastTickMs)).coerceAtMost(durationMs)
                            crossfadeProgress = (elapsedMs.toFloat() / durationMs.toFloat()).coerceIn(0f, 1f)
                            applyCrossfadeVolumes(
                                crossfadeProgress,
                                crossfadeBaseVolume,
                                crossfadeIncomingBaseVolume,
                                localPlayer,
                                incomingPlayer,
                            )
                            automixBassSwapController?.updateProgress(crossfadeProgress)
                            if (artGen > 0L) {
                                val artProgress = ((crossfadeProgress - 0.15f) / 0.75f).coerceIn(0f, 1f)
                                automixArtState.value = AutomixArtState(
                                    active = true,
                                    outgoingArtworkUrl = outgoingArtUrl,
                                    incomingArtworkUrl = incomingArtUrl,
                                    progress = artProgress,
                                    generation = artGen,
                                )
                            }
                            if (incomingRate != 1.0f && crossfadeProgress >= 0.65f) {
                                val ramp = ((crossfadeProgress - 0.65f) / 0.35f).coerceIn(0f, 1f)
                                val easedRate = incomingRate + (1.0f - incomingRate) * ramp
                                val baseParams = player.playbackParameters
                                incomingPlayer.playbackParameters = androidx.media3.common.PlaybackParameters(
                                    (baseParams.speed * easedRate).coerceIn(0.5f, 2f),
                                    baseParams.pitch,
                                )
                            }
                            if (isAutomixSupported() && !hasSwitchedMetadataAtMidpoint && crossfadeProgress >= 0.5f) {
                                hasSwitchedMetadataAtMidpoint = true
                                runCatching {
                                    val targetItem = player.getMediaItemAt(target.index)
                                    if (targetItem.mediaId == target.mediaId) {
                                        currentMediaMetadata.value = targetItem.metadata
                                    }
                                }
                            }
                        } else {
                            incomingPlayer.pause()
                        }
                        lastTickMs = nowMs
                        delay(CROSSFADE_FRAME_MS)
                    }

                    if (isAutomixSupported()) {
                        finishAutomixHandoff(target, incomingPlayer)
                    } else {
                        finishCrossfade(target, incomingPlayer)
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    Timber.tag(TAG).w(error, "Crossfade failed")
                    cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
                }
            }
    }

    private suspend fun awaitCrossfadePlayerReady(
        crossfadePlayer: ExoPlayer,
        timeoutMs: Long,
        minimumBufferedMs: Long,
    ): Boolean {
        val deadlineMs = android.os.SystemClock.elapsedRealtime() + timeoutMs
        while (kotlinx.coroutines.currentCoroutineContext().isActive && android.os.SystemClock.elapsedRealtime() < deadlineMs) {
            when (crossfadePlayer.playbackState) {
                Player.STATE_READY -> {
                    if (hasBufferedForSmoothStart(crossfadePlayer, minimumBufferedMs)) {
                        return true
                    }
                }

                Player.STATE_IDLE -> {
                    crossfadePlayer.prepare()
                }

                Player.STATE_ENDED -> {
                    return false
                }
            }
            delay(50L)
        }
        return crossfadePlayer.playbackState == Player.STATE_READY &&
            hasBufferedForSmoothStart(crossfadePlayer, minimumBufferedMs)
    }

    private suspend fun finishCrossfade(
        target: CrossfadeTarget,
        incomingPlayer: ExoPlayer,
    ) {
        val targetIndex = resolveCrossfadeTargetIndex(target)
        if (targetIndex == C.INDEX_UNSET) {
            cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            return
        }

        val incomingPosition = incomingPlayer.currentPosition.coerceAtLeast(0L)
        val shouldContinuePlayback = crossfadePlaybackRequested

        var handoffCompleted = false
        try {
            localPlayer.pauseAtEndOfMediaItems = false
            player.volume = 0f
            crossfadeHandoffInProgress = true
            if (player.currentMediaItemIndex != targetIndex || player.playbackState != Player.STATE_READY) {
                player.seekTo(targetIndex, incomingPosition)
            }
            player.playWhenReady = shouldContinuePlayback
            if (shouldContinuePlayback) {
                awaitPrimaryCrossfadeHandoffReady(incomingPlayer)
            }
            currentMediaMetadata.value = player.getMediaItemAt(targetIndex).metadata
            handoffCompleted = true
        } finally {
            if (!handoffCompleted) {
                crossfadeHandoffInProgress = false
                isCrossfading = false
                crossfadeProgress = 0f
                automixArtState.value = AutomixArtState()
                crossfadePlaybackRequested = false
                releaseSecondaryCrossfadePlayer()
                applyEffectiveVolumeImmediately()
            }
        }

        isCrossfading = false
        crossfadeHandoffInProgress = false
        crossfadeProgress = 0f
        automixArtState.value = AutomixArtState()
        crossfadeIncomingBaseVolume = 1f
        crossfadePlaybackRequested = false
        releaseSecondaryCrossfadePlayer()
        applyEffectiveVolumeImmediately()
        updateAudiblePlaybackRecovery()
        scheduleCrossfade()
    }

    private suspend fun awaitPrimaryCrossfadeHandoffReady(incomingPlayer: ExoPlayer): Boolean {
        val deadlineMs = android.os.SystemClock.elapsedRealtime() + CROSSFADE_HANDOFF_READY_TIMEOUT_MS
        while (kotlinx.coroutines.currentCoroutineContext().isActive && android.os.SystemClock.elapsedRealtime() < deadlineMs) {
            if (player.playbackState == Player.STATE_READY && canHandoffWithoutRebuffer(incomingPlayer)) {
                return true
            }
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                return false
            }
            delay(25L)
        }
        return player.playbackState == Player.STATE_READY && canHandoffWithoutRebuffer(incomingPlayer)
    }

    private suspend fun finishAutomixHandoff(
        target: CrossfadeTarget,
        incomingPlayer: ExoPlayer,
    ) {
        val targetIndex = resolveCrossfadeTargetIndex(target)
        if (targetIndex == C.INDEX_UNSET) {
            cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            return
        }

        val deadlineMs = android.os.SystemClock.elapsedRealtime() + AUTOMIX_HANDOFF_TIMEOUT_MS
        var handoffCompleted = false
        try {
            localPlayer.pauseAtEndOfMediaItems = false
            player.volume = 0f
            crossfadeHandoffInProgress = true

            val shouldContinuePlayback = crossfadePlaybackRequested
            val initialIncomingPos = incomingPlayer.currentPosition.coerceAtLeast(0L)
            val seekStartNs = System.nanoTime()

            // 1. Seek primary player while muted & paused so it doesn't drift while buffering
            player.playWhenReady = false
            player.seekTo(targetIndex, initialIncomingPos)

            if (!shouldContinuePlayback) {
                Timber.tag(TAG_AUTOMIX).d("Playback paused during fade; finalizing directly")
                currentMediaMetadata.value = player.getMediaItemAt(targetIndex).metadata
                handoffCompleted = true
                return
            }

            // Await primary player STATE_READY while secondary is still playing aloud
            val primaryReady = awaitPrimaryPlayerReady(deadlineMs)
            if (!primaryReady) {
                Timber.tag(TAG_AUTOMIX).w("AutomixHandoff fallback: primary player not ready before timeout")
                finishCrossfade(target, incomingPlayer)
                return
            }

            val seekDurationMs = ((System.nanoTime() - seekStartNs) / 1_000_000L).coerceAtLeast(1L)
            var currentIncomingPos = incomingPlayer.currentPosition.coerceAtLeast(0L)
            var currentPrimaryPos = player.currentPosition.coerceAtLeast(0L)
            var gap = currentIncomingPos - currentPrimaryPos
            Timber.tag(TAG_AUTOMIX).i(
                "Initial sync: incomingPos=%d playerPos=%d gap=%d ms (seekTook=%d ms)",
                currentIncomingPos,
                currentPrimaryPos,
                gap,
                seekDurationMs,
            )

            // Catch-up seek while primary is still muted & paused if seek took noticeable time
            if (kotlin.math.abs(gap) > 35L && player.bufferedPosition >= currentIncomingPos + 50L) {
                player.seekTo(targetIndex, currentIncomingPos)
                val catchUpDeadlineMs = minOf(deadlineMs, android.os.SystemClock.elapsedRealtime() + 250L)
                if (awaitPrimaryPlayerReady(catchUpDeadlineMs)) {
                    currentIncomingPos = incomingPlayer.currentPosition.coerceAtLeast(0L)
                    currentPrimaryPos = player.currentPosition.coerceAtLeast(0L)
                    gap = currentIncomingPos - currentPrimaryPos
                }
            }

            // Release Equalizer effects while primary player is still silent
            automixBassSwapController?.release()
            automixBassSwapController = null

            // Atomic handoff: silence/pause secondary and start pre-buffered primary without
            // overlapping two unsynchronized AudioTracks (which causes phase jitter/lag).
            val effectiveTargetVolume = currentEffectivePlayerVolumeForMediaId(target.mediaId)
            incomingPlayer.volume = 0f
            incomingPlayer.pause()
            player.volume = effectiveTargetVolume
            player.playWhenReady = true
            player.play()

            currentMediaMetadata.value = player.getMediaItemAt(targetIndex).metadata
            handoffCompleted = true
            Timber.tag(TAG_AUTOMIX).i(
                "AutomixHandoff completed cleanly: final gap=%d ms",
                gap,
            )
        } finally {
            if (!handoffCompleted) {
                crossfadeHandoffInProgress = false
                isCrossfading = false
                crossfadeProgress = 0f
                automixArtState.value = AutomixArtState()
                crossfadePlaybackRequested = false
                releaseSecondaryCrossfadePlayer()
                applyEffectiveVolumeImmediately()
            }
        }

        automixBassSwapController?.release()
        automixBassSwapController = null
        isCrossfading = false
        crossfadeHandoffInProgress = false
        crossfadeProgress = 0f
        automixArtState.value = AutomixArtState()
        crossfadeIncomingBaseVolume = 1f
        crossfadePlaybackRequested = false
        releaseSecondaryCrossfadePlayer()
        applyEffectiveVolumeImmediately()
        updateAudiblePlaybackRecovery()
        scheduleCrossfade()
    }

    private suspend fun awaitPrimaryPlayerReady(deadlineMs: Long): Boolean {
        while (kotlinx.coroutines.currentCoroutineContext().isActive && android.os.SystemClock.elapsedRealtime() < deadlineMs) {
            if (player.playbackState == Player.STATE_READY) {
                return true
            }
            if (player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) {
                return false
            }
            delay(15L)
        }
        return player.playbackState == Player.STATE_READY
    }

    private fun canHandoffWithoutRebuffer(incomingPlayer: ExoPlayer): Boolean {
        if (player.currentMediaItem
                ?.localConfiguration
                ?.uri
                ?.shouldBypassPlayerCache() == true
        ) {
            return true
        }
        if (hasBufferedForSmoothStart(localPlayer, CROSSFADE_HANDOFF_BUFFER_MS)) {
            val bufferedPosition = localPlayer.bufferedPosition
            val incomingPosition = incomingPlayer.currentPosition.coerceAtLeast(0L)
            return bufferedPosition == C.TIME_UNSET ||
                incomingPosition + CROSSFADE_HANDOFF_SEEK_GUARD_MS <= bufferedPosition
        }
        return false
    }

    private fun requiredCrossfadeStartBufferMs(durationMs: Long): Long =
        (durationMs + CROSSFADE_HANDOFF_BUFFER_MS)
            .coerceAtLeast(CROSSFADE_MIN_BUFFER_BEFORE_START_MS)
            .coerceAtMost(CROSSFADE_MAX_BUFFER_BEFORE_START_MS)

    private fun hasBufferedForSmoothStart(
        targetPlayer: ExoPlayer,
        minimumBufferedMs: Long,
    ): Boolean {
        if (minimumBufferedMs <= 0L) return true
        if (targetPlayer.currentMediaItem
                ?.localConfiguration
                ?.uri
                ?.shouldBypassPlayerCache() == true
        ) {
            return true
        }

        val duration = targetPlayer.duration
        val currentPosition = targetPlayer.currentPosition.coerceAtLeast(0L)
        val remainingDuration =
            if (duration != C.TIME_UNSET && duration > currentPosition) {
                duration - currentPosition
            } else {
                Long.MAX_VALUE
            }
        val requiredBufferedMs = minimumBufferedMs.coerceAtMost(remainingDuration)
        if (requiredBufferedMs <= 0L) return true

        val bufferedDuration = targetPlayer.totalBufferedDuration.coerceAtLeast(0L)
        if (bufferedDuration >= requiredBufferedMs) return true

        return duration != C.TIME_UNSET &&
            targetPlayer.bufferedPosition >= duration - CROSSFADE_END_GUARD_MS
    }

    private fun resolveCrossfadeTargetIndex(target: CrossfadeTarget): Int {
        if (target.index in 0 until player.mediaItemCount &&
            player.getMediaItemAt(target.index).mediaId == target.mediaId
        ) {
            return target.index
        }

        for (index in 0 until player.mediaItemCount) {
            if (player.getMediaItemAt(index).mediaId == target.mediaId) {
                return index
            }
        }
        return C.INDEX_UNSET
    }

    private fun cancelCrossfade(
        resetVolume: Boolean,
        resetPauseAtEnd: Boolean,
    ) {
        crossfadeTriggerJob?.cancel()
        crossfadeTriggerJob = null
        crossfadeJob?.cancel()
        crossfadeJob = null
        isCrossfading = false
        crossfadeHandoffInProgress = false
        crossfadeProgress = 0f
        automixArtState.value = AutomixArtState()
        crossfadeIncomingBaseVolume = 1f
        crossfadePlaybackRequested = false
        automixBassSwapController?.release()
        automixBassSwapController = null
        if (::player.isInitialized && resetPauseAtEnd) {
            localPlayer.pauseAtEndOfMediaItems = false
        }
        releaseSecondaryCrossfadePlayer()
        if (resetVolume && ::player.isInitialized) {
            applyEffectiveVolumeImmediately()
        }
    }

    private fun releaseSecondaryCrossfadePlayer() {
        val playerToRelease = secondaryCrossfadePlayer ?: return
        secondaryCrossfadePlayer = null
        secondaryCrossfadeTarget = null
        runCatching { playerToRelease.removeListener(secondaryCrossfadeListener) }
        runCatching { playerToRelease.stop() }
        runCatching { playerToRelease.clearMediaItems() }
        runCatching { playerToRelease.release() }
    }

    private fun calculateAudioNormalizationFactor(
        format: FormatEntity?,
        normalizeAudio: Boolean,
    ): Float {
        Timber.tag("AudioNormalization").d("Audio normalization enabled: $normalizeAudio")
        Timber
            .tag(
                "AudioNormalization",
            ).d("Format loudnessDb: ${format?.loudnessDb}, perceptualLoudnessDb: ${format?.perceptualLoudnessDb}")

        if (!normalizeAudio) {
            Timber.tag("AudioNormalization").d("Normalization disabled - using factor 1.0")
            return 1f
        }

        val loudnessDb = format?.normalizationLoudnessDb()
        if (loudnessDb == null || !loudnessDb.isFinite()) {
            Timber.tag("AudioNormalization").w("Normalization enabled but no valid loudness data available - no normalization applied")
            return 1f
        }

        val rawFactor = 10f.pow(-loudnessDb / 20)
        val factor =
            if (rawFactor.isFinite()) {
                rawFactor.coerceIn(MIN_AUDIO_NORMALIZATION_FACTOR, MAX_AUDIO_NORMALIZATION_FACTOR)
            } else {
                1f
            }

        if (factor != rawFactor) {
            Timber.tag("AudioNormalization").d("Normalization factor clamped from $rawFactor to $factor")
        }
        Timber.tag("AudioNormalization").i("Applying normalization factor: $factor")
        return factor
    }

    private fun resolveAudioNormalizationFactor(
        mediaId: String?,
        format: FormatEntity?,
        normalizeAudio: Boolean,
    ): Float {
        val currentMediaId = mediaId?.takeIf { it.isNotBlank() } ?: return 1f
        if (!normalizeAudio) {
            return 1f
        }

        if (format?.id == currentMediaId) {
            val factor = calculateAudioNormalizationFactor(format, normalizeAudio = true)
            audioNormalizationFactorCache[currentMediaId] = factor
            return factor
        }

        return audioNormalizationFactorCache[currentMediaId] ?: 1f
    }

    private fun FormatEntity.normalizationLoudnessDb(): Float? =
        sequenceOf(perceptualLoudnessDb, loudnessDb)
            .mapNotNull { it?.toFloat() }
            .firstOrNull { it.isFinite() }

    private fun shouldKeepPlaybackAudible(): Boolean {
        if (!::player.isInitialized) return false
        if (player.currentMediaItem == null || !player.playWhenReady) return false
        return player.playbackState != Player.STATE_IDLE && player.playbackState != Player.STATE_ENDED
    }

    private fun restoreAudioFocusVolume() {
        audioFocusVolumeFactor.value = 1f
        hasAudioFocus = true
        lastAudioFocusState = AudioManager.AUDIOFOCUS_GAIN
    }

    private fun pauseForAudioFocusLoss(resumeWhenFocusReturns: Boolean) {
        audioFocusVolumeFactor.value = 1f
        wasPlayingBeforeAudioFocusLoss = resumeWhenFocusReturns && player.playWhenReady
        if (player.playWhenReady) {
            player.pause()
        }
    }

    private fun ensureAudioFocusForActivePlayback(): Boolean {
        if (!player.playWhenReady) return true
        if (requestAudioFocus()) return true
        pauseForAudioFocusLoss(resumeWhenFocusReturns = true)
        return false
    }

    private fun handleAudioFocusChange(focusChange: Int) {
        when (focusChange) {
            AudioManager.AUDIOFOCUS_GAIN -> {
                hasAudioFocus = true
                audioFocusVolumeFactor.value = 1f

                if (wasPlayingBeforeAudioFocusLoss) {
                    player.play()
                    wasPlayingBeforeAudioFocusLoss = false
                }

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS -> {
                hasAudioFocus = false
                pauseForAudioFocusLoss(resumeWhenFocusReturns = false)

                abandonAudioFocus()

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
                hasAudioFocus = false
                pauseForAudioFocusLoss(resumeWhenFocusReturns = true)

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
                hasAudioFocus = false
                pauseForAudioFocusLoss(resumeWhenFocusReturns = true)

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT -> {
                hasAudioFocus = true
                audioFocusVolumeFactor.value = 1f

                if (wasPlayingBeforeAudioFocusLoss) {
                    player.play()
                    wasPlayingBeforeAudioFocusLoss = false
                }

                lastAudioFocusState = focusChange
            }

            AudioManager.AUDIOFOCUS_GAIN_TRANSIENT_MAY_DUCK -> {
                hasAudioFocus = true
                audioFocusVolumeFactor.value = 1f

                lastAudioFocusState = focusChange
            }
        }
    }

    private fun requestAudioFocus(): Boolean {
        if (playAlongsideOtherApps) {
            restoreAudioFocusVolume()
            return true
        }

        if (hasAudioFocus) {
            if (audioFocusVolumeFactor.value != 1f || lastAudioFocusState == AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK) {
                restoreAudioFocusVolume()
            }
            return true
        }

        audioFocusRequest?.let { request ->
            val result = audioManager.requestAudioFocus(request)
            hasAudioFocus = result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED
            if (hasAudioFocus) {
                restoreAudioFocusVolume()
            }
            return hasAudioFocus
        }
        return false
    }

    private fun abandonAudioFocus() {
        if (hasAudioFocus) {
            audioFocusRequest?.let { request ->
                audioManager.abandonAudioFocusRequest(request)
                hasAudioFocus = false
            }
        }
    }

    private fun startPlayingAlongsideOtherApps() {
        abandonAudioFocus()
        wasPlayingBeforeAudioFocusLoss = false
        restoreAudioFocusVolume()
        lastAudioFocusState = AudioManager.AUDIOFOCUS_NONE
        callWatcher.start()
    }

    private fun stopPlayingAlongsideOtherApps() {
        callWatcher.stop()
        wasPlayingBeforeCall = false
        if (player.playWhenReady) {
            requestAudioFocus()
        }
    }

    private fun onCallChanged(inCall: Boolean) {
        if (inCall) {
            wasPlayingBeforeCall = player.playWhenReady
            if (wasPlayingBeforeCall) {
                player.pause()
            }
        } else {
            if (wasPlayingBeforeCall) {
                wasPlayingBeforeCall = false
                player.play()
            }
        }
    }

    fun hasAudioFocusForPlayback(): Boolean = hasAudioFocus

    private fun isDeviceMutedNow(): Boolean {
        val streamVolume =
            runCatching {
                audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
            }.getOrElse { error ->
                reportException(error)
                return player.isDeviceMuted || player.deviceVolume <= 0
            }
        val isStreamMuted =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.M &&
                runCatching {
                    audioManager.isStreamMute(AudioManager.STREAM_MUSIC)
                }.getOrElse { error ->
                    reportException(error)
                    false
                }

        return isStreamMuted || streamVolume <= 0
    }

    private fun isTogetherGuestSession(): Boolean {
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        return joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest
    }

    private fun registerMuteRecoveryObserver() {
        if (muteRecoveryObserver != null) return
        val observer =
            object : ContentObserver(Handler(mainLooper)) {
                override fun onChange(selfChange: Boolean) {
                    if (audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0) {
                        handleDeviceMuteStateChanged()
                    }
                }
            }
        contentResolver.registerContentObserver(
            android.provider.Settings.System.CONTENT_URI,
            true,
            observer,
        )
        muteRecoveryObserver = observer
    }

    private fun unregisterMuteRecoveryObserver() {
        muteRecoveryObserver?.let { contentResolver.unregisterContentObserver(it) }
        muteRecoveryObserver = null
    }

    private fun handleDeviceMuteStateChanged(playbackRequestedWhileMuted: Boolean = false) {
        if (!pauseOnDeviceMuteEnabled || isTogetherGuestSession()) {
            wasAutoPausedByDeviceMute = false
            unregisterMuteRecoveryObserver()
            return
        }

        if (isDeviceMutedNow()) {
            if (playbackRequestedWhileMuted && restoreDeviceMusicVolumeForPlayback()) {
                wasAutoPausedByDeviceMute = false
                unregisterMuteRecoveryObserver()
                return
            }

            val canPauseNow =
                player.currentMediaItem != null &&
                    player.playWhenReady &&
                    player.playbackState != Player.STATE_IDLE &&
                    player.playbackState != Player.STATE_ENDED

            if (canPauseNow) {
                player.pause()
                wasAutoPausedByDeviceMute = true
                registerMuteRecoveryObserver()
                if (playbackRequestedWhileMuted) {
                    showDeviceMutePlaybackNotice()
                }
            }
            return
        }

        unregisterMuteRecoveryObserver()

        if (!wasAutoPausedByDeviceMute) return

        wasAutoPausedByDeviceMute = false
        val canResumeNow =
            player.currentMediaItem != null &&
                player.playbackState != Player.STATE_IDLE &&
                player.playbackState != Player.STATE_ENDED
        if (canResumeNow) {
            player.play()
        }
    }

    private fun restoreDeviceMusicVolumeForPlayback(): Boolean {
        val recoveryPercent = deviceMutePlaybackRecoveryVolumePercent.coerceIn(0, 100)
        if (recoveryPercent <= 0) return false

        val maxVolume = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC)
        if (maxVolume <= 0) return false

        val targetVolume =
            ceil(maxVolume * (recoveryPercent / 100.0))
                .toInt()
                .coerceIn(1, maxVolume)

        return runCatching {
            audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, targetVolume, 0)
            audioManager.getStreamVolume(AudioManager.STREAM_MUSIC) > 0
        }.getOrElse {
            reportException(it)
            false
        }
    }

    private fun showDeviceMutePlaybackNotice() {
        val now = android.os.SystemClock.elapsedRealtime()
        if (now - lastDeviceMutePlaybackNoticeAtElapsedMs < DEVICE_MUTE_PLAYBACK_NOTICE_INTERVAL_MS) return
        lastDeviceMutePlaybackNoticeAtElapsedMs = now
        scope.launch(SilentHandler) {
            Toast
                .makeText(
                    this@MusicService,
                    R.string.device_volume_zero_playback_paused,
                    Toast.LENGTH_SHORT,
                ).show()
        }
    }

    private val bluetoothReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(
                context: Context,
                intent: Intent,
            ) {
                if (intent.action != BluetoothDevice.ACTION_ACL_CONNECTED) return
                if (!autoStartOnBluetoothEnabled) return

                val device = intent.getParcelableExtra<BluetoothDevice>(BluetoothDevice.EXTRA_DEVICE) ?: return

                val isAudioDevice =
                    try {
                        val majorClass = device.bluetoothClass?.majorDeviceClass
                        majorClass == BluetoothClass.Device.Major.AUDIO_VIDEO ||
                            majorClass == BluetoothClass.Device.Major.WEARABLE
                    } catch (_: SecurityException) {
                        true
                    }

                if (!isAudioDevice) return

                scope.launch {
                    delay(1500)
                    handleBluetoothAutoStart()
                }
            }
        }

    private fun handleBluetoothAutoStart() {
        if (isTogetherGuestSession()) return

        if (player.currentMediaItem != null &&
            player.playbackState != Player.STATE_IDLE &&
            player.playbackState != Player.STATE_ENDED
        ) {
            if (!player.playWhenReady) {
                player.play()
            }
            return
        }

        if (player.mediaItemCount > 0) {
            player.prepare()
            player.play()
        }
    }

    @Suppress("DEPRECATION")
    private fun registerBluetoothReceiver() {
        if (bluetoothReceiverRegistered) return
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
            checkSelfPermission(android.Manifest.permission.BLUETOOTH_CONNECT) != PackageManager.PERMISSION_GRANTED
        ) {
            return
        }

        val filter = IntentFilter(BluetoothDevice.ACTION_ACL_CONNECTED)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(bluetoothReceiver, filter, RECEIVER_EXPORTED)
        } else {
            registerReceiver(bluetoothReceiver, filter)
        }
        bluetoothReceiverRegistered = true
    }

    private fun unregisterBluetoothReceiver() {
        if (!bluetoothReceiverRegistered) return
        try {
            unregisterReceiver(bluetoothReceiver)
        } catch (_: Exception) {
        }
        bluetoothReceiverRegistered = false
    }

    private var isLockscreenAodEnabled = false
    private var isLockscreenShowWhenPaused = false
    private var screenReceiverRegistered = false
    private val screenReceiver =
        object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) {
                val action = intent.action
                AodLogger.log(context, "screenReceiver onReceive: action=$action")

                if (!isLockscreenAodEnabled) {
                    AodLogger.log(context, "returning early because isLockscreenAodEnabled is false")
                    return
                }

                val isPlaying = player.isPlaying
                val playWhenReady = player.playWhenReady
                val hasMediaItem = player.currentMediaItem != null
                val eligible = hasMediaItem && (isPlaying || playWhenReady || isLockscreenShowWhenPaused)
                AodLogger.log(
                    context,
                    "state check: aodEnabled=$isLockscreenAodEnabled, showWhenPaused=$isLockscreenShowWhenPaused, isPlaying=$isPlaying, playWhenReady=$playWhenReady, hasMediaItem=$hasMediaItem",
                )

                if (!eligible) {
                    AodLogger.log(context, "returning early because playback is not eligible for lock screen")
                    return
                }

                when (action) {
                    Intent.ACTION_SCREEN_OFF -> {
                        AodLogger.recordScreenOff()
                        val overlayAttached = (launchOverlayView != null)
                        val aodShowing = AodLockscreenActivity.isShowing
                        AodLogger.log(
                            context,
                            "received ACTION_SCREEN_OFF: overlayAttached=$overlayAttached, aodShowing=$aodShowing -> invoking launchAodLockscreen()",
                        )
                        updatePreAttachedOverlay()
                        launchAodLockscreen()
                    }
                    Intent.ACTION_SCREEN_ON -> {
                        val km = getSystemService(Context.KEYGUARD_SERVICE) as? KeyguardManager
                        val isLocked = km?.isKeyguardLocked == true
                        val overlayAttached = (launchOverlayView != null)
                        val aodShowing = AodLockscreenActivity.isShowing
                        AodLogger.log(
                            context,
                            "received ACTION_SCREEN_ON: isKeyguardLocked=$isLocked, overlayAttached=$overlayAttached, aodShowing=$aodShowing",
                        )
                        if (isLocked && !aodShowing) {
                            AodLogger.log(context, "keyguard is locked and AOD not showing -> ensuring overlay and relaunching AOD")
                            updatePreAttachedOverlay()
                            launchAodLockscreen()
                        } else if (aodShowing) {
                            AodLogger.log(context, "screen turned on but AOD is already showing")
                        } else {
                            AodLogger.log(context, "keyguard is not locked -> updating pre-attached overlay")
                            updatePreAttachedOverlay()
                        }
                    }
                    else -> {
                        AodLogger.log(context, "ignored unhandled action: $action")
                    }
                }
            }
        }

    fun updatePreAttachedOverlay() {
        // No-op: we rely on Settings.canDrawOverlays background-launch exemption directly
        // without attaching a TYPE_APPLICATION_OVERLAY WindowManager view, avoiding the
        // persistent "displaying over other apps" system notification.
        removeLaunchOverlay("no-overlay mode")
    }

    private fun getAppProcessStateDescription(): String {
        return try {
            val appProcessInfo = ActivityManager.RunningAppProcessInfo()
            ActivityManager.getMyMemoryState(appProcessInfo)
            val importanceName = when (appProcessInfo.importance) {
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND -> "FOREGROUND"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND_SERVICE -> "FOREGROUND_SERVICE"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_VISIBLE -> "VISIBLE"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_PERCEPTIBLE -> "PERCEPTIBLE"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_CANT_SAVE_STATE -> "CANT_SAVE_STATE"
                ActivityManager.RunningAppProcessInfo.IMPORTANCE_CACHED -> "CACHED"
                else -> "IMPORTANCE_${appProcessInfo.importance}"
            }
            "processState=$importanceName(${appProcessInfo.importance})"
        } catch (e: Exception) {
            "processState=UNKNOWN(${e.message})"
        }
    }

    private var launchOverlayView: View? = null

    @Synchronized
    fun removeLaunchOverlay(reason: String = "") {
        if (Looper.myLooper() != Looper.getMainLooper()) {
            Handler(Looper.getMainLooper()).post { removeLaunchOverlay(reason) }
            return
        }
        val view = launchOverlayView ?: return
        try {
            val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
            wm?.removeViewImmediate(view)
            AodLogger.log(this, "launch overlay window removed via removeViewImmediate ($reason)")
        } catch (_: Exception) {
            try {
                val wm = getSystemService(Context.WINDOW_SERVICE) as? WindowManager
                wm?.removeView(view)
                AodLogger.log(this, "launch overlay window removed via removeView ($reason)")
            } catch (e2: Exception) {
                AodLogger.log(this, "failed to remove launch overlay window ($reason): ${e2.message}", e2)
            }
        } finally {
            launchOverlayView = null
        }
    }

    private fun launchAodLockscreen() {
        scope.launch {
            if (AodLockscreenActivity.isShowing) {
                AodLogger.log(this@MusicService, "skipping launch because AodLockscreenActivity is already showing (isShowing=true)")
                return@launch
            }

            val canDrawOverlays = Settings.canDrawOverlays(this@MusicService)
            val appState = getAppProcessStateDescription()
            wasPreAttachedOnScreenOff = false

            AodLogger.log(
                this@MusicService,
                "launchAodLockscreen() called. canDrawOverlays=$canDrawOverlays, $appState",
            )

            if (!canDrawOverlays) {
                AodLogger.log(this@MusicService, "canDrawOverlays is false, showing warning toast")
                Handler(Looper.getMainLooper()).post {
                    Toast.makeText(this@MusicService, R.string.lockscreen_aod_permission, Toast.LENGTH_LONG).show()
                }
            }

            val aodIntent = Intent(this@MusicService, AodLockscreenActivity::class.java).apply {
                addFlags(
                    Intent.FLAG_ACTIVITY_NEW_TASK or
                        Intent.FLAG_ACTIVITY_SINGLE_TOP or
                        Intent.FLAG_ACTIVITY_CLEAR_TOP,
                )
            }

            val balOptionsBundle = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                val mode = if (Build.VERSION.SDK_INT >= 36) {
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOW_ALWAYS
                } else {
                    @Suppress("DEPRECATION")
                    ActivityOptions.MODE_BACKGROUND_ACTIVITY_START_ALLOWED
                }
                ActivityOptions.makeBasic()
                    .setPendingIntentCreatorBackgroundActivityStartMode(mode)
                    .setPendingIntentBackgroundActivityStartMode(mode)
                    .toBundle()
            } else {
                null
            }

            // 1. Immediately call startActivity(aodIntent) directly
            lastSuccessfulLaunchPath = "direct_startActivity"
            AodLogger.log(this@MusicService, "attempt 1: calling startActivity(aodIntent) directly")
            try {
                startActivity(aodIntent, balOptionsBundle)
            } catch (e: Exception) {
                AodLogger.log(this@MusicService, "attempt 1 direct startActivity exception: ${e.message}", e)
            }

            // 2. Poll every 100 ms for up to 300 ms before falling back to full-screen intent
            var showed = false
            for (i in 1..3) {
                delay(100)
                if (AodLockscreenActivity.isShowing) {
                    showed = true
                    AodLogger.log(
                        this@MusicService,
                        "attempt 1 direct startActivity succeeded at ${i * 100}ms (isShowing=true, path=direct_startActivity)",
                    )
                    break
                }
            }

            if (showed) {
                return@launch
            }

            AodLogger.log(this@MusicService, "after 300ms activity is not showing (isShowing=false). Checking full-screen-intent fallback...")

            // 3. Fallback: full-screen-intent notification
            val nm = getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager
            if (nm == null) {
                AodLogger.log(this@MusicService, "NotificationManager is null, cannot trigger full-screen-intent fallback")
                return@launch
            }

            val canUseFsi = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                nm.canUseFullScreenIntent()
            } else {
                true
            }
            AodLogger.log(this@MusicService, "canUseFullScreenIntent() result: $canUseFsi")

            if (!canUseFsi) {
                AodLogger.log(this@MusicService, "NotificationManager.canUseFullScreenIntent() is false -> full-screen-intent fallback skipped")
                return@launch
            }

            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                    val channel = NotificationChannel(
                        AOD_NOTIFICATION_CHANNEL_ID,
                        getString(R.string.aod_lockscreen_notification_title),
                        NotificationManager.IMPORTANCE_HIGH,
                    ).apply {
                        description = getString(R.string.aod_lockscreen_notification_channel_desc)
                        setSound(null, null)
                        enableVibration(false)
                        lockscreenVisibility = Notification.VISIBILITY_PUBLIC
                    }
                    nm.createNotificationChannel(channel)
                }

                val pendingIntent = PendingIntent.getActivity(
                    this@MusicService,
                    AOD_FALLBACK_NOTIFICATION_ID,
                    aodIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
                    balOptionsBundle,
                )

                val notification = NotificationCompat.Builder(this@MusicService, AOD_NOTIFICATION_CHANNEL_ID)
                    .setSmallIcon(R.drawable.small_icon)
                    .setContentTitle(getString(R.string.app_name))
                    .setContentText(getString(R.string.aod_lockscreen_notification_title))
                    .setPriority(NotificationCompat.PRIORITY_HIGH)
                    .setCategory(NotificationCompat.CATEGORY_ALARM)
                    .setFullScreenIntent(pendingIntent, true)
                    .setSilent(true)
                    .setAutoCancel(true)
                    .build()

                lastSuccessfulLaunchPath = "full_screen_intent"
                val elapsedSinceScreenOff = if (AodLogger.screenOffTimeMs > 0) "${System.currentTimeMillis() - AodLogger.screenOffTimeMs} ms" else "unknown"
                AodLogger.log(this@MusicService, "posting silent full-screen intent notification on channel $AOD_NOTIFICATION_CHANNEL_ID (posted at $elapsedSinceScreenOff after SCREEN_OFF)")
                nm.notify(AOD_FALLBACK_NOTIFICATION_ID, notification)

                var fsiShowed = false
                for (j in 1..10) {
                    delay(100)
                    if (AodLockscreenActivity.isShowing) {
                        fsiShowed = true
                        val totalElapsed = if (AodLogger.screenOffTimeMs > 0) "${System.currentTimeMillis() - AodLogger.screenOffTimeMs} ms" else "unknown"
                        AodLogger.log(this@MusicService, "full-screen intent fallback succeeded at ${j * 100}ms (isShowing=true, path=full_screen_intent, total latency from SCREEN_OFF: $totalElapsed)")
                        break
                    }
                }
                if (!fsiShowed) {
                    AodLogger.log(this@MusicService, "full-screen intent posted but activity is still not showing after 1000ms")
                }
            } catch (e: Exception) {
                AodLogger.log(this@MusicService, "exception triggering full-screen-intent fallback: ${e.message}", e)
            }
        }
    }

    private fun registerScreenReceiver() {
        if (screenReceiverRegistered) return
        val filter = IntentFilter().apply {
            addAction(Intent.ACTION_SCREEN_OFF)
            addAction(Intent.ACTION_SCREEN_ON)
        }
        registerReceiver(screenReceiver, filter)
        screenReceiverRegistered = true
    }

    private fun unregisterScreenReceiver() {
        if (!screenReceiverRegistered) return
        try {
            unregisterReceiver(screenReceiver)
        } catch (_: Exception) {
        }
        screenReceiverRegistered = false
    }

    private fun waitOnNetworkError() {
        waitingForNetworkConnection.value = true
    }

    private fun skipOnError() {
        /**
         * Auto skip to the next media item on error.
         *
         * To prevent a "runaway diesel engine" scenario, force the user to take action after
         * too many errors come up too quickly. Pause to show player "stopped" state
         */
        consecutivePlaybackErr += 2
        val nextWindowIndex = player.nextMediaItemIndex

        if (consecutivePlaybackErr <= MAX_CONSECUTIVE_ERR && nextWindowIndex != C.INDEX_UNSET) {
            player.seekTo(nextWindowIndex, C.TIME_UNSET)
            player.prepare()
            player.play()
            return
        }

        player.pause()
        consecutivePlaybackErr = 0
    }

    private fun stopOnError() {
        player.pause()
    }

    private fun findRetryableStreamFailure(
        error: PlaybackException,
    ): androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException? {
        var throwable: Throwable? = error.cause
        while (throwable != null) {
            if (throwable is androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException &&
                throwable.responseCode in RETRYABLE_STREAM_RESPONSE_CODES
            ) {
                return throwable
            }
            throwable = throwable.cause
        }
        return null
    }

    private fun isRetryableRemoteParserFailure(error: PlaybackException): Boolean {
        if (
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED ||
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_UNSUPPORTED
        ) {
            return true
        }

        var throwable: Throwable? = error.cause
        while (throwable != null) {
            if (throwable.message?.contains("Skipping atom with length", ignoreCase = true) == true) {
                return true
            }
            throwable = throwable.cause
        }
        return false
    }

    private fun isCacheCorruptionError(
        error: PlaybackException,
        isContentCached: Boolean,
    ): Boolean {
        val isIoError =
            error.errorCode == PlaybackException.ERROR_CODE_IO_UNSPECIFIED ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_READ_POSITION_OUT_OF_RANGE
        val isContainerParseError =
            error.errorCode == PlaybackException.ERROR_CODE_PARSING_CONTAINER_MALFORMED

        if (!isIoError && !isContainerParseError) {
            return false
        }

        var throwable: Throwable? = error.cause
        while (throwable != null) {
            when {
                throwable is EOFException -> {
                    return true
                }

                throwable is IOException &&
                    throwable.message?.contains("unexpected end of stream", ignoreCase = true) == true -> {
                    return true
                }

                throwable is IllegalStateException || throwable is IllegalArgumentException -> {
                    if (throwable.stackTrace.any { it.className.startsWith("androidx.media3.extractor") }) {
                        return true
                    }
                }

                isContainerParseError && isContentCached && throwable is ParserException -> {
                    return true
                }

                isContainerParseError && isContentCached &&
                    throwable.message?.let {
                        it.contains("Invalid integer size", ignoreCase = true) ||
                            it.contains("Skipping atom with length", ignoreCase = true) ||
                            it.contains("contentIsMalformed=true", ignoreCase = true)
                    } == true -> {
                    return true
                }
            }
            throwable = throwable.cause
        }
        return false
    }

    private fun retryPlaybackAfterStreamFailure(
        mediaId: String,
        isFullyDownloadedMedia: Boolean,
        responseException: androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException,
    ): Boolean {
        if (isFullyDownloadedMedia) return false

        val failedUrl = responseException.dataSpec.uri.toString()
        val requestProfile = StreamClientUtils.resolveRequestProfile(failedUrl)
        val authFingerprint = YouTube.currentPlaybackAuthState().fingerprint
        val cachedFailedUrl = playbackUrlCache[mediaId]?.takeIf { it.url == failedUrl }
        val failedExpiredUrl =
            YTPlayerUtils.isExpiredOrNearExpiredStreamUrl(failedUrl) ||
                (
                    cachedFailedUrl?.let {
                        !it.isValidFor(
                            authFingerprint = authFingerprint,
                            minimumRemainingMs = YTPlayerUtils.STREAM_URL_EXPIRY_SAFETY_MS,
                        )
                    } == true
                )

        playbackUrlCache.remove(mediaId)
        if (::resolveAudioStreamUseCase.isInitialized) {
            resolveAudioStreamUseCase.invalidate(mediaId)
            resolveAudioStreamUseCase.invalidateUrl(failedUrl)
        }
        YTPlayerUtils.invalidateCachedStreamUrls(mediaId)

        var startedIpv4Trial = false
        if (responseException.responseCode == 403 && !failedExpiredUrl) {
            val currentTrial = activeIpv4Trial
            if (currentTrial != null && currentTrial.first == mediaId) {
                moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.endTrial(currentTrial.second, played = false)
                activeIpv4Trial = null
                runCatching { mediaOkHttpClient.connectionPool.evictAll() }
            } else {
                val trialKey = moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.beginTrial()
                if (trialKey != null) {
                    activeIpv4Trial = mediaId to trialKey
                    runCatching { mediaOkHttpClient.connectionPool.evictAll() }
                    startedIpv4Trial = true
                    Timber.tag("MusicService").w(
                        "HTTP 403 for %s (%s); retrying with YouTube/GoogleVideo pinned to IPv4",
                        mediaId,
                        requestProfile.variantLabel,
                    )
                }
            }
        }

        if (!startedIpv4Trial && !failedExpiredUrl && requestProfile.clientKey.isNotEmpty()) {
            YTPlayerUtils.markStreamClientFailed(mediaId, requestProfile.clientKey, responseException.responseCode)
        }

        if (!playbackStreamRecoveryTracker.registerRetryAttempt(mediaId)) {
            return false
        }

        Timber.tag("MusicService").i(
            "Retrying playback for %s after stream HTTP %d from %s failed",
            mediaId,
            responseException.responseCode,
            requestProfile.variantLabel,
        )
        player.prepare()
        return true
    }

    fun buildCustomLayout(): List<CommandButton> {
        val isRadio = currentMediaMetadata.value?.isRadio == true
        val isLiked = if (isRadio) currentRadioLiked.value else currentSong.value?.song?.liked == true
        val likeIconResId =
            if (!isRadio && syncLikesToSpotifyEnabled) {
                if (isLiked) R.drawable.check else R.drawable.add
            } else {
                if (isLiked) R.drawable.favorite else R.drawable.favorite_border
            }
        val likeButton =
            CommandButton
                .Builder()
                .setDisplayName(
                    getString(
                        if (isLiked) {
                            R.string.action_remove_like
                        } else {
                            R.string.action_like
                        },
                    ),
                )
                .setIconResId(likeIconResId)
                .setSessionCommand(CommandToggleLike)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setEnabled(true)
                .build()
        if (isRadio) {
            return listOf(likeButton)
        }
        return listOf(
            likeButton,
            CommandButton
                .Builder()
                .setDisplayName(
                    getString(
                        when (player.repeatMode) {
                            REPEAT_MODE_OFF -> R.string.repeat_mode_off
                            REPEAT_MODE_ONE -> R.string.repeat_mode_one
                            REPEAT_MODE_ALL -> R.string.repeat_mode_all
                            else -> R.string.repeat_mode_off
                        },
                    ),
                ).setIconResId(
                    when (player.repeatMode) {
                        REPEAT_MODE_OFF -> R.drawable.repeat
                        REPEAT_MODE_ONE -> R.drawable.repeat_one_on
                        REPEAT_MODE_ALL -> R.drawable.repeat_on
                        else -> R.drawable.repeat
                    },
                ).setSessionCommand(CommandToggleRepeatMode)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setEnabled(true)
                .build(),
            CommandButton
                .Builder()
                .setDisplayName(
                    getString(if (player.shuffleModeEnabled) R.string.action_shuffle_off else R.string.action_shuffle_on),
                ).setIconResId(if (player.shuffleModeEnabled) R.drawable.shuffle_on else R.drawable.shuffle)
                .setSessionCommand(CommandToggleShuffle)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setEnabled(true)
                .build(),
            CommandButton
                .Builder()
                .setDisplayName(getString(R.string.start_radio))
                .setIconResId(R.drawable.radio)
                .setSessionCommand(CommandToggleStartRadio)
                .setSlots(CommandButton.SLOT_OVERFLOW)
                .setEnabled(true)
                .build(),
        )
    }

    private fun updateNotification() {
        try {
            val customLayout = buildCustomLayout()
            mediaSession.setCustomLayout(customLayout)
            mediaSession.setMediaButtonPreferences(customLayout)
        } catch (e: Exception) {
            reportException(e)
        }
    }

    fun refreshPlaybackNotification() {
        updateNotification()
        onUpdateNotification(mediaSession, hasResumablePlaybackNotification())
    }

    private suspend fun recoverSong(
        mediaId: String,
        playbackData: YTPlayerUtils.PlaybackData? = null,
    ) {
        val song = database.song(mediaId).first()
        val mediaMetadata =
            withContext(Dispatchers.Main) {
                player.findNextMediaItemById(mediaId)?.metadata
            } ?: return
        val duration =
            song?.song?.duration?.takeIf { it != -1 }
                ?: mediaMetadata.duration.takeIf { it != -1 }
                ?: (
                    playbackData?.videoDetails ?: YTPlayerUtils
                        .playerResponseForMetadata(mediaId)
                        .getOrNull()
                        ?.videoDetails
                )?.lengthSeconds?.toInt()
                ?: -1
        database.query {
            if (song == null) {
                insert(mediaMetadata.copy(duration = duration))
            } else if (song.song.duration == -1) {
                update(song.song.copy(duration = duration))
            }
        }
        if (!database.hasRelatedSongs(mediaId)) {
            val relatedEndpoint =
                YouTube.next(WatchEndpoint(videoId = mediaId)).getOrNull()?.relatedEndpoint
                    ?: return
            val relatedPage = YouTube.related(relatedEndpoint).getOrNull() ?: return
            database.query {
                relatedPage.songs
                    .map(SongItem::toMediaMetadata)
                    .onEach(::insert)
                    .map {
                        RelatedSongMap(
                            songId = mediaId,
                            relatedSongId = it.id,
                        )
                    }.forEach(::insert)
            }
        }
    }

    fun playQueue(
        queue: Queue,
        playWhenReady: Boolean = true,
    ) {
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        val isGuest = joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest
        if (!isTogetherApplyingRemote() && isGuest) {
            val settings = joined?.roomState?.settings ?: moe.rgsekai.sekaitune.together.TogetherRoomSettings()
            Timber.tag("Together").i("playQueue as guest: joined=$joined, allowGuestsToControlPlayback=${settings.allowGuestsToControlPlayback}, allowGuestsToAddTracks=${settings.allowGuestsToAddTracks}")
            ensureScopesActive()
            scope.launch(SilentHandler) {
                val initialStatus =
                    withContext(Dispatchers.IO) {
                        queue
                            .getInitialStatus()
                            .filterExplicit(dataStore.get(HideExplicitKey, false))
                            .filterVideo(dataStore.get(HideVideoKey, false))
                            .filterAiGenerated(dataStore.get(FilterAiSongsKey, false))
                    }

                val targetItem =
                    initialStatus.items.getOrNull(initialStatus.mediaItemIndex)
                        ?: queue.preloadItem?.toMediaItem()

                val meta = targetItem?.metadata
                val trackId =
                    meta?.id?.trim().orEmpty().ifBlank {
                        targetItem?.mediaId?.trim().orEmpty()
                    }
                if (trackId.isBlank() || trackId.startsWith("webdav:") || trackId.isLocalMediaId()) {
                    showTogetherNotice("WebDAV songs cannot be shared in Together sessions", key = "GUEST_PLAYQUEUE_NO_TRACK")
                    return@launch
                }

                val track =
                    moe.rgsekai.sekaitune.together.TogetherTrack(
                        id = trackId,
                        title = meta?.title ?: trackId,
                        artists = meta?.artists?.map { it.name }.orEmpty(),
                        durationSec = meta?.duration ?: -1,
                        thumbnailUrl = meta?.thumbnailUrl,
                    )

                if (settings.allowGuestsToControlPlayback) {
                    val existsInQueue = joined.roomState.queue.any { it.id == trackId }
                    if (existsInQueue) {
                        showTogetherNotice(getString(R.string.together_requesting_song_change), key = "GUEST_PLAYQUEUE_REQUEST")
                        requestTogetherControl(moe.rgsekai.sekaitune.together.ControlAction.SeekToTrack(trackId = trackId, positionMs = initialStatus.position))
                        if (playWhenReady) {
                            requestTogetherControl(moe.rgsekai.sekaitune.together.ControlAction.Play)
                        }
                    } else if (settings.allowGuestsToAddTracks) {
                        showTogetherNotice(getString(R.string.together_requesting_song_change), key = "GUEST_PLAYQUEUE_REQUEST")
                        if (togetherIsOnlineSession && togetherOnlineGuest != null) {
                            togetherOnlineGuest?.requestAddAndPlayTrack(track, initialStatus.position)
                        } else {
                            val ops =
                                moe.rgsekai.sekaitune.together.TogetherGuestPlaybackPlanner.planPlayTrackNow(
                                    roomState = joined.roomState,
                                    track = track,
                                    positionMs = initialStatus.position,
                                    playWhenReady = playWhenReady,
                                )
                            if (ops.isEmpty()) {
                                showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_PLAYQUEUE_BLOCKED")
                                return@launch
                            }
                            ops.forEach { op ->
                                when (op) {
                                    is moe.rgsekai.sekaitune.together.TogetherGuestOp.Control -> requestTogetherControl(op.action)
                                    is moe.rgsekai.sekaitune.together.TogetherGuestOp.AddTrack -> requestTogetherAddTrack(op.track, op.mode)
                                }
                            }
                        }
                    } else {
                        showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_PLAYQUEUE_ADD_DISABLED")
                    }
                } else if (settings.allowGuestsToAddTracks) {
                    showTogetherNotice(getString(R.string.together_added_to_queue), key = "GUEST_PLAYQUEUE_ENQUEUED")
                    requestTogetherAddTrack(track, moe.rgsekai.sekaitune.together.AddTrackMode.ADD_TO_QUEUE)
                } else {
                    showTogetherNotice(getString(R.string.together_guest_playback_blocked), key = "GUEST_PLAYQUEUE_DISABLED")
                }
            }
            return
        }
        if (playWhenReady) {
            cancelIdleStop()
            promoteToStartedService()
            ensureStartedAsForeground()
        }
        val isLocalQueue = queue.isLocalQueueType()
        val targetQueueType = if (isLocalQueue) ActiveQueueType.LOCAL else ActiveQueueType.ONLINE
        if (activeQueueType.value != targetQueueType) {
            val outgoingType = activeQueueType.value
            if (player.mediaItemCount > 0) {
                val snap = takePlayerSnapshot()
                if (snap != null) {
                    if (outgoingType == ActiveQueueType.LOCAL) {
                        savedLocalQueueSnapshot = snap
                    } else {
                        savedOnlineQueueSnapshot = snap
                    }
                    scope.launch(Dispatchers.IO) {
                        saveQueueToDisk(explicitType = outgoingType, explicitSnapshot = snap)
                    }
                }
            }
            activeQueueType.value = targetQueueType
        }
        cancelRestoredQueueHydration()
        ensureScopesActive()
        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
        cancelInfiniteQueueBootstrap()
        suppressAutoPlayback = false
        currentQueue = queue
        queueTitle = null
        val permanentShuffle = dataStore.get(PermanentShuffleKey, false)
        if (!permanentShuffle) {
            player.shuffleModeEnabled = false
        }

        clearAutomix()
        autoAddedMediaIds.clear()
        if (queue.preloadItem != null) {
            player.setMediaItem(queue.preloadItem!!.toMediaItem())
            player.prepare()
            player.playWhenReady = playWhenReady
        }
        scope.launch(SilentHandler) {
            val hideExplicit = dataStore.get(HideExplicitKey, false)
            val hideVideo = dataStore.get(HideVideoKey, false)
            val filterAi = dataStore.get(FilterAiSongsKey, false)
            val autoLoadMoreEnabled = dataStore.get(AutoLoadMoreKey, true)
            var initialStatus =
                withContext(Dispatchers.IO) {
                    queue
                        .getInitialStatus()
                        .filterExplicit(hideExplicit)
                        .filterVideo(hideVideo)
                        .filterAiGenerated(filterAi)
                }
            val firstItemIsLocal = initialStatus.items.firstOrNull()?.let {
                it.metadata?.id?.isLocalMediaId() == true || it.mediaId.isLocalMediaId() || it.localConfiguration?.uri?.toString()?.isLocalMediaId() == true
            } ?: false
            val resolvedTargetType = if (isLocalQueue || firstItemIsLocal) ActiveQueueType.LOCAL else ActiveQueueType.ONLINE
            if (activeQueueType.value != resolvedTargetType) {
                withContext(Dispatchers.Main) {
                    activeQueueType.value = resolvedTargetType
                }
            }
            if (!autoLoadMoreEnabled && queue.shouldExpandToFullQueueWhenAutoLoadMoreDisabled() && queue.hasNextPage()) {
                val expandedItems = initialStatus.items.toMutableList()
                var pagesLoaded = 0
                while (queue.hasNextPage() && pagesLoaded < 200) {
                    pagesLoaded++
                    val nextItems =
                        withContext(Dispatchers.IO) {
                            queue
                                .nextPage()
                                .filterExplicit(hideExplicit)
                                .filterVideo(hideVideo)
                                .filterAiGenerated(filterAi)
                        }
                    if (nextItems.isNotEmpty()) {
                        expandedItems += nextItems
                    }
                }
                initialStatus = initialStatus.copy(items = expandedItems)
            }
            if (initialStatus.title != null) {
                queueTitle = initialStatus.title
            }
            if (initialStatus.items.isEmpty()) return@launch
            if (queue.preloadItem != null) {
                val preloadMediaId = checkNotNull(queue.preloadItem).id.trim()
                val insertionIndex =
                    initialStatus.mediaItemIndex.coerceIn(0, initialStatus.items.size)
                val itemsBeforeCurrent =
                    initialStatus.items
                        .subList(0, insertionIndex)
                        .filterNot { preloadMediaId.isNotEmpty() && it.mediaId.trim() == preloadMediaId }
                val itemsAfterCurrent =
                    initialStatus.items
                        .subList(insertionIndex, initialStatus.items.size)
                        .filterNot { preloadMediaId.isNotEmpty() && it.mediaId.trim() == preloadMediaId }

                player.addMediaItems(0, itemsBeforeCurrent)
                player.addMediaItems(itemsAfterCurrent)
                if (player.shuffleModeEnabled) {
                    applyCurrentFirstShuffleOrder()
                }
            } else {
                val items = initialStatus.items
                val index = initialStatus.mediaItemIndex

                player.setMediaItems(items, index, initialStatus.position)
                player.prepare()
                player.playWhenReady = playWhenReady
                if (player.shuffleModeEnabled) {
                    applyCurrentFirstShuffleOrder()
                }
            }
        }
    }

    private fun applyCurrentFirstShuffleOrder() {
        val count = player.mediaItemCount
        if (count <= 1) return
        val currentIndex = player.currentMediaItemIndex.coerceIn(0, count - 1)
        val shuffledIndices = IntArray(count) { it }
        shuffledIndices.shuffle()
        val currentPos = shuffledIndices.indexOf(currentIndex)
        if (currentPos >= 0) {
            shuffledIndices[currentPos] = shuffledIndices[0]
        }
        shuffledIndices[0] = currentIndex
        localPlayer.setShuffleOrder(DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis()))
    }

    private fun buildPlayNextShuffleOrder(
        currentIndex: Int,
        insertionIndex: Int,
        insertionCount: Int,
    ): DefaultShuffleOrder? {
        if (insertionCount <= 0 || player.currentTimeline.isEmpty) return null

        fun adjustedIndex(index: Int): Int =
            if (index >= insertionIndex) {
                index + insertionCount
            } else {
                index
            }

        val timeline = player.currentTimeline
        val previousIndices = ArrayDeque<Int>()
        var traversalIndex = currentIndex
        while (true) {
            traversalIndex = timeline.getPreviousWindowIndex(traversalIndex, REPEAT_MODE_OFF, true)
            if (traversalIndex == C.INDEX_UNSET) {
                break
            }
            previousIndices.addFirst(adjustedIndex(traversalIndex))
        }

        val nextIndices = mutableListOf<Int>()
        traversalIndex = currentIndex
        while (true) {
            traversalIndex = timeline.getNextWindowIndex(traversalIndex, REPEAT_MODE_OFF, true)
            if (traversalIndex == C.INDEX_UNSET) {
                break
            }
            nextIndices += adjustedIndex(traversalIndex)
        }

        val shuffledIndices =
            buildList(player.mediaItemCount + insertionCount) {
                addAll(previousIndices)
                add(currentIndex)
                repeat(insertionCount) { offset ->
                    add(insertionIndex + offset)
                }
                addAll(nextIndices)
            }.toIntArray()

        return DefaultShuffleOrder(shuffledIndices, System.currentTimeMillis())
    }

    fun startRadioSeamlessly() {
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (!isTogetherApplyingRemote() && joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_RADIO_DISABLED")
                return
            }
            showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_RADIO_UNSUPPORTED")
            return
        }
        cancelInfiniteQueueBootstrap()
        suppressAutoPlayback = false
        val currentMediaMetadata = player.currentMetadata ?: currentMediaMetadata.value ?: return

        val currentIndex = player.currentMediaItemIndex
        val currentMediaId = currentMediaMetadata.id
        if (currentSong.value?.song?.isLocal == true || currentMediaId.isLocalMediaId()) {
            return
        }

        scope.launch(SilentHandler) {
            val radioQueue =
                YouTubeQueue(
                    endpoint = WatchEndpoint(videoId = currentMediaId),
                    followAutomixPreview = true,
                )
            val initialStatus =
                withContext(Dispatchers.IO) {
                    radioQueue
                        .getInitialStatus()
                        .filterExplicit(
                            dataStore.get(HideExplicitKey, false),
                        ).filterVideo(dataStore.get(HideVideoKey, false))
                        .filterAiGenerated(dataStore.get(FilterAiSongsKey, false))
                }

            if (initialStatus.title != null) {
                queueTitle = initialStatus.title
            }

            val radioItems =
                initialStatus.items.filter { item ->
                    item.mediaId != currentMediaId
                }

            if (radioItems.isNotEmpty()) {
                val activeIndex = player.currentMediaItemIndex
                val targetIndex = if (activeIndex >= 0) activeIndex else currentIndex
                val itemCount = player.mediaItemCount

                if (itemCount > targetIndex + 1) {
                    player.removeMediaItems(targetIndex + 1, itemCount)
                }

                player.addMediaItems(targetIndex + 1, radioItems)
            }

            currentQueue = radioQueue
        }
    }

    fun clearAutomix() {
        autoAddedMediaIds.clear()
    }

    fun onInfiniteQueueDisabled() {
        cancelInfiniteQueueBootstrap()
        val currentIndex = player.currentMediaItemIndex
        val idsToRemove = synchronized(autoAddedMediaIds) { autoAddedMediaIds.toSet() }
        if (idsToRemove.isEmpty()) {
            return
        }
        for (i in player.mediaItemCount - 1 downTo 0) {
            if (i == currentIndex) continue
            val item = player.getMediaItemAt(i)
            if (item.mediaId in idsToRemove) {
                player.removeMediaItem(i)
            }
        }
        autoAddedMediaIds.clear()
        currentQueue = EmptyQueue
    }

    fun onInfiniteQueueEnabled(seedVideoIdOverride: String? = null) {
        val currentMeta = player.currentMetadata ?: currentMediaMetadata.value ?: return
        timber.log.Timber.tag("MusicService").i("onInfiniteQueueEnabled: metaId=%s, seedOverride=%s", currentMeta.id, seedVideoIdOverride)
        if (isCurrentPlaybackItemLocal(currentMeta) && seedVideoIdOverride == null) {
            if (currentMeta.id.startsWith("webdav:")) {
                val mediaId = currentMeta.id
                val title = currentMeta.title
                val artist = currentMeta.artists.firstOrNull()?.name.orEmpty()
                val durationSec = currentMeta.duration.takeIf { it > 0 }
                handleWebDavTrackAutoPlay(mediaId, title, artist, durationSec)
            }
            return
        }
        if (infiniteQueueJob?.isActive == true) return

        val generation = ++infiniteQueueGeneration
        infiniteQueueLoading.value = true

        infiniteQueueJob =
            scope.launch(SilentHandler) {
                try {
                    val hideExplicit = dataStore.get(HideExplicitKey, false)
                    val hideVideo = dataStore.get(HideVideoKey, false)
                    val filterAi = dataStore.get(FilterAiSongsKey, false)
                    val filter = currentQueueFilter.value

                    val seedId = seedVideoIdOverride
                        ?: getMatchedCatalogId(currentMeta.id)
                        ?: currentMeta.matchedCatalogId
                        ?: currentMeta.id

                    val seedMeta = currentMeta.copy(id = seedId)

                    val (filteredItems, radioQueue) =
                        QueueFilterProvider.fetchFilteredQueue(
                            seedSong = seedMeta,
                            filter = filter,
                            database = database,
                            hideExplicit = hideExplicit,
                            hideVideo = hideVideo,
                            filterAi = filterAi,
                        )

                    val dontRepeatInSession = dataStore.get(DontRepeatSongsInSessionKey, false)
                    val currentNormTitle = moe.rgsekai.sekaitune.playback.sources.TrackMatcher.normalizeTitle(currentMeta.title)
                    val currentArtistWords = moe.rgsekai.sekaitune.playback.sources.TrackMatcher.tokenizeArtistWords(currentMeta.artists.map { it.name })

                    val knownIds =
                        (0 until player.mediaItemCount)
                            .mapTo(mutableSetOf()) { player.getMediaItemAt(it).mediaId.trim() }
                    knownIds.add(currentMeta.id.trim())
                    currentMeta.matchedCatalogId?.let { knownIds.add(it.trim()) }
                    seedVideoIdOverride?.let { knownIds.add(it.trim()) }

                    fun isDuplicateOfCurrent(item: MediaItem): Boolean {
                        val itemId = item.mediaId.trim()
                        if (knownIds.contains(itemId)) return true
                        val meta = item.metadata ?: return false
                        val itemNormTitle = moe.rgsekai.sekaitune.playback.sources.TrackMatcher.normalizeTitle(meta.title)
                        if (itemNormTitle.isNotBlank() && itemNormTitle == currentNormTitle) {
                            val itemArtistWords = moe.rgsekai.sekaitune.playback.sources.TrackMatcher.tokenizeArtistWords(meta.artists.map { it.name })
                            if (currentArtistWords.isNotEmpty() && itemArtistWords.isNotEmpty() &&
                                currentArtistWords.intersect(itemArtistWords).isNotEmpty()
                            ) {
                                return true
                            }
                        }
                        if (dontRepeatInSession && sessionDeduplicator.isDuplicate(
                                candidateId = itemId,
                                candidateTitle = meta.title,
                                candidateArtists = meta.artists.map { it.name },
                                candidateMatchedCatalogId = meta.matchedCatalogId,
                                knownIds = knownIds,
                                checkSessionHistory = true,
                            )
                        ) {
                            return true
                        }
                        return false
                    }

                    val newItems = filteredItems.filterNot { isDuplicateOfCurrent(it) }.toMutableList()
                    newItems.forEach { knownIds.add(it.mediaId.trim()) }
                    var loadedPageCount = 1

                    while (
                        newItems.isEmpty() &&
                        radioQueue.hasNextPage() &&
                        loadedPageCount < INFINITE_QUEUE_MAX_BOOTSTRAP_PAGES
                    ) {
                        loadedPageCount++
                        val page =
                            withContext(Dispatchers.IO) {
                                radioQueue
                                    .nextPage()
                                    .filterExplicit(hideExplicit)
                                    .filterVideo(hideVideo)
                                    .filterAiGenerated(filterAi)
                            }
                        val uniquePage = page.filterNot { isDuplicateOfCurrent(it) }
                        uniquePage.forEach { knownIds.add(it.mediaId.trim()) }
                        newItems += uniquePage
                    }

                    if (generation != infiniteQueueGeneration) return@launch

                    if (newItems.isNotEmpty()) {
                        player.addMediaItems(newItems)
                        newItems.forEach {
                            autoAddedMediaIds.add(it.mediaId)
                            if (dontRepeatInSession) {
                                it.metadata?.let { m -> sessionDeduplicator.record(m) }
                            }
                        }
                    }

                    currentQueue = radioQueue

                    if (player.playbackState == Player.STATE_ENDED ||
                        player.mediaItemCount == player.currentMediaItemIndex + 1
                    ) {
                        player.seekToNext()
                        player.play()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "Failed to bootstrap auto-queue")
                } finally {
                    if (generation == infiniteQueueGeneration) {
                        infiniteQueueJob = null
                        infiniteQueueLoading.value = false
                    }
                }
            }
    }

    fun setQueueFilter(filter: QueueFilter) {
        currentQueueFilter.value = filter
        val currentMeta = player.currentMetadata ?: return
        if (isCurrentPlaybackItemLocal(currentMeta)) return

        cancelInfiniteQueueBootstrap()
        val currentIndex = player.currentMediaItemIndex

        // Remove only subsequent items that were auto-added
        val idsToRemove = synchronized(autoAddedMediaIds) { autoAddedMediaIds.toSet() }
        for (i in player.mediaItemCount - 1 downTo 0) {
            if (i <= currentIndex) continue
            val item = player.getMediaItemAt(i)
            if (item.mediaId in idsToRemove) {
                player.removeMediaItem(i)
            }
        }
        autoAddedMediaIds.clear()

        // Ensure infinite queue is enabled
        PreferenceStore.launchEdit(dataStore) {
            this[AutoLoadMoreKey] = true
        }

        val generation = ++infiniteQueueGeneration
        infiniteQueueLoading.value = true

        infiniteQueueJob =
            scope.launch(SilentHandler) {
                try {
                    val hideExplicit = dataStore.get(HideExplicitKey, false)
                    val hideVideo = dataStore.get(HideVideoKey, false)
                    val filterAi = dataStore.get(FilterAiSongsKey, false)

                    val (filteredItems, queue) =
                        QueueFilterProvider.fetchFilteredQueue(
                            seedSong = currentMeta,
                            filter = filter,
                            database = database,
                            hideExplicit = hideExplicit,
                            hideVideo = hideVideo,
                            filterAi = filterAi,
                        )

                    val knownIds =
                        (0 until player.mediaItemCount)
                            .mapTo(mutableSetOf()) { player.getMediaItemAt(it).mediaId }
                    val newItems = filteredItems.filter { knownIds.add(it.mediaId) }

                    if (generation != infiniteQueueGeneration) return@launch

                    if (newItems.isNotEmpty()) {
                        val insertIndex = player.currentMediaItemIndex + 1
                        player.addMediaItems(insertIndex, newItems)
                        newItems.forEach { autoAddedMediaIds.add(it.mediaId) }
                    }

                    currentQueue = queue
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    Timber.e(e, "Failed to apply queue filter $filter")
                } finally {
                    if (generation == infiniteQueueGeneration) {
                        infiniteQueueJob = null
                        infiniteQueueLoading.value = false
                    }
                }
            }
    }

    private fun cancelInfiniteQueueBootstrap() {
        infiniteQueueGeneration++
        infiniteQueueJob?.cancel()
        infiniteQueueJob = null
        infiniteQueueLoading.value = false
    }

    fun stopAndClearPlayback(clearPersistentState: Boolean = false) {
        cancelRestoredQueueHydration()
        cancelInfiniteQueueBootstrap()
        suppressAutoPlayback = true
        cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
        clearAutomix()
        currentQueue = EmptyQueue
        queueTitle = null
        waitingForNetworkConnection.value = false
        currentMediaMetadata.value = null
        player.playWhenReady = false
        player.stop()
        player.clearMediaItems()
        abandonAudioFocus()
        closeAudioEffectSession()
        consecutivePlaybackErr = 0
        if (clearPersistentState) {
            persistenceManager.clearPersistedQueueFiles()
        }
    }

    fun playNext(items: List<MediaItem>) {
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            if (!joined.roomState.settings.allowGuestsToAddTracks) {
                return
            }
            val nonWebDavItems = items.filterNot { it.mediaId.startsWith("webdav:") || it.metadata?.id?.startsWith("webdav:") == true }
            if (items.any { it.mediaId.startsWith("webdav:") || it.metadata?.id?.startsWith("webdav:") == true }) {
                showTogetherNotice("WebDAV songs cannot be shared in Together sessions", key = "GUEST_ADD_WEBDAV")
            }
            if (nonWebDavItems.isEmpty()) return
            val tracks =
                nonWebDavItems.mapNotNull { it.metadata }.map { meta ->
                    moe.rgsekai.sekaitune.together.TogetherTrack(
                        id = meta.id,
                        title = meta.title,
                        artists = meta.artists.map { it.name },
                        durationSec = meta.duration,
                        thumbnailUrl = meta.thumbnailUrl,
                    )
                }
            tracks.asReversed().forEach { track ->
                requestTogetherAddTrack(track, moe.rgsekai.sekaitune.together.AddTrackMode.PLAY_NEXT)
            }
            return
        }
        suppressAutoPlayback = false
        val insertionIndex = if (player.mediaItemCount == 0) 0 else player.currentMediaItemIndex + 1
        val playNextShuffleOrder =
            if (player.shuffleModeEnabled && player.mediaItemCount > 0) {
                buildPlayNextShuffleOrder(
                    currentIndex = player.currentMediaItemIndex,
                    insertionIndex = insertionIndex,
                    insertionCount = items.size,
                )
            } else {
                null
            }

        player.addMediaItems(insertionIndex, items)
        playNextShuffleOrder?.let(localPlayer::setShuffleOrder)
        player.prepare()
    }

    fun addToQueue(items: List<MediaItem>) {
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            if (!joined.roomState.settings.allowGuestsToAddTracks) {
                return
            }
            val nonWebDavItems = items.filterNot { it.mediaId.startsWith("webdav:") || it.metadata?.id?.startsWith("webdav:") == true }
            if (items.any { it.mediaId.startsWith("webdav:") || it.metadata?.id?.startsWith("webdav:") == true }) {
                showTogetherNotice("WebDAV songs cannot be shared in Together sessions", key = "GUEST_ADD_WEBDAV")
            }
            if (nonWebDavItems.isEmpty()) return
            val tracks =
                nonWebDavItems.mapNotNull { it.metadata }.map { meta ->
                    moe.rgsekai.sekaitune.together.TogetherTrack(
                        id = meta.id,
                        title = meta.title,
                        artists = meta.artists.map { it.name },
                        durationSec = meta.duration,
                        thumbnailUrl = meta.thumbnailUrl,
                    )
                }
            tracks.forEach { track ->
                requestTogetherAddTrack(track, moe.rgsekai.sekaitune.together.AddTrackMode.ADD_TO_QUEUE)
            }
            return
        }
        suppressAutoPlayback = false
        player.addMediaItems(items)
        player.prepare()
    }

    fun playFromVoiceSearch(query: String) {
        val trimmed = query.trim()
        if (trimmed.isBlank()) return
        ensureScopesActive()
        scope.launch(SilentHandler) {
            val mediaItems =
                withContext(Dispatchers.IO) {
                    mediaLibrarySessionCallback.resolveVoiceMediaItems(trimmed)
                }
            if (mediaItems.isEmpty()) return@launch
            playQueue(ListQueue(items = mediaItems))
        }
    }

    fun startTogetherHost(
        port: Int,
        displayName: String,
        settings: moe.rgsekai.sekaitune.together.TogetherRoomSettings,
    ) {
        ensureScopesActive()
        scope.launch(SilentHandler) {
            togetherSessionState.value = moe.rgsekai.sekaitune.together.TogetherSessionState.Idle
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = false

            val localIp = getLocalIpv4Address()
            val sessionId =
                java.util.UUID
                    .randomUUID()
                    .toString()
            val sessionKey =
                java.util.UUID
                    .randomUUID()
                    .toString()
            val joinInfo =
                moe.rgsekai.sekaitune.together.TogetherJoinInfo(
                    host = localIp ?: "127.0.0.1",
                    port = port,
                    sessionId = sessionId,
                    sessionKey = sessionKey,
                )
            val joinLink =
                moe.rgsekai.sekaitune.together.TogetherLink
                    .encode(joinInfo)

            val server =
                moe.rgsekai.sekaitune.together.TogetherServer(
                    scope = ioScope,
                    sessionId = sessionId,
                    sessionKey = sessionKey,
                    hostDisplayName = displayName.trim().ifBlank { getString(R.string.app_name) },
                    initialSettings = settings,
                    hostParticipantId = togetherHostId,
                )

            server.onEvent = { event ->
                ioScope.launch(SilentHandler) {
                    handleTogetherHostEvent(event) { server.currentSettings() }
                }
            }

            server.start(port)
            togetherServer = server
            scheduleTogetherHostInactivityTimeout(sessionId)

            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting(
                        sessionId = sessionId,
                        joinLink = joinLink,
                        localAddressHint = localIp,
                        port = port,
                        settings = settings,
                        roomState = null,
                    )
            }

            togetherBroadcastJob =
                ioScope.launch(SilentHandler) {
                    while (togetherServer === server) {
                        if (togetherAuthorityParticipantId == null || togetherAuthorityParticipantId == togetherHostId) {
                            val state = buildTogetherRoomState(sessionId = sessionId, hostId = togetherHostId, joinLink = joinLink)
                            server.broadcastRoomState(state)
                            scope.launch(SilentHandler) {
                                val hosting = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting
                                if (hosting?.sessionId == sessionId) {
                                    togetherSessionState.value =
                                        hosting.copy(
                                            settings = server.currentSettings(),
                                            roomState =
                                                state.copy(
                                                    participants = server.currentParticipants(),
                                                    settings = server.currentSettings(),
                                                    joinLink = joinLink,
                                                ),
                                        )
                                }
                            }
                        }
                        kotlinx.coroutines.delay(TogetherPlaybackSync.BroadcastIntervalMs)
                    }
                }
        }
    }

    fun startTogetherOnlineHost(
        displayName: String,
        settings: moe.rgsekai.sekaitune.together.TogetherRoomSettings,
    ) {
        ensureScopesActive()
        scope.launch(SilentHandler) {
            togetherSessionState.value = moe.rgsekai.sekaitune.together.TogetherSessionState.Idle
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = true

            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
            val user = auth.currentUser
            if (user == null || user.isAnonymous) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_signin_required_message),
                            recoverable = true,
                            isSignInRequired = true,
                        )
                }
                return@launch
            }

            val hostUid = user.uid

            val sessionId = java.util.UUID.randomUUID().toString()
            val code = (100000..999999).random().toString()
            val hostName = displayName.trim().ifBlank { getString(R.string.app_name) }

            val onlineHost =
                moe.rgsekai.sekaitune.together.FirestoreTogetherHost(
                    scope = ioScope,
                    sessionId = sessionId,
                    code = code,
                    hostUid = hostUid,
                    hostDisplayName = hostName,
                    settings = settings,
                )

            onlineHost.onEvent = { event ->
                ioScope.launch(SilentHandler) {
                    handleTogetherHostEvent(event) { onlineHost.currentSettings() }
                }
            }

            togetherOnlineHost = onlineHost
            togetherSelfParticipantId = hostUid
            togetherAuthorityParticipantId = hostUid
            togetherLastAppliedQueueHash = null
            val initialState = buildTogetherRoomState(sessionId = sessionId, hostId = hostUid, code = code)
            val success = onlineHost.createSession(initialState)
            if (!success) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_server_unreachable),
                            recoverable = true,
                        )
                }
                stopTogetherInternal()
                return@launch
            }

            scheduleTogetherHostInactivityTimeout(sessionId) {
                onlineHost.close()
            }

            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline(
                        sessionId = sessionId,
                        code = code,
                        settings = settings,
                        roomState = initialState.copy(
                            participants = onlineHost.currentParticipants(),
                            settings = settings,
                            code = code,
                        ),
                    )
            }
        }
    }

    fun joinTogether(
        rawLink: String,
        displayName: String,
    ) {
        ensureScopesActive()
        val joinInfo =
            moe.rgsekai.sekaitune.together.TogetherLink
                .decode(rawLink)
        if (joinInfo == null) {
            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                        message = getString(R.string.invalid_link),
                        recoverable = true,
                    )
            }
            return
        }

        scope.launch(SilentHandler) {
            togetherSessionState.value =
                moe.rgsekai.sekaitune.together.TogetherSessionState
                    .Joining(joinInfo.toDeepLink())
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = false
            val client =
                moe.rgsekai.sekaitune.together.TogetherClient(
                    ioScope,
                    clientId = getOrCreateTogetherClientId(),
                )
            togetherClient = client
            togetherClock =
                moe.rgsekai.sekaitune.together
                    .TogetherClock()
            togetherSelfParticipantId = null
            togetherLastAppliedQueueHash = null

            togetherClientEventsJob?.cancel()
            togetherClientEventsJob =
                ioScope.launch(SilentHandler) {
                    client.events.collect { event ->
                        when (event) {
                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.Welcome -> {
                                togetherSelfParticipantId = event.welcome.participantId
                                scope.launch(SilentHandler) {
                                    val state = togetherSessionState.value
                                    if (state is moe.rgsekai.sekaitune.together.TogetherSessionState.Joining) {
                                        val selfName = displayName.trim().ifBlank { getString(R.string.together_role_guest) }
                                        val initial =
                                            moe.rgsekai.sekaitune.together.TogetherRoomState(
                                                sessionId = joinInfo.sessionId,
                                                hostId = togetherHostId,
                                                participants =
                                                    listOf(
                                                        moe.rgsekai.sekaitune.together.TogetherParticipant(
                                                            id = event.welcome.participantId,
                                                            name = selfName,
                                                            isHost = false,
                                                            isPending = event.welcome.isPending,
                                                            isConnected = true,
                                                        ),
                                                    ),
                                                settings = event.welcome.settings,
                                                queue = emptyList(),
                                                queueHash = "",
                                                currentIndex = 0,
                                                isPlaying = false,
                                                positionMs = 0L,
                                                repeatMode = 0,
                                                shuffleEnabled = false,
                                                sentAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                                                joinLink = rawLink,
                                            )
                                        togetherSessionState.value =
                                            moe.rgsekai.sekaitune.together.TogetherSessionState.Joined(
                                                role = moe.rgsekai.sekaitune.together.TogetherRole.Guest,
                                                sessionId = joinInfo.sessionId,
                                                selfParticipantId = event.welcome.participantId,
                                                roomState = initial,
                                                joinLink = rawLink,
                                            )
                                    }
                                }
                                startTogetherHeartbeat(joinInfo.sessionId, client)
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.RoomState -> {
                                applyRemoteRoomState(event.state)
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.HostTransferred -> {
                                handleTogetherClientHostTransferred(event.transfer)
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.ControlRequested -> {
                                val joined =
                                    togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                                if (togetherAuthorityParticipantId == togetherSelfParticipantId &&
                                    joined?.roomState?.settings?.allowGuestsToControlPlayback == true
                                ) {
                                    applyHostControl(event.request.action)
                                }
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.AddTrackRequested -> {
                                val joined =
                                    togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                                if (togetherAuthorityParticipantId == togetherSelfParticipantId &&
                                    joined?.roomState?.settings?.allowGuestsToAddTracks == true
                                ) {
                                    applyHostAddTrack(event.request.track, event.request.mode)
                                }
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.JoinDecision -> {
                                if (!event.decision.approved) {
                                    scope.launch(SilentHandler) {
                                        togetherSessionState.value =
                                            moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                                                message = getString(R.string.not_allowed),
                                                recoverable = true,
                                            )
                                    }
                                    ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                }
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.ServerIssue -> {
                                Timber.tag("Together").w("server issue (lan) code=${event.code.orEmpty()} message=${event.message}")
                                when (event.code) {
                                    "GUEST_CONTROL_DISABLED" -> {
                                        showTogetherNotice(event.message, key = "GUEST_CONTROL_DISABLED")
                                        val joined =
                                            togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                                        if (joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
                                            togetherPendingGuestControl = null
                                            togetherLastSentControlAction = null
                                            scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState, force = true) }
                                        }
                                    }

                                    "GUEST_ADD_DISABLED" -> {
                                        showTogetherNotice(event.message, key = "GUEST_ADD_DISABLED")
                                    }

                                    "HOST_OFFLINE" -> {
                                        showTogetherNotice(event.message, key = "HOST_OFFLINE")
                                    }

                                    else -> {
                                        scope.launch(SilentHandler) {
                                            togetherSessionState.value =
                                                moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                                                    message = event.message,
                                                    recoverable = true,
                                                )
                                        }
                                        ioScope.launch(SilentHandler) { stopTogetherInternal() }
                                    }
                                }
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.HeartbeatPong -> {
                                val clock = togetherClock ?: return@collect
                                clock.onPong(
                                    sentAtElapsedMs = event.pong.clientElapsedRealtimeMs,
                                    receivedAtElapsedMs = event.receivedAtElapsedRealtimeMs,
                                    serverElapsedMs = event.pong.serverElapsedRealtimeMs,
                                )
                            }

                            is moe.rgsekai.sekaitune.together.TogetherClientEvent.Error -> {
                                scope.launch(SilentHandler) {
                                    togetherSessionState.value =
                                        moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                                            message = event.message,
                                            recoverable = true,
                                        )
                                }
                                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                            }

                            moe.rgsekai.sekaitune.together.TogetherClientEvent.Disconnected -> {
                                val current = togetherSessionState.value
                                if (current is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle) return@collect
                                scope.launch(SilentHandler) {
                                    val currentState = togetherSessionState.value
                                    togetherSessionState.value =
                                        moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                                            message =
                                                if (currentState is moe.rgsekai.sekaitune.together.TogetherSessionState.Joined &&
                                                    currentState.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest
                                                ) {
                                                    getString(R.string.together_host_left_session)
                                                } else {
                                                    getString(R.string.network_unavailable)
                                                },
                                            recoverable = true,
                                        )
                                }
                                ioScope.launch(SilentHandler) { stopTogetherInternal() }
                            }

                            else -> Unit
                        }
                    }
                }

            client.connect(joinInfo, displayName.trim().ifBlank { getString(R.string.together_role_guest) })
        }
    }

    fun joinTogetherOnline(
        code: String,
        displayName: String,
    ) {
        ensureScopesActive()
        val trimmedCode = code.trim()
        if (trimmedCode.isBlank()) {
            scope.launch(SilentHandler) {
                togetherSessionState.value =
                    moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                        message = getString(R.string.invalid_code),
                        recoverable = true,
                    )
            }
            return
        }

        scope.launch(SilentHandler) {
            togetherSessionState.value =
                moe.rgsekai.sekaitune.together.TogetherSessionState
                    .JoiningOnline(trimmedCode)
        }

        ioScope.launch(SilentHandler) {
            stopTogetherInternal()
            togetherIsOnlineSession = true

            val auth = com.google.firebase.auth.FirebaseAuth.getInstance()
            val user = auth.currentUser
            if (user == null || user.isAnonymous) {
                scope.launch(SilentHandler) {
                    togetherSessionState.value =
                        moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                            message = getString(R.string.together_signin_required_message),
                            recoverable = true,
                            isSignInRequired = true,
                        )
                }
                return@launch
            }

            val guestUid = user.uid
            val guestName = displayName.trim().ifBlank { getString(R.string.together_role_guest) }
            startTogetherOnlineGuest(guestUid = guestUid, guestName = guestName, code = trimmedCode)
        }
    }

    private suspend fun startTogetherOnlineGuest(
        guestUid: String,
        guestName: String,
        code: String,
    ) {
        if (togetherOnlineGuest != null) {
            Timber.tag("Together").w("startTogetherOnlineGuest ignored because togetherOnlineGuest is already non-null")
            return
        }
        val guest =
            moe.rgsekai.sekaitune.together.FirestoreTogetherGuest(
                scope = ioScope,
                guestUid = guestUid,
                displayName = guestName,
            )
        togetherOnlineGuest = guest
        togetherClock = moe.rgsekai.sekaitune.together.TogetherClock()
        togetherSelfParticipantId = guestUid
        togetherLastAppliedQueueHash = null

        togetherClientEventsJob?.cancel()
        togetherClientEventsJob =
            ioScope.launch(SilentHandler) {
                guest.events.collect { event ->
                    when (event) {
                        is moe.rgsekai.sekaitune.together.TogetherClientEvent.Welcome -> {
                            togetherSelfParticipantId = event.welcome.participantId
                            scope.launch(SilentHandler) {
                                val state = togetherSessionState.value
                                if (state is moe.rgsekai.sekaitune.together.TogetherSessionState.JoiningOnline) {
                                    val initial =
                                        moe.rgsekai.sekaitune.together.TogetherRoomState(
                                            sessionId = event.welcome.sessionId,
                                            hostId = togetherHostId,
                                            participants =
                                                listOf(
                                                    moe.rgsekai.sekaitune.together.TogetherParticipant(
                                                        id = event.welcome.participantId,
                                                        name = guestName,
                                                        isHost = false,
                                                        isPending = event.welcome.isPending,
                                                        isConnected = true,
                                                    ),
                                                ),
                                            settings = event.welcome.settings,
                                            queue = emptyList(),
                                            queueHash = "",
                                            currentIndex = 0,
                                            isPlaying = false,
                                            positionMs = 0L,
                                            repeatMode = 0,
                                            shuffleEnabled = false,
                                            sentAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                                            code = code,
                                        )
                                    togetherSessionState.value =
                                        moe.rgsekai.sekaitune.together.TogetherSessionState.Joined(
                                            role = moe.rgsekai.sekaitune.together.TogetherRole.Guest,
                                            sessionId = event.welcome.sessionId,
                                            selfParticipantId = event.welcome.participantId,
                                            roomState = initial,
                                            code = code,
                                        )
                                }
                            }
                        }

                        is moe.rgsekai.sekaitune.together.TogetherClientEvent.HostPromoted -> {
                            Timber.tag("Together").i("HostPromoted handler entered; sessionId=${event.sessionId}, code=${event.code}, existing togetherOnlineHost=$togetherOnlineHost")
                            if (togetherOnlineHost != null) {
                                Timber.tag("Together").w("HostPromoted ignored because togetherOnlineHost is already non-null")
                                return@collect
                            }
                            Timber.tag("Together").i("HostPromoted: togetherOnlineGuest before teardown=$togetherOnlineGuest")
                            val oldGuest = togetherOnlineGuest
                            togetherOnlineGuest = null
                            oldGuest?.detach()

                            val currentSettings =
                                (togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined)?.roomState?.settings
                                    ?: moe.rgsekai.sekaitune.together.TogetherRoomSettings()

                            val onlineHost =
                                moe.rgsekai.sekaitune.together.FirestoreTogetherHost(
                                    scope = ioScope,
                                    sessionId = event.sessionId,
                                    code = event.code,
                                    hostUid = guestUid,
                                    hostDisplayName = guestName,
                                    settings = currentSettings,
                                )

                            onlineHost.onEvent = { hostEvent ->
                                ioScope.launch(SilentHandler) {
                                    handleTogetherHostEvent(hostEvent) { onlineHost.currentSettings() }
                                }
                            }

                            onlineHost.startListening()
                            togetherOnlineHost = onlineHost
                            togetherAuthorityParticipantId = onlineHost.hostUid
                            Timber.tag("Together").i("HostPromoted: newly assigned togetherOnlineHost=$togetherOnlineHost, authorityId=$togetherAuthorityParticipantId")

                            scheduleTogetherHostInactivityTimeout(event.sessionId) {
                                onlineHost.close()
                            }

                            scope.launch(SilentHandler) {
                                val currentJoined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                                if (currentJoined != null) {
                                    togetherSessionState.value =
                                        currentJoined.copy(
                                            role = moe.rgsekai.sekaitune.together.TogetherRole.Host,
                                            code = event.code,
                                        )
                                }
                                val updatedJoined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                                Timber.tag("Together").i("HostPromoted: updated togetherSessionState=$updatedJoined, role=${updatedJoined?.role}")
                            }
                        }

                        is moe.rgsekai.sekaitune.together.TogetherClientEvent.RoomState -> {
                            applyRemoteRoomState(event.state)
                        }

                        is moe.rgsekai.sekaitune.together.TogetherClientEvent.Error -> {
                            scope.launch(SilentHandler) {
                                togetherSessionState.value =
                                    moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                                        message = event.message,
                                        recoverable = true,
                                    )
                            }
                            ioScope.launch(SilentHandler) { stopTogetherInternal() }
                        }

                        moe.rgsekai.sekaitune.together.TogetherClientEvent.Disconnected -> {
                            val current = togetherSessionState.value
                            if (current is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle) return@collect
                            scope.launch(SilentHandler) {
                                togetherSessionState.value =
                                    moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                                        message = getString(R.string.together_host_left_session),
                                        recoverable = true,
                                    )
                            }
                            ioScope.launch(SilentHandler) { stopTogetherInternal() }
                        }

                        else -> Unit
                    }
                }
            }

        guest.joinByCode(code)
    }

    fun leaveTogether() {
        ensureScopesActive()
        scope.launch(SilentHandler) {
            togetherSessionState.value = moe.rgsekai.sekaitune.together.TogetherSessionState.Idle
        }
        ioScope.launch(SilentHandler) { stopTogetherInternal() }
    }

    fun updateTogetherSettings(settings: moe.rgsekai.sekaitune.together.TogetherRoomSettings) {
        val server = togetherServer
        val onlineHost = togetherOnlineHost
        if (server == null && onlineHost == null) return
        ioScope.launch(SilentHandler) {
            server?.updateSettings(settings)
            onlineHost?.updateSettings(settings)
        }
    }

    fun approveTogetherParticipant(
        participantId: String,
        approved: Boolean,
    ) {
        val server = togetherServer
        val onlineHost = togetherOnlineHost
        if (server == null && onlineHost == null) return
        ioScope.launch(SilentHandler) {
            server?.approveParticipant(participantId, approved)
            onlineHost?.approveParticipant(participantId, approved)
        }
    }

    fun kickTogetherParticipant(
        participantId: String,
        reason: String? = null,
    ) {
        val onlineHost = togetherOnlineHost ?: return
        ioScope.launch(SilentHandler) {
            onlineHost.kickParticipant(participantId, reason)
        }
    }

    fun banTogetherParticipant(
        participantId: String,
        reason: String? = null,
    ) {
        val onlineHost = togetherOnlineHost ?: return
        ioScope.launch(SilentHandler) {
            onlineHost.banParticipant(participantId, reason)
        }
    }

    fun transferTogetherHostOwnership(participantId: String) {
        val targetId = participantId.trim()
        if (targetId.isBlank() || targetId == togetherHostId || targetId == togetherSelfParticipantId) return
        val server = togetherServer
        val onlineHost = togetherOnlineHost
        val client = togetherClient
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        ioScope.launch(SilentHandler) {
            when {
                server != null -> {
                    server.transferHostOwnership(targetId)
                }

                onlineHost != null -> {
                    onlineHost.transferHostOwnership(targetId)
                }

                joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Host && client != null -> {
                    client.transferHostOwnership(joined.sessionId, targetId)
                }
            }
        }
    }

    fun requestTogetherControl(action: moe.rgsekai.sekaitune.together.ControlAction) {
        val client = togetherClient
        val onlineGuest = togetherOnlineGuest
        val state = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        Timber.tag("Together").i("requestTogetherControl called: action=$action, client=$client, onlineGuest=$onlineGuest, state=$state, role=${state?.role}, allowControl=${state?.roomState?.settings?.allowGuestsToControlPlayback}")
        if (client == null && onlineGuest == null) {
            Timber.tag("Together").w("requestTogetherControl failed: both client and onlineGuest are null")
            showTogetherNotice(getString(R.string.network_unavailable), key = "TOGETHER_CLIENT_MISSING")
            return
        }
        if (state == null) {
            Timber.tag("Together").w("requestTogetherControl ignored: state is not Joined (state=${togetherSessionState.value})")
            return
        }
        if (state.role !is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            Timber.tag("Together").w("requestTogetherControl ignored: state.role is not Guest (role=${state.role})")
            return
        }
        if (!state.roomState.settings.allowGuestsToControlPlayback) {
            Timber.tag("Together").i("control blocked locally (disabled) action=${action::class.java.simpleName}")
            showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_CONTROL_DISABLED_LOCAL")
            return
        }
        val now = android.os.SystemClock.elapsedRealtime()
        val lastAction = togetherLastSentControlAction
        val lastAt = togetherLastSentControlAtElapsedMs
        if (lastAction == action && now - lastAt < 350L) return
        togetherLastSentControlAction = action
        togetherLastSentControlAtElapsedMs = now

        val timeout = if (togetherIsOnlineSession) 5000L else 2000L
        togetherPendingGuestControl =
            when (action) {
                moe.rgsekai.sekaitune.together.ControlAction.Play -> {
                    TogetherPendingGuestControl(desiredIsPlaying = true, requestedAtElapsedMs = now, expiresAtElapsedMs = now + timeout)
                }

                moe.rgsekai.sekaitune.together.ControlAction.Pause -> {
                    TogetherPendingGuestControl(desiredIsPlaying = false, requestedAtElapsedMs = now, expiresAtElapsedMs = now + timeout)
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SeekToIndex -> {
                    TogetherPendingGuestControl(
                        desiredIndex = action.index.coerceAtLeast(0),
                        requestedAtElapsedMs = now,
                        expiresAtElapsedMs =
                            now + timeout,
                    )
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SeekToTrack -> {
                    TogetherPendingGuestControl(
                        desiredTrackId = action.trackId.trim().ifBlank { null },
                        requestedAtElapsedMs = now,
                        expiresAtElapsedMs = now + timeout,
                    )
                }

                else -> {
                    togetherPendingGuestControl
                }
            }
        if (client != null) {
            client.requestControl(state.sessionId, action)
        } else if (onlineGuest != null) {
            ioScope.launch(SilentHandler) {
                onlineGuest.requestControl(action)
            }
        }
    }

    fun requestTogetherAddTrack(
        track: moe.rgsekai.sekaitune.together.TogetherTrack,
        mode: moe.rgsekai.sekaitune.together.AddTrackMode,
    ) {
        val client = togetherClient
        val onlineGuest = togetherOnlineGuest
        if (client == null && onlineGuest == null) return
        val state = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined ?: return
        if (state.role !is moe.rgsekai.sekaitune.together.TogetherRole.Guest) return
        if (!state.roomState.settings.allowGuestsToAddTracks) {
            Timber.tag("Together").i("add blocked locally (disabled) mode=$mode trackId=${track.id}")
            showTogetherNotice(getString(R.string.not_allowed), key = "GUEST_ADD_DISABLED_LOCAL")
            return
        }
        if (client != null) {
            client.requestAddTrack(state.sessionId, track, mode)
        } else if (onlineGuest != null) {
            ioScope.launch(SilentHandler) {
                onlineGuest.requestAddTrack(track, mode)
            }
        }
    }

    private suspend fun handleTogetherHostEvent(
        event: moe.rgsekai.sekaitune.together.TogetherServerEvent,
        currentSettings: suspend () -> moe.rgsekai.sekaitune.together.TogetherRoomSettings,
    ) {
        when (event) {
            is moe.rgsekai.sekaitune.together.TogetherServerEvent.ControlRequested -> {
                val settings = currentSettings()
                if (!settings.allowGuestsToControlPlayback) return
                applyHostControl(event.request.action)
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.AddTrackRequested -> {
                val settings = currentSettings()
                if (!settings.allowGuestsToAddTracks) return
                applyHostAddTrack(event.request.track, event.request.mode)
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.ParticipantJoined -> {
                val participant = event.participant
                if (!participant.isHost && !participant.isPending) {
                    togetherParticipantNames[participant.id] = participant.name
                    cancelTogetherHostInactivityTimeout()
                    showTogetherParticipantNotification(participant.name, joined = true)
                }
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.ParticipantLeft -> {
                val participantName =
                    togetherParticipantNames.remove(event.participantId)
                        ?: return
                showTogetherParticipantNotification(participantName, joined = false)
                if (togetherParticipantNames.isEmpty()) {
                    val sessionId =
                        when (val state = togetherSessionState.value) {
                            is moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting -> state.sessionId
                            is moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline -> state.sessionId
                            is moe.rgsekai.sekaitune.together.TogetherSessionState.Joined -> {
                                state.sessionId.takeIf {
                                    state.role is moe.rgsekai.sekaitune.together.TogetherRole.Host
                                }
                            }

                            else -> null
                        }
                    if (sessionId != null) {
                        scheduleTogetherHostInactivityTimeout(sessionId)
                    }
                }
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.HostDemoted -> {
                Timber.tag("Together").i("HostDemoted handler entered; newHostUid=${event.newHostUid}, togetherOnlineHost before teardown=$togetherOnlineHost, togetherOnlineGuest=$togetherOnlineGuest")
                if (togetherOnlineGuest != null) {
                    Timber.tag("Together").w("HostDemoted ignored because togetherOnlineGuest is already non-null")
                    return
                }
                cancelTogetherHostInactivityTimeout()
                togetherHostInactivityEndSession = null
                togetherBroadcastJob?.cancel()
                togetherBroadcastJob = null
                togetherAuthorityParticipantId = event.newHostUid

                val oldOnlineHost = togetherOnlineHost
                val sessionCode = oldOnlineHost?.code
                    ?: (togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined)?.code
                    ?: (togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline)?.code
                    ?: ""

                val demotedUid = oldOnlineHost?.hostUid
                    ?: com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.uid
                    ?: togetherSelfParticipantId
                    ?: ""

                val demotedName = oldOnlineHost?.currentParticipants()?.find { it.id == demotedUid }?.name
                    ?: com.google.firebase.auth.FirebaseAuth.getInstance().currentUser?.displayName?.ifBlank { null }
                    ?: getString(R.string.together_role_guest)

                togetherOnlineHost = null
                oldOnlineHost?.detach()
                Timber.tag("Together").i("HostDemoted teardown completed; togetherOnlineHost=$togetherOnlineHost, authorityId=$togetherAuthorityParticipantId")
                handleTogetherHostTransferred(event.newHostUid)

                if (demotedUid.isNotBlank() && sessionCode.isNotBlank()) {
                    startTogetherOnlineGuest(demotedUid, demotedName, sessionCode)
                    Timber.tag("Together").i("HostDemoted: constructed and assigned togetherOnlineGuest=$togetherOnlineGuest for demotedUid=$demotedUid, code=$sessionCode")
                } else {
                    Timber.tag("Together").e("HostDemoted: failed to construct togetherOnlineGuest because demotedUid ($demotedUid) or sessionCode ($sessionCode) was blank")
                }
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.HostTransferred -> {
                val currentState = togetherSessionState.value
                val sessionId =
                    when (currentState) {
                        is moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting -> currentState.sessionId
                        is moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline -> currentState.sessionId
                        is moe.rgsekai.sekaitune.together.TogetherSessionState.Joined -> currentState.sessionId
                        else -> null
                    }
                if (event.participantId == togetherHostId &&
                    togetherParticipantNames.isEmpty() &&
                    sessionId != null
                ) {
                    scheduleTogetherHostInactivityTimeout(sessionId)
                } else {
                    cancelTogetherHostInactivityTimeout()
                    togetherHostInactivityEndSession = null
                }
                handleTogetherHostTransferred(event.participantId)
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.RoomStateReceived -> {
                val onlineHost = togetherOnlineHost
                if (onlineHost != null && event.state.hostId == onlineHost.hostUid) {
                    val currentHosting = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline
                    if (currentHosting != null) {
                        togetherSessionState.value =
                            currentHosting.copy(
                                roomState = event.state.copy(code = onlineHost.code),
                            )
                    } else {
                        val currentJoined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                        if (currentJoined != null) {
                            togetherSessionState.value =
                                currentJoined.copy(
                                    role = moe.rgsekai.sekaitune.together.TogetherRole.Host,
                                    roomState = event.state.copy(code = onlineHost.code),
                                    code = onlineHost.code,
                                )
                        }
                    }
                    if (!togetherApplyingRemote) {
                        togetherSelfParticipantId = onlineHost.hostUid
                        applyRemoteRoomState(event.state)
                    }
                } else if (event.state.hostId != togetherHostId) {
                    togetherSelfParticipantId = togetherHostId
                    applyRemoteRoomState(event.state, force = true)
                }
            }

            is moe.rgsekai.sekaitune.together.TogetherServerEvent.Error -> {
                val current = togetherSessionState.value
                if (current is moe.rgsekai.sekaitune.together.TogetherSessionState.Idle) return
                togetherSessionState.value =
                    moe.rgsekai.sekaitune.together.TogetherSessionState.Error(
                        message = event.message,
                        recoverable = true,
                    )
                ioScope.launch(SilentHandler) { stopTogetherInternal() }
            }

            else -> {
                Unit
            }
        }
    }

    private suspend fun applyHostControl(action: moe.rgsekai.sekaitune.together.ControlAction) {
        withContext(Dispatchers.Main) {
            when (action) {
                moe.rgsekai.sekaitune.together.ControlAction.Play -> {
                    if (!player.playWhenReady) {
                        player.prepare()
                        player.playWhenReady = true
                    }
                }

                moe.rgsekai.sekaitune.together.ControlAction.Pause -> {
                    if (player.playWhenReady) {
                        player.playWhenReady = false
                    }
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SeekTo -> {
                    player.seekTo(action.positionMs.coerceAtLeast(0L))
                    player.prepare()
                }

                moe.rgsekai.sekaitune.together.ControlAction.SkipNext -> {
                    if (player.hasNextMediaItem()) {
                        player.seekToNext()
                        player.prepare()
                        player.playWhenReady = true
                    }
                }

                moe.rgsekai.sekaitune.together.ControlAction.SkipPrevious -> {
                    if (player.hasPreviousMediaItem()) {
                        player.seekToPrevious()
                        player.prepare()
                        player.playWhenReady = true
                    }
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SeekToTrack -> {
                    val trackId = action.trackId.trim()
                    if (trackId.isNotBlank()) {
                        val idx =
                            player.mediaItems.indexOfFirst {
                                val metaId = it.metadata?.id
                                it.mediaId == trackId || metaId == trackId
                            }
                        if (idx >= 0 && idx < player.mediaItemCount) {
                            player.seekTo(idx, action.positionMs.coerceAtLeast(0L))
                            player.prepare()
                        }
                    }
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SeekToIndex -> {
                    val idx = action.index.coerceAtLeast(0)
                    if (idx < player.mediaItemCount) {
                        player.seekTo(idx, action.positionMs.coerceAtLeast(0L))
                        player.prepare()
                    }
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SetRepeatMode -> {
                    if (player.repeatMode != action.repeatMode) {
                        player.repeatMode = action.repeatMode
                    }
                }

                is moe.rgsekai.sekaitune.together.ControlAction.SetShuffleEnabled -> {
                    if (player.shuffleModeEnabled != action.shuffleEnabled) {
                        player.shuffleModeEnabled = action.shuffleEnabled
                    }
                }
            }
        }
    }

    private suspend fun applyHostAddTrack(
        track: moe.rgsekai.sekaitune.together.TogetherTrack,
        mode: moe.rgsekai.sekaitune.together.AddTrackMode,
    ) {
        val mediaItem = track.toMediaMetadata().toMediaItem()
        withContext(Dispatchers.Main) {
            when (mode) {
                moe.rgsekai.sekaitune.together.AddTrackMode.PLAY_NEXT -> playNext(listOf(mediaItem))
                moe.rgsekai.sekaitune.together.AddTrackMode.ADD_TO_QUEUE -> addToQueue(listOf(mediaItem))
            }
        }
    }

    private suspend fun buildTogetherRoomState(
        sessionId: String,
        hostId: String,
        code: String? = null,
        joinLink: String? = null,
    ): moe.rgsekai.sekaitune.together.TogetherRoomState =
        withContext(Dispatchers.Main) {
            val tracks =
                player.mediaItems.mapNotNull { it.metadata }
                    .filterNot { it.id.startsWith("webdav:") || it.id.isLocalMediaId() }
                    .map { meta ->
                        moe.rgsekai.sekaitune.together.TogetherTrack(
                            id = meta.id,
                            title = meta.title,
                            artists = meta.artists.map { it.name },
                            durationSec = meta.duration,
                            thumbnailUrl = meta.thumbnailUrl,
                        )
                    }

            val queueHash =
                moe.rgsekai.sekaitune.utils
                    .md5(tracks.joinToString(separator = "|") { it.id })

            moe.rgsekai.sekaitune.together.TogetherRoomState(
                sessionId = sessionId,
                hostId = hostId,
                settings =
                    moe.rgsekai.sekaitune.together
                        .TogetherRoomSettings(),
                participants = emptyList(),
                queue = tracks,
                queueHash = queueHash,
                currentIndex = player.currentMediaItemIndex.coerceAtLeast(0),
                isPlaying = player.playWhenReady && player.playbackState != Player.STATE_ENDED,
                positionMs = player.currentPosition.coerceAtLeast(0L),
                positionUpdatedAtMs = System.currentTimeMillis(),
                repeatMode = player.repeatMode,
                shuffleEnabled = player.shuffleModeEnabled,
                sentAtElapsedRealtimeMs = android.os.SystemClock.elapsedRealtime(),
                code = code,
                joinLink = joinLink,
            )
        }

    private fun markTogetherHostParticipant(
        state: moe.rgsekai.sekaitune.together.TogetherRoomState,
        hostId: String,
    ): moe.rgsekai.sekaitune.together.TogetherRoomState =
        state.copy(
            hostId = hostId,
            participants =
                state.participants.map { participant ->
                    participant.copy(isHost = participant.id == hostId)
                },
        )

    private fun handleTogetherHostTransferred(participantId: String) {
        togetherAuthorityParticipantId = participantId
        if (participantId != togetherHostId) {
            togetherSelfParticipantId = togetherHostId
        }
        scope.launch(SilentHandler) {
            when (val current = togetherSessionState.value) {
                is moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting -> {
                    val roomState = current.roomState?.let { markTogetherHostParticipant(it, participantId) }?.copy(joinLink = current.joinLink)
                    togetherSessionState.value =
                        moe.rgsekai.sekaitune.together.TogetherSessionState.Joined(
                            role =
                                if (participantId == togetherHostId) {
                                    moe.rgsekai.sekaitune.together.TogetherRole.Host
                                } else {
                                    moe.rgsekai.sekaitune.together.TogetherRole.Guest
                                },
                            sessionId = current.sessionId,
                            selfParticipantId = togetherHostId,
                            roomState =
                                roomState
                                    ?: moe.rgsekai.sekaitune.together.TogetherRoomState(
                                        sessionId = current.sessionId,
                                        hostId = participantId,
                                        joinLink = current.joinLink,
                                    ),
                            joinLink = current.joinLink,
                        )
                }

                is moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline -> {
                    val roomState = current.roomState?.let { markTogetherHostParticipant(it, participantId) }?.copy(code = current.code)
                    togetherSessionState.value =
                        moe.rgsekai.sekaitune.together.TogetherSessionState.Joined(
                            role =
                                if (participantId == togetherHostId) {
                                    moe.rgsekai.sekaitune.together.TogetherRole.Host
                                } else {
                                    moe.rgsekai.sekaitune.together.TogetherRole.Guest
                                },
                            sessionId = current.sessionId,
                            selfParticipantId = togetherHostId,
                            roomState =
                                roomState
                                    ?: moe.rgsekai.sekaitune.together.TogetherRoomState(
                                        sessionId = current.sessionId,
                                        hostId = participantId,
                                        code = current.code,
                                    ),
                            code = current.code,
                        )
                }

                is moe.rgsekai.sekaitune.together.TogetherSessionState.Joined -> {
                    val preservedCode = current.code ?: current.roomState.code
                    val preservedLink = current.joinLink ?: current.roomState.joinLink
                    togetherSessionState.value =
                        current.copy(
                            role =
                                if (current.selfParticipantId == participantId) {
                                    moe.rgsekai.sekaitune.together.TogetherRole.Host
                                } else {
                                    moe.rgsekai.sekaitune.together.TogetherRole.Guest
                                },
                            roomState = markTogetherHostParticipant(current.roomState, participantId).copy(
                                code = preservedCode,
                                joinLink = preservedLink,
                            ),
                            code = preservedCode,
                            joinLink = preservedLink,
                        )
                }

                else -> {
                    Unit
                }
            }
        }
    }

    private fun handleTogetherClientHostTransferred(transfer: moe.rgsekai.sekaitune.together.HostTransferred) {
        val participantId = transfer.participantId
        handleTogetherHostTransferred(participantId)
        val client = togetherClient ?: return
        if (participantId != togetherSelfParticipantId) return
        startTogetherAuthorityBroadcast(transfer.sessionId, participantId, client)
    }

    private fun startTogetherAuthorityBroadcast(
        sessionId: String,
        participantId: String,
        client: moe.rgsekai.sekaitune.together.TogetherClient,
    ) {
        togetherBroadcastJob?.cancel()
        togetherBroadcastJob =
            ioScope.launch(SilentHandler) {
                while (togetherClient === client && togetherAuthorityParticipantId == participantId) {
                    val state = buildTogetherRoomState(sessionId = sessionId, hostId = participantId)
                    client.sendRoomState(state)
                    kotlinx.coroutines.delay(TogetherPlaybackSync.BroadcastIntervalMs)
                }
            }
    }

    private suspend fun applyRemoteRoomState(
        state: moe.rgsekai.sekaitune.together.TogetherRoomState,
        force: Boolean = false,
    ) {
        val pid = togetherSelfParticipantId ?: return
        val now = android.os.SystemClock.elapsedRealtime()

        val pending = togetherPendingGuestControl
        if (force) {
            togetherPendingGuestControl = null
        } else if (pending != null) {
            val currentTrackId = state.queue.getOrNull(state.currentIndex.coerceAtLeast(0))?.id
            val mismatch =
                (pending.desiredIsPlaying != null && state.isPlaying != pending.desiredIsPlaying) ||
                    (pending.desiredIndex != null && state.currentIndex != pending.desiredIndex) ||
                    (pending.desiredTrackId != null && currentTrackId != pending.desiredTrackId)
            if (now >= pending.expiresAtElapsedMs) {
                if ((pending.desiredIndex != null || pending.desiredTrackId != null) &&
                    now - pending.requestedAtElapsedMs >= 1200L &&
                    mismatch
                ) {
                    showTogetherNotice(getString(R.string.together_song_change_failed), key = "GUEST_SEEK_TIMEOUT")
                }
                togetherPendingGuestControl = null
            } else {
                if (mismatch) return
                togetherPendingGuestControl = null
            }
        }

        val sentAt = state.sentAtElapsedRealtimeMs
        if (TogetherPlaybackSync.isStaleRoomState(
                sentAtElapsedRealtimeMs = sentAt,
                lastAppliedSentAtElapsedRealtimeMs = togetherLastAppliedRoomStateSentAtElapsedMs,
                force = force,
            )
        ) {
            return
        }

        val targetPos =
            TogetherPlaybackSync.targetPositionMs(
                state = state,
                isOnlineSession = togetherIsOnlineSession,
                clockSnapshot = if (togetherIsOnlineSession) null else togetherClock?.snapshot(),
                nowElapsedRealtimeMs = now,
            )

        withContext(Dispatchers.Main) {
            togetherApplyingRemote = true
            togetherSuppressEchoUntilElapsedMs =
                TogetherPlaybackSync.echoSuppressionUntil(
                    android.os.SystemClock.elapsedRealtime(),
                )
            try {
                val desiredItems = state.queue.map { it.toMediaMetadata().toMediaItem() }
                val desiredIds = state.queue.map { it.id }
                val desiredHash = state.queueHash
                val localIds = player.mediaItems.mapNotNull { it.metadata?.id ?: it.mediaId }.filter { it.isNotBlank() }
                val localHash =
                    if (localIds.isEmpty()) {
                        ""
                    } else {
                        moe.rgsekai.sekaitune.utils
                            .md5(localIds.joinToString(separator = "|"))
                    }
                val needsRebuild =
                    TogetherPlaybackSync.needsQueueRebuild(
                        desiredHash = desiredHash,
                        desiredIds = desiredIds,
                        localHash = localHash,
                        localIds = localIds,
                    )

                val targetIndex =
                    if (desiredItems.isNotEmpty()) {
                        state.currentIndex.coerceIn(0, desiredItems.lastIndex)
                    } else if (player.mediaItemCount > 0) {
                        state.currentIndex.coerceIn(0, player.mediaItemCount - 1)
                    } else {
                        0
                    }
                togetherLastRemoteAppliedIndex = targetIndex
                togetherLastRemoteAppliedPlayWhenReady = state.isPlaying
                togetherLastRemoteAppliedRepeatMode = state.repeatMode
                togetherLastRemoteAppliedShuffleEnabled = state.shuffleEnabled
                togetherLastAppliedRoomStateSentAtElapsedMs = sentAt

                if (desiredItems.isNotEmpty() && needsRebuild) {
                    togetherLastAppliedQueueHash = desiredHash.ifBlank { localHash }
                    suppressAutoPlayback = false
                    currentQueue =
                        moe.rgsekai.sekaitune.playback.queues.ListQueue(
                            title = getString(R.string.music_player),
                            items = desiredItems,
                            startIndex = targetIndex,
                            position = targetPos,
                        )
                    queueTitle = null
                    player.setMediaItems(desiredItems, targetIndex, targetPos)
                    player.prepare()
                    player.repeatMode = state.repeatMode
                    player.shuffleModeEnabled = state.shuffleEnabled
                    player.playWhenReady = state.isPlaying
                } else {
                    val indexChanged = player.mediaItemCount > 0 && targetIndex != player.currentMediaItemIndex

                    val isNearEndPendingHostTransition =
                        indexChanged &&
                            player.currentMediaItemIndex == targetIndex + 1 &&
                            state.isPlaying &&
                            targetIndex in desiredItems.indices &&
                            run {
                                val durationMs = (state.queue.getOrNull(targetIndex)?.durationSec ?: -1) * 1000L
                                durationMs > 0L && targetPos >= (durationMs - 4000L)
                            }

                    if (indexChanged && !isNearEndPendingHostTransition) {
                        if (player.repeatMode != state.repeatMode) player.repeatMode = state.repeatMode
                        if (player.shuffleModeEnabled != state.shuffleEnabled) player.shuffleModeEnabled = state.shuffleEnabled
                        player.seekTo(targetIndex, targetPos)
                        player.prepare()
                        player.playWhenReady = state.isPlaying
                    } else if (!isNearEndPendingHostTransition) {
                        val playbackStateChanged = player.playWhenReady != state.isPlaying
                        if (player.repeatMode != state.repeatMode) player.repeatMode = state.repeatMode
                        if (player.shuffleModeEnabled != state.shuffleEnabled) player.shuffleModeEnabled = state.shuffleEnabled
                        if (playbackStateChanged) player.playWhenReady = state.isPlaying
                        val shouldSeekForDrift =
                            TogetherPlaybackSync.shouldSeekForDrift(
                                currentPositionMs = player.currentPosition,
                                targetPositionMs = targetPos,
                                isPlaying = state.isPlaying,
                                isOnlineSession = togetherIsOnlineSession,
                            )
                        if (shouldSeekForDrift || (playbackStateChanged && !state.isPlaying)) {
                            player.seekTo(targetPos)
                            player.prepare()
                        }
                    }
                }

                val currentJoined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
                val currentHostingOnline = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline
                val currentHostingLan = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting
                val resolvedCode = state.code ?: currentJoined?.code ?: currentHostingOnline?.code
                val resolvedLink = state.joinLink ?: currentJoined?.joinLink ?: currentHostingLan?.joinLink
                val isHost = currentJoined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Host ||
                    currentHostingOnline != null ||
                    currentHostingLan != null ||
                    pid == state.hostId
                togetherSessionState.value =
                    if (currentHostingOnline != null && isHost) {
                        currentHostingOnline.copy(
                            roomState = state.copy(code = resolvedCode, joinLink = resolvedLink),
                            code = resolvedCode ?: currentHostingOnline.code,
                            settings = state.settings,
                        )
                    } else if (currentHostingLan != null && isHost) {
                        currentHostingLan.copy(
                            roomState = state.copy(code = resolvedCode, joinLink = resolvedLink),
                            joinLink = resolvedLink ?: currentHostingLan.joinLink,
                            settings = state.settings,
                        )
                    } else {
                        moe.rgsekai.sekaitune.together.TogetherSessionState.Joined(
                            role = if (isHost) moe.rgsekai.sekaitune.together.TogetherRole.Host else (currentJoined?.role ?: moe.rgsekai.sekaitune.together.TogetherRole.Guest),
                            sessionId = state.sessionId,
                            selfParticipantId = pid,
                            roomState = state.copy(code = resolvedCode, joinLink = resolvedLink),
                            code = resolvedCode,
                            joinLink = resolvedLink,
                        )
                    }
            } finally {
                togetherApplyingRemote = false
            }
        }
    }

    private fun startTogetherHeartbeat(
        sessionId: String,
        client: moe.rgsekai.sekaitune.together.TogetherClient,
    ) {
        togetherHeartbeatJob?.cancel()
        togetherHeartbeatJob =
            ioScope.launch(SilentHandler) {
                var pingId = 0L
                while (togetherClient === client) {
                    val now = android.os.SystemClock.elapsedRealtime()
                    client.sendHeartbeat(sessionId = sessionId, pingId = pingId++, clientElapsedRealtimeMs = now)
                    kotlinx.coroutines.delay(2000)
                }
            }
    }

    private suspend fun stopTogetherInternal() {
        cancelTogetherHostInactivityTimeout()
        togetherHostInactivityEndSession = null

        togetherBroadcastJob?.cancel()
        togetherBroadcastJob = null

        togetherOnlineConnectJob?.cancel()
        togetherOnlineConnectJob = null

        togetherClientEventsJob?.cancel()
        togetherClientEventsJob = null

        togetherHeartbeatJob?.cancel()
        togetherHeartbeatJob = null

        togetherClock = null
        togetherSelfParticipantId = null
        togetherAuthorityParticipantId = null
        togetherParticipantNames.clear()
        togetherLastAppliedQueueHash = null
        togetherIsOnlineSession = false
        togetherApplyingRemote = false
        togetherSuppressEchoUntilElapsedMs = 0L
        togetherLastAppliedRoomStateSentAtElapsedMs = 0L
        togetherLastRemoteAppliedPlayWhenReady = null
        togetherLastRemoteAppliedIndex = -1
        togetherLastSentControlAtElapsedMs = 0L
        togetherLastSentControlAction = null
        togetherPendingGuestControl = null

        try {
            togetherClient?.disconnect()
        } catch (_: Exception) {
        }
        togetherClient = null

        try {
            togetherOnlineGuest?.leave()
        } catch (_: Exception) {
        }
        togetherOnlineGuest = null

        try {
            togetherOnlineHost?.close()
        } catch (_: Exception) {
        }
        togetherOnlineHost = null

        try {
            togetherServer?.stop()
        } catch (_: Exception) {
        }
        togetherServer = null
    }

    private fun moe.rgsekai.sekaitune.together.TogetherTrack.toMediaMetadata(): moe.rgsekai.sekaitune.models.MediaMetadata =
        moe.rgsekai.sekaitune.models.MediaMetadata(
            id = id,
            title = title,
            artists =
                artists.map { name ->
                    moe.rgsekai.sekaitune.models.MediaMetadata
                        .Artist(id = null, name = name)
                },
            duration = durationSec,
            thumbnailUrl = thumbnailUrl,
            album = null,
            setVideoId = null,
            explicit = false,
            liked = false,
            likedDate = null,
            inLibrary = null,
        )

    private fun getLocalIpv4Address(): String? =
        runCatching {
            java.net.NetworkInterface
                .getNetworkInterfaces()
                .toList()
                .asSequence()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList().asSequence() }
                .filterIsInstance<java.net.Inet4Address>()
                .map { it.hostAddress }
                .firstOrNull { it.isNotBlank() && it != "127.0.0.1" }
        }.getOrNull()

    private fun toggleLibrary() {
        database.query {
            currentSong.value?.let {
                update(it.song.toggleLibrary())
            }
        }
    }

    fun toggleLike() {
        val mediaMetadata = currentMediaMetadata.value ?: return
        if (mediaMetadata.isRadio) {
            val stationUuid = mediaMetadata.radioStationUuid ?: return
            val currentItem = if (::player.isInitialized) player.currentMediaItem else null
            val extras = currentItem?.mediaMetadata?.extras
            ioScope.launch {
                try {
                    if (currentRadioLiked.value) {
                        database.radioStationDao.unfavorite(stationUuid)
                    } else {
                        val entity = moe.rgsekai.sekaitune.db.entities.RadioStationEntity(
                            stationUuid = stationUuid,
                            name = mediaMetadata.title,
                            url = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_URL")
                                ?: currentItem?.localConfiguration?.uri?.toString().orEmpty(),
                            urlResolved = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_URL_RESOLVED"),
                            favicon = mediaMetadata.thumbnailUrl,
                            country = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_COUNTRY"),
                            tags = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_TAGS"),
                            codec = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_CODEC"),
                            bitrate = extras?.getInt("moe.rgsekai.sekaitune.extra.RADIO_BITRATE") ?: 0,
                            hls = extras?.getBoolean("moe.rgsekai.sekaitune.extra.RADIO_HLS") ?: false,
                        )
                        database.radioStationDao.favorite(entity)
                    }
                    withContext(Dispatchers.Main) {
                        updateNotification()
                        widgetUpdater.update()
                    }
                } catch (error: CancellationException) {
                    throw error
                } catch (error: Exception) {
                    reportException(error)
                }
            }
            return
        }
        ioScope.launch {
            try {
                val song =
                    toggleLikeMutex.withLock {
                        database.withTransaction {
                            val currentSongEntity =
                                getSongById(mediaMetadata.id)
                                    ?: run {
                                        insert(mediaMetadata) {
                                            it.copy(isLocal = mediaMetadata.id.isLocalMediaId() || mediaMetadata.id.startsWith("webdav:"))
                                        }
                                        getSongById(mediaMetadata.id)
                                    }
                                    ?: return@withTransaction null
                            currentSongEntity.song.toggleLike().also(::update)
                        }
                    } ?: return@launch

                withContext(Dispatchers.Main) {
                    updateNotification()
                    widgetUpdater.update()
                }

                syncUtils.likeSong(song)

                // Check if auto-download on like is enabled and the song is now liked
                if (!song.isLocal && dataStore.get(AutoDownloadOnLikeKey, false) && song.liked) {
                    // Trigger download for the liked song
                    val downloadRequest =
                        androidx.media3.exoplayer.offline.DownloadRequest
                            .Builder(song.id, song.id.toUri())
                            .setCustomCacheKey(song.id)
                            .setData(song.title.toByteArray())
                            .build()
                    androidx.media3.exoplayer.offline.DownloadService.sendAddDownload(
                        this@MusicService,
                        ExoDownloadService::class.java,
                        downloadRequest,
                        false,
                    )
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Exception) {
                reportException(error)
            }
        }
    }

    fun toggleStartRadio() {
        startRadioSeamlessly()
    }

    private fun decodeBandLevelsMb(raw: String?): List<Int> {
        if (raw.isNullOrBlank()) return emptyList()
        return runCatching { EqualizerJson.json.decodeFromString<List<Int>>(raw) }.getOrNull() ?: emptyList()
    }

    private fun encodeBandLevelsMb(levelsMb: List<Int>): String =
        runCatching {
            EqualizerJson.json.encodeToString(levelsMb)
        }.getOrNull().orEmpty()

    private fun readEqSettingsFromPrefs(prefs: Preferences): EqSettings {
        val levels = decodeBandLevelsMb(prefs[EqualizerBandLevelsMbKey])
        return EqSettings(
            enabled = prefs[EqualizerEnabledKey] ?: false,
            bandLevelsMb = levels,
            outputGainEnabled = prefs[EqualizerOutputGainEnabledKey] ?: false,
            outputGainMb = prefs[EqualizerOutputGainMbKey] ?: 0,
            bassBoostEnabled = prefs[EqualizerBassBoostEnabledKey] ?: false,
            bassBoostStrength = (prefs[EqualizerBassBoostStrengthKey] ?: 0).coerceIn(0, 1000),
            virtualizerEnabled = prefs[EqualizerVirtualizerEnabledKey] ?: false,
            virtualizerStrength = (prefs[EqualizerVirtualizerStrengthKey] ?: 0).coerceIn(0, 1000),
        )
    }

    fun applyEqFlatPreset() {
        ioScope.launch {
            val caps = eqCapabilities.value
            val bandCount =
                caps?.bandCount ?: equalizer?.let { readAudioEffectValue("equalizer band count") { it.numberOfBands.toInt() } } ?: 0
            val encoded = encodeBandLevelsMb(List(bandCount.coerceAtLeast(0)) { 0 })
            dataStore.edit { prefs ->
                prefs[EqualizerEnabledKey] = true
                prefs[EqualizerBandLevelsMbKey] = encoded
                prefs[EqualizerSelectedProfileIdKey] = "flat"
            }
        }
    }

    fun applySystemEqPreset(presetIndex: Int) {
        scope.launch {
            ensureAudioEffects(localPlayer.audioSessionId)
            val eq = equalizer ?: return@launch
            val maxPreset = readAudioEffectValue("equalizer preset count") { eq.numberOfPresets.toInt() } ?: 0
            if (presetIndex !in 0 until maxPreset) return@launch

            runCatching { eq.usePreset(presetIndex.toShort()) }.getOrNull() ?: return@launch

            val bandCount = readAudioEffectValue("equalizer band count") { eq.numberOfBands.toInt() } ?: 0
            val levels =
                (0 until bandCount).map { band ->
                    readAudioEffectValue("equalizer band level for band $band") {
                        eq.getBandLevel(band.toShort()).toInt()
                    } ?: 0
                }

            val encoded = encodeBandLevelsMb(levels)
            if (encoded.isBlank()) return@launch

            ioScope.launch {
                dataStore.edit { prefs ->
                    prefs[EqualizerEnabledKey] = true
                    prefs[EqualizerBandLevelsMbKey] = encoded
                    prefs[EqualizerSelectedProfileIdKey] = "system:$presetIndex"
                }
            }
        }
    }

    private fun resampleLevelsByIndex(
        levelsMb: List<Int>,
        targetCount: Int,
    ): List<Int> {
        if (targetCount <= 0) return emptyList()
        if (levelsMb.isEmpty()) return List(targetCount) { 0 }
        if (levelsMb.size == targetCount) return levelsMb
        if (targetCount == 1) return listOf(levelsMb.sum() / levelsMb.size)

        val lastIndex = levelsMb.lastIndex.toFloat().coerceAtLeast(1f)
        return List(targetCount) { i ->
            val pos = i.toFloat() * lastIndex / (targetCount - 1).toFloat()
            val lo =
                kotlin.math
                    .floor(pos)
                    .toInt()
                    .coerceIn(0, levelsMb.lastIndex)
            val hi =
                kotlin.math
                    .ceil(pos)
                    .toInt()
                    .coerceIn(0, levelsMb.lastIndex)
            val t = (pos - lo.toFloat()).coerceIn(0f, 1f)
            val a = levelsMb[lo]
            val b = levelsMb[hi]
            (a + ((b - a) * t)).toInt()
        }
    }

    private inline fun <T> readAudioEffectValue(
        operation: String,
        block: () -> T,
    ): T? =
        runCatching(block)
            .onFailure { error ->
                Timber.tag("MusicService").w(error, "Audio effect query failed: %s", operation)
            }.getOrNull()

    private fun updateEqCapabilitiesFromEffect(eq: Equalizer) {
        val bandCount = readAudioEffectValue("equalizer band count") { eq.numberOfBands.toInt().coerceAtLeast(0) } ?: 0
        val range = readAudioEffectValue("equalizer band range") { eq.bandLevelRange }
        val minMb = range?.getOrNull(0)?.toInt() ?: -1500
        val maxMb = range?.getOrNull(1)?.toInt() ?: 1500
        val center =
            (0 until bandCount).map { band ->
                (
                    readAudioEffectValue("equalizer center frequency for band $band") {
                        eq.getCenterFreq(band.toShort())
                    } ?: 0
                ) / 1000
            }
        val presetCount = readAudioEffectValue("equalizer preset count") { eq.numberOfPresets.toInt().coerceAtLeast(0) } ?: 0
        val presets =
            (0 until presetCount).map { idx ->
                readAudioEffectValue("equalizer preset name for preset $idx") {
                    eq.getPresetName(idx.toShort()).toString()
                } ?: "Preset ${idx + 1}"
            }
        eqCapabilities.value =
            EqCapabilities(
                bandCount = bandCount,
                minBandLevelMb = minMb,
                maxBandLevelMb = maxMb,
                centerFreqHz = center,
                systemPresets = presets,
            )
    }

    private fun releaseAudioEffectInstances() {
        audioEffectsSessionId = null
        try {
            equalizer?.release()
        } catch (_: Exception) {
        }
        try {
            bassBoost?.release()
        } catch (_: Exception) {
        }
        try {
            virtualizer?.release()
        } catch (_: Exception) {
        }
        try {
            loudnessEnhancer?.release()
        } catch (_: Exception) {
        }
        equalizer = null
        bassBoost = null
        virtualizer = null
        loudnessEnhancer = null
        eqCapabilities.value = null
    }

    private fun releaseAudioEffects() {
        audioEffectsInitializationJob?.cancel()
        audioEffectsInitializationJob = null
        releaseAudioEffectInstances()
    }

    private fun ensureAudioEffects(sessionId: Int) {
        if (sessionId <= 0) return
        if (audioEffectsSessionId == sessionId && equalizer != null) return

        audioEffectsInitializationJob?.cancel()
        audioEffectsInitializationJob = null
        if (initializeAudioEffects(sessionId)) return

        audioEffectsInitializationJob =
            scope.launch {
                repeat(AUDIO_EFFECT_INITIALIZATION_MAX_ATTEMPTS - 1) {
                    delay(AUDIO_EFFECT_INITIALIZATION_RETRY_DELAY_MS)
                    if (localPlayer.audioSessionId != sessionId || !shouldKeepAudioEffectSessionOpen()) {
                        return@launch
                    }
                    if (initializeAudioEffects(sessionId)) return@launch
                }
            }
    }

    private fun initializeAudioEffects(sessionId: Int): Boolean {
        releaseAudioEffectInstances()
        audioEffectsSessionId = sessionId

        equalizer = createAudioEffect("Equalizer", sessionId) { Equalizer(0, sessionId) }
        bassBoost = createAudioEffect("BassBoost", sessionId) { BassBoost(0, sessionId) }
        virtualizer = createAudioEffect("Virtualizer", sessionId) { Virtualizer(0, sessionId) }
        loudnessEnhancer = createAudioEffect("LoudnessEnhancer", sessionId) { LoudnessEnhancer(sessionId) }

        equalizer?.let(::updateEqCapabilitiesFromEffect)
        applyEqSettingsToEffects(desiredEqSettings.value)
        return equalizer != null
    }

    private inline fun <T> createAudioEffect(
        name: String,
        sessionId: Int,
        factory: () -> T,
    ): T? =
        runCatching(factory)
            .onFailure { error ->
                Timber.tag(TAG).w(error, "%s initialization failed for audio session %d", name, sessionId)
            }.getOrNull()

    private fun applyEqSettingsToEffects(settings: EqSettings) {
        val eq = equalizer ?: return
        val caps = eqCapabilities.value
        val bandCount = caps?.bandCount ?: readAudioEffectValue("equalizer band count") { eq.numberOfBands.toInt() } ?: 0
        val minMb =
            caps?.minBandLevelMb ?: readAudioEffectValue("equalizer minimum band level") { eq.bandLevelRange.getOrNull(0)?.toInt() }
                ?: -1500
        val maxMb =
            caps?.maxBandLevelMb ?: readAudioEffectValue("equalizer maximum band level") { eq.bandLevelRange.getOrNull(1)?.toInt() } ?: 1500

        val levels = resampleLevelsByIndex(settings.bandLevelsMb, bandCount)
        runCatching { eq.enabled = settings.enabled }

        for (band in 0 until bandCount) {
            val levelMb = levels.getOrNull(band)?.coerceIn(minMb, maxMb) ?: 0
            runCatching { eq.setBandLevel(band.toShort(), levelMb.toShort()) }
        }

        bassBoost?.let { bb ->
            runCatching { bb.enabled = settings.bassBoostEnabled }
            runCatching { bb.setStrength(settings.bassBoostStrength.toShort()) }
        }

        virtualizer?.let { v ->
            runCatching { v.enabled = settings.virtualizerEnabled }
            runCatching { v.setStrength(settings.virtualizerStrength.toShort()) }
        }

        loudnessEnhancer?.let { le ->
            val gainMb = if (settings.outputGainEnabled) settings.outputGainMb.coerceIn(-1500, 1500) else 0
            runCatching { le.setTargetGain(gainMb) }
            runCatching { le.enabled = settings.outputGainEnabled }
        }
    }

    private fun shouldKeepAudioEffectSessionOpen(): Boolean {
        val playbackState = localPlayer.playbackState
        return playbackState == Player.STATE_BUFFERING || playbackState == Player.STATE_READY
    }

    private fun reconcileAudioEffectSession() {
        if (isQualityUpgradeSwapInProgress) return
        if (!shouldKeepAudioEffectSessionOpen()) {
            closeAudioEffectSession()
            return
        }

        val sessionId = localPlayer.audioSessionId
        if (sessionId > 0) {
            rebindAudioEffectSession(sessionId)
        }
    }

    private fun openAudioEffectSession() {
        if (isAudioEffectSessionOpened) return
        val sessionId = localPlayer.audioSessionId
        if (sessionId <= 0) return
        isAudioEffectSessionOpened = true
        openedAudioSessionId = sessionId
        ensureAudioEffects(sessionId)
        sendOpenAudioEffectSessionBroadcast(sessionId)
    }

    private fun closeAudioEffectSession() {
        if (!isAudioEffectSessionOpened) return
        isAudioEffectSessionOpened = false
        val sessionId = openedAudioSessionId ?: localPlayer.audioSessionId
        openedAudioSessionId = null
        if (sessionId <= 0) return
        sendCloseAudioEffectSessionBroadcast(sessionId)
    }

    private fun rebindAudioEffectSession(newSessionId: Int) {
        if (newSessionId <= 0 || !shouldKeepAudioEffectSessionOpen()) return
        val oldSessionId = openedAudioSessionId
        if (!isAudioEffectSessionOpened) {
            openAudioEffectSession()
            return
        }
        if (oldSessionId == newSessionId) {
            ensureAudioEffects(newSessionId)
            return
        }

        if (oldSessionId != null && oldSessionId > 0) {
            sendCloseAudioEffectSessionBroadcast(oldSessionId)
            releaseAudioEffects()
        }
        openedAudioSessionId = newSessionId
        ensureAudioEffects(newSessionId)
        sendOpenAudioEffectSessionBroadcast(newSessionId)
    }

    private fun sendOpenAudioEffectSessionBroadcast(sessionId: Int) {
        sendBroadcast(
            Intent(AudioEffect.ACTION_OPEN_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
                putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
            },
        )
    }

    private fun sendCloseAudioEffectSessionBroadcast(sessionId: Int) {
        sendBroadcast(
            Intent(AudioEffect.ACTION_CLOSE_AUDIO_EFFECT_CONTROL_SESSION).apply {
                putExtra(AudioEffect.EXTRA_AUDIO_SESSION, sessionId)
                putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
            },
        )
    }

    private fun startStatsProgressTicker() {
        if (statsProgressJob != null) return
        statsProgressJob = scope.launch(Dispatchers.Main) {
            while (isActive) {
                if (player.isPlaying) {
                    val meta = player.currentMetadata ?: currentMediaMetadata.value
                    if (meta != null) {
                        val durationMs = try {
                            player.duration.takeIf { it > 0 } ?: (meta.duration.toLong() * 1000L)
                        } catch (_: Exception) {
                            meta.duration.toLong() * 1000L
                        }
                        ListeningRecorder.onSample(meta.toStatsSong(), durationMs)
                    }
                }
                delay(5_000L)
            }
        }
    }

    private fun historyThresholdMs(): Long =
        (runCatching { dataStore[HistoryDuration] }.getOrNull() ?: HISTORY_DURATION_DEFAULT)
            .coerceIn(HISTORY_DURATION_MIN, HISTORY_DURATION_MAX)
            .toLong() * 1000L

    private fun currentHistoryPlayedMs(nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()): Long {
        val runningPlayMs =
            currentHistoryStartedAtElapsedMs
                ?.let { (nowElapsedMs - it).coerceAtLeast(0L) }
                ?: 0L
        return currentHistoryAccumulatedPlayMs + runningPlayMs
    }

    private fun flushCurrentHistoryPlayedTime(nowElapsedMs: Long = android.os.SystemClock.elapsedRealtime()) {
        currentHistoryAccumulatedPlayMs = currentHistoryPlayedMs(nowElapsedMs)
        currentHistoryStartedAtElapsedMs = null
    }

    private fun updatePendingHistoryFinalization(
        mediaId: String,
        sessionToken: Long,
        result: ImmediateHistoryResult,
    ) {
        val pendingSessions = pendingHistoryFinalizations[mediaId] ?: return
        val index = pendingSessions.indexOfFirst { it.sessionToken == sessionToken }
        if (index == -1) return

        val existing = pendingSessions[index]
        pendingSessions[index] =
            existing.copy(
                eventId = result.eventId ?: existing.eventId,
                remoteRegistered = existing.remoteRegistered || result.remoteRegistered,
            )
    }

    private fun enqueueCurrentHistorySessionForFinalization() {
        val mediaId = currentHistoryMediaId ?: return
        if (currentHistorySessionQueued) return

        pendingHistoryFinalizations
            .getOrPut(mediaId) { mutableListOf() }
            .add(
                PendingHistoryFinalization(
                    sessionToken = currentHistorySessionToken,
                    eventId = currentHistoryEventId,
                    remoteRegistered = currentHistoryRemoteRegistered,
                ),
            )
        currentHistorySessionQueued = true
    }

    private fun popPendingHistoryFinalization(mediaId: String): PendingHistoryFinalization? {
        val pendingSessions = pendingHistoryFinalizations[mediaId] ?: return null
        val pending = pendingSessions.firstOrNull() ?: return null
        pendingSessions.removeAt(0)
        if (pendingSessions.isEmpty()) {
            pendingHistoryFinalizations.remove(mediaId)
        }
        return pending
    }

    private fun beginHistorySession(
        mediaId: String?,
        forceNew: Boolean = false,
    ) {
        val normalizedMediaId = mediaId?.trim()?.takeIf { it.isNotEmpty() }
        if (!forceNew && currentHistoryMediaId == normalizedMediaId && currentHistorySessionToken != 0L) {
            updateHistoryTrackingPlaybackState()
            return
        }

        historyThresholdJob?.cancel()
        historyThresholdJob = null
        flushCurrentHistoryPlayedTime()
        enqueueCurrentHistorySessionForFinalization()

        currentHistorySessionToken = ++nextHistorySessionToken
        currentHistoryMediaId = normalizedMediaId
        currentHistoryAccumulatedPlayMs = 0L
        currentHistoryStartedAtElapsedMs = null
        currentHistoryEventId = null
        currentHistoryRemoteRegistered = false
        currentHistoryImmediateAttempted = false
        currentHistorySessionQueued = false

        updateHistoryTrackingPlaybackState()
    }

    private fun updateHistoryTrackingPlaybackState() {
        val mediaId = currentHistoryMediaId
        if (mediaId == null || currentHistorySessionQueued) {
            historyThresholdJob?.cancel()
            historyThresholdJob = null
            currentHistoryStartedAtElapsedMs = null
            return
        }

        if (player.isPlaying) {
            if (currentHistoryStartedAtElapsedMs == null) {
                currentHistoryStartedAtElapsedMs = android.os.SystemClock.elapsedRealtime()
            }
        } else {
            flushCurrentHistoryPlayedTime()
        }

        syncHistoryThresholdJob()
    }

    private fun syncHistoryThresholdJob() {
        historyThresholdJob?.cancel()
        historyThresholdJob = null

        val mediaId = currentHistoryMediaId ?: return
        if (currentHistorySessionQueued) return
        if (dataStore.get(PauseListenHistoryKey, false)) return
        if (currentHistoryEventId != null && currentHistoryRemoteRegistered) return

        val thresholdMs = historyThresholdMs()
        val playedMs = currentHistoryPlayedMs()
        if (playedMs >= thresholdMs) {
            if (!currentHistoryImmediateAttempted) {
                maybeRecordCurrentPlaybackHistory()
            }
            return
        }
        if (!player.isPlaying) return

        historyThresholdJob =
            scope.launch {
                delay((thresholdMs - playedMs).coerceAtLeast(0L))
                maybeRecordCurrentPlaybackHistory()
            }
    }

    private fun maybeRecordCurrentPlaybackHistory() {
        val mediaId = currentHistoryMediaId ?: return
        if (currentHistorySessionQueued) return
        if (dataStore.get(PauseListenHistoryKey, false)) return

        val thresholdMs = historyThresholdMs()
        val playedMs = currentHistoryPlayedMs()
        if (playedMs < thresholdMs) {
            syncHistoryThresholdJob()
            return
        }

        val sessionToken = currentHistorySessionToken
        if (historyRecordingJobs.containsKey(sessionToken)) return
        currentHistoryImmediateAttempted = true

        val eventIdSnapshot = currentHistoryEventId
        val remoteRegisteredSnapshot = currentHistoryRemoteRegistered
        val mediaMetadataSnapshot = player.currentMetadata?.takeIf { it.id == mediaId }

        val deferred =
            scope.async {
                withContext(Dispatchers.IO) {
                    val resolvedEventId =
                        eventIdSnapshot
                            ?: insertPlaybackHistoryEvent(
                                mediaId = mediaId,
                                playTimeMs = playedMs,
                                mediaMetadata = mediaMetadataSnapshot,
                            )
                    val remoteRegistered = remoteRegisteredSnapshot || registerRemotePlaybackHistory(mediaId, mediaMetadataSnapshot)
                    ImmediateHistoryResult(
                        eventId = resolvedEventId,
                        remoteRegistered = remoteRegistered,
                    )
                }
            }

        historyRecordingJobs[sessionToken] = deferred
        scope.launch {
            val result =
                runCatching { deferred.await() }
                    .onFailure(::reportException)
                    .getOrNull()

            historyRecordingJobs.remove(sessionToken)

            if (result != null) {
                if (currentHistorySessionToken == sessionToken &&
                    !currentHistorySessionQueued &&
                    currentHistoryMediaId == mediaId
                ) {
                    currentHistoryEventId = result.eventId ?: currentHistoryEventId
                    currentHistoryRemoteRegistered = currentHistoryRemoteRegistered || result.remoteRegistered
                } else {
                    updatePendingHistoryFinalization(mediaId, sessionToken, result)
                }
            }

            syncHistoryThresholdJob()
        }
    }

    private suspend fun insertPlaybackHistoryEvent(
        mediaId: String,
        playTimeMs: Long,
        mediaMetadata: moe.rgsekai.sekaitune.models.MediaMetadata?,
    ): Long? =
        try {
            database.withTransaction {
                val existing = song(mediaId).first()
                if (existing == null && mediaMetadata != null) {
                    var thumb = mediaMetadata.thumbnailUrl
                    if (thumb.isNullOrBlank() && mediaId.startsWith("webdav:")) {
                        val path = mediaId.removePrefix("webdav:")
                        thumb = database.webDavSongDao.getByPath(path)?.artUrl
                    }
                    val metaToInsert = if (thumb != mediaMetadata.thumbnailUrl) {
                        mediaMetadata.copy(thumbnailUrl = thumb)
                    } else {
                        mediaMetadata
                    }
                    insert(metaToInsert) {
                        it.copy(isLocal = mediaMetadata.id.isLocalMediaId() || mediaMetadata.id.startsWith("webdav:"))
                    }
                } else if (existing != null && existing.song.thumbnailUrl.isNullOrBlank() && mediaId.startsWith("webdav:")) {
                    val path = mediaId.removePrefix("webdav:")
                    val artUrl = database.webDavSongDao.getByPath(path)?.artUrl ?: mediaMetadata?.thumbnailUrl
                    if (!artUrl.isNullOrBlank()) {
                        update(existing.song.copy(thumbnailUrl = artUrl))
                    }
                }

                insert(
                    Event(
                        songId = mediaId,
                        timestamp = LocalDateTime.now(),
                        playTime = playTimeMs,
                    ),
                ).takeIf { it > 0L }
            }
        } catch (_: SQLException) {
            null
        } catch (throwable: Throwable) {
            reportException(throwable)
            null
        }

    private suspend fun registerRemotePlaybackHistory(
        mediaId: String,
        mediaMetadata: moe.rgsekai.sekaitune.models.MediaMetadata? = null,
    ): Boolean {
        if (database
                .song(mediaId)
                .first()
                ?.song
                ?.isLocal == true
        ) {
            return false
        }

        val targetId = getMatchedCatalogId(mediaId)
            ?: mediaMetadata?.takeIf { it.id == mediaId }?.matchedCatalogId
            ?: (if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper() && ::player.isInitialized) {
                player.currentMetadata?.takeIf { it.id == mediaId }?.matchedCatalogId
            } else {
                withContext(Dispatchers.Main) {
                    runCatching { player.currentMetadata?.takeIf { it.id == mediaId }?.matchedCatalogId }.getOrNull()
                }
            })
            ?: database.song(mediaId).firstOrNull()?.song?.matchedCatalogId
            ?: mediaId
        if (targetId.startsWith("addon:") || targetId.isLocalMediaId() || targetId.startsWith("webdav:")) {
            return false
        }

        suspend fun registerTracking(playbackTrackingUrl: String): Boolean =
            YouTube
                .registerPlayback(
                    playlistId = null,
                    playbackTracking = playbackTrackingUrl,
                ).onFailure { throwable ->
                    if (throwable is CancellationException) {
                        throw throwable
                    }
                    Timber.tag("MusicService").w(
                        throwable,
                        "Failed to register remote playback history for %s",
                        targetId,
                    )
                }.onSuccess {
                    YouTube.notifyHistorySynced()
                }.isSuccess

        remotePlaybackTrackingUrlCache[targetId]?.let { cachedPlaybackTrackingUrl ->
            if (registerTracking(cachedPlaybackTrackingUrl)) {
                return true
            }
            remotePlaybackTrackingUrlCache.remove(targetId, cachedPlaybackTrackingUrl)
        }

        val remotePlaybackTracking =
            retryWithoutPlaybackLoginContext {
                YTPlayerUtils.playerResponseForMetadata(targetId)
            }.onFailure { throwable ->
                if (throwable is CancellationException) {
                    throw throwable
                }
                when (throwable) {
                    is YTPlayerUtils.InvalidPlaybackLoginContextException -> {
                        promptLoginRecovery(mediaId, throwable.targetUrl)
                    }

                    is YTPlayerUtils.LoginRequiredForPlaybackException -> {
                        Timber.tag("MusicService").w(
                            throwable,
                            "Playback confirmation is required before refreshing remote playback tracking for %s",
                            mediaId,
                        )
                    }

                    else -> {
                        Timber.tag("MusicService").w(
                            throwable,
                            "Failed to refresh remote playback tracking for %s",
                            mediaId,
                        )
                    }
                }
            }.getOrNull()
                ?.playbackTracking

        val refreshedPlaybackTrackingUrl = remotePlaybackTracking?.remotePlaybackTrackingUrl()
        if (refreshedPlaybackTrackingUrl != null) {
            remotePlaybackTrackingUrlCache[mediaId] = refreshedPlaybackTrackingUrl
            return registerTracking(refreshedPlaybackTrackingUrl)
        }

        return false
    }

    private fun isEligibleForQualityUpgrade(): Boolean {
        if (audioQuality != moe.rgsekai.sekaitune.constants.AudioQuality.MAX) return false
        if (!audioQualityManager.isMaxAllowed()) return false
        val currentMediaId = player.currentMediaItem?.mediaId?.trim().orEmpty()
        if (currentMediaId.isBlank() || currentMediaId.isLocalMediaId() ||
            currentMediaId.startsWith("content://") || currentMediaId.startsWith("file://")
        ) {
            return false
        }
        if (currentSong.value?.song?.isLocal == true) return false
        return true
    }

    private fun updateFormatInDatabase(
        mediaId: String,
        seamlessItem: MediaItem,
        bitrateBps: Int?,
        sampleRateHz: Int?,
    ) {
        val uriStr = seamlessItem.localConfiguration?.uri?.toString()
        val formatEntity = FormatEntity(
            id = mediaId,
            itag = 0,
            mimeType = "audio/flac",
            codecs = "flac",
            bitrate = bitrateBps ?: 1411000,
            sampleRate = sampleRateHz ?: 44100,
            contentLength = contentLengthCache[mediaId] ?: 0L,
            loudnessDb = null,
            perceptualLoudnessDb = null,
            playbackUrl = uriStr,
        )
        database.query {
            upsert(formatEntity)
        }
    }

    private suspend fun swapToUpgradedStream(
        mediaId: String,
        upgradedItem: MediaItem,
        customHeaders: Map<String, String>?,
        targetPositionMs: Long,
        bitrateBps: Int? = null,
        sampleRateHz: Int? = null,
    ): Boolean = withContext(Dispatchers.Main) {
        val currentIdx = player.currentMediaItemIndex
        val currentItem = player.currentMediaItem ?: return@withContext false
        if (currentItem.mediaId.trim() != mediaId.trim()) return@withContext false

        val livePos = player.currentPosition.coerceAtLeast(0L)
        val swapPos = if (livePos > 0L) livePos else targetPositionMs.coerceAtLeast(0L)
        Timber.tag("MusicService").i("[QualityUpgrade] Performing seamless direct swap for %s at position %d ms (target=%d ms)", mediaId, swapPos, targetPositionMs)
        if (customHeaders != null) {
            customStreamHeaders[mediaId] = customHeaders
            upgradedItem.localConfiguration?.customCacheKey?.let { customStreamHeaders[it] = customHeaders }
        }

        val seamlessItem = upgradedItem.buildUpon()
            .setMediaMetadata(currentItem.mediaMetadata)
            .setTag(currentItem.localConfiguration?.tag ?: player.currentMetadata)
            .build()

        isQualityUpgradeSwapInProgress = true
        val playWhenReady = player.playWhenReady
        try {
            player.replaceMediaItem(currentIdx, seamlessItem)
            player.seekTo(currentIdx, swapPos)
            player.prepare()
            player.playWhenReady = playWhenReady
            safeLastPlaybackPositionMs = swapPos
            safeLastPlaybackPositionElapsedRealtime = SystemClock.elapsedRealtime()
            updateFormatInDatabase(mediaId, seamlessItem, bitrateBps, sampleRateHz)
            Timber.tag("MusicService").i("[QualityUpgrade] Seamless direct swap completed for %s at %d ms", mediaId, swapPos)
            return@withContext true
        } catch (e: Exception) {
            Timber.tag("MusicService").e(e, "[QualityUpgrade] Seamless direct swap error for %s", mediaId)
            return@withContext false
        } finally {
            android.os.Handler(mainLooper).postDelayed({
                isQualityUpgradeSwapInProgress = false
            }, 500L)
        }
    }

    private fun revertToYouTubeStream(mediaId: String, positionMs: Long) {
        val currentIdx = player.currentMediaItemIndex
        val currentItem = player.currentMediaItem ?: return
        if (currentItem.mediaId.trim() != mediaId.trim()) return

        Timber.tag("MusicService").w("[QualityUpgrade] Reverting stream for %s to baseline YouTube at position %d ms", mediaId, positionMs)
        customStreamHeaders.remove(mediaId)
        ResolveAudioStreamUseCase.clearWinningSource(mediaId)

        runCatching {
            playerCache.keys.filter { it.contains(mediaId) && it.startsWith("upgraded:") }.forEach { key ->
                playerCache.removeResource(key)
                customStreamHeaders.remove(key)
            }
        }

        val fallbackYt = ResolveAudioStreamUseCase.getFallbackYouTubeStream(mediaId)
        if (fallbackYt != null) {
            val fallbackFormat = fallbackYt.format
            val (label, isLossless) = CandidateQualityRank.computeFinalQualityLabel(
                mimeType = fallbackFormat.mimeType,
                bitrateBps = fallbackFormat.bitrate,
                sampleRateHz = fallbackFormat.audioSampleRate,
            )
            audioQualityManager.setFinal(
                mediaId = mediaId,
                label = label,
                isLossless = isLossless,
                isHiRes = false,
                details = "",
                sourceName = "YouTube",
                format = fallbackFormat.mimeType?.substringAfter("audio/")?.uppercase() ?: "Opus",
                bitDepth = "16-bit",
                sampleRate = fallbackFormat.audioSampleRate?.let { String.format(java.util.Locale.US, "%.1f kHz", it / 1000.0) } ?: "48.0 kHz",
                bitrate = fallbackFormat.bitrate?.let { "${it / 1000} kbps" } ?: "149 kbps",
                pipelineStatus = AudioPipelineStatus.SETTLED_NO_MATCH,
            )
            val resolvedCodecs = fallbackFormat.mimeType
                ?.substringAfter("codecs=", "")
                ?.removeSurrounding("\"")
                ?.substringBefore("\"")
                .orEmpty()
            val formatEntity = FormatEntity(
                id = mediaId,
                itag = fallbackFormat.itag ?: 251,
                mimeType = fallbackFormat.mimeType?.split(";")?.get(0) ?: "audio/webm",
                codecs = resolvedCodecs,
                bitrate = fallbackFormat.bitrate ?: 160000,
                sampleRate = fallbackFormat.audioSampleRate ?: 48000,
                contentLength = fallbackFormat.contentLength ?: 0L,
                loudnessDb = null,
                perceptualLoudnessDb = null,
                playbackUrl = fallbackYt.url,
            )
            database.query {
                upsert(formatEntity)
            }
        } else {
            audioQualityManager.setFinal(
                mediaId = mediaId,
                label = "High",
                isLossless = false,
                isHiRes = false,
                details = "",
                sourceName = "YouTube",
                format = "Opus",
                bitDepth = "16-bit",
                sampleRate = "48.0 kHz",
                bitrate = "149 kbps",
                pipelineStatus = AudioPipelineStatus.SETTLED_NO_MATCH,
            )
        }

        val revertedItem = currentItem.buildUpon()
            .setUri(mediaId)
            .setCustomCacheKey(mediaId)
            .build()

        isQualityUpgradeSwapInProgress = true
        val playWhenReady = player.playWhenReady
        try {
            player.replaceMediaItem(currentIdx, revertedItem)
            player.seekTo(currentIdx, positionMs.coerceAtLeast(0L))
            player.prepare()
            player.playWhenReady = playWhenReady
        } catch (e: Exception) {
            Timber.tag("MusicService").e(e, "[QualityUpgrade] Failed to revert stream for %s", mediaId)
        } finally {
            android.os.Handler(mainLooper).postDelayed({
                isQualityUpgradeSwapInProgress = false
            }, 1000L)
        }
    }

    private fun checkAndTriggerQualityUpgrade() {
        val item = player.currentMediaItem ?: return
        val mediaId = item.mediaId.trim()
        if (mediaId.isBlank() || mediaId.isLocalMediaId() ||
            mediaId.startsWith("content://") || mediaId.startsWith("file://") || mediaId.startsWith("addon:")
        ) {
            return
        }
        if (audioQuality != moe.rgsekai.sekaitune.constants.AudioQuality.MAX || !audioQualityManager.isMaxAllowed() || isLowDataModeActive()) {
            return
        }
        if (isQualityUpgradeSwapInProgress || qualityUpgradeManager.isActiveUpgraded(mediaId) || qualityUpgradeManager.isUpgradeRunning(mediaId)) {
            return
        }
        val durationMs = player.duration.takeIf { it > 0 }
            ?: (item.metadata ?: player.currentMetadata)?.duration?.toLong()?.times(1000L)
            ?: 0L
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        if (durationMs > 0 && (durationMs - currentPos) <= moe.rgsekai.sekaitune.playback.stream.QualityUpgradeManager.MIN_REMAINING_DURATION_FOR_SWAP_MS) {
            return
        }
        val meta = item.metadata ?: player.currentMetadata
        val title = meta?.title?.toString()
        val artists = meta?.artists?.map { it.name } ?: emptyList()

        qualityUpgradeManager.onTrackStarted(
            mediaId = mediaId,
            currentPositionMs = currentPos,
            durationMs = durationMs,
            targetTitle = title,
            targetArtists = artists,
        )
    }

    private fun updateNextStreamPreload() {
        if (!::nextStreamPreloader.isInitialized) return
        if (player.currentMediaItem?.isRadio == true) return
        val currentMediaId = player.currentMediaItem?.mediaId?.trim().orEmpty()
        if (currentMediaId.isNotEmpty() && qualityUpgradeManager.isUpgradeRunning(currentMediaId)) {
            Timber.tag("MusicService").d("[Preload] Deferring queue preload: now-playing track %s is resolving upgrade", currentMediaId)
            return
        }
        val currentIndex = player.currentMediaItemIndex
        val upcomingTargets = mutableListOf<moe.rgsekai.sekaitune.playback.preload.PreloadTarget>()
        val maxUpcoming = 1
        for (i in 1..maxUpcoming) {
            val idx = currentIndex + i
            if (idx in 0 until player.mediaItemCount) {
                val item = player.getMediaItemAt(idx)
                val vid = item.mediaId.trim()
                if (vid.isNotEmpty() && vid != currentMediaId && upcomingTargets.none { it.mediaId == vid }) {
                    val meta = item.metadata ?: queueMediaMetadataCache[vid]
                    meta?.let { queueMediaMetadataCache[vid] = it }
                    val title = meta?.title?.toString()
                    val artists = meta?.artists?.map { it.name } ?: emptyList()
                    val durationSec = meta?.duration
                    upcomingTargets.add(
                        moe.rgsekai.sekaitune.playback.preload.PreloadTarget(
                            mediaId = vid,
                            title = title,
                            artists = artists,
                            durationSec = durationSec,
                        )
                    )
                }
            }
        }
        if (upcomingTargets.isNotEmpty()) {
            val isNetworkMetered = isLowDataModeActive()
            val quality = if (isNetworkMetered) moe.rgsekai.sekaitune.constants.AudioQuality.LOW else audioQuality
            nextStreamPreloader.preloadTargets(
                targets = upcomingTargets,
                audioQuality = quality,
                preferredStreamClient = preferredStreamClient,
                networkMetered = isNetworkMetered,
            )
        }
    }


    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        if (isQualityUpgradeSwapInProgress) {
            Timber.tag("MusicService").d("[QualityUpgrade] onMediaItemTransition suppressed during seamless swap (mediaId=%s, reason=%d)", mediaItem?.mediaId, reason)
            super.onMediaItemTransition(mediaItem, reason)
            return
        }
        if (reason == Player.MEDIA_ITEM_TRANSITION_REASON_AUTO || reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK || reason == Player.MEDIA_ITEM_TRANSITION_REASON_PLAYLIST_CHANGED) {
            if (!isFirstSongStart) {
                suppressFadeInForNextTrack = true
            }
            cancelResumeFadeIn(resetToCurrentTarget = true)
        }
        lastTransitionTimeMs = android.os.SystemClock.elapsedRealtime()
        lastTransitionMediaId = mediaItem?.mediaId
        Timber.tag("PlaybackTiming").i("[PlaybackTiming] onMediaItemTransition for %s (reason=%d) at elapsedRealtime=%d", lastTransitionMediaId, reason, lastTransitionTimeMs)
        super.onMediaItemTransition(mediaItem, reason)
        smartTrimmerCheckTrigger.value = android.os.SystemClock.elapsedRealtime()
        updateNotification()

        val isRadioItem = mediaItem?.isRadio == true
        val currentMeta = mediaItem?.metadata ?: player.currentMetadata
        if (currentMeta != null) {
            queueMediaMetadataCache[currentMeta.id] = currentMeta
        }
        val songDurationMs = try { player.duration.takeIf { it > 0 } ?: (currentMeta?.duration?.toLong()?.times(1000) ?: 0L) } catch (e: Exception) { 0L }
        if (isRadioItem) {
            scrobbleTracker.onSongStop()
            if (!isRestoringPersistentState && !isResolvingRestoredRadio && mediaItem != null) {
                val restoredId = pendingRestoredRadioStation?.let { "$RadioMediaIdPrefix${it.stationUuid}" }
                if (mediaItem.mediaId != restoredId) {
                    pendingRestoredRadioStation = null
                }
                val extras = mediaItem.mediaMetadata.extras
                val stationUuid = mediaItem.mediaId.removePrefix(RadioMediaIdPrefix)
                val streamUrl = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_URL")
                    ?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
                    ?: mediaItem.localConfiguration?.uri?.toString()
                        ?.takeIf { it.startsWith("http://", true) || it.startsWith("https://", true) }
                if (streamUrl != null) {
                    val station = moe.rgsekai.sekaitune.radio.PersistedRadioStation(
                        stationUuid = stationUuid,
                        name = currentMeta?.title ?: mediaItem.mediaMetadata.title?.toString() ?: "Internet Radio",
                        url = streamUrl,
                        favicon = currentMeta?.thumbnailUrl ?: mediaItem.mediaMetadata.artworkUri?.toString(),
                        country = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_COUNTRY"),
                        tags = extras?.getString("moe.rgsekai.sekaitune.extra.RADIO_TAGS"),
                        hls = extras?.getBoolean("moe.rgsekai.sekaitune.extra.RADIO_HLS") ?: false,
                    )
                    ioScope.launch { persistenceManager.saveLastRadioStation(station) }
                }
            }
        } else {
            scrobbleTracker.onSongStart(currentMeta, songDurationMs)
            val durationSec = if (songDurationMs > 0) (songDurationMs / 1000).toInt() else (currentMeta?.duration ?: 0)
            val currentlyPlaying = player.isPlaying
            lastGitHubNowPlayingMeta = currentMeta
            lastGitHubNowPlayingDurationSec = durationSec
            ioScope.launch {
                gitHubNowPlayingClient.updatePlayback(
                    metadata = currentMeta,
                    durationSec = durationSec,
                    isPlaying = currentlyPlaying,
                )
            }
            if (!isRestoringPersistentState && mediaItem != null) {
                pendingRestoredRadioStation = null
                ioScope.launch { persistenceManager.clearLastRadioStation() }
            }
        }

        if (!isRadioItem) {
            beginHistorySession(mediaItem?.mediaId, forceNew = true)
        }

        // Pre-load lyrics for upcoming songs in queue
        val currentIndex = player.currentMediaItemIndex
        // Convert media items to MediaMetadata for lyrics pre-loading
        val queue = player.mediaItems.mapNotNull { it.metadata }
        if (!isRadioItem && queue.isNotEmpty()) {
            lyricsPreloadManager?.onSongChanged(currentIndex, queue)
        }
        if (!isRadioItem && (!isEligibleForQualityUpgrade() || qualityUpgradeManager.isActiveUpgraded(mediaItem?.mediaId?.trim().orEmpty()))) {
            updateNextStreamPreload()
        }

        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (!isRadioItem &&
            joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest &&
            reason == Player.MEDIA_ITEM_TRANSITION_REASON_SEEK
        ) {
            val now = android.os.SystemClock.elapsedRealtime()
            val index = player.currentMediaItemIndex.coerceAtLeast(0)
            val isEcho =
                isTogetherApplyingRemote() ||
                    (now < togetherSuppressEchoUntilElapsedMs && togetherLastRemoteAppliedIndex == index)
            if (!isEcho) {
                if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                    showTogetherNotice(
                        getString(R.string.together_guest_playback_blocked),
                        key = "GUEST_SEEK_BLOCKED",
                    )
                    scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState, force = true) }
                    return
                }
                val trackId = (mediaItem?.metadata ?: player.currentMetadata)?.id?.trim().orEmpty()
                requestTogetherControl(
                    if (trackId.isBlank()) {
                        moe.rgsekai.sekaitune.together.ControlAction.SeekToIndex(
                            index = index,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                        )
                    } else {
                        moe.rgsekai.sekaitune.together.ControlAction.SeekToTrack(
                            trackId = trackId,
                            positionMs = player.currentPosition.coerceAtLeast(0L),
                        )
                    },
                )
            }
        }

        val timelineEmpty = player.currentTimeline.isEmpty || player.mediaItemCount == 0 || player.currentMediaItem == null
        val activeMeta = if (timelineEmpty) null else (mediaItem?.metadata ?: player.currentMetadata)
        currentMediaMetadata.value = activeMeta
        if (activeMeta != null) {
            sessionDeduplicator.record(activeMeta)
        }

        widgetUpdater.update()

        if (!timelineEmpty) {
            resolveArtworkIfMissing(mediaItem ?: player.currentMediaItem)
        }

        if (!timelineEmpty &&
            dataStore.get(AutoLoadMoreKey, true) &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.repeatMode == REPEAT_MODE_OFF
        ) {
            // No redundant seeding update check.
        }

        // Auto-load more from queue if available
        if (!isRadioItem &&
            !suppressAutoPlayback &&
            !timelineEmpty &&
            dataStore.get(AutoLoadMoreKey, true) &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.mediaItemCount - player.currentMediaItemIndex <= 5 &&
            currentQueue.hasNextPage() &&
            player.repeatMode == REPEAT_MODE_OFF
        ) {
            scope.launch(SilentHandler) {
                val mediaItems =
                    currentQueue
                        .nextPage()
                        .filterExplicit(
                            dataStore.get(HideExplicitKey, false),
                        ).filterVideo(dataStore.get(HideVideoKey, false))
                        .filterAiGenerated(dataStore.get(FilterAiSongsKey, false))
                if (player.playbackState != STATE_IDLE) {
                    player.addMediaItems(mediaItems.drop(1))
                }
            }
        }

        if (!isRadioItem &&
            !suppressAutoPlayback &&
            !timelineEmpty &&
            dataStore.get(AutoLoadMoreKey, true) &&
            reason != Player.MEDIA_ITEM_TRANSITION_REASON_REPEAT &&
            player.repeatMode == REPEAT_MODE_OFF &&
            player.mediaItemCount - player.currentMediaItemIndex <= 3 &&
            !currentQueue.hasNextPage()
        ) {
            onInfiniteQueueEnabled()
        }

        if (!isRadioItem) {
            scope.launch {
                val shouldSave = withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }
                if (shouldSave) {
                    saveQueueToDisk()
                }
            }
        }
        if (!isRadioItem && !isCrossfading) {
            scheduleCrossfade()
        }

        val mediaId = mediaItem?.mediaId?.trim().orEmpty()
        if (mediaId.isNotBlank() && !mediaId.isLocalMediaId() && !mediaId.startsWith("content://") && !mediaId.startsWith("file://")) {
            val meta = mediaItem?.metadata ?: player.currentMetadata
            val title = meta?.title?.toString()
            val artists = meta?.artists?.map { it.name } ?: emptyList()
            val durationMs = meta?.duration?.toLong()?.times(1000L) ?: player.duration.takeIf { it > 0 } ?: 0L
            if (mediaId.startsWith("webdav:")) {
                handleWebDavTrackAutoPlay(
                    mediaId = mediaId,
                    title = title.orEmpty(),
                    artist = artists.firstOrNull().orEmpty(),
                    durationSec = (durationMs / 1000L).toInt().takeIf { it > 0 },
                )
            } else if (!mediaId.startsWith("addon:")) {
                // Starts immediately on fastest YouTube baseline stream; background audition and mid-song swap will trigger via checkAndTriggerQualityUpgrade()
            } else {
                handleAddonTrackPlayback(
                    mediaId = mediaId,
                    title = title.orEmpty(),
                    artists = artists,
                    durationSec = (durationMs / 1000L).toInt().takeIf { it > 0 },
                )
            }
        }
    }

    private var webDavAutoPlayJob: Job? = null

    private fun handleWebDavTrackAutoPlay(
        mediaId: String,
        title: String,
        artist: String,
        durationSec: Int?,
    ) {
        val autoPlayEnabled = dataStore.get(AutoLoadMoreKey, true)
        val tracksRemaining = player.mediaItemCount - player.currentMediaItemIndex
        timber.log.Timber.tag("MusicService").i("handleWebDavTrackAutoPlay entry: mediaId=%s, autoPlay=%b, repeatMode=%d, remaining=%d", mediaId, autoPlayEnabled, player.repeatMode, tracksRemaining)
        if (!autoPlayEnabled || player.repeatMode != REPEAT_MODE_OFF) return
        if (tracksRemaining > 2) return

        if (currentQueue.hasNextPage()) return
        if (infiniteQueueJob?.isActive == true || webDavAutoPlayJob?.isActive == true) return

        webDavAutoPlayJob?.cancel()
        webDavAutoPlayJob = scope.launch(Dispatchers.IO) {
            database.webDavSongDao.clearFailedMatches()
            val path = mediaId.removePrefix("webdav:")
            val tolerance = if (::sourceRegistry.isInitialized) sourceRegistry.toleranceSecondsFlow.value else 3
            val seedVideoId = moe.rgsekai.sekaitune.playback.sources.webdav.WebDavAutoPlaySeedFinder.findSeedVideoId(
                webdavPath = path,
                title = title,
                artist = artist,
                durationSec = durationSec,
                toleranceSec = tolerance,
                database = database,
            )

            timber.log.Timber.tag("MusicService").i("handleWebDavTrackAutoPlay: seedVideoId for %s resolved as %s", mediaId, seedVideoId)

            if (!seedVideoId.isNullOrBlank()) {
                withContext(Dispatchers.Main) {
                    val currentId = player.currentMediaItem?.mediaId?.trim()
                    val stillAutoPlay = dataStore.get(AutoLoadMoreKey, true)
                    if (stillAutoPlay && currentId == mediaId && player.repeatMode == REPEAT_MODE_OFF) {
                        onInfiniteQueueEnabled(seedVideoIdOverride = seedVideoId)
                    }
                }
            }
        }
    }

    private var addonCatalogMatchJob: Job? = null

    private fun handleAddonTrackPlayback(
        mediaId: String,
        title: String,
        artists: List<String>,
        durationSec: Int?,
    ) {
        addonCatalogMatchJob?.cancel()
        addonCatalogMatchJob = scope.launch(Dispatchers.IO) {
            val existingMatch = getMatchedCatalogId(mediaId)
                ?: database.song(mediaId).firstOrNull()?.song?.matchedCatalogId

            val matchedVideoId = if (!existingMatch.isNullOrBlank()) {
                existingMatch
            } else {
                when (val result = addonCatalogMatcher.findCatalogMatch(title, artists, durationSec)) {
                    is moe.rgsekai.sekaitune.playback.CatalogMatchResult.Success -> result.catalogId
                    is moe.rgsekai.sekaitune.playback.CatalogMatchResult.NoMatch -> null
                }
            }

            if (matchedVideoId != null) {
                setMatchedCatalogId(mediaId, matchedVideoId)
                database.song(mediaId).firstOrNull()?.let { dbSong ->
                    database.update(dbSong.song.copy(matchedCatalogId = matchedVideoId))
                }
                withContext(Dispatchers.Main) {
                    if (player.currentMediaItem?.mediaId?.trim() == mediaId) {
                        currentMediaMetadata.value = currentMediaMetadata.value?.copy(matchedCatalogId = matchedVideoId)

                        val autoPlayEnabled = dataStore.get(AutoLoadMoreKey, true)
                        if (autoPlayEnabled && player.repeatMode == REPEAT_MODE_OFF) {
                            onInfiniteQueueEnabled(seedVideoIdOverride = matchedVideoId)
                        }
                    }
                }
            }
        }
    }

    private fun isCurrentPlaybackItemLocal(currentMediaMetadata: MediaMetadata): Boolean =
        currentSong.value?.song?.isLocal == true ||
            currentMediaMetadata.id.trim().isLocalMediaId() ||
            currentMediaMetadata.id.trim().startsWith("webdav:") ||
            player.currentMediaItem
                ?.localConfiguration
                ?.uri
                ?.shouldBypassPlayerCache() == true

    override fun onPlaybackStateChanged(
        @Player.State playbackState: Int,
    ) {
        if (playbackState == Player.STATE_READY) {
            val curId = player.currentMediaItem?.mediaId
            if (curId != null && curId.startsWith("webdav:")) {
                val durationMs = player.duration
                if (durationMs > 0 && durationMs != C.TIME_UNSET) {
                    val path = curId.removePrefix("webdav:")
                    scope.launch(Dispatchers.IO) {
                        database.webDavSongDao.updateDurationIfNull(path, durationMs)
                    }
                }
            }
            ColdStartTimer.addStage("Player State: READY")
            if (lastTransitionTimeMs > 0L) {
                val elapsedMs = android.os.SystemClock.elapsedRealtime() - lastTransitionTimeMs
                val currentId = player.currentMediaItem?.mediaId
                Timber.tag("PlaybackTiming").i(
                    "[PlaybackTiming] End-to-end transition-to-ready for %s: %d ms (matchCurrent=%b)",
                    currentId,
                    elapsedMs,
                    currentId == lastTransitionMediaId,
                )
            }
        }
        super.onPlaybackStateChanged(playbackState)

        updateHistoryTrackingPlaybackState()
        if (playbackState == Player.STATE_ENDED) {
            val curId = player.currentMediaItem?.mediaId
            val pos = player.currentPosition.coerceAtLeast(0L)
            val expectedDurationMs = (player.currentMediaItem?.metadata ?: player.currentMetadata)?.duration?.toLong()?.times(1000L)
                ?: currentSong.value?.song?.duration?.toLong()?.times(1000L)
                ?: safeTrackDurationMs
            val isUpgradedOrAddon = curId != null && (
                qualityUpgradeManager.isActiveUpgraded(curId) ||
                ResolveAudioStreamUseCase.getWinningSource(curId) != null ||
                AudioQualityManager.getSourceRecord(curId)?.sourceName?.let { it != "YouTube" && it.isNotBlank() } == true ||
                customStreamHeaders.containsKey(curId)
            )
            if (isUpgradedOrAddon && expectedDurationMs > 0 && pos < expectedDurationMs - 10_000L && curId != null) {
                Timber.tag("MusicService").w("Addon stream ended prematurely at pos %d ms (expected %d ms) for %s; reverting to YouTube fastest client", pos, expectedDurationMs, curId)
                if (qualityUpgradeManager.onPlaybackFailedOrStalled(curId, pos, "Premature STATE_ENDED at pos $pos / expected $expectedDurationMs")) {
                    return
                }
            }
        }
        if (!isQualityUpgradeSwapInProgress && (playbackState == Player.STATE_ENDED || playbackState == Player.STATE_IDLE)) {
            enqueueCurrentHistorySessionForFinalization()
            if (!isCrossfading || playbackState == Player.STATE_IDLE) {
                cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            }
            if (playbackState == Player.STATE_ENDED &&
                !suppressAutoPlayback &&
                dataStore.get(AutoLoadMoreKey, true) &&
                player.repeatMode == REPEAT_MODE_OFF &&
                player.currentMediaItem != null
            ) {
                onInfiniteQueueEnabled()
            }
        } else if (playbackState == Player.STATE_READY) {
            scheduleCrossfade()
        }

        widgetUpdater.update()
        widgetUpdater.updateProgressTracking()
        updatePreAttachedOverlay()

        scope.launch {
            val shouldSave = withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }
            if (shouldSave) {
                saveQueueToDisk()
            }
        }
    }

    override fun onPlayWhenReadyChanged(
        playWhenReady: Boolean,
        reason: Int,
    ) {
        super.onPlayWhenReadyChanged(playWhenReady, reason)
        if (playWhenReady &&
            !isResolvingRestoredRadio &&
            pendingRestoredRadioStation != null &&
            ::player.isInitialized &&
            player.currentMediaItem?.isRadio == true
        ) {
            val station = pendingRestoredRadioStation ?: return
            pendingRestoredRadioStation = null
            isResolvingRestoredRadio = true
            scope.launch {
                val resolvedUrl = withContext(Dispatchers.IO) {
                    radioBrowserApi.resolveStationUrl(station.stationUuid)
                        .getOrNull()
                        ?.takeIf { it.isNotBlank() }
                        ?: station.url
                }
                try {
                    if (::player.isInitialized && !resolvedUrl.equals(station.url, ignoreCase = false)) {
                        val freshItem = station.toDomain().toMediaItem(resolvedUrl)
                        player.setMediaItem(freshItem)
                        player.prepare()
                        player.playWhenReady = true
                    }
                } finally {
                    isResolvingRestoredRadio = false
                }
            }
            return
        }
        val isEndOfOutgoingItemPause =
            !playWhenReady &&
                isCrossfading &&
                !crossfadeHandoffInProgress &&
                reason == Player.PLAY_WHEN_READY_CHANGE_REASON_END_OF_MEDIA_ITEM &&
                localPlayer.pauseAtEndOfMediaItems
        if (!playWhenReady) {
            if (!isEndOfOutgoingItemPause) {
                isUserPaused = true
            }
            suppressFadeInForNextTrack = false
            cancelResumeFadeIn(resetToCurrentTarget = false)
            if (::player.isInitialized && !isCrossfading && !crossfadeHandoffInProgress) {
                player.volume = 0f
            }
        } else {
            // When resuming, if a fade-in should occur, pre-mute before audio buffers reach AudioTrack
            if (::player.isInitialized && !isCrossfading && !crossfadeHandoffInProgress && !isQualityUpgradeSwapInProgress) {
                val shouldFadeIn = (isFirstSongStart || (isUserPaused && !suppressFadeInForNextTrack))
                if (shouldFadeIn) {
                    player.volume = 0f
                    isResumeFadeInActive = true
                }
            }
        }
        secondaryCrossfadePlayer?.let { secondaryPlayer ->
            if (isCrossfading && !crossfadeHandoffInProgress) {
                if (!isEndOfOutgoingItemPause) {
                    crossfadePlaybackRequested = playWhenReady
                }
                secondaryPlayer.playWhenReady = crossfadePlaybackRequested
                if (crossfadePlaybackRequested) {
                    secondaryPlayer.play()
                } else if (!isEndOfOutgoingItemPause) {
                    secondaryPlayer.pause()
                }
            }
        }
        if (playWhenReady && !isCrossfading) {
            scheduleCrossfade()
        } else if (!playWhenReady && !isCrossfading) {
            crossfadeTriggerJob?.cancel()
            crossfadeTriggerJob = null
            localPlayer.pauseAtEndOfMediaItems = false
            releaseSecondaryCrossfadePlayer()
        }
        updatePreAttachedOverlay()
    }

    override fun onTracksChanged(tracks: Tracks) {
        super.onTracksChanged(tracks)
        replayGainTags.update(tracks)
        primaryClockSink?.applyVolume()
        secondaryClockSink?.applyVolume()
    }

    override fun onPlaybackParametersChanged(playbackParameters: androidx.media3.common.PlaybackParameters) {
        super.onPlaybackParametersChanged(playbackParameters)
        secondaryCrossfadePlayer?.playbackParameters = playbackParameters
        publishPresence()
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        val wasActive = safeIsPlaybackActive
        super.onIsPlayingChanged(isPlaying)
        safeIsPlaybackActive = isPlaying
        safeLastPlaybackPositionMs = try { player.currentPosition.coerceAtLeast(0L) } catch (e: Exception) { 0L }
        safeLastPlaybackPositionElapsedRealtime = SystemClock.elapsedRealtime()
        secondaryCrossfadePlayer?.let { secondaryPlayer ->
            if (isCrossfading && !crossfadeHandoffInProgress) {
                if (isPlaying) {
                    secondaryPlayer.play()
                } else if (!crossfadePlaybackRequested) {
                    secondaryPlayer.pause()
                }
            }
        }
        if (isPlaying) {
            val trial = activeIpv4Trial
            if (trial != null && player.currentMediaItem?.mediaId == trial.first) {
                moe.rgsekai.sekaitune.innertube.YouTubeAddressFamily.endTrial(trial.second, played = true)
                activeIpv4Trial = null
            }
            val shouldFadeIn = (isFirstSongStart || (isUserPaused && !suppressFadeInForNextTrack)) &&
                !isCrossfading &&
                !crossfadeHandoffInProgress &&
                !isQualityUpgradeSwapInProgress

            Timber.tag("FadeInDebug").i(
                "[FadeIn] onIsPlayingChanged: isPlaying=true, shouldFadeIn=%b (isFirst=%b, isUserPaused=%b, suppressNext=%b, isCrossfading=%b)",
                shouldFadeIn, isFirstSongStart, isUserPaused, suppressFadeInForNextTrack, isCrossfading
            )

            isUserPaused = false
            suppressFadeInForNextTrack = false
            if (isFirstSongStart) {
                isFirstSongStart = false
            }

            if (shouldFadeIn) {
                startResumeFadeIn()
            }
        } else {
            Timber.tag("FadeInDebug").i("[FadeIn] onIsPlayingChanged: isPlaying=false, playWhenReady=%b", player.playWhenReady)
            if (!player.playWhenReady && !(isCrossfading && crossfadePlaybackRequested)) {
                isUserPaused = true
                cancelResumeFadeIn(resetToCurrentTarget = false)
            }
        }
        if (isPlaying && !isCrossfading) {
            scheduleCrossfade()
            checkAndTriggerQualityUpgrade()
        }
        updateAudiblePlaybackRecovery()

        val activeMeta = player.currentMetadata
        val activeDurationMs = try { player.duration.takeIf { it > 0 } ?: (activeMeta?.duration?.toLong()?.times(1000) ?: 0L) } catch (e: Exception) { 0L }
        scrobbleTracker.onIsPlayingChanged(isPlaying, activeMeta, activeDurationMs)
        val activeDurationSec = if (activeDurationMs > 0) (activeDurationMs / 1000).toInt() else (activeMeta?.duration ?: 0)
        if (activeMeta != null) {
            lastGitHubNowPlayingMeta = activeMeta
            lastGitHubNowPlayingDurationSec = activeDurationSec
            ioScope.launch {
                gitHubNowPlayingClient.updatePlayback(
                    metadata = activeMeta,
                    durationSec = activeDurationSec,
                    isPlaying = isPlaying,
                )
            }
        }

        widgetUpdater.update()
        widgetUpdater.updateProgressTracking()
        updatePreAttachedOverlay()
    }

    override fun onEvents(
        player: Player,
        events: Player.Events,
    ) {
        if (events.containsAny(
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
            )
        ) {
            publishPresence()
        }
        val currentMediaId = player.currentMediaItem?.mediaId
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            safePlaybackMediaId = currentMediaId
            safeTrackDurationMs = try { player.duration.takeIf { it > 0 } ?: 0L } catch (e: Exception) { 0L }
            safeLastPlaybackPositionMs = 0L
            safeLastPlaybackPositionElapsedRealtime = SystemClock.elapsedRealtime()
        }
        if (events.contains(Player.EVENT_IS_PLAYING_CHANGED)) {
            safeIsPlaybackActive = player.isPlaying
            safeLastPlaybackPositionMs = try { player.currentPosition.coerceAtLeast(0L) } catch (e: Exception) { 0L }
            safeLastPlaybackPositionElapsedRealtime = SystemClock.elapsedRealtime()
        }
        if (events.contains(Player.EVENT_TIMELINE_CHANGED) || events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED)) {
            val dur = try { player.duration.takeIf { it > 0 } ?: 0L } catch (e: Exception) { 0L }
            if (dur > 0L) safeTrackDurationMs = dur
        }
        if (currentMediaId == null && currentHistoryMediaId != null) {
            beginHistorySession(null, forceNew = true)
        } else if (currentHistoryMediaId == null && currentMediaId != null) {
            beginHistorySession(currentMediaId)
        }
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            playbackStreamRecoveryTracker.onMediaItemChanged(currentMediaId)
        }
        if (
            (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) && player.playbackState == Player.STATE_READY) ||
            (events.contains(Player.EVENT_IS_PLAYING_CHANGED) && player.isPlaying)
        ) {
            playbackStreamRecoveryTracker.onPlaybackRecovered(currentMediaId)
            currentMediaId
                ?.let(playbackUrlCache::get)
                ?.url
                ?.let(YTPlayerUtils::markStreamUrlSuccessful)
            ensureAudiblePlaybackVolume("player_event")
            if (player.isPlaying && !isCrossfading) {
                checkAndTriggerQualityUpgrade()
            }
            if (!isEligibleForQualityUpgrade() || qualityUpgradeManager.isActiveUpgraded(currentMediaId.orEmpty())) {
                updateNextStreamPreload()
            }
        }
        if (events.contains(Player.EVENT_TIMELINE_CHANGED)) {
            val count = player.mediaItemCount
            for (i in 0 until count) {
                val it = player.getMediaItemAt(i)
                val m = it.metadata
                if (m != null) {
                    queueMediaMetadataCache[it.mediaId.trim()] = m
                }
            }
            if (!isQualityUpgradeSwapInProgress && player.currentMediaItem == null) {
                qualityUpgradeManager.cancelUpgrade("Timeline cleared")
            }
            if (!isEligibleForQualityUpgrade() || !qualityUpgradeManager.isUpgradeRunning(player.currentMediaItem?.mediaId?.trim().orEmpty())) {
                updateNextStreamPreload()
            }
        }
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
            )
        ) {
            updateAudiblePlaybackRecovery()
        }
        if (events.contains(Player.EVENT_MEDIA_METADATA_CHANGED) && !isQualityUpgradeSwapInProgress) {
            currentMediaMetadata.value = player.currentMetadata
            player.currentMetadata?.let { meta ->
                queueMediaMetadataCache[meta.id] = meta
            }
        }
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
            )
        ) {
            updateHistoryTrackingPlaybackState()
        }
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest &&
            events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED)
        ) {
            val now = android.os.SystemClock.elapsedRealtime()
            val playWhenReady = this.player.playWhenReady
            val isEcho =
                isTogetherApplyingRemote() ||
                    (
                        now < togetherSuppressEchoUntilElapsedMs &&
                            togetherLastRemoteAppliedPlayWhenReady != null &&
                            togetherLastRemoteAppliedPlayWhenReady == playWhenReady
                    )
            if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                if (!isEcho) {
                    showTogetherNotice(
                        getString(R.string.together_guest_playback_blocked),
                        key = "GUEST_PLAY_PAUSE_BLOCKED",
                    )
                    scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState, force = true) }
                }
            } else {
                if (!isEcho) {
                    val action =
                        if (playWhenReady) {
                            moe.rgsekai.sekaitune.together.ControlAction.Play
                        } else {
                            moe.rgsekai.sekaitune.together.ControlAction.Pause
                        }
                    requestTogetherControl(action)
                }
            }
        }
        val onlineHost = togetherOnlineHost
        Timber.tag("Together").i("player onEvents: onlineHost=$onlineHost, applyingRemote=$togetherApplyingRemote, authorityId=$togetherAuthorityParticipantId, togetherHostId=$togetherHostId, hostUid=${onlineHost?.hostUid}")
        if (onlineHost != null && !togetherApplyingRemote && (togetherAuthorityParticipantId == null || togetherAuthorityParticipantId == togetherHostId || togetherAuthorityParticipantId == onlineHost.hostUid)) {
            if (events.containsAny(
                    Player.EVENT_PLAYBACK_STATE_CHANGED,
                    Player.EVENT_PLAY_WHEN_READY_CHANGED,
                    Player.EVENT_IS_PLAYING_CHANGED,
                    Player.EVENT_MEDIA_ITEM_TRANSITION,
                    Player.EVENT_POSITION_DISCONTINUITY,
                    Player.EVENT_TIMELINE_CHANGED,
                    Player.EVENT_SHUFFLE_MODE_ENABLED_CHANGED,
                    Player.EVENT_REPEAT_MODE_CHANGED,
                )
            ) {
                ioScope.launch(SilentHandler) {
                    val state = buildTogetherRoomState(sessionId = onlineHost.sessionId, hostId = onlineHost.hostUid, code = onlineHost.code)
                    onlineHost.broadcastRoomState(state)
                    scope.launch(SilentHandler) {
                        val hosting = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline
                        if (hosting?.sessionId == onlineHost.sessionId) {
                            togetherSessionState.value =
                                hosting.copy(
                                    settings = onlineHost.currentSettings(),
                                    roomState = state.copy(
                                        participants = onlineHost.currentParticipants(),
                                        settings = onlineHost.currentSettings(),
                                        code = onlineHost.code,
                                    ),
                                )
                        }
                    }
                }
            }
        }
        if (events.contains(Player.EVENT_DEVICE_VOLUME_CHANGED)) {
            handleDeviceMuteStateChanged()
        }
        if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) && isDeviceMutedNow() && this.player.playWhenReady) {
            handleDeviceMuteStateChanged(playbackRequestedWhileMuted = true)
        }
        if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
            (this.player.playbackState == Player.STATE_IDLE || this.player.playbackState == Player.STATE_ENDED)
        ) {
            wasAutoPausedByDeviceMute = false
            unregisterMuteRecoveryObserver()
            updateAudiblePlaybackRecovery()
        }
        if (events.contains(Player.EVENT_PLAYBACK_STATE_CHANGED) &&
            isDeviceMutedNow() &&
            this.player.playWhenReady
        ) {
            handleDeviceMuteStateChanged(playbackRequestedWhileMuted = true)
        }
        if (events.containsAny(
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
            )
        ) {
            if (player.playWhenReady && shouldKeepAudioEffectSessionOpen()) {
                ensureAudioFocusForActivePlayback()
            }
            updateWakeLock()
            if (hasResumablePlaybackNotification()) {
                cancelIdleStop()
                promoteToStartedService()
                ensureStartedAsForeground()
            } else {
                scheduleStopIfIdle()
            }
        }

        if (events.containsAny(EVENT_TIMELINE_CHANGED, EVENT_POSITION_DISCONTINUITY)) {
            currentMediaMetadata.value = player.currentMetadata
        }
        if (events.contains(EVENT_TIMELINE_CHANGED) && !isCrossfading) {
            scheduleCrossfade()
        }

        // Also handle immediate update for play state and media item transition events explicitly
        if (events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) {
            currentMediaMetadata.value = player.currentMetadata
        }

        // Persist queue on play/pause so a force-stop right after pausing still restores the correct position
        if (events.contains(Player.EVENT_PLAY_WHEN_READY_CHANGED) && player.mediaItemCount > 0) {
            scope.launch(SilentHandler) {
                if (withContext(Dispatchers.IO) { dataStore.get(PersistentQueueKey, true) }) {
                    saveQueueToDisk()
                }
            }
        }
    }

    override fun onPositionDiscontinuity(
        oldPosition: Player.PositionInfo,
        newPosition: Player.PositionInfo,
        reason: Int,
    ) {
        super.onPositionDiscontinuity(oldPosition, newPosition, reason)
        safeLastPlaybackPositionMs = try { player.currentPosition.coerceAtLeast(0L) } catch (e: Exception) { 0L }
        safeLastPlaybackPositionElapsedRealtime = SystemClock.elapsedRealtime()
        if (isQualityUpgradeSwapInProgress) {
            return
        }
        val isSeekDiscontinuity =
            reason == Player.DISCONTINUITY_REASON_SEEK || reason == Player.DISCONTINUITY_REASON_SEEK_ADJUSTMENT
        if (isSeekDiscontinuity) {
            qualityUpgradeManager.cancelUpgrade("User seek detected")
            if (!crossfadeHandoffInProgress) {
                cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)
            }
        }
        if (!isCrossfading && !crossfadeHandoffInProgress) {
            scheduleCrossfade()
        }
        widgetUpdater.update()
        widgetUpdater.updateProgressTracking()
        updatePreAttachedOverlay()
    }

    override fun onShuffleModeEnabledChanged(shuffleModeEnabled: Boolean) {
        updateNotification()
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            val now = android.os.SystemClock.elapsedRealtime()
            val isEcho =
                isTogetherApplyingRemote() ||
                    (
                        now < togetherSuppressEchoUntilElapsedMs &&
                            togetherLastRemoteAppliedShuffleEnabled != null &&
                            togetherLastRemoteAppliedShuffleEnabled == shuffleModeEnabled
                    )
            if (!isEcho) {
                if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                    showTogetherNotice(
                        getString(R.string.together_guest_playback_blocked),
                        key = "GUEST_SHUFFLE_BLOCKED",
                    )
                    scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState, force = true) }
                    return
                }
                requestTogetherControl(
                    moe.rgsekai.sekaitune.together.ControlAction.SetShuffleEnabled(
                        shuffleEnabled = shuffleModeEnabled,
                    ),
                )
            }
            return
        }
        if (shuffleModeEnabled) {
            applyCurrentFirstShuffleOrder()
        }

        // Save state when shuffle mode changes - must be on Main thread to access player
        scope.launch {
            if (dataStore.get(PersistentQueueKey, true)) {
                saveQueueToDisk()
            }
        }
        if (!isCrossfading) {
            scheduleCrossfade()
        }
    }

    override fun onRepeatModeChanged(repeatMode: Int) {
        updateNotification()
        val joined = togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        if (joined?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            val now = android.os.SystemClock.elapsedRealtime()
            val isEcho =
                isTogetherApplyingRemote() ||
                    (
                        now < togetherSuppressEchoUntilElapsedMs &&
                            togetherLastRemoteAppliedRepeatMode != null &&
                            togetherLastRemoteAppliedRepeatMode == repeatMode
                    )
            if (!isEcho) {
                if (!joined.roomState.settings.allowGuestsToControlPlayback) {
                    showTogetherNotice(
                        getString(R.string.together_guest_playback_blocked),
                        key = "GUEST_REPEAT_BLOCKED",
                    )
                    scope.launch(SilentHandler) { applyRemoteRoomState(joined.roomState, force = true) }
                    return
                }
                requestTogetherControl(
                    moe.rgsekai.sekaitune.together.ControlAction.SetRepeatMode(
                        repeatMode = repeatMode,
                    ),
                )
            }
            return
        }
        scope.launch {
            dataStore.edit { settings ->
                settings[RepeatModeKey] = repeatMode
            }
        }

        // Save state when repeat mode changes - must be on Main thread to access player
        scope.launch {
            if (dataStore.get(PersistentQueueKey, true)) {
                saveQueueToDisk()
            }
        }
        if (!isCrossfading) {
            scheduleCrossfade()
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        if (isBenignCancellation(error)) {
            Timber.tag("MusicService").d("Ignoring benign cancellation error in onPlayerError: %s", error.message)
            return
        }
        super.onPlayerError(error)

        val currentMediaId = player.currentMediaItem?.mediaId ?: return
        if (currentMediaId.startsWith(RadioMediaIdPrefix)) {
            Timber.tag("MusicService").w(error, "Radio playback failed for %s", currentMediaId)
            Toast.makeText(this@MusicService, getString(R.string.radio_station_unavailable), Toast.LENGTH_SHORT).show()
            player.stop()
            return
        }
        if (qualityUpgradeManager.onPlaybackFailedOrStalled(currentMediaId, player.currentPosition, "onPlayerError: ${error.message}")) {
            return
        }
        val isLocalMedia = currentMediaId.isLocalMediaId()

        if (currentMediaId.startsWith("webdav:")) {
            val isConnectionError = (error.cause?.cause is PlaybackException &&
                (error.cause?.cause as PlaybackException).errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED) ||
                error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED
            val httpEx = (error.cause as? HttpDataSource.InvalidResponseCodeException)
                ?: (error.cause?.cause as? HttpDataSource.InvalidResponseCodeException)
            val msg = when (httpEx?.responseCode) {
                401 -> "WebDAV error: 401 Unauthorized"
                403 -> "WebDAV error: 403 Forbidden"
                404 -> "WebDAV error: 404 Not Found"
                else -> if (!isNetworkConnected.value || isConnectionError) "WebDAV unreachable: network error" else "WebDAV error: ${error.message ?: "playback failed"}"
            }
            Toast.makeText(this@MusicService, msg, Toast.LENGTH_SHORT).show()
            if (player.hasNextMediaItem()) {
                player.seekToNextMediaItem()
                player.prepare()
                if (player.playWhenReady) {
                    player.play()
                }
            } else {
                player.stop()
            }
            return
        }

        if (isLocalMedia) {
            val currentItem = player.currentMediaItem
            val currentUri = currentItem?.localConfiguration?.uri
            if (currentUri != null) {
                val resolvedUri = resolveLocalContentUri(currentUri)
                val currentIdx = player.currentMediaItemIndex
                if (resolvedUri != currentUri && currentIdx in 0 until player.mediaItemCount) {
                    Timber.tag("MusicService").i("Recovering local media item with resolved tree URI: %s", resolvedUri)
                    val repairedItem = currentItem.buildUpon().setUri(resolvedUri).build()
                    player.replaceMediaItem(currentIdx, repairedItem)
                    player.prepare()
                    if (player.playWhenReady) {
                        player.play()
                    }
                    return
                }
            }
        }

        val isFullyDownloadedMedia =
            runCatching {
                val contentLength =
                    downloadCache
                        .getContentMetadata(currentMediaId)
                        .get(ContentMetadata.KEY_CONTENT_LENGTH, -1L)
                contentLength > 0L && downloadCache.isCached(currentMediaId, 0L, contentLength)
            }.getOrDefault(false)

        val hasAnyCachedData =
            isFullyDownloadedMedia ||
                runCatching {
                    downloadCache.getCachedSpans(currentMediaId).isNotEmpty() ||
                        playerCache.getCachedSpans(currentMediaId).isNotEmpty()
                }.getOrDefault(false)

        val isConnectionError =
            (error.cause?.cause is PlaybackException) &&
                (error.cause?.cause as PlaybackException).errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED

        if (!isLocalMedia && !isFullyDownloadedMedia && (!isNetworkConnected.value || isConnectionError)) {
            waitOnNetworkError()
            return
        }

        if (error.errorCode == PlaybackException.ERROR_CODE_IO_FILE_NOT_FOUND) {
            scope.launch(Dispatchers.IO) {
                runCatching { downloadCache.removeResource(currentMediaId) }
                runCatching { playerCache.removeResource(currentMediaId) }
            }
        }

        val retryableStreamFailure = findRetryableStreamFailure(error)
        if (retryableStreamFailure != null) {
            if (retryPlaybackAfterStreamFailure(currentMediaId, isFullyDownloadedMedia, retryableStreamFailure)) {
                return
            }
        }

        if (!isLocalMedia && isCacheCorruptionError(error, hasAnyCachedData)) {
            // Snapshot on the Main thread before dispatching; these can change.
            val mediaItemIndex = player.currentMediaItemIndex
            val resumePosition = player.currentPosition.coerceAtLeast(0L)

            Timber.tag("MusicService").w(
                "Cache corruption / truncated stream for %s (fullyCached=%b); purging caches then retrying",
                currentMediaId,
                isFullyDownloadedMedia,
            )

            playbackUrlCache.remove(currentMediaId)
            if (::resolveAudioStreamUseCase.isInitialized) resolveAudioStreamUseCase.invalidate(currentMediaId)
            contentLengthCache.remove(currentMediaId)
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)

            scope.launch(Dispatchers.IO) {
                // Always purge the streaming/player cache.
                runCatching { playerCache.removeResource(currentMediaId) }
                // Keep a complete offline download in place; deleting a user's saved download
                // to recover from a read error is surprising. Only purge partial entries.
                if (!isFullyDownloadedMedia) {
                    runCatching { downloadCache.removeResource(currentMediaId) }
                } else {
                    Timber.tag("MusicService").w(
                        "Keeping offline download for %s; corruption may require manual re-download",
                        currentMediaId,
                    )
                }

                // Re-prepare ONLY after the purge completes, back on the Main thread, so the
                // fresh prepare cannot re-read the spans we just deleted.
                withContext(Dispatchers.Main) {
                    if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                        player.seekTo(mediaItemIndex, resumePosition)
                        player.prepare()
                    } else {
                        // Retry budget for this item is spent; fall back to configured behavior.
                        if (dataStore.get(AutoSkipNextOnErrorKey, false)) skipOnError() else stopOnError()
                    }
                }
            }
            return
        }

        if (!isLocalMedia && !isFullyDownloadedMedia && YTPlayerUtils.isBotDetectionException(error)) {
            playbackUrlCache.remove(currentMediaId)
            if (::resolveAudioStreamUseCase.isInitialized) resolveAudioStreamUseCase.invalidate(currentMediaId)
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
            YTPlayerUtils.clearPlaybackAuthCaches()
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                Timber.tag("MusicService").i("Retrying playback for %s after bot-detection source error", currentMediaId)
                player.prepare()
                return
            }
        }

        if (!isLocalMedia && !isFullyDownloadedMedia && YTPlayerUtils.isBadStreamPlayerResponseException(error)) {
            playbackUrlCache.remove(currentMediaId)
            if (::resolveAudioStreamUseCase.isInitialized) resolveAudioStreamUseCase.invalidate(currentMediaId)
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                scope.launch(Dispatchers.IO) {
                    runCatching {
                        YTPlayerUtils.recoverFromBadStreamPlayerResponse(currentMediaId)
                    }.onFailure {
                        Timber.tag("MusicService").w(
                            it,
                            "Failed to refresh stream session for %s after all stream clients failed",
                            currentMediaId,
                        )
                        reportException(it)
                    }
                    withContext(Dispatchers.Main) {
                        if (player.currentMediaItem?.mediaId == currentMediaId) {
                            Timber.tag("MusicService").i(
                                "Retrying playback for %s after refreshing stream session",
                                currentMediaId,
                            )
                            player.prepare()
                        }
                    }
                }
                return
            }
        }

        if (!isLocalMedia && !isFullyDownloadedMedia && isRetryableRemoteParserFailure(error)) {
            val failedUrl = playbackUrlCache[currentMediaId]?.url
            playbackUrlCache.remove(currentMediaId)
            if (::resolveAudioStreamUseCase.isInitialized) {
                resolveAudioStreamUseCase.invalidate(currentMediaId)
                failedUrl?.let(resolveAudioStreamUseCase::invalidateUrl)
            }
            contentLengthCache.remove(currentMediaId)
            YTPlayerUtils.invalidateCachedStreamUrls(currentMediaId)
            failedUrl
                ?.let(StreamClientUtils::resolveRequestProfile)
                ?.clientKey
                ?.takeIf(String::isNotEmpty)
                ?.let { clientKey ->
                    YTPlayerUtils.markStreamClientFailed(
                        videoId = currentMediaId,
                        clientKey = clientKey,
                        httpStatusCode = null,
                    )
                }
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                Timber.tag("MusicService").i(
                    "Retrying playback for %s after parser source error %d",
                    currentMediaId,
                    error.errorCode,
                )
                player.prepare()
                return
            }
        }

        if (
            !isLocalMedia &&
            !isFullyDownloadedMedia &&
            (error.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT || error.isRequestTimeout())
        ) {
            val failedUrl = playbackUrlCache[currentMediaId]?.url
            invalidateStreamCachesForRetry(currentMediaId, failedUrl)
            if (playbackStreamRecoveryTracker.registerRetryAttempt(currentMediaId)) {
                Timber.tag("MusicService").i(
                    "Retrying playback for %s after stream connection timeout",
                    currentMediaId,
                )
                player.prepare()
                return
            }
        }

        if (dataStore.get(AutoSkipNextOnErrorKey, false)) {
            skipOnError()
        } else {
            stopOnError()
        }
    }

    private fun isBenignCancellation(error: PlaybackException): Boolean {
        var current: Throwable? = error
        while (current != null) {
            if (current is java.net.SocketTimeoutException) {
                return false
            }
            if (current is kotlinx.coroutines.CancellationException ||
                current.javaClass.name.contains("CancellationException") ||
                current.message?.contains("Stream resolution cancelled", ignoreCase = true) == true ||
                current.message?.contains("DeferredCoroutine was cancelled", ignoreCase = true) == true
            ) {
                return true
            }
            if (current is java.io.InterruptedIOException &&
                current.message?.contains("Stream resolution cancelled", ignoreCase = true) == true
            ) {
                return true
            }
            current = current.cause
        }
        return false
    }


    private val smartTrimmerCheckTrigger = MutableStateFlow(0L)

    private suspend fun trimPlayerCacheToBytes(
        limitBytes: Long,
        trimPercent: Int,
    ) {
        if (limitBytes <= 0L) return

        val safePercent = trimPercent.coerceIn(0, 60)
        val triggerBytes = if (safePercent > 0) (limitBytes * 95L) / 100L else limitBytes
        val targetBytes = (limitBytes * (100L - safePercent)) / 100L

        withContext(Dispatchers.IO) {
            val cacheDir = StorageLocationRepository.cacheDirectory(this@MusicService, StorageFolderKind.SONG_CACHE)
            val currentSpace = runCatching { playerCache.cacheSpace }.getOrNull() ?: 0L
            var totalBytes = if (currentSpace > 0L) currentSpace else cacheDir.directorySizeBytes()
            if (safePercent > 0 && totalBytes < triggerBytes) return@withContext
            if (safePercent == 0 && totalBytes <= limitBytes) return@withContext

            data class Candidate(
                val key: String,
                val lastTouchTimestamp: Long,
                val sizeBytes: Long,
            )

            val candidates =
                runCatching {
                    playerCache.keys
                        .mapNotNull { key ->
                            runCatching {
                                val spans = playerCache.getCachedSpans(key)
                                if (spans.isEmpty()) return@runCatching null
                                val oldestTouch = spans.minOf { it.lastTouchTimestamp }
                                val sizeBytes = spans.sumOf { it.length }
                                Candidate(key = key, lastTouchTimestamp = oldestTouch, sizeBytes = sizeBytes)
                            }.getOrNull()
                        }.sortedBy { it.lastTouchTimestamp }
                }.getOrNull().orEmpty()

            for (candidate in candidates) {
                if (totalBytes <= targetBytes) break
                val removedSize = candidate.sizeBytes.coerceAtLeast(0L)
                runCatching { playerCache.removeResource(candidate.key) }
                totalBytes -= removedSize
            }
        }
    }

    private fun createDirectUpstreamDataSourceFactory(): DataSource.Factory {
        val playerCallFactory = okhttp3.Call.Factory { request ->
            val host = request.url.host
            val client = if (WebDavAuth.trustSelfSigned && host.equals(WebDavAuth.host, ignoreCase = true)) {
                WebDavAuth.createWebDavHttpClient(mediaOkHttpClient)
            } else {
                mediaOkHttpClient
            }
            client.newCall(request)
        }
        val chunkedOkHttpFactory =
            ChunkedDataSource.Factory(
                OkHttpDataSource.Factory(playerCallFactory),
                ChunkedDataSource.DEFAULT_CHUNK_BYTES,
            )
        return DefaultDataSource.Factory(this, chunkedOkHttpFactory)
    }

    private fun createPlayerCacheDataSourceFactory(cacheWriteEnabled: Boolean): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(playerCache)
            .setUpstreamDataSourceFactory(createDirectUpstreamDataSourceFactory())
            .apply {
                if (!cacheWriteEnabled) {
                    setCacheWriteDataSinkFactory(null)
                }
            }.setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    private fun createCacheDataSource(): CacheDataSource.Factory =
        CacheDataSource
            .Factory()
            .setCache(downloadCache)
            .setUpstreamDataSourceFactory(
                DataSource.Factory {
                    createPlayerCacheDataSourceFactory(
                        cacheWriteEnabled = !isLowDataModeActive(),
                    ).createDataSource()
                },
            ).setCacheWriteDataSinkFactory(null)
            .setFlags(FLAG_IGNORE_CACHE_ON_ERROR)

    private fun createDataSourceFactory(): DataSource.Factory {
        val cachedFactory =
            ResolvingDataSource.Factory(createCacheDataSource()) { dataSpec ->
                resolvePlaybackDataSpec(
                    dataSpec = dataSpec,
                    allowCacheShortCircuit = true,
                )
            }
        val directFactory =
            ResolvingDataSource.Factory(createDirectUpstreamDataSourceFactory()) { dataSpec ->
                resolvePlaybackDataSpec(
                    dataSpec = dataSpec,
                    allowCacheShortCircuit = false,
                )
            }

        return DataSource.Factory {
            SchemeRoutingDataSource(
                context = this@MusicService,
                cachedFactory = cachedFactory,
                directFactory = directFactory,
                isSmartBufferEnabled = { dataStore.get(SmartTrackBufferingKey, false) },
                onStreamTimeout = { mediaId ->
                    invalidateStreamCachesForRetry(mediaId, playbackUrlCache[mediaId]?.url)
                },
            )
        }
    }

    private fun invalidateStreamCachesForRetry(
        mediaId: String,
        failedUrl: String? = null,
    ) {
        playbackUrlCache.remove(mediaId)
        if (::resolveAudioStreamUseCase.isInitialized) {
            resolveAudioStreamUseCase.invalidate(mediaId)
            failedUrl?.let(resolveAudioStreamUseCase::invalidateUrl)
        }
        YTPlayerUtils.invalidateCachedStreamUrls(mediaId)
        runCatching { mediaOkHttpClient.connectionPool.evictAll() }
    }

    private fun resolveMediaItemForCast(mediaItem: MediaItem): MediaItem {
        val uri = mediaItem.localConfiguration?.uri ?: return mediaItem
        if (uri.shouldBypassYouTubeResolver()) return mediaItem
        val dataSpec =
            DataSpec
                .Builder()
                .setUri(uri)
                .setKey(mediaItem.localConfiguration?.customCacheKey ?: mediaItem.mediaId)
                .build()
        val resolvedDataSpec =
            resolvePlaybackDataSpec(
                dataSpec = dataSpec,
                allowCacheShortCircuit = false,
            )
        return if (resolvedDataSpec.uri == uri) {
            mediaItem
        } else {
            mediaItem
                .buildUpon()
                .setUri(resolvedDataSpec.uri)
                .build()
        }
    }

    private fun resolvePlaybackDataSpec(
        dataSpec: DataSpec,
        allowCacheShortCircuit: Boolean,
    ): DataSpec {
        val currentMediaId = if (android.os.Looper.myLooper() == android.os.Looper.getMainLooper() && ::player.isInitialized) {
            player.currentMediaItem?.mediaId
        } else {
            null
        }
        val cleanKey = dataSpec.key?.removePrefix("upgraded:")?.substringAfter(":") ?: dataSpec.key
        val headers = customStreamHeaders[dataSpec.key]
            ?: cleanKey?.let { customStreamHeaders[it] }
            ?: currentMediaId?.let { customStreamHeaders[it] }

        val specWithHeaders = if (!headers.isNullOrEmpty()) {
            dataSpec.buildUpon().setHttpRequestHeaders(headers).build()
        } else {
            dataSpec
        }
        if (specWithHeaders.key?.startsWith("webdav:") == true ||
            dataSpec.key?.startsWith("webdav:") == true ||
            specWithHeaders.key?.startsWith(RadioMediaIdPrefix) == true ||
            dataSpec.key?.startsWith(RadioMediaIdPrefix) == true ||
            specWithHeaders.uri.shouldBypassYouTubeResolver()
        ) {
            return specWithHeaders
        }
        val mediaId = specWithHeaders.key ?: return specWithHeaders
        ColdStartTimer.addStage("resolvePlaybackDataSpec for $mediaId (pos=${dataSpec.position}, shortCircuit=$allowCacheShortCircuit)")
        val storedFormat =
            runBlocking(Dispatchers.IO) {
                database.format(mediaId).first()
            }
        storedFormat?.let { format ->
            audioNormalizationFactorCache[mediaId] = calculateAudioNormalizationFactor(format, normalizeAudio = true)
        }
        val knownContentLength =
            contentLengthCache[mediaId] ?: storedFormat?.contentLength?.takeIf { it > 0L } ?: runCatching {
                downloadCache
                    .getContentMetadata(mediaId)
                    .get(ContentMetadata.KEY_CONTENT_LENGTH, -1L)
            }.getOrNull()?.takeIf { it > 0L } ?: runCatching {
                playerCache
                    .getContentMetadata(mediaId)
                    .get(ContentMetadata.KEY_CONTENT_LENGTH, -1L)
            }.getOrNull()?.takeIf { it > 0L }

        knownContentLength?.takeIf { it > 0L }?.let { contentLengthCache[mediaId] = it }

        if (allowCacheShortCircuit) {
            resolveCachedDataSpec(
                dataSpec = dataSpec,
                mediaId = mediaId,
                knownContentLength = knownContentLength,
            )?.let { cachedDataSpec ->
                scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                return cachedDataSpec
            }
        }

        val requiredCachedLength =
            if (dataSpec.length > 0) {
                dataSpec.length
            } else {
                knownContentLength?.let { nonNullContentLength ->
                    (nonNullContentLength - dataSpec.position).takeIf { it > 0L }
                }
            }

        val lowDataModeActive = isLowDataModeActive()
        val authFingerprint = YouTube.currentPlaybackAuthState().fingerprint

        if (allowCacheShortCircuit && requiredCachedLength != null && requiredCachedLength > 0L) {
            val isFullyCached =
                downloadCache.isCached(mediaId, dataSpec.position, requiredCachedLength) ||
                    playerCache.isCached(mediaId, dataSpec.position, requiredCachedLength)
            if (isFullyCached) {
                if (dataSpec.uri.shouldBypassYouTubeResolver()) {
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                    return dataSpec
                }
                val cachedUrl = ResolveAudioStreamUseCase.getFallbackYouTubeStream(mediaId)?.url
                    ?: playbackUrlCache[mediaId]?.takeIf { it.isValidFor(authFingerprint, YTPlayerUtils.STREAM_URL_EXPIRY_SAFETY_MS) }?.url
                    ?: if (downloadCache.isCached(mediaId, dataSpec.position, requiredCachedLength)) {
                        "https://music.youtube.com/watch?v=$mediaId"
                    } else {
                        null
                    }
                if (cachedUrl != null) {
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                    return dataSpec.withUri(cachedUrl.toUri())
                }
            }
        }

        // Rule 2 & 4: Check if fallback YouTube stream was preloaded
        val fallbackYt = if (!lowDataModeActive) {
            ResolveAudioStreamUseCase.getFallbackYouTubeStream(mediaId)
        } else null

        if (fallbackYt != null) {
            scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
            val resolvedDataSpec = dataSpec.withUri(fallbackYt.url.toUri())
            val length =
                resolveStreamChunkLength(
                    requestedLength = dataSpec.length,
                    position = dataSpec.position,
                    knownContentLength = knownContentLength,
                    chunkLength = CHUNK_LENGTH,
                    mimeType = storedFormat?.mimeType,
                )
            return length?.let { nonNullLength ->
                resolvedDataSpec.subrange(0L, nonNullLength)
            } ?: resolvedDataSpec
        }

        val streamRequest = buildPlaybackAudioStreamRequest(mediaId)

        if (::resolveAudioStreamUseCase.isInitialized) {
            resolveAudioStreamUseCase.peek(streamRequest)
                ?.takeUnless { lowDataModeActive }
                ?.let { cached ->
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                    val resolvedDataSpec = dataSpec.withUri(cached.url.toUri())
                    val length =
                        resolveStreamChunkLength(
                            requestedLength = dataSpec.length,
                            position = dataSpec.position,
                            knownContentLength = knownContentLength,
                            chunkLength = CHUNK_LENGTH,
                            mimeType = storedFormat?.mimeType,
                        )
                    return length?.let { nonNullLength ->
                        resolvedDataSpec.subrange(0L, nonNullLength)
                    } ?: resolvedDataSpec
                }
        } else {
            playbackUrlCache[mediaId]
                ?.takeUnless { lowDataModeActive }
                ?.takeIf {
                    it.isValidFor(
                        authFingerprint = authFingerprint,
                        minimumRemainingMs = YTPlayerUtils.STREAM_URL_EXPIRY_SAFETY_MS,
                    )
                }?.let {
                    scope.launch(Dispatchers.IO) { recoverSong(mediaId) }
                    val resolvedDataSpec = dataSpec.withUri(it.url.toUri())
                    val length =
                        resolveStreamChunkLength(
                            requestedLength = dataSpec.length,
                            position = dataSpec.position,
                            knownContentLength = knownContentLength,
                            chunkLength = CHUNK_LENGTH,
                            mimeType = storedFormat?.mimeType,
                        )
                    return length?.let { nonNullLength ->
                        resolvedDataSpec.subrange(0L, nonNullLength)
                    } ?: resolvedDataSpec
                }
        }

        if (!firstPlaybackLogged) {
            firstPlaybackLogged = true
            Timber.tag("MoriPreWarm").i("First playback stream requested at timestamp: %d ms for mediaId=%s", System.currentTimeMillis(), mediaId)
        }

        val resolvedPlaybackStream: moe.rgsekai.sekaitune.playback.stream.ResolvedAudioStream =
            runBlocking(Dispatchers.IO) {
                ColdStartTimer.addStage("PlaybackData Resolution Start")
                val result: Result<moe.rgsekai.sekaitune.playback.stream.ResolvedAudioStream> =
                    retryWithoutPlaybackLoginContext {
                        runCatching {
                            resolveAudioStreamUseCase(streamRequest)
                        }
                    }.recoverCatching { youtubeFailure ->
                        if (youtubeFailure !is YTPlayerUtils.BotDetectionPlaybackException) throw youtubeFailure

                        Timber.tag("MusicService").w(
                            youtubeFailure,
                            "YouTube stream clients hit bot detection for %s; trying external audio fallback",
                            mediaId,
                        )
                        throw youtubeFailure
                    }
                ColdStartTimer.addStage("PlaybackData Resolution End")
                result
            }.getOrElse { throwable ->
                when {
                    throwable is YTPlayerUtils.InvalidPlaybackLoginContextException -> {
                        promptLoginRecovery(mediaId, throwable.targetUrl)
                        throw PlaybackException(
                            getString(R.string.playback_requires_youtube_music_login_refresh),
                            throwable,
                            PlaybackException.ERROR_CODE_REMOTE_ERROR,
                        )
                    }

                    throwable is YTPlayerUtils.LoginRequiredForPlaybackException -> {
                        throw PlaybackException(
                            getString(R.string.playback_requires_youtube_music_confirmation),
                            throwable,
                            PlaybackException.ERROR_CODE_REMOTE_ERROR,
                        )
                    }

                    throwable is YTPlayerUtils.BotDetectionPlaybackException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_stream),
                            throwable,
                            PlaybackException.ERROR_CODE_REMOTE_ERROR,
                        )
                    }

                    throwable is YTPlayerUtils.BadStreamPlayerResponseException -> {
                        throw PlaybackException(
                            getString(R.string.error_no_stream),
                            throwable,
                            PlaybackException.ERROR_CODE_REMOTE_ERROR,
                        )
                    }

                    throwable is PlaybackException -> {
                        throw throwable
                    }

                    throwable is CancellationException -> {
                        throw java.io.InterruptedIOException("Stream resolution cancelled").apply { initCause(throwable) }
                    }

                    throwable is InterruptedException || throwable is java.io.InterruptedIOException -> {
                        throw (throwable as? java.io.InterruptedIOException) ?: java.io.InterruptedIOException(throwable.message).apply { initCause(throwable) }
                    }

                    throwable.isNetworkConnectionFailure() -> {
                        throw PlaybackException(
                            getString(R.string.error_no_internet),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                        )
                    }

                    throwable.isRequestTimeout() -> {
                        throw PlaybackException(
                            getString(R.string.error_timeout),
                            throwable,
                            PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT,
                        )
                    }

                    else -> {
                        throw PlaybackException(
                            getString(R.string.error_unknown),
                            throwable,
                            PlaybackException.ERROR_CODE_REMOTE_ERROR,
                        )
                    }
                }
            }

        val nonNullPlayback =
            requireNotNull(resolvedPlaybackStream) {
                getString(R.string.error_unknown)
            }
        nonNullPlayback.playbackTracking
            ?.remotePlaybackTrackingUrl()
            ?.let { remotePlaybackTrackingUrlCache[mediaId] = it }
        val format = nonNullPlayback.format
        val loudnessDb = nonNullPlayback.audioConfig?.loudnessDb
        val perceptualLoudnessDb = nonNullPlayback.audioConfig?.perceptualLoudnessDb
        val resolvedContentLength = format.contentLength ?: 0L
        val resolvedCodecs =
            format.mimeType
                .substringAfter("codecs=", "")
                .removeSurrounding("\"")
                .substringBefore("\"")
        resolvedContentLength.takeIf { it > 0L }?.let { contentLengthCache[mediaId] = it }

        Timber
            .tag(
                "AudioNormalization",
            ).d("Storing format for $mediaId with loudnessDb: $loudnessDb, perceptualLoudnessDb: $perceptualLoudnessDb")
        if (loudnessDb == null && perceptualLoudnessDb == null) {
            Timber.tag("AudioNormalization").w("No loudness data available from YouTube for video: $mediaId")
        }

        val formatEntity =
            FormatEntity(
                id = mediaId,
                itag = format.itag,
                mimeType = format.mimeType.split(";")[0],
                codecs = resolvedCodecs,
                bitrate = format.bitrate,
                sampleRate = format.audioSampleRate,
                contentLength = resolvedContentLength,
                loudnessDb = loudnessDb,
                perceptualLoudnessDb = perceptualLoudnessDb,
                playbackUrl = nonNullPlayback.playbackTracking?.videostatsPlaybackUrl?.baseUrl,
            )
        val resolvedNormalizationFactor = calculateAudioNormalizationFactor(formatEntity, normalizeAudio = true)
        audioNormalizationFactorCache[mediaId] = resolvedNormalizationFactor
        scope.launch {
            if (currentMediaMetadata.value?.id == mediaId &&
                dataStore.get(AudioNormalizationKey, true)
            ) {
                normalizeFactor.value = resolvedNormalizationFactor
            }
        }

        database.query {
            upsert(
                formatEntity,
            )
        }
        scope.launch(Dispatchers.IO) { recoverSong(mediaId) }

        val streamUrl = nonNullPlayback.url
        val trackingExpiryMs = nonNullPlayback.expiresAtMs

        if (!lowDataModeActive) {
            playbackUrlCache[mediaId] =
                AuthScopedCacheValue(
                    url = streamUrl,
                    expiresAtMs = trackingExpiryMs,
                    authFingerprint = nonNullPlayback.authFingerprint,
                )
            if (dataStore.get(SmartTrackBufferingKey, false)) {
                SmartTrackBuffer.bufferTrack(
                    context = this@MusicService,
                    mediaId = mediaId,
                    streamUrl = streamUrl,
                    headers = specWithHeaders.httpRequestHeaders,
                    callFactory = mediaOkHttpClient,
                )
            }
        }

        val resolvedDataSpec = dataSpec.withUri(streamUrl.toUri())
        val length =
            resolveStreamChunkLength(
                requestedLength = dataSpec.length,
                position = dataSpec.position,
                knownContentLength = format.contentLength,
                chunkLength = CHUNK_LENGTH,
                mimeType = format.mimeType,
            )
        return length?.let { nonNullLength ->
            resolvedDataSpec.subrange(0L, nonNullLength)
        } ?: resolvedDataSpec
    }

    private fun resolveCachedDataSpec(
        dataSpec: DataSpec,
        mediaId: String,
        knownContentLength: Long?,
    ): DataSpec? {
        val requestedLength =
            when {
                dataSpec.length > 0L -> {
                    dataSpec.length
                }

                knownContentLength != null && knownContentLength > dataSpec.position -> {
                    knownContentLength - dataSpec.position
                }

                else -> {
                    return null
                }
            }

        val cachedLength =
            getContinuousCachedLength(
                mediaId = mediaId,
                position = dataSpec.position,
                requestedLength = requestedLength,
            )

        if (cachedLength < requestedLength) return null

        if (dataSpec.uri.shouldBypassYouTubeResolver()) {
            return dataSpec.subrange(0L, requestedLength)
        }

        val cachedUrl = ResolveAudioStreamUseCase.getWinningSource(mediaId)?.takeIf { ResolveAudioStreamUseCase.isFresh(it.resolvedStream) }?.resolvedStream?.url
            ?: ResolveAudioStreamUseCase.getFallbackYouTubeStream(mediaId)?.url
            ?: playbackUrlCache[mediaId]?.takeIf { it.isValidFor(YouTube.currentPlaybackAuthState().fingerprint, YTPlayerUtils.STREAM_URL_EXPIRY_SAFETY_MS) }?.url
            ?: if (downloadCache.isCached(mediaId, dataSpec.position, requestedLength)) {
                "https://music.youtube.com/watch?v=$mediaId"
            } else {
                null
            } ?: return null

        return dataSpec.withUri(cachedUrl.toUri()).subrange(0L, requestedLength)
    }

    private fun getContinuousCachedLength(
        mediaId: String,
        position: Long,
        requestedLength: Long,
    ): Long {
        val targetEnd = position.saturatingAdd(requestedLength)
        var cursor = position
        val spans =
            (
                runCatching { downloadCache.getCachedSpans(mediaId).toList() }.getOrNull().orEmpty() +
                    runCatching { playerCache.getCachedSpans(mediaId).toList() }.getOrNull().orEmpty()
            ).asSequence()
                .filter { span -> span.position.saturatingAdd(span.length) > position }
                .sortedBy { span -> span.position }
                .toList()

        for (span in spans) {
            if (span.position > cursor) break
            val spanEnd = span.position.saturatingAdd(span.length)
            if (spanEnd > cursor) {
                cursor = minOf(spanEnd, targetEnd)
                if (cursor >= targetEnd) break
            }
        }

        return (cursor - position).coerceAtLeast(0L)
    }

    private fun Long.saturatingAdd(value: Long): Long {
        if (value <= 0L) return this
        val result = this + value
        return if (result < this) Long.MAX_VALUE else result
    }

    private fun Uri.shouldBypassYouTubeResolver(): Boolean {
        val normalizedScheme = scheme?.lowercase(Locale.US)
        return normalizedScheme == "content" ||
            normalizedScheme == "file" ||
            normalizedScheme == "android.resource" ||
            normalizedScheme == "http" ||
            normalizedScheme == "https"
    }

    private fun Uri.shouldBypassPlayerCache(): Boolean {
        val normalizedScheme = scheme?.lowercase(Locale.US)
        return normalizedScheme == "content" ||
            normalizedScheme == "file" ||
            normalizedScheme == "android.resource"
    }

    private fun deviceSupportsMimeType(mimeType: String): Boolean =
        runCatching {
            val codecList = MediaCodecList(MediaCodecList.ALL_CODECS)
            codecList.codecInfos.any { info ->
                !info.isEncoder && info.supportedTypes.any { it.equals(mimeType, ignoreCase = true) }
            }
        }.getOrDefault(false)

    private fun createMediaSourceFactory() =
        DefaultMediaSourceFactory(
            createDataSourceFactory(),
            DefaultExtractorsFactory(),
        )

    private class SchemeRoutingDataSource(
        private val context: Context,
        private val cachedFactory: DataSource.Factory,
        private val directFactory: DataSource.Factory,
        private val isSmartBufferEnabled: () -> Boolean,
        private val onStreamTimeout: ((String) -> Unit)? = null,
    ) : DataSource {
        private val transferListeners = mutableListOf<TransferListener>()
        private var delegate: DataSource? = null

        override fun addTransferListener(transferListener: TransferListener) {
            transferListeners += transferListener
            delegate?.addTransferListener(transferListener)
        }

        override fun open(dataSpec: DataSpec): Long {
            val normalizedScheme = dataSpec.uri.scheme?.lowercase(Locale.US)
            val isLocalContent =
                normalizedScheme == "content" ||
                    normalizedScheme == "file" ||
                    normalizedScheme == "android.resource"
            val isRadioStream = dataSpec.key?.startsWith(RadioMediaIdPrefix) == true
            val selectedFactory = if (isLocalContent || isRadioStream) directFactory else cachedFactory

            val candidateDataSpecs =
                if (isLocalContent && normalizedScheme == "content") {
                    resolveContentUriCandidates(dataSpec)
                } else {
                    listOf(dataSpec)
                }

            if (!isLocalContent && !isRadioStream && isSmartBufferEnabled()) {
                val smartDs = SmartTrackBuffer.openForDataSpec(dataSpec.key, dataSpec)
                if (smartDs != null) {
                    transferListeners.forEach(smartDs::addTransferListener)
                    val openedBytes = runCatching { smartDs.open(dataSpec) }.getOrNull()
                    if (openedBytes != null) {
                        delegate = smartDs
                        return openedBytes
                    }
                    runCatching { smartDs.close() }
                }
            }

            var lastException: Exception? = null
            for (candidate in candidateDataSpecs) {
                // First try standard Media3 DataSource
                val selectedDataSource = selectedFactory.createDataSource()
                transferListeners.forEach(selectedDataSource::addTransferListener)
                try {
                    val openResult = selectedDataSource.open(candidate)
                    delegate = selectedDataSource
                    return openResult
                } catch (e: Exception) {
                    lastException = e
                    runCatching { selectedDataSource.close() }
                    val isContentUri = candidate.uri.scheme?.lowercase(Locale.US) == "content"
                    if (!isLocalContent && !isRadioStream && with(PlaybackServiceHelpers) { e.isRequestTimeout() }) {
                        val mediaId = candidate.key?.takeIf { it.isNotBlank() } ?: candidate.uri.toString()
                        Timber.tag("MusicService").w(e, "Stream DataSource open timed out for %s; invalidating cached stream URL", mediaId)
                        onStreamTimeout?.invoke(mediaId)
                    } else if (isContentUri) {
                        Timber.tag("MusicService").w(e, "Standard DataSource open failed for candidate %s, trying direct stream fallback...", candidate.uri)
                    } else {
                        Timber.tag("MusicService").w(e, "Standard DataSource open failed for candidate %s", candidate.uri)
                    }
                }

                // For content:// URIs, try DirectContentStreamDataSource
                if (candidate.uri.scheme?.lowercase(Locale.US) == "content") {
                    val directDataSource = DirectContentStreamDataSource(context)
                    transferListeners.forEach(directDataSource::addTransferListener)
                    try {
                        val openResult = directDataSource.open(candidate)
                        delegate = directDataSource
                        return openResult
                    } catch (e: Exception) {
                        lastException = e
                        runCatching { directDataSource.close() }
                        Timber.tag("MusicService").w(e, "DirectContentStreamDataSource failed for %s, trying next candidate...", candidate.uri)
                    }
                }
            }

            throw lastException ?: IOException("Failed to open data source for ${dataSpec.uri}")
        }

        private fun resolveContentUriCandidates(dataSpec: DataSpec): List<DataSpec> {
            val originalUri = dataSpec.uri
            val candidates = mutableListOf<DataSpec>()

            val authority = originalUri.authority
            val docId =
                if (authority != null) {
                    runCatching {
                        if (DocumentsContract.isDocumentUri(context, originalUri)) {
                            DocumentsContract.getDocumentId(originalUri)
                        } else if (DocumentsContract.isTreeUri(originalUri)) {
                            runCatching { DocumentsContract.getDocumentId(originalUri) }.getOrNull()
                                ?: DocumentsContract.getTreeDocumentId(originalUri)
                        } else {
                            val pathSegments = originalUri.pathSegments
                            val docIndex = pathSegments.indexOf("document")
                            if (docIndex != -1 && docIndex + 1 < pathSegments.size) {
                                pathSegments[docIndex + 1]
                            } else {
                                null
                            }
                        }
                    }.getOrNull()
                } else {
                    null
                }

            // 1. High priority: persisted tree URI permissions for this authority (survives app restart)
            if (authority != null && docId != null) {
                runCatching {
                    val persisted = context.contentResolver.persistedUriPermissions
                    for (perm in persisted) {
                        if (!perm.isReadPermission || perm.uri.authority != authority) continue
                        val candidateTreeUri = runCatching { DocumentsContract.buildDocumentUriUsingTree(perm.uri, docId) }.getOrNull()
                        if (candidateTreeUri != null && !candidates.any { it.uri == candidateTreeUri }) {
                            candidates += dataSpec.buildUpon().setUri(candidateTreeUri).build()
                        }
                    }
                }
            }

            // 2. If original URI was already a tree URI, or next best candidate, add original dataSpec
            if (!candidates.any { it.uri == originalUri }) {
                candidates += dataSpec
            }

            // 3. Direct document URI candidate
            if (authority != null && docId != null) {
                val directDocUri = runCatching { DocumentsContract.buildDocumentUri(authority, docId) }.getOrNull()
                if (directDocUri != null && !candidates.any { it.uri == directDocUri }) {
                    candidates += dataSpec.buildUpon().setUri(directDocUri).build()
                }

                // 4. Fallback: all persisted read tree permissions across all authorities
                runCatching {
                    val persisted = context.contentResolver.persistedUriPermissions
                    for (perm in persisted) {
                        if (!perm.isReadPermission || perm.uri.authority == authority) continue
                        val candidateTreeUri = runCatching { DocumentsContract.buildDocumentUriUsingTree(perm.uri, docId) }.getOrNull()
                        if (candidateTreeUri != null && !candidates.any { it.uri == candidateTreeUri }) {
                            candidates += dataSpec.buildUpon().setUri(candidateTreeUri).build()
                        }
                    }
                }
            }

            return candidates
        }

        override fun read(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int = checkNotNull(delegate).read(buffer, offset, length)

        override fun getUri(): Uri? = delegate?.uri

        override fun getResponseHeaders(): Map<String, List<String>> = delegate?.responseHeaders ?: emptyMap()

        override fun close() {
            delegate?.close()
            delegate = null
        }
    }

    private class DirectContentStreamDataSource(
        private val context: Context,
    ) : DataSource {
        private val transferListeners = mutableListOf<TransferListener>()
        private var uri: Uri? = null
        private var pfd: ParcelFileDescriptor? = null
        private var afd: AssetFileDescriptor? = null
        private var inputStream: InputStream? = null
        private var bytesRemaining: Long = C.LENGTH_UNSET.toLong()
        private var opened = false

        override fun addTransferListener(transferListener: TransferListener) {
            transferListeners += transferListener
        }

        override fun open(dataSpec: DataSpec): Long {
            uri = dataSpec.uri
            opened = false
            transferListeners.forEach { it.onTransferInitializing(this, dataSpec, false) }

            val contentResolver = context.contentResolver
            var stream: InputStream? = null
            var totalLength: Long = C.LENGTH_UNSET.toLong()

            // Strategy 1: Try openFileDescriptor (best performance + channel seeking)
            try {
                val fd = contentResolver.openFileDescriptor(dataSpec.uri, "r")
                if (fd != null) {
                    pfd = fd
                    val fis = FileInputStream(fd.fileDescriptor)
                    if (dataSpec.position > 0) {
                        fis.channel.position(dataSpec.position)
                    }
                    val statSize = fd.statSize
                    if (statSize >= 0) {
                        totalLength = (statSize - dataSpec.position).coerceAtLeast(0L)
                    }
                    stream = fis
                }
            } catch (e: Exception) {
                Timber.tag("DirectContentStreamDataSource").d(e, "openFileDescriptor failed for %s, trying next stream strategy", dataSpec.uri)
            }

            // Strategy 2: Try openAssetFileDescriptor
            if (stream == null) {
                try {
                    val assetFd = contentResolver.openAssetFileDescriptor(dataSpec.uri, "r")
                    if (assetFd != null) {
                        afd = assetFd
                        val fis = FileInputStream(assetFd.fileDescriptor)
                        val startOffset = assetFd.startOffset
                        val targetPos = startOffset + dataSpec.position
                        fis.channel.position(targetPos)
                        val declaredLength = assetFd.declaredLength
                        if (declaredLength != AssetFileDescriptor.UNKNOWN_LENGTH) {
                            totalLength = (declaredLength - dataSpec.position).coerceAtLeast(0L)
                        }
                        stream = fis
                    }
                } catch (e: Exception) {
                    Timber.tag("DirectContentStreamDataSource").d(e, "openAssetFileDescriptor failed for %s, trying openInputStream", dataSpec.uri)
                }
            }

            // Strategy 3: Try openInputStream directly (universal fallback)
            if (stream == null) {
                val isStream = contentResolver.openInputStream(dataSpec.uri)
                    ?: throw FileNotFoundException("Could not open content stream for ${dataSpec.uri}")
                if (dataSpec.position > 0) {
                    var skipped = 0L
                    while (skipped < dataSpec.position) {
                        val n = isStream.skip(dataSpec.position - skipped)
                        if (n <= 0) {
                            if (isStream.read() == -1) break
                            skipped++
                        } else {
                            skipped += n
                        }
                    }
                }
                stream = isStream
            }

            inputStream = stream
            opened = true

            bytesRemaining =
                if (dataSpec.length != C.LENGTH_UNSET.toLong()) {
                    dataSpec.length
                } else if (totalLength != C.LENGTH_UNSET.toLong()) {
                    totalLength
                } else {
                    C.LENGTH_UNSET.toLong()
                }

            transferListeners.forEach { it.onTransferStart(this, dataSpec, false) }
            return bytesRemaining
        }

        override fun read(
            buffer: ByteArray,
            offset: Int,
            length: Int,
        ): Int {
            if (length == 0) return 0
            if (bytesRemaining == 0L) return C.RESULT_END_OF_INPUT

            val bytesToRead =
                if (bytesRemaining == C.LENGTH_UNSET.toLong()) {
                    length
                } else {
                    length.toLong().coerceAtMost(bytesRemaining).toInt()
                }

            val stream = inputStream ?: return C.RESULT_END_OF_INPUT
            val bytesRead = stream.read(buffer, offset, bytesToRead)
            if (bytesRead == -1) {
                return C.RESULT_END_OF_INPUT
            }

            if (bytesRemaining != C.LENGTH_UNSET.toLong()) {
                bytesRemaining -= bytesRead
            }
            val spec = DataSpec(uri ?: Uri.EMPTY)
            transferListeners.forEach { it.onBytesTransferred(this, spec, false, bytesRead) }
            return bytesRead
        }

        override fun getUri(): Uri? = uri

        override fun getResponseHeaders(): Map<String, List<String>> = emptyMap()

        override fun close() {
            uri = null
            try {
                inputStream?.close()
            } catch (_: Exception) {
            } finally {
                inputStream = null
            }
            try {
                pfd?.close()
            } catch (_: Exception) {
            } finally {
                pfd = null
            }
            try {
                afd?.close()
            } catch (_: Exception) {
            } finally {
                afd = null
            }
            if (opened) {
                opened = false
                transferListeners.forEach { it.onTransferEnd(this, DataSpec(Uri.EMPTY), false) }
            }
        }
    }

    private fun updateAudioOffload(enabled: Boolean) {
        val effectiveEnabled = enabled && !crossfadeEnabled
        runCatching {
            val builder = localPlayer.trackSelectionParameters.buildUpon()
            val audioOffloadPrefsClass = Class.forName("androidx.media3.common.AudioOffloadPreferences")
            val audioOffloadPrefsBuilderClass = Class.forName("androidx.media3.common.AudioOffloadPreferences\$Builder")

            val modeFieldName = if (effectiveEnabled) "AUDIO_OFFLOAD_MODE_ENABLED" else "AUDIO_OFFLOAD_MODE_DISABLED"
            val mode = audioOffloadPrefsClass.getField(modeFieldName).getInt(null)

            val prefsBuilder = audioOffloadPrefsBuilderClass.getDeclaredConstructor().newInstance()
            audioOffloadPrefsBuilderClass.getMethod("setAudioOffloadMode", Int::class.javaPrimitiveType).invoke(prefsBuilder, mode)
            val prefs = audioOffloadPrefsBuilderClass.getMethod("build").invoke(prefsBuilder)

            val setMethod =
                builder.javaClass.methods.firstOrNull { method ->
                    method.name == "setAudioOffloadPreferences" && method.parameterTypes.size == 1
                }
            if (setMethod != null) {
                setMethod.invoke(builder, prefs)
                localPlayer.trackSelectionParameters = builder.build()
            }
        }
        localPlayer.setOffloadEnabled(effectiveEnabled)
    }

    private fun updateWakeLock() {
        val wl = wakeLock ?: return
        val shouldHold = wakelockEnabled && player.isPlaying
        if (shouldHold && !wl.isHeld) {
            wl.acquire()
        } else if (!shouldHold && wl.isHeld) {
            wl.release()
        }
    }

    private fun createPrimaryLoadControl(): DefaultLoadControl =
        DefaultLoadControl
            .Builder()
            .setBufferDurationsMs(
                PRIMARY_MIN_BUFFER_MS,
                PRIMARY_MAX_BUFFER_MS,
                PRIMARY_BUFFER_FOR_PLAYBACK_MS,
                PRIMARY_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS,
            ).setPrioritizeTimeOverSizeThresholds(true)
            .build()

    private fun createCrossfadeLoadControl(): DefaultLoadControl =
        DefaultLoadControl
            .Builder()
            .setBufferDurationsMs(
                CROSSFADE_MIN_BUFFER_MS,
                CROSSFADE_MAX_BUFFER_MS,
                CROSSFADE_MIN_BUFFER_BEFORE_START_MS.toInt(),
                CROSSFADE_MIN_BUFFER_BEFORE_START_MS.toInt(),
            ).setPrioritizeTimeOverSizeThresholds(true)
            .build()

    private fun createRenderersFactory(
        spatialAudioProcessor: SpatialAudioProcessor,
        reverbAudioProcessor: moe.rgsekai.sekaitune.eq.audio.ReverbAudioProcessor,
        loudnessAudioProcessor: moe.rgsekai.sekaitune.eq.audio.LoudnessAudioProcessor,
        onClockSinkCreated: (moe.rgsekai.sekaitune.playback.audio.AudioEffectsClockSink) -> Unit = {},
    ) =
        object : DefaultRenderersFactory(this) {
            override fun buildAudioSink(
                context: Context,
                enableFloatOutput: Boolean,
                enableAudioTrackPlaybackParams: Boolean,
            ): AudioSink {
                val sink = DefaultAudioSink
                    .Builder(context)
                    .setEnableFloatOutput(false)
                    .setEnableAudioTrackPlaybackParams(enableAudioTrackPlaybackParams)
                    .setAudioProcessorChain(
                        DefaultAudioSink.DefaultAudioProcessorChain(
                            SilenceSkippingAudioProcessor(
                                1_500_000L,
                                0.35f,
                                500_000L,
                                10,
                                150.toShort(),
                            ),
                            SonicAudioProcessor(),
                            spatialAudioProcessor,
                            reverbAudioProcessor,
                            loudnessAudioProcessor,
                            moe.rgsekai.sekaitune.eq.audio.AudioTapProcessor(),
                        ),
                    ).build()
                val clockSink = moe.rgsekai.sekaitune.playback.audio.AudioEffectsClockSink(
                    sink,
                    audioEffectsService,
                    replayGainTags,
                )
                onClockSinkCreated(clockSink)
                return clockSink
            }
        }

    fun updateSpatialAudioState(
        userEnabled: Boolean = audioEffectsService.spatial.enabled,
        disableOnSpeaker: Boolean = audioEffectsService.spatial.disableOnSpeaker,
    ) {
        val isHeadphonesOrExternal = AudioOutputDetector.isHeadphonesOrExternal(this)
        val allowed = (!disableOnSpeaker || isHeadphonesOrExternal)
        if (::spatialAudioProcessorPrimary.isInitialized) {
            spatialAudioProcessorPrimary.outputAllowed = allowed
            spatialAudioProcessorPrimary.enabled = userEnabled && allowed
        }
        if (::spatialAudioProcessorSecondary.isInitialized) {
            spatialAudioProcessorSecondary.outputAllowed = allowed
            spatialAudioProcessorSecondary.enabled = userEnabled && allowed
        }
    }

    override fun onPlaybackStatsReady(
        eventTime: AnalyticsListener.EventTime,
        playbackStats: PlaybackStats,
    ) {
        val mediaItem = eventTime.timeline.getWindow(eventTime.windowIndex, Timeline.Window()).mediaItem
        val mediaId = mediaItem.mediaId
        val thresholdMs = historyThresholdMs()
        val pendingSession = popPendingHistoryFinalization(mediaId)
        val alreadyPersistedForSession = pendingSession?.eventId != null || pendingSession?.remoteRegistered == true
        val reachedHistoryThreshold =
            playbackStats.totalPlayTimeMs >= thresholdMs &&
                !dataStore.get(PauseListenHistoryKey, false)
        val shouldPersistHistory = alreadyPersistedForSession || reachedHistoryThreshold

        if (shouldPersistHistory) {
            ioScope.launch {
                val pendingResult =
                    pendingSession?.let { session ->
                        historyRecordingJobs[session.sessionToken]
                            ?.let { deferred ->
                                runCatching { deferred.await() }
                                    .onFailure(::reportException)
                                    .getOrNull()
                            }?.let { result ->
                                session.copy(
                                    eventId = result.eventId ?: session.eventId,
                                    remoteRegistered = session.remoteRegistered || result.remoteRegistered,
                                )
                            }
                            ?: session
                    }

                val fallbackMetadata = mediaItem.metadata
                val eventId =
                    pendingResult?.eventId ?: insertPlaybackHistoryEvent(
                        mediaId = mediaId,
                        playTimeMs = playbackStats.totalPlayTimeMs,
                        mediaMetadata = fallbackMetadata,
                    )

                if (eventId != null) {
                    runCatching {
                        database.updateEventPlayTime(eventId, playbackStats.totalPlayTimeMs)
                    }.onFailure(::reportException)
                }

                try {
                    database.withTransaction {
                        incrementTotalPlayTime(mediaId, playbackStats.totalPlayTimeMs)
                    }
                } catch (_: SQLException) {
                } catch (throwable: Throwable) {
                    reportException(throwable)
                }

                if (pendingResult?.remoteRegistered != true) {
                    registerRemotePlaybackHistory(mediaId, fallbackMetadata)
                }
            }

        }
    }

    private fun currentPresenceSong(): Song? =
        resolvePresenceSong(
            dbSong = currentSong.value,
            mediaMetadata = player.currentMetadata,
            durationMs = player.duration,
        )

    private fun resolvePresenceSong(
        dbSong: Song?,
        mediaMetadata: MediaMetadata?,
        durationMs: Long,
    ): Song? {
        val metadataSong = mediaMetadata?.let { createTransientSongFromMedia(it) }
        val song =
            when {
                dbSong == null -> metadataSong
                metadataSong == null -> dbSong
                else -> dbSong.withPresenceMetadata(metadataSong)
            }

        return song.withResolvedPresenceDuration(durationMs)
    }

    private fun Song.withPresenceMetadata(metadataSong: Song): Song {
        val resolvedArtists =
            metadataSong.artists.takeIf { metadataArtists ->
                metadataArtists.any { it.hasRemotePresenceId() }
            } ?: artists

        return copy(
            song =
                song.copy(
                    thumbnailUrl = song.thumbnailUrl ?: metadataSong.song.thumbnailUrl,
                    albumId = song.albumId ?: metadataSong.song.albumId,
                    albumName = song.albumName ?: metadataSong.song.albumName,
                ),
            artists = resolvedArtists,
            album = album ?: metadataSong.album,
        )
    }

    private fun Song?.withResolvedPresenceDuration(durationMs: Long): Song? {
        val song = this ?: return null
        if (song.song.duration > 0 || durationMs <= 0) return song
        val durationSeconds =
            (durationMs / 1000L)
                .coerceAtLeast(1L)
                .coerceAtMost(Int.MAX_VALUE.toLong())
                .toInt()
        return song.copy(song = song.song.copy(duration = durationSeconds))
    }

    private fun ArtistEntity.hasRemotePresenceId(): Boolean = channelId.isRemotePresenceId() || id.isRemotePresenceId()

    private fun String?.isRemotePresenceId(): Boolean {
        val id = this?.trim()?.takeIf { it.isNotBlank() } ?: return false
        return !id.isLocalMediaId() &&
            !id.startsWith("LOCAL_ARTIST_") &&
            !id.startsWith("LA") &&
            !id.contains("privately_owned_artist", ignoreCase = true)
    }

    // Create a transient Song object from current Player MediaMetadata when the DB doesn't have it.
    private fun createTransientSongFromMedia(media: MediaMetadata): Song {
        val songEntity =
            SongEntity(
                id = media.id,
                title = media.title,
                duration = media.duration,
                thumbnailUrl = media.thumbnailUrl,
                albumId = media.album?.id,
                albumName = media.album?.title,
                explicit = media.explicit,
                isLocal = media.id.isLocalMediaId(),
            )

        val artists =
            media.artists.map { artist ->
                ArtistEntity(
                    id = artist.id ?: "LA_unknown_${artist.name}",
                    name = artist.name,
                    thumbnailUrl = if (!artist.thumbnailUrl.isNullOrBlank()) artist.thumbnailUrl else media.thumbnailUrl,
                    isLocal = artist.id == null || artist.id.isLocalMediaId(),
                )
            }

        val album =
            media.album?.let { alb ->
                AlbumEntity(
                    id = alb.id,
                    playlistId = null,
                    title = alb.title,
                    year = null,
                    thumbnailUrl = media.thumbnailUrl,
                    themeColor = null,
                    songCount = 1,
                    duration = media.duration,
                    isLocal = media.id.isLocalMediaId(),
                )
            }

        return Song(
            song = songEntity,
            artists = artists,
            album = album,
            format = null,
        )
    }

    private fun resolveArtworkIfMissing(mediaItem: MediaItem?) {
        val trackId = mediaItem?.mediaId?.trim().orEmpty()
        if (trackId.isBlank()) return
        val currentMeta = currentMediaMetadata.value

        if (trackId.isLocalMediaId()) {
            if (currentMeta == null || currentMeta.thumbnailUrl.isNullOrBlank()) {
                scope.launch(Dispatchers.IO + SilentHandler) {
                    val dbSong = database.song(trackId).first()?.song
                    var resolvedThumbUrl = dbSong?.thumbnailUrl

                    if (resolvedThumbUrl.isNullOrBlank()) {
                        val localUri = runCatching { Uri.parse(trackId) }.getOrNull()
                        if (localUri != null) {
                            resolvedThumbUrl = LocalSongScanner.extractArtworkForUri(this@MusicService, localUri)
                        }
                    }

                    if (resolvedThumbUrl.isNullOrBlank()) {
                        val title = mediaItem?.mediaMetadata?.title?.toString().orEmpty()
                        val artist = mediaItem?.mediaMetadata?.artist?.toString().orEmpty()
                        val albumTitle = mediaItem?.mediaMetadata?.albumTitle?.toString()
                        val prefs = runCatching { dataStore.data.first() }.getOrNull()
                        val spDc = prefs?.get(moe.rgsekai.sekaitune.constants.SpotifySpDcKey)?.takeIf { it.isNotBlank() }
                        val priorityOrder = moe.rgsekai.sekaitune.canvas.CanvasSource.parsePriorityOrder(
                            prefs?.get(moe.rgsekai.sekaitune.constants.CanvasPriorityOrderKey),
                        )
                        val canvasPolicy = moe.rgsekai.sekaitune.canvas.CanvasRequestPolicy(
                            preferredSource = moe.rgsekai.sekaitune.canvas.CanvasSource.ALL,
                            allowMetered = prefs?.get(moe.rgsekai.sekaitune.constants.CanvasMeteredKey) ?: true,
                            allowFallback = prefs?.get(moe.rgsekai.sekaitune.constants.CanvasFallbackKey) ?: true,
                            spDc = spDc,
                            priorityOrder = priorityOrder,
                        )
                        val wifiOnly = prefs?.get(moe.rgsekai.sekaitune.constants.CanvasWifiOnlyKey) ?: false
                        val allowCanvasNetwork = !wifiOnly || this@MusicService.isWifiConnected()
                        val canvas =
                            resolveCanvasArtworkForPlayback(
                                mediaId = trackId,
                                songTitleRaw = title,
                                artistNameRaw = artist,
                                albumTitleRaw = albumTitle,
                                storefront = "us",
                                requireVertical = false,
                                allowNetwork = allowCanvasNetwork,
                                canvasPolicy = canvasPolicy,
                            )
                        resolvedThumbUrl = canvas?.static ?: canvas?.preferredAnimationUrl ?: canvas?.preferredVerticalAnimationUrl
                    }

                    if (!resolvedThumbUrl.isNullOrBlank()) {
                        if (dbSong != null && dbSong.thumbnailUrl == null) {
                            database.update(dbSong.copy(thumbnailUrl = resolvedThumbUrl))
                        }
                        withContext(Dispatchers.Main) {
                            if (player.currentMediaItem?.mediaId == trackId) {
                                currentMediaMetadata.value = currentMediaMetadata.value?.copy(thumbnailUrl = resolvedThumbUrl)
                                widgetUpdater.update()
                                val currentIdx = player.currentMediaItemIndex
                                val curItem = player.currentMediaItem
                                if (curItem != null && currentIdx != androidx.media3.common.C.INDEX_UNSET && curItem.mediaId == trackId) {
                                    val updatedMeta = (curItem.metadata ?: currentMediaMetadata.value)?.copy(thumbnailUrl = resolvedThumbUrl)
                                    if (updatedMeta != null) {
                                        runCatching {
                                            player.replaceMediaItem(currentIdx, updatedMeta.toMediaItem())
                                        }
                                    }
                                }
                                refreshPlaybackNotification()
                            }
                        }
                    }
                }
            }
        } else {
            if (currentMeta != null && currentMeta.thumbnailUrl.isNullOrBlank() && !trackId.startsWith("webdav:") && !trackId.isLocalMediaId()) {
                val fallbackThumb = buildYTThumbnailUrl(trackId, YTThumbQuality.HQ)
                currentMediaMetadata.value = currentMeta.copy(thumbnailUrl = fallbackThumb)
                widgetUpdater.update()
                val currentIdx = player.currentMediaItemIndex
                val curItem = player.currentMediaItem
                if (curItem != null && currentIdx != androidx.media3.common.C.INDEX_UNSET && curItem.mediaId == trackId) {
                    val updatedMeta = (curItem.metadata ?: currentMediaMetadata.value)?.copy(thumbnailUrl = fallbackThumb)
                    if (updatedMeta != null) {
                        runCatching {
                            player.replaceMediaItem(currentIdx, updatedMeta.toMediaItem())
                        }
                    }
                }
                refreshPlaybackNotification()
            }
        }
    }

    private fun MediaItem.toPersistableMetadata(): moe.rgsekai.sekaitune.models.MediaMetadata? {
        val tagged = metadata
        val curMeta = currentMediaMetadata.value
        val liveThumb = if (curMeta?.id == (tagged?.id ?: mediaId)) curMeta.thumbnailUrl else null

        if (tagged != null) {
            val resolvedThumb = tagged.thumbnailUrl
                ?: liveThumb
                ?: mediaMetadata.artworkUri?.toString()
                ?: if (!tagged.id.isLocalMediaId() && !tagged.id.startsWith("webdav:")) buildYTThumbnailUrl(tagged.id, YTThumbQuality.HQ) else null
            return if (resolvedThumb != tagged.thumbnailUrl && !resolvedThumb.isNullOrBlank()) {
                tagged.copy(thumbnailUrl = resolvedThumb)
            } else {
                tagged
            }
        }

        val id =
            mediaId
                .trim()
                .ifBlank {
                    localConfiguration
                        ?.uri
                        ?.toString()
                        ?.trim()
                        .orEmpty()
                }.takeIf { it.isNotBlank() } ?: return null

        val title =
            mediaMetadata.title
                ?.toString()
                ?.trim()
                .takeIf { !it.isNullOrBlank() }
                ?: id

        val artistText =
            mediaMetadata.artist
                ?.toString()
                ?.trim()
                .takeIf { !it.isNullOrBlank() }
                ?: mediaMetadata.subtitle
                    ?.toString()
                    ?.trim()
                    .takeIf { !it.isNullOrBlank() }

        val artists =
            artistText
                ?.split(",")
                ?.mapNotNull { it.trim().takeIf(String::isNotBlank) }
                ?.map { name ->
                    moe.rgsekai.sekaitune.models.MediaMetadata
                        .Artist(id = null, name = name)
                }.orEmpty()

        val thumbnailUrl =
            mediaMetadata.artworkUri?.toString()
                ?: liveThumb
                ?: if (!id.isLocalMediaId() && !id.startsWith("webdav:")) buildYTThumbnailUrl(id, YTThumbQuality.HQ) else null

        val albumTitle =
            mediaMetadata.albumTitle
                ?.toString()
                ?.trim()
                .takeIf { !it.isNullOrBlank() }
        val album =
            albumTitle?.let { titleValue ->
                moe.rgsekai.sekaitune.models.MediaMetadata
                    .Album(id = titleValue, title = titleValue)
            }

        return moe.rgsekai.sekaitune.models.MediaMetadata(
            id = id,
            title = title,
            artists = artists,
            duration = -1,
            thumbnailUrl = thumbnailUrl,
            album = album,
            explicit = false,
            liked = false,
            likedDate = null,
            inLibrary = null,
        )
    }

    private fun Queue.isLocalQueueType(): Boolean {
        if (this is LocalAlbumRadio || this is LocalMixQueue) return true
        if (this is ListQueue) {
            val firstItem = items.firstOrNull()
            if (firstItem != null) {
                val isLocal =
                    firstItem.metadata?.id?.isLocalMediaId() == true ||
                        firstItem.mediaId.isLocalMediaId() ||
                        firstItem.localConfiguration?.uri?.toString()?.isLocalMediaId() == true
                if (isLocal) return true
            }
        }
        if (preloadItem?.id?.isLocalMediaId() == true) return true
        return false
    }

    private fun takePlayerSnapshot(): Pair<PersistQueue, PersistPlayerState>? {
        if (player.mediaItemCount == 0) return null
        val mediaItemsSnapshot = player.mediaItems.mapNotNull { it.toPersistableMetadata() }
        if (mediaItemsSnapshot.isEmpty()) return null

        val currentMediaItemIndex = player.currentMediaItemIndex
        val currentPosition = player.currentPosition
        val persistQueue =
            currentQueue.toPersistQueue(
                title = queueTitle,
                items = mediaItemsSnapshot,
                mediaItemIndex = currentMediaItemIndex,
                position = currentPosition,
            )
        val persistPlayerState =
            PersistPlayerState(
                playWhenReady = player.playWhenReady,
                repeatMode = player.repeatMode,
                shuffleModeEnabled = player.shuffleModeEnabled,
                volume = playerVolume.value,
                currentPosition = currentPosition,
                currentMediaItemIndex = currentMediaItemIndex,
                playbackState = player.playbackState,
            )

        return persistQueue to persistPlayerState
    }

    private suspend fun saveQueueToDisk(
        explicitType: ActiveQueueType? = null,
        explicitSnapshot: Pair<PersistQueue, PersistPlayerState>? = null,
    ) {
        val saveGeneration = persistenceManager.incrementGeneration()
        val targetType = explicitType ?: activeQueueType.value
        val snapshot =
            explicitSnapshot ?: withContext(Dispatchers.Main.immediate) {
                if (
                    saveGeneration != persistenceManager.getGeneration() ||
                    isRestoringPersistentState ||
                    isHydratingRestoredQueue ||
                    player.currentMediaItem?.isRadio == true
                ) {
                    return@withContext null
                }

                val snap = takePlayerSnapshot() ?: return@withContext null
                if (targetType == ActiveQueueType.LOCAL) {
                    savedLocalQueueSnapshot = snap
                } else {
                    savedOnlineQueueSnapshot = snap
                }
                snap
            } ?: return

        val queueFile =
            if (targetType == ActiveQueueType.LOCAL) {
                PlaybackPersistenceManager.PERSISTENT_LOCAL_QUEUE_FILE
            } else {
                PlaybackPersistenceManager.PERSISTENT_QUEUE_FILE
            }
        val playerStateFile =
            if (targetType == ActiveQueueType.LOCAL) {
                PlaybackPersistenceManager.PERSISTENT_LOCAL_PLAYER_STATE_FILE
            } else {
                PlaybackPersistenceManager.PERSISTENT_PLAYER_STATE_FILE
            }

        withContext(Dispatchers.IO) {
            runCatching { dataStore.edit { it[ActiveQueueTypeKey] = activeQueueType.value.name } }
            if (saveGeneration != persistenceManager.getGeneration()) return@withContext
            persistenceManager.writePersistentObject(queueFile, snapshot.first)
            if (saveGeneration != persistenceManager.getGeneration()) return@withContext
            persistenceManager.writePersistentObject(playerStateFile, snapshot.second)
        }
    }

    fun switchToQueue(targetType: ActiveQueueType) {
        if (activeQueueType.value == targetType) return
        ensureScopesActive()
        scope.launch(Dispatchers.Main) {
            cancelRestoredQueueHydration()
            cancelInfiniteQueueBootstrap()
            cancelCrossfade(resetVolume = true, resetPauseAtEnd = true)

            val outgoingType = activeQueueType.value
            if (player.mediaItemCount > 0) {
                val outgoingSnap = takePlayerSnapshot()
                if (outgoingSnap != null) {
                    if (outgoingType == ActiveQueueType.LOCAL) {
                        savedLocalQueueSnapshot = outgoingSnap
                    } else {
                        savedOnlineQueueSnapshot = outgoingSnap
                    }
                    scope.launch(Dispatchers.IO) {
                        saveQueueToDisk(explicitType = outgoingType, explicitSnapshot = outgoingSnap)
                    }
                }
            }

            activeQueueType.value = targetType
            withContext(Dispatchers.IO) {
                runCatching { dataStore.edit { it[ActiveQueueTypeKey] = targetType.name } }
            }

            val inMemorySnapshot =
                if (targetType == ActiveQueueType.LOCAL) {
                    savedLocalQueueSnapshot
                } else {
                    savedOnlineQueueSnapshot
                }

            if (inMemorySnapshot != null && inMemorySnapshot.first.items.isNotEmpty()) {
                restorePersistentQueue(inMemorySnapshot.first)
                restorePersistentPlayerState(inMemorySnapshot.second, true)
                if (inMemorySnapshot.second.playWhenReady) {
                    player.play()
                }
            } else {
                val queueFile =
                    if (targetType == ActiveQueueType.LOCAL) {
                        PlaybackPersistenceManager.PERSISTENT_LOCAL_QUEUE_FILE
                    } else {
                        PlaybackPersistenceManager.PERSISTENT_QUEUE_FILE
                    }
                val playerStateFile =
                    if (targetType == ActiveQueueType.LOCAL) {
                        PlaybackPersistenceManager.PERSISTENT_LOCAL_PLAYER_STATE_FILE
                    } else {
                        PlaybackPersistenceManager.PERSISTENT_PLAYER_STATE_FILE
                    }

                val persistedQueue =
                    withContext(Dispatchers.IO) {
                        persistenceManager.readPersistentObject<PersistQueue>(queueFile)
                    }
                val persistedPlayerState =
                    withContext(Dispatchers.IO) {
                        persistenceManager.readPersistentObject<PersistPlayerState>(playerStateFile)
                    }

                if (persistedQueue != null && persistedQueue.items.isNotEmpty()) {
                    val defaultState = PersistPlayerState(false, 0, false, 1f, 0L, 0, 1)
                    val restoredState = persistedPlayerState ?: defaultState
                    if (targetType == ActiveQueueType.LOCAL) {
                        savedLocalQueueSnapshot = persistedQueue to restoredState
                    } else {
                        savedOnlineQueueSnapshot = persistedQueue to restoredState
                    }
                    restorePersistentQueue(persistedQueue)
                    persistedPlayerState?.let { restorePersistentPlayerState(it, true) }
                    if (persistedPlayerState?.playWhenReady == true) {
                        player.play()
                    }
                } else {
                    currentQueue = EmptyQueue
                    queueTitle = null
                    player.clearMediaItems()
                    currentMediaMetadata.value = null
                    updateNotification()
                }
            }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        SmartTrackBuffer.release()
        if (currentBinder === binder) {
            currentBinder = null
        }
        floatingLyrics?.stop()
        floatingLyrics = null
        discordPresence.update(null)
        scrobbleTracker.onSongStop()
        lastGitHubNowPlayingMeta?.let { meta ->
            val durationSec = lastGitHubNowPlayingDurationSec
            ioScope.launch {
                gitHubNowPlayingClient.updatePlayback(
                    metadata = meta,
                    durationSec = durationSec,
                    isPlaying = false,
                )
            }
        }
        sessionDeduplicator.clear()
        qualityUpgradeManager.cancelUpgrade("MusicService destroyed")
        customStreamHeaders.clear()
        effectiveVolumeRampJob?.cancel()
        effectiveVolumeRampJob = null
        cancelCrossfade(resetVolume = false, resetPauseAtEnd = true)
        audioRouteRecoveryJob?.cancel()
        if (audioDeviceCallbackRegistered) {
            audioManager.unregisterAudioDeviceCallback(audioDeviceCallback)
            audioDeviceCallbackRegistered = false
        }
        unregisterBluetoothReceiver()
        unregisterScreenReceiver()
        removeLaunchOverlay("service onDestroy")
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(AOD_FALLBACK_NOTIFICATION_ID)
        unregisterMuteRecoveryObserver()
        try {
            callWatcher.stop()
        } catch (_: Exception) {
        }
        try {
            scope.launch { stopTogetherInternal() }
        } catch (_: Exception) {
        }
        try {
            connectivityObserver.unregister()
        } catch (_: Exception) {
        }
        abandonAudioFocus()
        try {
            releaseAudioEffects()
        } catch (_: Exception) {
        }
        try {
            if (dataStore.get(PersistentQueueKey, true) && player.mediaItemCount > 0) {
                runBlocking {
                    saveQueueToDisk()
                }
            }
        } catch (_: Exception) {
        }
        try {
            mediaSession.release()
        } catch (_: Exception) {
        }
        try {
            if (wakeLock?.isHeld == true) wakeLock?.release()
        } catch (_: Exception) {
        }
        try {
            localPlayer.removeListener(audioEffectPlayerListener)
            player.removeListener(this)
            player.removeListener(sleepTimer)
            player.release()
        } catch (_: Exception) {
        }
        scopeJob.cancel()
    }

    override fun onBind(intent: Intent?): android.os.IBinder? {
        hasBoundClients = true
        cancelIdleStop()
        val result = super.onBind(intent) ?: binder
        if (player.mediaItemCount > 0 && player.currentMediaItem != null) {
            currentMediaMetadata.value = player.currentMetadata
            resolveArtworkIfMissing(player.currentMediaItem)
            scope.launch {
                delay(50)
                refreshPlaybackNotification()
            }
        }
        return result
    }

    override fun onUnbind(intent: Intent?): Boolean {
        hasBoundClients = false
        scheduleStopIfIdle()
        return super.onUnbind(intent)
    }

    override fun onRebind(intent: Intent?) {
        hasBoundClients = true
        cancelIdleStop()
        super.onRebind(intent)
    }

    override fun onTaskRemoved(rootIntent: Intent?) {
        val isPlayShortcutTask = rootIntent?.component?.className?.contains("PlayShortcutActivity") == true ||
            rootIntent?.action == "moe.rgsekai.sekaitune.action.PLAY"
        val isRecentPlayCommand = (android.os.SystemClock.elapsedRealtime() - lastPlayCommandReceivedAtElapsedRealtime) < 10_000L

        if (!isPlayShortcutTask && !isRecentPlayCommand) {
            super.onTaskRemoved(rootIntent)
        }

        val stopMusicOnTaskClearEnabled = dataStore.get(StopMusicOnTaskClearKey, false)

        try {
            val state = togetherSessionState.value
            val isHostSessionActive =
                state is moe.rgsekai.sekaitune.together.TogetherSessionState.Hosting ||
                    state is moe.rgsekai.sekaitune.together.TogetherSessionState.HostingOnline ||
                    (
                        state is moe.rgsekai.sekaitune.together.TogetherSessionState.Joined &&
                            state.role is moe.rgsekai.sekaitune.together.TogetherRole.Host
                    )

            val isPlaybackInactive = player.playbackState == Player.STATE_IDLE || player.mediaItemCount == 0

            if (shouldStopServiceOnTaskRemoved(stopMusicOnTaskClearEnabled, isHostSessionActive, isPlaybackInactive)) {
                if (stopMusicOnTaskClearEnabled) {
                    runCatching { stopAndClearPlayback(clearPersistentState = true) }
                    stopForegroundAndSelf()
                    return
                }

                if (isHostSessionActive && isPlaybackInactive) {
                    runCatching { scope.launch { stopTogetherInternal() } }
                    runCatching { togetherSessionState.value = moe.rgsekai.sekaitune.together.TogetherSessionState.Idle }
                    stopSelf()
                    return
                }
            }

            if (dataStore.get(PersistentQueueKey, true) && player.mediaItemCount > 0) {
                runBlocking { saveQueueToDisk() }
            }
        } catch (_: Exception) {
        }
    }

    val platformSessionToken: android.media.session.MediaSession.Token
        get() = mediaSession.platformToken

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo) = mediaSession

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        ColdStartTimer.addStage("MusicService onStartCommand Entry")
        val action = intent?.action
        if (action == moe.rgsekai.sekaitune.widget.ACTION_PAUSE) {
            if (::player.isInitialized && player.isPlaying) {
                player.pause()
            } else if (!hasCalledStartForeground) {
                stopSelf(startId)
            }
            return START_NOT_STICKY
        }

        ensureStartedAsForeground()

        if (action?.startsWith("moe.rgsekai.sekaitune.WIDGET_") == true || action?.startsWith("moe.rgsekai.sekaitune.action.") == true) {
            lastPlayCommandReceivedAtElapsedRealtime = android.os.SystemClock.elapsedRealtime()
        }
        if (action?.startsWith("moe.rgsekai.sekaitune.WIDGET_") == true) {
            ColdStartTimer.addStage("MusicService onStartCommand: Widget Action identified")
            widgetUpdater.setBuffering(true)

            // Eager stream resolution: Kick off network stream resolution immediately on Dispatchers.IO for shortcut actions
            when (action) {
                "moe.rgsekai.sekaitune.WIDGET_PLAY_SONG" -> {
                    val songId = intent.getStringExtra(moe.rgsekai.sekaitune.widget.EXTRA_SONG_ID)
                    if (!songId.isNullOrBlank()) {
                        preResolveAudioStream(songId)
                    }
                }

                "moe.rgsekai.sekaitune.WIDGET_PLAY_PLAYLIST" -> {
                    val playlistId = intent.getStringExtra(moe.rgsekai.sekaitune.widget.EXTRA_PLAYLIST_ID)
                    if (!playlistId.isNullOrBlank()) {
                        ioScope.launch {
                            val firstSongId = database.playlistSongs(playlistId).first().firstOrNull()?.song?.id
                            if (!firstSongId.isNullOrBlank()) {
                                preResolveAudioStream(firstSongId)
                            }
                        }
                    }
                }

                "moe.rgsekai.sekaitune.WIDGET_PLAY_LIKED_SONGS" -> {
                    ioScope.launch {
                        val firstLikedSongId = database.likedSongs(
                            sortType = moe.rgsekai.sekaitune.constants.SongSortType.CREATE_DATE,
                            descending = true
                        ).first().firstOrNull()?.id
                        if (!firstLikedSongId.isNullOrBlank()) {
                            preResolveAudioStream(firstLikedSongId)
                        }
                    }
                }
            }

            scope.launch {
                when (action) {
                    "moe.rgsekai.sekaitune.WIDGET_PLAY_LIKED_SONGS" -> {
                        ColdStartTimer.addStage("Widget Action: Play Liked Songs (Bypassing Queue Restore)")
                        val likedSongs = database.likedSongs(
                            sortType = moe.rgsekai.sekaitune.constants.SongSortType.CREATE_DATE,
                            descending = true
                        ).first()
                        if (likedSongs.isNotEmpty()) {
                            playQueue(
                                ListQueue(
                                    title = getString(R.string.liked),
                                    items = likedSongs.map { it.toMediaItem() },
                                ),
                                playWhenReady = true,
                            )
                        }
                    }

                    "moe.rgsekai.sekaitune.WIDGET_PLAY_PLAYLIST" -> {
                        ColdStartTimer.addStage("Widget Action: Play Playlist (Bypassing Queue Restore)")
                        val playlistId = intent.getStringExtra(moe.rgsekai.sekaitune.widget.EXTRA_PLAYLIST_ID)
                        if (!playlistId.isNullOrBlank()) {
                            val playlist = database.playlist(playlistId).first()
                            val songs = database.playlistSongs(playlistId).first().map { it.song }
                            if (songs.isNotEmpty()) {
                                playQueue(
                                    ListQueue(
                                        title = playlist?.title ?: "Playlist",
                                        items = songs.map { it.toMediaItem() },
                                    ),
                                    playWhenReady = true,
                                )
                            }
                        }
                    }

                    "moe.rgsekai.sekaitune.WIDGET_PLAY_SONG" -> {
                        ColdStartTimer.addStage("Widget Action: Play Song (Bypassing Queue Restore)")
                        val songId = intent.getStringExtra(moe.rgsekai.sekaitune.widget.EXTRA_SONG_ID)
                        if (!songId.isNullOrBlank()) {
                            val song = database.song(songId).first()
                            if (song != null) {
                                playQueue(
                                    ListQueue(
                                        title = song.title,
                                        items = listOf(song.toMediaItem()),
                                    ),
                                    playWhenReady = true,
                                )
                            }
                        }
                    }

                    else -> {
                        ColdStartTimer.addStage("MusicService: Waiting for Queue Restore")
                        queueRestoreCompleted.first { it }
                        ColdStartTimer.addStage("MusicService: Queue Restore Done, Executing Action: $action")
                        when (action) {
                            moe.rgsekai.sekaitune.widget.ACTION_PLAY,
                            "moe.rgsekai.sekaitune.WIDGET_PLAY" -> {
                                if (player.mediaItemCount == 0) {
                                    val caps = connectivityManager.getNetworkCapabilities(connectivityManager.activeNetwork)
                                    val isOnline =
                                        moe.rgsekai.sekaitune.utils.isInternetAvailable(this@MusicService) &&
                                            caps?.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_INTERNET) == true &&
                                            caps.hasCapability(android.net.NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                                    if (!isOnline) {
                                        widgetUpdater.setBuffering(false)
                                        android.widget.Toast
                                            .makeText(
                                                this@MusicService,
                                                R.string.no_internet_connection,
                                                android.widget.Toast.LENGTH_SHORT,
                                            ).show()
                                        stopForegroundAndSelf()
                                    } else {
                                        val shuffleQueue =
                                            runCatching {
                                                kotlinx.coroutines.withTimeout(10_000L) {
                                                    val queue =
                                                        withContext(Dispatchers.IO) {
                                                            val localItems =
                                                                moe.rgsekai.sekaitune.playback.queues.HomeShuffleQueueResolver
                                                                    .loadLocalShuffleItems(database)
                                                            moe.rgsekai.sekaitune.playback.queues.HomeShuffleQueueResolver.resolveQueue(
                                                                database = database,
                                                                localItems = localItems,
                                                                ytItems = emptyList(),
                                                            )
                                                        }
                                                    queue?.also { playQueue(it, playWhenReady = true) }
                                                }
                                            }.onFailure { reportException(it) }.getOrNull()

                                        if (shuffleQueue == null) {
                                            widgetUpdater.setBuffering(false)
                                            android.widget.Toast
                                                .makeText(
                                                    this@MusicService,
                                                    R.string.nothing_to_play,
                                                    android.widget.Toast.LENGTH_SHORT,
                                                ).show()
                                            stopForegroundAndSelf()
                                        }
                                    }
                                } else {
                                    if (player.playbackState == Player.STATE_IDLE) {
                                        player.prepare()
                                    }
                                    player.play()
                                }
                            }

                            "moe.rgsekai.sekaitune.WIDGET_PLAY_PAUSE" -> {
                                ColdStartTimer.addStage("Widget Action: Play/Pause")
                                if (player.isPlaying) {
                                    player.pause()
                                } else {
                                    if (player.playbackState == Player.STATE_IDLE) {
                                        player.prepare()
                                    }
                                    player.play()
                                    ColdStartTimer.addStage("Widget Action: Play Execution")
                                }
                            }

                            "moe.rgsekai.sekaitune.WIDGET_SKIP_NEXT" -> {
                                if (player.hasNextMediaItem()) {
                                    player.seekToNext()
                                    player.prepare()
                                    player.play()
                                }
                            }

                            "moe.rgsekai.sekaitune.WIDGET_SKIP_PREV" -> {
                                if (player.hasPreviousMediaItem()) {
                                    player.seekToPrevious()
                                    player.prepare()
                                    player.play()
                                }
                            }

                            "moe.rgsekai.sekaitune.WIDGET_TOGGLE_LIKE" -> {
                                toggleLike()
                            }
                        }
                    }
                }
            }
        }

        ColdStartTimer.addStage("MusicService: Calling super.onStartCommand")
        try {
            super.onStartCommand(intent, flags, startId)
        } catch (e: Exception) {
            reportException(e)
        }
        ColdStartTimer.addStage("MusicService onStartCommand Exit")
        return START_NOT_STICKY
    }


    private fun buildPlaybackAudioStreamRequest(mediaId: String): moe.rgsekai.sekaitune.playback.stream.AudioStreamRequest {
        val lowDataModeActive = isLowDataModeActive()
        val cachedMeta = queueMediaMetadataCache[mediaId]
            ?: currentMediaMetadata.value?.takeIf { it.id == mediaId }
        val matchingItem = if (::player.isInitialized && android.os.Looper.myLooper() == android.os.Looper.getMainLooper()) {
            val count = player.mediaItemCount
            var found: androidx.media3.common.MediaItem? = null
            for (i in 0 until count) {
                val item = player.getMediaItemAt(i)
                if (item.mediaId == mediaId) {
                    found = item
                    break
                }
            }
            found
        } else null

        val title = cachedMeta?.title ?: matchingItem?.mediaMetadata?.title?.toString()
        val artists = cachedMeta?.artists?.mapNotNull { it.name }
            ?.ifEmpty { null }
            ?: listOfNotNull(matchingItem?.mediaMetadata?.artist?.toString())
        val duration = cachedMeta?.duration?.takeIf { it > 0 }

        return moe.rgsekai.sekaitune.playback.stream.AudioStreamRequest(
            mediaId = mediaId,
            quality = if (lowDataModeActive) moe.rgsekai.sekaitune.constants.AudioQuality.LOW else audioQuality,
            networkMetered = lowDataModeActive,
            purpose = moe.rgsekai.sekaitune.playback.stream.StreamPurpose.PLAYBACK,
            preferredStreamClient = preferredStreamClient,
            authState = YouTube.currentPlaybackAuthState(),
            targetTitle = title,
            targetArtists = artists,
            targetDurationSec = duration,
        )
    }

    private fun preResolveAudioStream(mediaId: String) {
        if (mediaId.isBlank() || mediaId.isLocalMediaId() || mediaId.startsWith("content://") || mediaId.startsWith("file://") || mediaId.startsWith("addon:") || mediaId.startsWith("webdav:")) return
        if (!::resolveAudioStreamUseCase.isInitialized) return
        val isMain = android.os.Looper.myLooper() == android.os.Looper.getMainLooper()
        val initialRequest = if (isMain) buildPlaybackAudioStreamRequest(mediaId) else null
        ioScope.launch {
            ColdStartTimer.addStage("Pre-Resolve Stream Start for $mediaId")
            val request = initialRequest ?: buildPlaybackAudioStreamRequest(mediaId)
            runCatching {
                resolveAudioStreamUseCase.preload(request)
            }.onSuccess {
                ColdStartTimer.addStage("Pre-Resolve Stream Success for $mediaId")
            }.onFailure { error ->
                ColdStartTimer.addStage("Pre-Resolve Stream Failure for $mediaId: ${error.message}")
                Timber.tag("MusicService").w(error, "Pre-resolving audio stream failed for %s", mediaId)
            }
        }
    }

    override fun onUpdateNotification(
        session: MediaSession,
        startInForegroundRequired: Boolean,
    ) {
        val keepInForeground = startInForegroundRequired || hasResumablePlaybackNotification()
        if (keepInForeground) ensureStartedAsForeground()
        runCatching { super.onUpdateNotification(session, keepInForeground) }
            .onFailure { reportException(it) }
    }

    // ── Widget Support ────────────────────────────────────────────────────────────

    fun updateWidget() {
        widgetUpdater.update()
    }

    inner class MusicBinder : Binder() {
        val service: MusicService
            get() = this@MusicService
    }

    companion object {
        internal fun shouldStopServiceOnTaskRemoved(
            stopMusicOnTaskClearEnabled: Boolean,
            isHostSessionActive: Boolean,
            isPlaybackInactive: Boolean,
        ): Boolean = (isHostSessionActive && isPlaybackInactive) || stopMusicOnTaskClearEnabled

        const val ROOT = "root"
        const val HOME = "home"
        const val HOME_QUICK_PICKS = "home_quick_picks"
        const val HOME_FORGOTTEN_FAVORITES = "home_forgotten_favorites"
        const val HOME_KEEP_LISTENING = "home_keep_listening"
        const val HOME_SUGGESTED_SONGS = "home_suggested_songs"
        const val HOME_MIXES_AND_RADIOS = "home_mixes_and_radios"
        const val QUICK_PICKS = "quick_picks"
        const val RECENT = "recent"
        const val LIKED = "liked"
        const val DOWNLOADED = "downloaded"
        const val SONG = "song"
        const val ARTIST = "artist"
        const val ALBUM = "album"
        const val PLAYLIST = "playlist"
        const val ONLINE_PLAYLIST = "online_playlist"

        private const val TAG = "MusicService"
        private const val AUDIO_EFFECT_INITIALIZATION_MAX_ATTEMPTS = 4
        private const val AUDIO_EFFECT_INITIALIZATION_RETRY_DELAY_MS = 250L
        private const val INFINITE_QUEUE_MAX_BOOTSTRAP_PAGES = 3
        const val CHANNEL_ID = "music_channel_01"
        const val NOTIFICATION_ID = 888
        const val AOD_FALLBACK_NOTIFICATION_ID = 899
        private const val AOD_NOTIFICATION_CHANNEL_ID = "aod_lockscreen_takeover"
        @Volatile
        var wasPreAttachedOnScreenOff: Boolean = false
            internal set
        @Volatile
        var lastSuccessfulLaunchPath: String = "unknown"
            internal set
        @Volatile
        var currentBinder: MusicBinder? = null
            internal set

        fun dismissLaunchOverlay() {
            currentBinder?.service?.removeLaunchOverlay("dismissLaunchOverlay")
        }
        private const val TOGETHER_NOTIFICATION_CHANNEL_ID = "together_room_events"
        private const val TOGETHER_PARTICIPANT_NOTIFICATION_ID = 891
        private const val TOGETHER_INACTIVITY_NOTIFICATION_ID = 892
        private const val TOGETHER_HOST_INACTIVITY_TIMEOUT_MS = 10 * 60 * 1000L
        const val ERROR_CODE_NO_STREAM = 1000001
        const val CHUNK_LENGTH = 8 * 1024 * 1024L
        val RETRYABLE_STREAM_RESPONSE_CODES = setOf(403, 404, 410, 416)
        const val MAX_CONSECUTIVE_ERR = 5
        const val AUDIO_ROUTE_CHANGE_DEBOUNCE_MS = 350L
        const val AUDIO_EFFECT_ROUTE_REBIND_DELAY_MS = 200L
        const val AUDIO_ROUTE_RECOVERY_MIN_INTERVAL_MS = 1_500L
        const val AUDIO_ROUTE_RECOVERY_RESUME_DELAY_MS = 150L
        const val DEVICE_MUTE_PLAYBACK_NOTICE_INTERVAL_MS = 1_200L
        const val MIN_AUDIO_FOCUS_VOLUME_FACTOR = 0.2f
        const val MIN_AUDIO_NORMALIZATION_FACTOR = 0.25f
        const val MAX_AUDIO_NORMALIZATION_FACTOR = 1.414f
        const val EFFECTIVE_VOLUME_RAMP_FRAME_MS = 16L
        const val EFFECTIVE_VOLUME_RAMP_UP_MS = 350L
        const val EFFECTIVE_VOLUME_RAMP_DOWN_MS = 180L
        const val EFFECTIVE_VOLUME_RAMP_MIN_DELTA = 0.015f
        const val MIN_CROSSFADE_DURATION_MS = 500L
        const val CROSSFADE_END_GUARD_MS = 150L
        const val CROSSFADE_PREPARE_AHEAD_MS = 30_000L
        const val CROSSFADE_READY_TIMEOUT_MS = 5_000L
        const val CROSSFADE_HANDOFF_READY_TIMEOUT_MS = 5_000L
        const val CROSSFADE_HANDOFF_BUFFER_MS = 5_000L
        const val CROSSFADE_HANDOFF_SEEK_GUARD_MS = 750L
        const val CROSSFADE_MIN_BUFFER_BEFORE_START_MS = 5_000L
        const val CROSSFADE_MAX_BUFFER_BEFORE_START_MS = 12_500L
        const val PRIMARY_MIN_BUFFER_MS = 20_000
        const val PRIMARY_MAX_BUFFER_MS = 60_000
        const val PRIMARY_BUFFER_FOR_PLAYBACK_MS = 150
        const val PRIMARY_BUFFER_FOR_PLAYBACK_AFTER_REBUFFER_MS = 1_000
        const val CROSSFADE_MIN_BUFFER_MS = 15_000
        const val CROSSFADE_MAX_BUFFER_MS = 45_000
        const val CROSSFADE_FRAME_MS = 32L
        const val MIN_AUDIBLE_EFFECTIVE_VOLUME = 0.01f
        const val STUCK_MUTED_VOLUME_EPSILON = 0.001f
        const val AUDIBLE_PLAYBACK_VOLUME_CHECK_MS = 2_000L
        private const val TAG_AUTOMIX = "AutomixHandoff"
        private const val AUTOMIX_HANDOFF_TIMEOUT_MS = 4_000L

        private val matchedCatalogIds = ConcurrentHashMap<String, String>()

        fun getMatchedCatalogId(mediaId: String): String? = matchedCatalogIds[mediaId]
        fun setMatchedCatalogId(mediaId: String, catalogId: String) {
            matchedCatalogIds[mediaId] = catalogId
        }
        fun clearMatchedCatalogId(mediaId: String) {
            matchedCatalogIds.remove(mediaId)
        }
    }
}




