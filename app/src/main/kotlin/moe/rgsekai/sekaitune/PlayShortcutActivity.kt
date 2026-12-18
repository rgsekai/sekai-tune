/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune

import android.app.Activity
import android.app.SearchManager
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.util.Log
import androidx.core.content.ContextCompat
import moe.rgsekai.sekaitune.playback.MusicService
import moe.rgsekai.sekaitune.widget.ACTION_PLAY

class PlayShortcutActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        if (intent?.action == ACTION_MEDIA_PLAY_FROM_SEARCH) {
            val query =
                (
                    intent.getStringExtra(SearchManager.QUERY)
                        ?: intent.getStringExtra(EXTRA_MEDIA_TITLE)
                        ?: ""
                ).trim()
            if (query.isNotBlank()) {
                val forwardIntent = Intent(intent).setClass(this, MainActivity::class.java)
                runCatching {
                    startActivity(forwardIntent)
                }.onFailure { error ->
                    Log.e(TAG, "Failed to forward voice search to MainActivity", error)
                }
                finishWithoutAnimation()
                return
            }
        }

        val serviceIntent = Intent(ACTION_PLAY).setClass(this, MusicService::class.java)
        runCatching {
            ContextCompat.startForegroundService(this, serviceIntent)
        }.onFailure { error ->
            Log.e(TAG, "Failed to start playback service from shortcut", error)
        }

        finishWithoutAnimation()
    }

    private fun finishWithoutAnimation() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            overrideActivityTransition(OVERRIDE_TRANSITION_OPEN, 0, 0)
            overrideActivityTransition(OVERRIDE_TRANSITION_CLOSE, 0, 0)
        } else {
            @Suppress("DEPRECATION")
            overridePendingTransition(0, 0)
        }

        finish()
    }

    companion object {
        private const val TAG = "PlayShortcutActivity"
        private const val ACTION_MEDIA_PLAY_FROM_SEARCH = "android.media.action.MEDIA_PLAY_FROM_SEARCH"
        private const val EXTRA_MEDIA_TITLE = "android.intent.extra.TITLE"
    }
}
