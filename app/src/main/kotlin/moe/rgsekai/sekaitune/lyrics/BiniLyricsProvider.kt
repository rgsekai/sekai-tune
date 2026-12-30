/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.lyrics

import android.content.Context
import android.util.Log
import moe.rgsekai.sekaitune.constants.EnableBiniLyricsKey
import moe.rgsekai.sekaitune.utils.GlobalLog
import moe.rgsekai.sekaitune.utils.dataStore
import moe.rgsekai.sekaitune.utils.get

object BiniLyricsProvider : LyricsProvider {
    override val name = "BiniLyrics"

    override fun isEnabled(context: Context): Boolean = context.dataStore[EnableBiniLyricsKey] ?: true

    override suspend fun getLyrics(
        id: String,
        title: String,
        artist: String,
        album: String?,
        duration: Int,
    ): Result<String> {
        val cachedIsrc = LyricsHttp.getCachedIsrc(id)
        return BiniLyrics.lyrics(
            title = title,
            artist = artist,
            durationSeconds = duration,
            album = album,
            isrc = cachedIsrc,
        ).map { match ->
            match.isrc?.let { isrc ->
                LyricsHttp.putCachedIsrc(id, isrc)
                GlobalLog.append(Log.DEBUG, "BiniLyrics", "Matched $title with ISRC $isrc")
            }
            match.ttml
        }
    }
}
