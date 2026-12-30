/*
 * Sekai Tune (2026)
 * © Sekai Tune - github.com/rgsekai/sekai-tune
 * GPL-3.0 License | Contributors: see git history
 * Do not remove or alter this notice. - Per GPL-3.0 Section 4 & Section 5
 */

package moe.rgsekai.sekaitune.playback

import android.content.Context
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.PlaybackParameters
import androidx.media3.common.Player
import androidx.media3.common.Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM
import androidx.media3.common.Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM
import androidx.media3.common.Player.COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM
import androidx.media3.common.Player.REPEAT_MODE_OFF
import androidx.media3.common.Player.STATE_ENDED
import androidx.media3.common.Timeline
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import moe.rgsekai.sekaitune.db.MusicDatabase
import moe.rgsekai.sekaitune.extensions.currentMetadata
import moe.rgsekai.sekaitune.extensions.getCurrentQueueIndex
import moe.rgsekai.sekaitune.extensions.getQueueWindows
import moe.rgsekai.sekaitune.extensions.isRadio
import moe.rgsekai.sekaitune.models.MediaMetadata
import moe.rgsekai.sekaitune.playback.MusicService.MusicBinder
import moe.rgsekai.sekaitune.playback.queues.Queue
import moe.rgsekai.sekaitune.playback.queues.YouTubeQueue
import moe.rgsekai.sekaitune.utils.reportException
import timber.log.Timber

@OptIn(ExperimentalCoroutinesApi::class)
class PlayerConnection(
    context: Context,
    binder: MusicBinder,
    val database: MusicDatabase,
    scope: CoroutineScope,
) : Player.Listener {
    val service = binder.service
    val player = service.player
    val localPlayer = service.localPlayer
    val isUiVisible = MutableStateFlow(true)

    val playbackState = MutableStateFlow(player.playbackState)
    private val playWhenReady = MutableStateFlow(player.playWhenReady)
    val playbackParameters = MutableStateFlow(player.playbackParameters)
    val isPlaying =
        combine(playbackState, playWhenReady) { playbackState, playWhenReady ->
            playWhenReady && playbackState != STATE_ENDED
        }.stateIn(
            scope,
            SharingStarted.Lazily,
            player.playWhenReady && player.playbackState != STATE_ENDED,
        )
    val mediaMetadata = service.currentMediaMetadata
    val currentSong =
        mediaMetadata.flatMapLatest {
            database.song(it?.id)
        }
    val currentRadioLiked = service.currentRadioLiked
    val currentLyrics =
        mediaMetadata.flatMapLatest { mediaMetadata ->
            database.lyrics(mediaMetadata?.id)
        }
    val currentFormat =
        mediaMetadata.flatMapLatest { mediaMetadata ->
            database.format(mediaMetadata?.id)
        }

    val queueTitle = MutableStateFlow<String?>(null)
    val queueWindows = MutableStateFlow<List<Timeline.Window>>(emptyList())
    val currentMediaItemIndex = MutableStateFlow(-1)
    val currentWindowIndex = MutableStateFlow(-1)

    val shuffleModeEnabled = MutableStateFlow(false)
    val repeatMode = MutableStateFlow(REPEAT_MODE_OFF)

    val canSkipPrevious = MutableStateFlow(true)
    val canSkipNext = MutableStateFlow(true)

    val error = MutableStateFlow<PlaybackException?>(null)
    val waitingForNetworkConnection = service.waitingForNetworkConnection
    val queueRestoreCompleted = service.queueRestoreCompleted
    val currentQueueFilter = service.currentQueueFilter
    val activeQueueType = service.activeQueueType
    val automixArtState = service.automixArtState
    val qualityBadgeFlow: kotlinx.coroutines.flow.StateFlow<moe.rgsekai.sekaitune.playback.sources.PlaybackQualityBadgeInfo>
        get() = service.audioQualityManager.qualityBadgeFlow

    init {
        player.addListener(this)

        playbackState.value = player.playbackState
        playWhenReady.value = player.playWhenReady
        playbackParameters.value = player.playbackParameters
        queueTitle.value = service.queueTitle
        queueWindows.value = player.getQueueWindows()
        currentWindowIndex.value = player.getCurrentQueueIndex()
        currentMediaItemIndex.value = player.currentMediaItemIndex
        shuffleModeEnabled.value = player.shuffleModeEnabled
        repeatMode.value = player.repeatMode
        if (player.mediaItemCount > 0 && service.currentMediaMetadata.value == null) {
            service.currentMediaMetadata.value = player.currentMetadata
        }
    }

    fun switchToQueue(type: moe.rgsekai.sekaitune.playback.queues.ActiveQueueType) {
        service.switchToQueue(type)
    }

    fun toggleActiveQueue() {
        val nextType =
            if (service.activeQueueType.value == moe.rgsekai.sekaitune.playback.queues.ActiveQueueType.ONLINE) {
                moe.rgsekai.sekaitune.playback.queues.ActiveQueueType.LOCAL
            } else {
                moe.rgsekai.sekaitune.playback.queues.ActiveQueueType.ONLINE
            }
        service.switchToQueue(nextType)
    }

    fun setQueueFilter(filter: moe.rgsekai.sekaitune.models.QueueFilter) {
        service.setQueueFilter(filter)
    }

    fun playQueue(queue: Queue) {
        service.playQueue(queue)
    }

    fun startRadioSeamlessly() {
        service.startRadioSeamlessly()
    }

    /**
     * "Start radio" for [song].
     * If [song] is the one that is already playing we must NOT rebuild the queue with
     * playQueue(): that calls setMediaItem() and restarts the track from 0:00.
     * Instead keep the current item/position and only replace what comes after it.
     */
    fun startRadio(song: MediaMetadata) {
        val currentMeta = mediaMetadata.value ?: player.currentMetadata
        val playingId = currentMeta?.id ?: player.currentMediaItem?.mediaId
        val isCurrentPlaying = player.mediaItemCount > 0 && (
            playingId == song.id ||
            playingId?.endsWith("/${song.id}") == true ||
            song.id.endsWith("/$playingId") ||
            (currentMeta?.title == song.title && !song.title.isNullOrBlank() && currentMeta?.artists?.firstOrNull()?.name == song.artists.firstOrNull()?.name)
        )
        if (isCurrentPlaying) {
            service.startRadioSeamlessly()
        } else {
            service.playQueue(YouTubeQueue.radio(song))
        }
    }

    fun playNext(item: MediaItem) = playNext(listOf(item))

    fun playNext(items: List<MediaItem>) {
        service.playNext(items)
    }

    fun addToQueue(item: MediaItem) = addToQueue(listOf(item))

    fun addToQueue(items: List<MediaItem>) {
        service.addToQueue(items)
    }

    fun playFromVoiceSearch(query: String) {
        service.playFromVoiceSearch(query)
    }

    fun toggleLike() {
        service.toggleLike()
    }

    fun seekToNext() {
        val state = service.togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        Timber.tag("Together").i("PlayerConnection.seekToNext: state=$state, role=${state?.role}")
        if (state?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            service.requestTogetherControl(moe.rgsekai.sekaitune.together.ControlAction.SkipNext)
            return
        }
        player.seekToNext()
        player.prepare()
        player.playWhenReady = true
    }

    fun seekToPrevious() {
        val state = service.togetherSessionState.value as? moe.rgsekai.sekaitune.together.TogetherSessionState.Joined
        Timber.tag("Together").i("PlayerConnection.seekToPrevious: state=$state, role=${state?.role}")
        if (state?.role is moe.rgsekai.sekaitune.together.TogetherRole.Guest) {
            service.requestTogetherControl(moe.rgsekai.sekaitune.together.ControlAction.SkipPrevious)
            return
        }
        player.seekToPrevious()
        player.prepare()
        player.playWhenReady = true
    }

    override fun onPlaybackStateChanged(state: Int) {
        playbackState.value = state
        error.value = player.playerError
    }

    override fun onPlayWhenReadyChanged(
        newPlayWhenReady: Boolean,
        reason: Int,
    ) {
        playWhenReady.value = newPlayWhenReady
    }

    override fun onPlaybackParametersChanged(playbackParameters: PlaybackParameters) {
        this.playbackParameters.value = playbackParameters
    }

    override fun onMediaItemTransition(
        mediaItem: MediaItem?,
        reason: Int,
    ) {
        currentMediaItemIndex.value = player.currentMediaItemIndex
        currentWindowIndex.value = player.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext()
    }

    override fun onTimelineChanged(
        timeline: Timeline,
        reason: Int,
    ) {
        queueWindows.value = player.getQueueWindows()
        queueTitle.value = service.queueTitle
        currentMediaItemIndex.value = player.currentMediaItemIndex
        currentWindowIndex.value = player.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext()
    }

    override fun onShuffleModeEnabledChanged(enabled: Boolean) {
        shuffleModeEnabled.value = enabled
        queueWindows.value = player.getQueueWindows()
        currentWindowIndex.value = player.getCurrentQueueIndex()
        updateCanSkipPreviousAndNext()
    }

    override fun onRepeatModeChanged(mode: Int) {
        repeatMode.value = mode
        updateCanSkipPreviousAndNext()
    }

    override fun onPlayerErrorChanged(playbackError: PlaybackException?) {
        if (playbackError != null) {
            if (isBenignCancellation(playbackError)) {
                Timber.tag("PlayerConnection").d("Suppressing benign cancellation from UI error state: %s", playbackError.message)
                error.value = null
                return
            }
            reportException(playbackError)
        }
        error.value = playbackError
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


    private fun updateCanSkipPreviousAndNext() {
        if (!player.currentTimeline.isEmpty) {
            if (player.currentMediaItem?.isRadio == true) {
                canSkipPrevious.value = false
                canSkipNext.value = false
                return
            }
            val window =
                player.currentTimeline.getWindow(player.currentMediaItemIndex, Timeline.Window())
            canSkipPrevious.value = player.isCommandAvailable(COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM) ||
                !window.isLive ||
                player.isCommandAvailable(COMMAND_SEEK_TO_PREVIOUS_MEDIA_ITEM)
            canSkipNext.value = window.isLive &&
                window.isDynamic ||
                player.isCommandAvailable(COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
        } else {
            canSkipPrevious.value = false
            canSkipNext.value = false
        }
    }

    fun switchToYouTube(mediaId: String) {
        val currentPos = player.currentPosition.coerceAtLeast(0L)
        service.qualityUpgradeManager.onPlaybackFailedOrStalled(
            mediaId = mediaId,
            currentPositionMs = currentPos,
            reason = "User switched back to YouTube",
        )
    }

    fun dispose() {
        player.removeListener(this)
    }
}




