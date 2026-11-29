package com.myanmarsongs.player.core.player

import android.app.PendingIntent
import android.content.Intent
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {

    private var mediaSession: MediaSession? = null

    private var exoPlayer: ExoPlayer? = null

    private val failedMediaIds = mutableSetOf<String>()

    private val playerListener = object : Player.Listener {

        override fun onPlayerError(error: PlaybackException) {

            val player = exoPlayer ?: return

            val failedIndex = player.currentMediaItemIndex

            val failedMediaId = player.currentMediaItem?.mediaId

            if (failedMediaId != null) {
                failedMediaIds.add(failedMediaId)
            }

            if (player.mediaItemCount == 0) {
                player.pause()
                return
            }

            if (failedIndex !in 0 until player.mediaItemCount) {
                player.pause()
                return
            }

            val shouldContinuePlaying = player.playWhenReady

            player.removeMediaItem(failedIndex)

            if (player.mediaItemCount == 0) {
                player.pause()
                player.stop()
                failedMediaIds.clear()
                return
            }

            val nextIndex = player.currentMediaItemIndex
                .coerceIn(0, player.mediaItemCount - 1)

            player.seekToDefaultPosition(nextIndex)

            player.prepare()

            player.playWhenReady = shouldContinuePlaying
        }

        override fun onPlaybackStateChanged(
            playbackState: Int
        ) {
            if (playbackState == Player.STATE_READY) {
                failedMediaIds.clear()
            }
        }
    }

    override fun onCreate() {
        super.onCreate()

        val audioAttributes = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_MUSIC)
            .build()

        val player = ExoPlayer.Builder(this)
            .setAudioAttributes(
                audioAttributes,
                true
            )
            .setHandleAudioBecomingNoisy(true)
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()

        player.repeatMode = Player.REPEAT_MODE_OFF

        player.shuffleModeEnabled = false

        player.addListener(playerListener)

        exoPlayer = player

        val sessionBuilder = MediaSession.Builder(
            this,
            player
        )

        val launchIntent = packageManager
            .getLaunchIntentForPackage(packageName)

        if (launchIntent != null) {

            launchIntent.addFlags(
                Intent.FLAG_ACTIVITY_CLEAR_TOP or
                    Intent.FLAG_ACTIVITY_SINGLE_TOP
            )

            val sessionActivity = PendingIntent.getActivity(
                this,
                0,
                launchIntent,
                PendingIntent.FLAG_UPDATE_CURRENT or
                    PendingIntent.FLAG_IMMUTABLE
            )

            sessionBuilder.setSessionActivity(
                sessionActivity
            )
        }

        mediaSession = sessionBuilder.build()
    }

    override fun onGetSession(
        controllerInfo: MediaSession.ControllerInfo
    ): MediaSession? {

        return mediaSession
    }

    override fun onTaskRemoved(
        rootIntent: Intent?
    ) {

        val player = exoPlayer

        if (
            player == null ||
            !player.playWhenReady ||
            player.mediaItemCount == 0 ||
            player.playbackState == Player.STATE_ENDED
        ) {
            stopSelf()
        }
    }

    override fun onDestroy() {

        mediaSession?.release()

        mediaSession = null

        exoPlayer?.let { player ->

            player.removeListener(playerListener)

            player.release()
        }

        exoPlayer = null

        failedMediaIds.clear()

        super.onDestroy()
    }
}
