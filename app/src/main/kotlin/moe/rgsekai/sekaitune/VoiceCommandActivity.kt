/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.util.TypedValue
import android.view.Gravity
import android.widget.FrameLayout
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.result.contract.ActivityResultContracts
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import moe.rgsekai.sekaitune.constants.VoiceCommandEnabledKey
import moe.rgsekai.sekaitune.playback.MusicService
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.get
import moe.rgsekai.sekaitune.widget.ACTION_PAUSE
import moe.rgsekai.sekaitune.widget.ACTION_PLAY
import java.util.Locale

class VoiceCommandActivity : ComponentActivity() {
    private val mainHandler = Handler(Looper.getMainLooper())
    private var speechRecognizer: SpeechRecognizer? = null
    private var isListening = false
    private var isFinished = false

    private val timeoutRunnable =
        Runnable {
            if (!isFinished) {
                cleanupRecognizer()
                showToast(R.string.voice_command_not_understood)
                finishWithoutAnimation()
            }
        }

    private val permissionLauncher =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
            if (granted) {
                startListening()
            } else {
                finishWithoutAnimation()
            }
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(createListeningView())

        if (savedInstanceState == null) {
            lifecycleScope.launch {
                val enabled = withContext(Dispatchers.IO) { dataStore.get(VoiceCommandEnabledKey, false) }
                if (!enabled) {
                    finishWithoutAnimation()
                    return@launch
                }
                beginPermissionFlow()
            }
        }
    }

    override fun onPause() {
        super.onPause()
        val wasListening = isListening
        cleanupRecognizer()
        if (wasListening && !isFinishing) {
            finishWithoutAnimation()
        }
    }

    override fun onDestroy() {
        cleanupRecognizer()
        super.onDestroy()
    }

    private fun beginPermissionFlow() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED) {
            startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    private fun startListening() {
        if (isFinished || isFinishing || isDestroyed) return

        val useOnDevice =
            Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
                SpeechRecognizer.isOnDeviceRecognitionAvailable(this)
        val useFallback = !useOnDevice && SpeechRecognizer.isRecognitionAvailable(this)

        if (!useOnDevice && !useFallback) {
            showToast(R.string.voice_command_unavailable)
            finishWithoutAnimation()
            return
        }

        val recognizer =
            runCatching {
                if (useOnDevice && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
                    SpeechRecognizer.createOnDeviceSpeechRecognizer(this)
                } else {
                    SpeechRecognizer.createSpeechRecognizer(this)
                }
            }.getOrNull()

        if (recognizer == null) {
            showToast(R.string.voice_command_unavailable)
            finishWithoutAnimation()
            return
        }

        speechRecognizer = recognizer
        recognizer.setRecognitionListener(
            object : RecognitionListener {
                override fun onReadyForSpeech(params: Bundle?) = Unit

                override fun onBeginningOfSpeech() = Unit

                override fun onRmsChanged(rmsdB: Float) = Unit

                override fun onBufferReceived(buffer: ByteArray?) = Unit

                override fun onEndOfSpeech() = Unit

                override fun onError(error: Int) {
                    if (isFinished) return
                    cleanupRecognizer()
                    showToast(R.string.voice_command_not_understood)
                    finishWithoutAnimation()
                }

                override fun onResults(results: Bundle?) {
                    if (isFinished) return
                    val matches =
                        results
                            ?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                            .orEmpty()
                    handleRecognitionResults(matches)
                    cleanupRecognizer()
                    finishWithoutAnimation()
                }

                override fun onPartialResults(partialResults: Bundle?) = Unit

                override fun onEvent(
                    eventType: Int,
                    params: Bundle?,
                ) = Unit
            },
        )

        val recognizerIntent =
            Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
                putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
                putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 5)
                putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, false)
                if (!useOnDevice) {
                    putExtra(RecognizerIntent.EXTRA_PREFER_OFFLINE, true)
                }
            }

        isListening = true
        mainHandler.postDelayed(timeoutRunnable, LISTEN_TIMEOUT_MS)
        runCatching {
            recognizer.startListening(recognizerIntent)
        }.onFailure {
            cleanupRecognizer()
            showToast(R.string.voice_command_not_understood)
            finishWithoutAnimation()
        }
    }

    private fun handleRecognitionResults(matches: List<String>) {
        val normalized = matches.map { it.lowercase(Locale.ROOT) }
        when {
            normalized.any { it.contains("pause") || it.contains("stop") } -> {
                runCatching {
                    startService(Intent(ACTION_PAUSE).setClass(this, MusicService::class.java))
                }
            }

            normalized.any { it.contains("play") } -> {
                runCatching {
                    ContextCompat.startForegroundService(
                        this,
                        Intent(ACTION_PLAY).setClass(this, MusicService::class.java),
                    )
                }
            }

            else -> {
                showToast(R.string.voice_command_not_understood)
            }
        }
    }

    private fun cleanupRecognizer() {
        mainHandler.removeCallbacks(timeoutRunnable)
        isListening = false
        speechRecognizer?.runCatching { destroy() }
        speechRecognizer = null
    }

    private fun showToast(messageResId: Int) {
        Toast.makeText(this, messageResId, Toast.LENGTH_SHORT).show()
    }

    private fun finishWithoutAnimation() {
        isFinished = true
        finish()
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }
    }

    private fun createListeningView(): FrameLayout {
        val dp = resources.displayMetrics.density
        val pill =
            TextView(this).apply {
                text = getString(R.string.voice_command_listening)
                setTextColor(Color.WHITE)
                setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
                setPadding(
                    (20 * dp).toInt(),
                    (12 * dp).toInt(),
                    (20 * dp).toInt(),
                    (12 * dp).toInt(),
                )
                background =
                    GradientDrawable().apply {
                        setColor(Color.argb(220, 24, 24, 28))
                        cornerRadius = 24 * dp
                    }
            }
        return FrameLayout(this).apply {
            addView(
                pill,
                FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    FrameLayout.LayoutParams.WRAP_CONTENT,
                    Gravity.CENTER,
                ),
            )
        }
    }

    companion object {
        private const val LISTEN_TIMEOUT_MS = 5_000L
    }
}
