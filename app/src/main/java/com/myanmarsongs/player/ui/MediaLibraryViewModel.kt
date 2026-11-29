package com.myanmarsongs.player.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myanmarsongs.player.core.media.MediaStoreScanner
import com.myanmarsongs.player.core.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class MediaLibraryUiState(
    val songs: List<Song> = emptyList(),
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val hasError: Boolean = false
)

class MediaLibraryViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val scanner = MediaStoreScanner(application)

    private val _uiState = MutableStateFlow(
        MediaLibraryUiState(
            hasPermission = MediaStoreScanner.hasPermission(application)
        )
    )

    val uiState: StateFlow<MediaLibraryUiState> =
        _uiState.asStateFlow()

    private var scanJob: Job? = null

    fun onPermissionResult(granted: Boolean) {
        if (granted) {
            refreshSongs()
        } else {
            clearLibrary()
        }
    }

    fun onAppResumed() {
        refreshSongs()
    }

    fun refreshSongs() {
        scanJob?.cancel()

        val granted = MediaStoreScanner.hasPermission(
            getApplication<Application>()
        )

        if (!granted) {
            clearLibrary()
            return
        }

        _uiState.value = MediaLibraryUiState(
            hasPermission = true,
            isScanning = true
        )

        scanJob = viewModelScope.launch {
            try {
                scanner.refreshSongs().collect { songs ->
                    val stillGranted = MediaStoreScanner.hasPermission(
                        getApplication<Application>()
                    )

                    _uiState.value = MediaLibraryUiState(
                        songs = if (stillGranted) songs else emptyList(),
                        hasPermission = stillGranted,
                        isScanning = stillGranted
                    )
                }

                val stillGranted = MediaStoreScanner.hasPermission(
                    getApplication<Application>()
                )

                _uiState.value = _uiState.value.copy(
                    songs = if (stillGranted) {
                        _uiState.value.songs
                    } else {
                        emptyList()
                    },
                    hasPermission = stillGranted,
                    isScanning = false
                )

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                val stillGranted = MediaStoreScanner.hasPermission(
                    getApplication<Application>()
                )

                _uiState.value = MediaLibraryUiState(
                    hasPermission = stillGranted,
                    isScanning = false,
                    hasError = stillGranted
                )
            }
        }
    }

    private fun clearLibrary() {
        scanJob?.cancel()
        scanJob = null

        _uiState.value = MediaLibraryUiState(
            songs = emptyList(),
            hasPermission = false,
            isScanning = false,
            hasError = false
        )
    }
}
