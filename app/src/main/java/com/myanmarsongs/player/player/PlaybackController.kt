package com.myanmarsongs.player.player

import android.content.ComponentName
import android.content.Context
import androidx.core.content.ContextCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.Player
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import com.google.common.util.concurrent.ListenableFuture
import com.myanmarsongs.player.core.model.Song
import com.myanmarsongs.player.core.player.PlaybackService
import com.myanmarsongs.player.core.player.SongMediaItemMapper
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import java.util.concurrent.CancellationException

enum class RepeatMode {
    OFF,
    ALL,
    ONE
}

data class PlaybackUiState(
    val isConnected: Boolean = false,
    val isPlaying: Boolean = false,
    val isBuffering: Boolean = false,
    val currentMediaItem: MediaItem? = null,
    val currentAudioId: Long? = null,
    val queue: List<MediaItem> = emptyList(),
    val currentIndex: Int = -1,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val hasNext: Boolean = false,
    val hasPrevious: Boolean = false,
    val errorMessage: String? = null
)

class PlaybackController(context: Context) {

    private val appContext = context.applicationContext

    private val mainExecutor =
        ContextCompat.getMainExecutor(appContext)

    private var controllerFuture:
        ListenableFuture<MediaController>? = null

    private var mediaController: MediaController? = null

    private val pendingActions = ArrayDeque<(MediaController) -> Unit>()

    private val _uiState = MutableStateFlow(
        PlaybackUiState()
    )

    val uiState: StateFlow<PlaybackUiState> =
        _uiState.asStateFlow()

    private val playerListener = object : Player.Listener {

        override fun onEvents(
            player: Player,
            events: Player.Events
        ) {
            updateUiState(player)
        }
    }

    fun connect() {
        mainExecutor.execute {
            connectInternal()
        }
    }

    private fun connectInternal() {

        if (controllerFuture != null) {
            return
        }

        val sessionToken = SessionToken(
            appContext,
            ComponentName(
                appContext,
                PlaybackService::class.java
            )
        )

        val future = MediaController.Builder(
            appContext,
            sessionToken
        )
            .setListener(
                object : MediaController.Listener {

                    override fun onDisconnected(
                        controller: MediaController
                    ) {
                        if (mediaController === controller) {

                            controller.removeListener(
                                playerListener
                            )

                            mediaController = null

                            controllerFuture = null

                            pendingActions.clear()

                            _uiState.value =
                                PlaybackUiState()
                        }
                    }
                }
            )
            .buildAsync()

        controllerFuture = future

        future.addListener(
            {
                if (controllerFuture === future) {

                    try {
                        val controller = future.get()

                        mediaController = controller

                        controller.addListener(
                            playerListener
                        )

                        updateUiState(controller)

                        while (pendingActions.isNotEmpty()) pendingActions.removeFirst()(controller)

                    } catch (_: CancellationException) {

                        controllerFuture = null

                        pendingActions.clear()

                        _uiState.value =
                            PlaybackUiState()

                    } catch (_: Exception) {

                        controllerFuture = null

                        pendingActions.clear()

                        _uiState.value = PlaybackUiState(
                            errorMessage =
                                "သီချင်းဖွင့်စက်နှင့် ချိတ်ဆက်၍ မရပါ။"
                        )
                    }
                }
            },
            mainExecutor
        )
    }

    fun playSongs(
        songs: List<Song>,
        startIndex: Int = 0
    ) {

        if (songs.isEmpty()) {
            return
        }

        if (startIndex !in songs.indices) {
            return
        }

        val mediaItems =
            SongMediaItemMapper.toMediaItems(songs)

        mainExecutor.execute {

            val action: (MediaController) -> Unit = {
                controller ->

                controller.setMediaItems(
                    mediaItems,
                    startIndex,
                    0L
                )

                controller.prepare()

                controller.play()

                updateUiState(controller)
            }

            val controller = mediaController

            if (controller != null) {

                action(controller)

            } else {

                pendingActions.addLast(action)

                connectInternal()
            }
        }
    }

    fun playSong(
        song: Song,
        songs: List<Song>
    ) {

        val index = songs.indexOfFirst {
            it.audioId == song.audioId
        }

        if (index >= 0) {

            playSongs(
                songs = songs,
                startIndex = index
            )

        } else {

            playSongs(
                songs = listOf(song),
                startIndex = 0
            )
        }
    }

    fun play() {
        withController { controller ->

            if (controller.mediaItemCount > 0) {

                if (
                    controller.playbackState ==
                    Player.STATE_IDLE
                ) {
                    controller.prepare()
                }

                if (
                    controller.playbackState ==
                    Player.STATE_ENDED
                ) {
                    controller.seekToDefaultPosition(
                        controller.currentMediaItemIndex
                    )
                }

                controller.play()
            }
        }
    }

    fun pause() {
        withController { controller ->
            controller.pause()
        }
    }

    fun togglePlayPause() {
        withController { controller ->

            if (controller.playWhenReady) {

                controller.pause()

            } else if (controller.mediaItemCount > 0) {

                if (
                    controller.playbackState ==
                    Player.STATE_IDLE
                ) {
                    controller.prepare()
                }

                if (
                    controller.playbackState ==
                    Player.STATE_ENDED
                ) {
                    controller.seekToDefaultPosition(
                        controller.currentMediaItemIndex
                    )
                }

                controller.play()
            }
        }
    }

    fun next() {
        withController { controller ->

            if (controller.hasNextMediaItem()) {
                controller.seekToNextMediaItem()
            }
        }
    }

    fun previous() {
        withController { controller ->

            if (controller.hasPreviousMediaItem()) {

                controller.seekToPreviousMediaItem()

            } else if (controller.mediaItemCount > 0) {

                controller.seekTo(0L)
            }
        }
    }

    fun seekTo(positionMs: Long) {
        withController { controller ->

            if (controller.mediaItemCount > 0) {

                val duration = controller.duration

                val position = if (duration > 0L) {

                    positionMs.coerceIn(
                        0L,
                        duration
                    )

                } else {

                    positionMs.coerceAtLeast(0L)
                }

                controller.seekTo(position)
            }

            updateUiState(controller)
        }
    }

    fun playQueueItem(index: Int) {
        withController { controller ->

            if (index in 0 until controller.mediaItemCount) {

                controller.seekToDefaultPosition(index)

                if (
                    controller.playbackState ==
                    Player.STATE_IDLE
                ) {
                    controller.prepare()
                }

                controller.play()
            }
        }
    }

    fun addToQueue(song: Song) {
        mainExecutor.execute {
            val action: (MediaController) -> Unit = { controller -> controller.addMediaItem(
                SongMediaItemMapper.toMediaItem(song)
            ) }
            val controller = mediaController
            if (controller?.isConnected == true) action(controller)
            else {
                pendingActions.addLast(action)
                connectInternal()
            }
        }
    }

    fun removeFromQueue(index: Int) {
        withController { controller ->

            if (index in 0 until controller.mediaItemCount) {

                controller.removeMediaItem(index)

                if (controller.mediaItemCount == 0) {

                    controller.pause()

                    controller.stop()
                }
            }
        }
    }

    fun moveQueueItem(
        fromIndex: Int,
        toIndex: Int
    ) {
        withController { controller ->

            val itemCount =
                controller.mediaItemCount

            if (
                fromIndex in 0 until itemCount &&
                toIndex in 0 until itemCount &&
                fromIndex != toIndex
            ) {

                controller.moveMediaItem(
                    fromIndex,
                    toIndex
                )
            }
        }
    }

    fun clearQueue() {
        withController { controller ->

            controller.pause()

            controller.clearMediaItems()

            controller.stop()

            updateUiState(controller)
        }
    }

    fun setShuffleEnabled(enabled: Boolean) {
        withController { controller ->

            controller.shuffleModeEnabled =
                enabled
        }
    }

    fun toggleShuffle() {
        withController { controller ->

            controller.shuffleModeEnabled =
                !controller.shuffleModeEnabled
        }
    }

    fun setRepeatMode(mode: RepeatMode) {
        withController { controller ->

            controller.repeatMode = when (mode) {

                RepeatMode.OFF ->
                    Player.REPEAT_MODE_OFF

                RepeatMode.ALL ->
                    Player.REPEAT_MODE_ALL

                RepeatMode.ONE ->
                    Player.REPEAT_MODE_ONE
            }
        }
    }

    fun cycleRepeatMode() {
        withController { controller ->

            controller.repeatMode =
                when (controller.repeatMode) {

                    Player.REPEAT_MODE_OFF ->
                        Player.REPEAT_MODE_ALL

                    Player.REPEAT_MODE_ALL ->
                        Player.REPEAT_MODE_ONE

                    else ->
                        Player.REPEAT_MODE_OFF
                }
        }
    }

    fun refreshPlaybackPosition() {
        withController { controller ->

            _uiState.value = _uiState.value.copy(positionMs = controller.currentPosition.coerceAtLeast(0L))
        }
    }

    private fun withController(
        action: (MediaController) -> Unit
    ) {
        mainExecutor.execute {

            val controller = mediaController

            if (
                controller != null &&
                controller.isConnected
            ) {
                action(controller)
            }
        }
    }

    private fun updateUiState(player: Player) {

        val currentItem =
            player.currentMediaItem

        val queue = List(
            player.mediaItemCount
        ) { index ->

            player.getMediaItemAt(index)
        }

        val repeatMode =
            when (player.repeatMode) {

                Player.REPEAT_MODE_ALL ->
                    RepeatMode.ALL

                Player.REPEAT_MODE_ONE ->
                    RepeatMode.ONE

                else ->
                    RepeatMode.OFF
            }

        val duration = player.duration
            .coerceAtLeast(0L)

        _uiState.value = PlaybackUiState(

            isConnected =
                mediaController?.isConnected == true,

            isPlaying = player.isPlaying,

            isBuffering =
                player.playbackState ==
                    Player.STATE_BUFFERING,

            currentMediaItem = currentItem,

            currentAudioId =
                currentItem?.mediaId?.toLongOrNull(),

            queue = queue,

            currentIndex =
                if (queue.isEmpty()) {
                    -1
                } else {
                    player.currentMediaItemIndex
                },

            positionMs =
                player.currentPosition.coerceAtLeast(0L),

            durationMs = duration,

            shuffleEnabled =
                player.shuffleModeEnabled,

            repeatMode = repeatMode,

            hasNext =
                player.hasNextMediaItem(),

            hasPrevious =
                player.hasPreviousMediaItem(),

            errorMessage =
                if (player.playerError != null) {
                    "သီချင်းဖွင့်ရာတွင် အမှားတစ်ခု ဖြစ်ပွားခဲ့ပါသည်။"
                } else {
                    null
                }
        )
    }

    fun release() {
        mainExecutor.execute {

            pendingActions.clear()

            mediaController?.removeListener(
                playerListener
            )

            mediaController = null

            val future = controllerFuture

            controllerFuture = null

            if (future != null) {

                MediaController.releaseFuture(
                    future
                )
            }

            _uiState.value =
                PlaybackUiState()
        }
    }
}
