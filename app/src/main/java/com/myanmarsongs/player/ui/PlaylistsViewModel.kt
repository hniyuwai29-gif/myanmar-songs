package com.myanmarsongs.player.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myanmarsongs.player.core.data.local.AppDatabase
import com.myanmarsongs.player.core.data.local.entity.PlaylistEntity
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

class PlaylistsViewModel(application: Application) : AndroidViewModel(application) {
    private val database = AppDatabase.getInstance(application)
    private val playlists = database.playlistDao()
    private val entries = database.playlistSongDao()

    val custom = playlists.observeAllPlaylists()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList())
    val error = MutableStateFlow(false)

    fun songs(id: Long) = entries.observePlaylistSongs(id)

    private fun write(action: suspend () -> Unit) {
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                error.value = true
            }
        }
    }

    fun create(name: String) = write {
        if (name.isNotBlank()) playlists.insertPlaylist(PlaylistEntity(name = name.trim()))
    }

    fun rename(id: Long, name: String) = write {
        if (name.isNotBlank()) playlists.renamePlaylist(id, name.trim())
    }

    fun delete(id: Long) = write { playlists.deletePlaylist(id) }
    fun add(id: Long, audioId: Long) = write { entries.addSongToPlaylist(id, audioId) }
    fun remove(id: Long, audioId: Long) = write { entries.removeSongFromPlaylist(id, audioId) }
}
