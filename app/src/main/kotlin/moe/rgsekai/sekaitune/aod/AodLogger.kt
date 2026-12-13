/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.aod

import android.content.Context
import android.util.Log

object AodLogger {
    private const val TAG = "AodLockscreen"

    @Volatile
    var screenOffTimeMs: Long = 0L

    fun recordScreenOff() {
        screenOffTimeMs = System.currentTimeMillis()
    }

    fun log(
        @Suppress("UNUSED_PARAMETER") context: Context?,
        message: String,
        throwable: Throwable? = null,
    ) {
        if (throwable != null) {
            Log.e(TAG, message, throwable)
        } else {
            Log.d(TAG, message)
        }
    }
}
