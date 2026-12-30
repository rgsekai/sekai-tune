/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekaitune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.aod

import android.app.KeyguardManager
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.ServiceConnection
import android.graphics.Color as AndroidColor
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.view.WindowManager
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.lifecycleScope
import dagger.hilt.android.AndroidEntryPoint
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import moe.rgsekai.sekaitune.constants.LockScreenAnimatedArtworkKey
import moe.rgsekai.sekaitune.constants.LockScreenKeepAwakeKey
import moe.rgsekai.sekaitune.constants.LockScreenLargeClockKey
import moe.rgsekai.sekaitune.constants.LockScreenQuickActionsKey
import moe.rgsekai.sekaitune.constants.LockScreenTallArtworkKey
import moe.rgsekai.sekaitune.constants.LockscreenAodEnabledKey
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.link.LinkPlayer
import moe.rgsekai.sekaitune.playback.MusicService
import moe.rgsekai.sekaitune.playback.PlayerConnection
import moe.rgsekai.sekaitune.ui.theme.SekaiTuneTheme
import moe.rgsekai.sekaitune.utils.rememberPreference
import javax.inject.Inject

@AndroidEntryPoint
class AodLockscreenActivity : ComponentActivity() {

    companion object {
        @Volatile
        var isShowing: Boolean = false
            internal set

        @Volatile
        var dismissedWhileLocked: Boolean = false
            internal set

        @Volatile
        var lyricsOpen: Boolean = false
            internal set
    }

    @Inject
    lateinit var database: MusicDatabase

    private var playerConnection by mutableStateOf<PlayerConnection?>(null)
    private var isMusicServiceBound = false
    private var unlockCancels by mutableIntStateOf(0)

    private var torchOn by mutableStateOf(false)
    private var torchCamera: String? = null
    private val cameraManager by lazy { getSystemService(CAMERA_SERVICE) as? CameraManager }
    private val torchCallback = object : CameraManager.TorchCallback() {
        override fun onTorchModeChanged(cameraId: String, enabled: Boolean) {
            if (cameraId == torchCamera) torchOn = enabled
        }
    }

    private var unlockReceiverRegistered = false
    private val unlockReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) {
            if (intent.action == Intent.ACTION_USER_PRESENT) {
                dismissedWhileLocked = false
                finishQuietly()
            }
        }
    }

    private val serviceConnection =
        object : ServiceConnection {
            override fun onServiceConnected(
                name: ComponentName?,
                service: IBinder?,
            ) {
                isMusicServiceBound = true
                if (service is MusicService.MusicBinder) {
                    if (playerConnection == null) {
                        playerConnection =
                            LinkPlayer.current()
                                ?: PlayerConnection(
                                    this@AodLockscreenActivity,
                                    service,
                                    database,
                                    lifecycleScope,
                                )
                    }
                }
            }

            override fun onServiceDisconnected(name: ComponentName?) {
                isMusicServiceBound = false
                playerConnection = null
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isShowing = true
        applyLockscreenFlags()
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AndroidColor.TRANSPARENT),
        )
        window.setBackgroundDrawableResource(android.R.color.black)
        hideSystemBars()

        AodLogger.log(this, "AodLockscreenActivity.onCreate() - isShowing=true")
        MusicService.dismissLaunchOverlay()

        if (!keyguardLocked()) {
            finishQuietly()
            return
        }

        ContextCompat.registerReceiver(
            this,
            unlockReceiver,
            IntentFilter(Intent.ACTION_USER_PRESENT),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        unlockReceiverRegistered = true
        torchCamera = findTorchCamera()
        if (torchCamera != null) {
            runCatching {
                cameraManager?.registerTorchCallback(torchCallback, Handler(Looper.getMainLooper()))
            }
        }

        val directBinder = MusicService.currentBinder
        playerConnection =
            LinkPlayer.current()
                ?: directBinder?.let {
                    PlayerConnection(
                        this@AodLockscreenActivity,
                        it,
                        database,
                        lifecycleScope,
                    )
                }

        setContent {
            val (enabled) = rememberPreference(LockscreenAodEnabledKey, defaultValue = false)
            val (largeClock) = rememberPreference(LockScreenLargeClockKey, defaultValue = true)
            val (animatedArtwork) = rememberPreference(LockScreenAnimatedArtworkKey, defaultValue = true)
            val (tallArtwork) = rememberPreference(LockScreenTallArtworkKey, defaultValue = true)
            val (quickActions) = rememberPreference(LockScreenQuickActionsKey, defaultValue = true)
            val (keepAwake) = rememberPreference(LockScreenKeepAwakeKey, defaultValue = false)

            LaunchedEffect(enabled) {
                if (!enabled) finishQuietly()
            }
            DisposableEffect(keepAwake) {
                if (keepAwake) window.addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON)
                onDispose { window.clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON) }
            }
            BackHandler { dismissToSystemLockScreen() }

            SekaiTuneTheme(darkTheme = true) {
                AodLockscreenScreen(
                    playerConnection = playerConnection,
                    unlockCancels = unlockCancels,
                    largeClock = largeClock,
                    animatedArtwork = animatedArtwork,
                    tallArtwork = tallArtwork,
                    quickActions = quickActions,
                    torchAvailable = torchCamera != null,
                    torchOn = torchOn,
                    onToggleTorch = ::toggleTorch,
                    onOpenApp = ::openApp,
                    onUnlock = ::requestUnlock,
                )
            }
        }

        lifecycleScope.launch(Dispatchers.Main.immediate) {
            bindService(
                Intent(this@AodLockscreenActivity, MusicService::class.java),
                serviceConnection,
                Context.BIND_AUTO_CREATE,
            )
        }
    }

    override fun onStart() {
        super.onStart()
        isShowing = true
    }

    override fun onResume() {
        super.onResume()
        isShowing = true
        val now = System.currentTimeMillis()
        val t0 = AodLogger.screenOffTimeMs
        val latencyStr = if (t0 > 0) "${now - t0} ms" else "unknown"
        val path = MusicService.lastSuccessfulLaunchPath
        val preAttached = MusicService.wasPreAttachedOnScreenOff
        AodLogger.log(this, "AodLockscreenActivity.onResume() - isShowing=true | latency from SCREEN_OFF: $latencyStr | preAttached: $preAttached | launchPath: $path")
        MusicService.dismissLaunchOverlay()
        (getSystemService(Context.NOTIFICATION_SERVICE) as? NotificationManager)?.cancel(MusicService.AOD_FALLBACK_NOTIFICATION_ID)
        applyLockscreenFlags()
        hideSystemBars()
        if (!keyguardLocked()) finishQuietly()
    }

    override fun onPause() {
        super.onPause()
        isShowing = false
        AodLogger.log(this, "AodLockscreenActivity.onPause() - isShowing=false")
    }

    override fun onStop() {
        super.onStop()
        isShowing = false
        AodLogger.log(this, "AodLockscreenActivity.onStop() - isShowing=false")
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        AodLogger.log(this, "AodLockscreenActivity.onNewIntent()")
        applyLockscreenFlags()
        hideSystemBars()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        applyLockscreenFlags()
        hideSystemBars()
    }

    override fun onDestroy() {
        super.onDestroy()
        isShowing = false
        AodLogger.log(this, "AodLockscreenActivity.onDestroy() - isShowing=false")
        if (unlockReceiverRegistered) {
            runCatching { unregisterReceiver(unlockReceiver) }
            unlockReceiverRegistered = false
        }
        if (torchCamera != null) {
            runCatching { cameraManager?.unregisterTorchCallback(torchCallback) }
        }
        MusicService.currentBinder?.service?.updatePreAttachedOverlay()
        if (isMusicServiceBound) {
            try {
                unbindService(serviceConnection)
            } catch (_: Exception) {
            }
            isMusicServiceBound = false
        }
    }

    private fun keyguardLocked(): Boolean =
        (getSystemService(KEYGUARD_SERVICE) as? KeyguardManager)?.isKeyguardLocked == true

    private fun requestUnlock() = requestUnlock(then = null)

    private fun openApp() {
        val launch = packageManager.getLaunchIntentForPackage(packageName)
            ?.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
            ?: return
        requestUnlock(then = { runCatching { startActivity(launch) } })
    }

    private fun requestUnlock(then: (() -> Unit)?) {
        val keyguard = getSystemService(KEYGUARD_SERVICE) as? KeyguardManager
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O_MR1 || keyguard == null || !keyguard.isKeyguardLocked) {
            then?.invoke()
            dismissToSystemLockScreen()
            return
        }
        keyguard.requestDismissKeyguard(
            this,
            object : KeyguardManager.KeyguardDismissCallback() {
                override fun onDismissSucceeded() {
                    dismissedWhileLocked = false
                    then?.invoke()
                    finishQuietly()
                }

                override fun onDismissCancelled() {
                    unlockCancels++
                }

                override fun onDismissError() {
                    then?.invoke()
                    dismissToSystemLockScreen()
                }
            },
        )
    }

    private fun dismissToSystemLockScreen() {
        dismissedWhileLocked = true
        finishQuietly()
    }

    private fun findTorchCamera(): String? = runCatching {
        val manager = cameraManager ?: return null
        manager.cameraIdList.firstOrNull { id ->
            val traits = manager.getCameraCharacteristics(id)
            traits.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                traits.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
        }
    }.getOrNull()

    private fun toggleTorch() {
        val id = torchCamera ?: return
        runCatching { cameraManager?.setTorchMode(id, !torchOn) }
    }

    private fun applyLockscreenFlags() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true)
        } else {
            @Suppress("DEPRECATION")
            window.addFlags(WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED)
        }
    }

    private fun hideSystemBars() {
        WindowCompat.setDecorFitsSystemWindows(window, false)
        WindowCompat.getInsetsController(window, window.decorView).apply {
            systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            hide(WindowInsetsCompat.Type.navigationBars())
        }
    }

    private fun finishQuietly() {
        if (isFinishing || isDestroyed) return
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }
}
