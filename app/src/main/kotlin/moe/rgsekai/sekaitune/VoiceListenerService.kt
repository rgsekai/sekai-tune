/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune

import android.Manifest
import android.annotation.SuppressLint
import android.app.ForegroundServiceStartNotAllowedException
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.ServiceConnection
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.media.AudioFormat
import android.media.AudioRecord
import android.media.MediaRecorder
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import androidx.datastore.preferences.core.edit
import androidx.media3.common.Player
import com.k2fsa.sherpa.onnx.FeatureConfig
import com.k2fsa.sherpa.onnx.KeywordSpotter
import com.k2fsa.sherpa.onnx.KeywordSpotterConfig
import com.k2fsa.sherpa.onnx.OnlineModelConfig
import com.k2fsa.sherpa.onnx.OnlineStream
import com.k2fsa.sherpa.onnx.OnlineTransducerModelConfig
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.constants.VoiceCommandEnabledKey
import moe.rgsekai.sekaitune.playback.MusicService
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.widget.ACTION_PAUSE
import moe.rgsekai.sekaitune.widget.ACTION_PLAY
import moe.rgsekai.sekaitune.widget.ACTION_SKIP_NEXT
import timber.log.Timber
import java.util.concurrent.atomic.AtomicBoolean

class VoiceListenerService : Service() {
    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val mainHandler = Handler(Looper.getMainLooper())
    private val isRunning = AtomicBoolean(false)

    @Volatile
    private var audioRecord: AudioRecord? = null

    @Volatile
    private var keywordSpotter: KeywordSpotter? = null

    @Volatile
    private var onlineStream: OnlineStream? = null

    private var workerThread: Thread? = null
    private var lastTriggerAtMs = 0L

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(
        intent: Intent?,
        flags: Int,
        startId: Int,
    ): Int {
        logDebug(this, "onStartCommand action=${intent?.action} startId=$startId")
        if (intent?.action == ACTION_STOP) {
            serviceScope.launch {
                runCatching { dataStore.edit { it[VoiceCommandEnabledKey] = false } }
            }
            stopSelfCleanly()
            return START_NOT_STICKY
        }

        if (!hasRecordAudioPermission()) {
            logDebug(this, "RECORD_AUDIO permission missing; disabling voice listener")
            serviceScope.launch {
                runCatching { dataStore.edit { it[VoiceCommandEnabledKey] = false } }
            }
            stopSelf()
            return START_NOT_STICKY
        }

        logDebug(this, "calling startAsMicrophoneForeground()")
        startAsMicrophoneForeground()
        logDebug(this, "startAsMicrophoneForeground() done; calling startListeningIfNeeded()")
        startListeningIfNeeded()
        return START_NOT_STICKY
    }

    override fun onDestroy() {
        logDebug(this, "onDestroy()")
        stopListening()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startAsMicrophoneForeground() {
        ensureNotificationChannel()
        val contentIntent =
            PendingIntent.getActivity(
                this,
                0,
                Intent(this, MainActivity::class.java),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val stopIntent =
            PendingIntent.getService(
                this,
                1,
                Intent(this, VoiceListenerService::class.java).setAction(ACTION_STOP),
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE,
            )
        val notification =
            NotificationCompat
                .Builder(this, CHANNEL_ID)
                .setSmallIcon(R.drawable.mic)
                .setContentTitle(getString(R.string.voice_listener_notification_title))
                .setContentIntent(contentIntent)
                .setOngoing(true)
                .setOnlyAlertOnce(true)
                .setPriority(NotificationCompat.PRIORITY_LOW)
                .addAction(0, getString(R.string.voice_listener_stop), stopIntent)
                .build()

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            startForeground(
                NOTIFICATION_ID,
                notification,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE,
            )
        } else {
            startForeground(NOTIFICATION_ID, notification)
        }
    }

    private fun ensureNotificationChannel() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) return
        val manager = getSystemService(NotificationManager::class.java) ?: return
        if (manager.getNotificationChannel(CHANNEL_ID) != null) return
        val channel =
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.voice_command_title),
                NotificationManager.IMPORTANCE_LOW,
            )
        manager.createNotificationChannel(channel)
    }

    private fun startListeningIfNeeded() {
        if (!isRunning.compareAndSet(false, true)) {
            logDebug(this, "startListeningIfNeeded: already running")
            return
        }

        logDebug(this, "spawning VoiceListenerAudioThread")
        workerThread =
            Thread({
                runCatching {
                    runKeywordLoop()
                }.onFailure { error ->
                    logDebug(this, "runKeywordLoop FAILED: ${error::class.java.name}: ${error.message}\n${error.stackTraceToString()}")
                    Timber.tag(TAG).e(error, "VoiceListenerService audio loop failed")
                    serviceScope.launch {
                        runCatching { dataStore.edit { it[VoiceCommandEnabledKey] = false } }
                    }
                    mainHandler.post {
                        android.widget.Toast
                            .makeText(
                                this@VoiceListenerService,
                                error.message ?: "Voice listener failed to start",
                                android.widget.Toast.LENGTH_SHORT,
                            ).show()
                    }
                }
                releaseAudioAndRecognizer()
                if (isRunning.getAndSet(false)) {
                    mainHandler.post { stopSelfCleanly() }
                }
            }, "VoiceListenerAudioThread").apply { start() }
    }

    @SuppressLint("MissingPermission")
    private fun runKeywordLoop() {
        logDebug(this, "runKeywordLoop: creating KeywordSpotter")
        val spotter = createKeywordSpotter()
        logDebug(this, "runKeywordLoop: KeywordSpotter created; calling createStream()")
        val stream = spotter.createStream()
        logDebug(this, "runKeywordLoop: OnlineStream created")
        keywordSpotter = spotter
        onlineStream = stream

        val minBufferBytes =
            AudioRecord.getMinBufferSize(
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
            ).coerceAtLeast(SAMPLE_RATE / 5 * 2)
        logDebug(this, "runKeywordLoop: creating AudioRecord minBufferBytes=$minBufferBytes")

        val recorder =
            AudioRecord(
                MediaRecorder.AudioSource.MIC,
                SAMPLE_RATE,
                AudioFormat.CHANNEL_IN_MONO,
                AudioFormat.ENCODING_PCM_16BIT,
                minBufferBytes,
            )
        logDebug(this, "runKeywordLoop: AudioRecord state=${recorder.state}")
        if (recorder.state != AudioRecord.STATE_INITIALIZED) {
            recorder.release()
            throw IllegalStateException("AudioRecord failed to initialize")
        }
        audioRecord = recorder

        val chunkSamples = (SAMPLE_RATE * 0.1).toInt()
        val pcmBuffer = ShortArray(chunkSamples)
        val floatBuffer = FloatArray(chunkSamples)

        logDebug(this, "runKeywordLoop: calling startRecording()")
        recorder.startRecording()
        logDebug(this, "runKeywordLoop: recording started, entering read loop")
        var loopCount = 0L
        while (isRunning.get()) {
            if (!hasRecordAudioPermission()) {
                logDebug(this, "RECORD_AUDIO revoked while listening")
                serviceScope.launch {
                    runCatching { dataStore.edit { it[VoiceCommandEnabledKey] = false } }
                }
                break
            }

            val read = recorder.read(pcmBuffer, 0, pcmBuffer.size)
            if (loopCount == 0L) {
                logDebug(this, "runKeywordLoop: first AudioRecord.read returned $read")
            }
            if (read < 0) {
                logDebug(this, "AudioRecord.read returned error $read")
                break
            }
            if (read == 0) continue

            for (i in 0 until read) {
                floatBuffer[i] = pcmBuffer[i] / 32768.0f
            }
            val samples = if (read == floatBuffer.size) floatBuffer else floatBuffer.copyOf(read)
            if (loopCount < 15L) logDebug(this, "loop=$loopCount: acceptWaveform($read)")
            stream.acceptWaveform(samples = samples, sampleRate = SAMPLE_RATE)

            var decodeCount = 0
            while (spotter.isReady(stream)) {
                if (loopCount < 15L) logDebug(this, "loop=$loopCount: decode #$decodeCount start")
                spotter.decode(stream)
                if (loopCount < 15L) logDebug(this, "loop=$loopCount: decode #$decodeCount end")
                decodeCount++
            }

            if (loopCount < 15L) logDebug(this, "loop=$loopCount: getResult start (decodes=$decodeCount)")
            val keyword = spotter.getResult(stream).keyword
            if (loopCount < 15L) logDebug(this, "loop=$loopCount: getResult end keyword='$keyword'")
            loopCount++
            if (loopCount % 50L == 0L) {
                logDebug(this, "runKeywordLoop: alive heartbeat loopCount=$loopCount")
            }
            if (keyword.isNotBlank()) {
                logDebug(this, "runKeywordLoop: matched keyword='$keyword'")
                spotter.reset(stream)
                handleKeywordMatch(keyword)
            }
        }
    }

    private fun createKeywordSpotter(): KeywordSpotter {
        val modelDir = ensureModelFilesOnDisk()
        Timber.tag(TAG).i("Creating KeywordSpotter from %s", modelDir.absolutePath)
        val modelConfig =
            OnlineModelConfig(
                transducer =
                    OnlineTransducerModelConfig(
                        encoder = java.io.File(modelDir, "encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx").absolutePath,
                        decoder = java.io.File(modelDir, "decoder-epoch-12-avg-2-chunk-16-left-64.onnx").absolutePath,
                        joiner = java.io.File(modelDir, "joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx").absolutePath,
                    ),
                tokens = java.io.File(modelDir, "tokens.txt").absolutePath,
                numThreads = 1,
                modelType = "zipformer2",
            )
        val config =
            KeywordSpotterConfig(
                featConfig = FeatureConfig(sampleRate = SAMPLE_RATE, featureDim = 80),
                modelConfig = modelConfig,
                keywordsFile = java.io.File(modelDir, "keywords.txt").absolutePath,
            )
        return KeywordSpotter(config = config)
    }

    private fun ensureModelFilesOnDisk(): java.io.File {
        val targetDir = java.io.File(filesDir, MODEL_DIR)
        if (!targetDir.exists()) {
            targetDir.mkdirs()
        }
        val files =
            listOf(
                "encoder-epoch-12-avg-2-chunk-16-left-64.int8.onnx",
                "decoder-epoch-12-avg-2-chunk-16-left-64.onnx",
                "joiner-epoch-12-avg-2-chunk-16-left-64.int8.onnx",
                "tokens.txt",
                "keywords.txt",
            )
        for (name in files) {
            val outFile = java.io.File(targetDir, name)
            val assetBytes = assets.open("$MODEL_DIR/$name").use { it.readBytes() }
            if (!outFile.exists() || outFile.length() != assetBytes.size.toLong()) {
                outFile.writeBytes(assetBytes)
            }
        }
        return targetDir
    }

    private fun handleKeywordMatch(keyword: String) {
        val now = System.currentTimeMillis()
        if (now - lastTriggerAtMs < TRIGGER_COOLDOWN_MS) return
        lastTriggerAtMs = now

        Timber.tag(TAG).i("Detected keyword: %s", keyword)
        when {
            keyword.contains("PA U SE") -> {
                mainHandler.post { dispatchMusicCommand(ACTION_PAUSE, preferForeground = false) }
            }

            keyword.contains("PLAY") -> {
                mainHandler.post { dispatchMusicCommand(ACTION_PLAY, preferForeground = true) }
            }

            keyword.contains("NEXT") -> {
                mainHandler.post { dispatchMusicCommand(ACTION_SKIP_NEXT, preferForeground = false) }
            }
        }
    }

    private fun dispatchMusicCommand(
        action: String,
        preferForeground: Boolean,
    ) {
        val serviceIntent = Intent(action).setClass(this, MusicService::class.java)
        try {
            if (preferForeground) {
                ContextCompat.startForegroundService(this, serviceIntent)
            } else {
                startService(serviceIntent)
            }
        } catch (error: Exception) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S && error is ForegroundServiceStartNotAllowedException) {
                Timber.tag(TAG).w(error, "FGS start blocked for %s; falling back to bound MusicService", action)
            } else {
                Timber.tag(TAG).w(error, "Service start failed for %s; falling back to bound MusicService", action)
            }
            bindAndExecuteMusicCommand(action)
        }
    }

    private fun bindAndExecuteMusicCommand(action: String) {
        val connection =
            object : ServiceConnection {
                override fun onServiceConnected(
                    name: ComponentName?,
                    binder: IBinder?,
                ) {
                    val service = (binder as? MusicService.MusicBinder)?.service
                    if (service != null) {
                        val player = service.player
                        when (action) {
                            ACTION_PLAY -> {
                                if (player.playbackState == Player.STATE_IDLE) {
                                    player.prepare()
                                }
                                player.play()
                            }

                            ACTION_PAUSE -> {
                                if (player.isPlaying) {
                                    player.pause()
                                }
                            }

                            ACTION_SKIP_NEXT -> {
                                if (player.hasNextMediaItem()) {
                                    player.seekToNext()
                                    player.prepare()
                                    player.play()
                                }
                            }
                        }
                    }
                    runCatching { unbindService(this) }
                }

                override fun onServiceDisconnected(name: ComponentName?) = Unit
            }
        runCatching {
            bindService(Intent(this, MusicService::class.java), connection, Context.BIND_AUTO_CREATE)
        }.onFailure { error ->
            Timber.tag(TAG).e(error, "Bound fallback failed for %s", action)
        }
    }

    private fun stopListening() {
        isRunning.set(false)
        workerThread?.interrupt()
        workerThread = null
        releaseAudioAndRecognizer()
    }

    private fun releaseAudioAndRecognizer() {
        audioRecord?.runCatching {
            if (recordingState == AudioRecord.RECORDSTATE_RECORDING) {
                stop()
            }
            release()
        }
        audioRecord = null

        onlineStream?.runCatching { release() }
        onlineStream = null

        keywordSpotter?.runCatching { release() }
        keywordSpotter = null
    }

    private fun stopSelfCleanly() {
        stopListening()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
            stopForeground(STOP_FOREGROUND_REMOVE)
        } else {
            @Suppress("DEPRECATION")
            stopForeground(true)
        }
        stopSelf()
    }

    private fun hasRecordAudioPermission(): Boolean =
        ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED

    companion object {
        private const val TAG = "VoiceListenerService"
        private const val CHANNEL_ID = "voice_listener_channel"
        private const val NOTIFICATION_ID = 9042
        private const val SAMPLE_RATE = 16000
        private const val TRIGGER_COOLDOWN_MS = 800L
        private const val MODEL_DIR = "sherpa-onnx-kws"
        const val ACTION_STOP = "moe.rgsekai.sekaitune.VOICE_LISTENER_STOP"

        fun start(context: Context) {
            logDebug(context, "VoiceListenerService.start() called")
            val intent = Intent(context, VoiceListenerService::class.java)
            ContextCompat.startForegroundService(context, intent)
        }

        fun stop(context: Context) {
            logDebug(context, "VoiceListenerService.stop() called")
            val intent = Intent(context, VoiceListenerService::class.java)
            context.stopService(intent)
        }

        fun logDebug(
            context: Context,
            message: String,
        ) {
            Timber.tag(TAG).i(message)
            runCatching {
                val ts = java.text.SimpleDateFormat("HH:mm:ss.SSS", java.util.Locale.US).format(java.util.Date())
                val line = "[$ts] $message\n"
                val extDir = context.getExternalFilesDir(null)
                val logFile = java.io.File(extDir ?: context.filesDir, "voice_debug.log")
                java.io.FileOutputStream(logFile, true).use { fos ->
                    fos.write(line.toByteArray(Charsets.UTF_8))
                    fos.flush()
                }
            }
        }
    }
}
