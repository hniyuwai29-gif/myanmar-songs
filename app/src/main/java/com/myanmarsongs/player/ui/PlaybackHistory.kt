package com.myanmarsongs.player.ui

import android.content.Context
import android.util.Log
import com.myanmarsongs.player.core.data.local.AppDatabase
import com.myanmarsongs.player.player.PlaybackController
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collect
import kotlinx.coroutines.launch

// Keep observing the same controller while music continues in the background.
object PlaybackHistory {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private lateinit var controller: PlaybackController
    private var uiOpen = false

    fun getController(context: Context): PlaybackController {
        if (!::controller.isInitialized) {
            val appContext = context.applicationContext
            controller = PlaybackController(appContext)
            val dao = AppDatabase.getInstance(appContext).recentlyPlayedDao()
            scope.launch {
                var recordedId: Long? = null
                controller.uiState.collect { state ->
                    val id = state.currentAudioId
                    if (id == null || id != recordedId) {
                        if (id == null) recordedId = null
                        if (id != null && state.isPlaying) {
                            try {
                                dao.recordPlayback(id, state.positionMs.coerceAtLeast(0L))
                                recordedId = id
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Exception) {
                                Log.w("PlaybackHistory", "Unable to save playback history", e)
                            }
                        }
                    }
                    // Release the connection when there is no remaining queue.
                    // Paused queues stay connected for notification/headset resume.
                    if (!uiOpen && state.isConnected && state.queue.isEmpty()) {
                        controller.release()
                    }
                }
            }
        }
        return controller
    }

    fun onUiOpened() {
        uiOpen = true
        controller.connect()
    }

    fun onUiClosed() {
        uiOpen = false
        if (controller.uiState.value.queue.isEmpty()) controller.release()
    }
}
