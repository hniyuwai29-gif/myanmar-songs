package com.myanmarsongs.player.ui

import android.app.Application
import android.content.Intent
import android.net.Uri
import com.myanmarsongs.player.core.data.local.AppDatabase
import com.myanmarsongs.player.core.data.local.entity.SettingEntity
import com.myanmarsongs.player.player.PlaybackController
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withTimeoutOrNull
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myanmarsongs.player.core.media.MediaStoreScanner
import com.myanmarsongs.player.core.media.SongGrouping
import com.myanmarsongs.player.core.model.Song
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

enum class SongSortOrder {
    TITLE,
    NEWEST
}

data class LibrarySearchResults(
    val songs: List<Song> = emptyList(),
    val artists: List<String> = emptyList(),
    val albums: List<String> = emptyList()
)

data class MediaLibraryUiState(
    val songs: List<Song> = emptyList(),
    val hasPermission: Boolean = false,
    val isScanning: Boolean = false,
    val hasError: Boolean = false,
    val scanCompleted: Boolean = false,
    val folderUri: String? = null,
    val settingsError: Boolean = false,
    val sortOrder: SongSortOrder = SongSortOrder.TITLE,
    val sortedSongs: List<Song> = emptyList(),
    val artistGroups: Map<String, List<Song>> = emptyMap(),
    val albumGroups: Map<String, List<Song>> = emptyMap(),
    val searchQuery: String = "",
    val searchResults: LibrarySearchResults =
        LibrarySearchResults()
)

class MediaLibraryViewModel(
    application: Application
) : AndroidViewModel(application) {

    private val scanner = MediaStoreScanner(application)
    private val database = AppDatabase.getInstance(application)
    private val settings = database.settingsDao()
    private var resumeAttempted = false
    private var scopeJob: Job? = null

    private val _uiState = MutableStateFlow(
        MediaLibraryUiState(
            hasPermission = MediaStoreScanner.hasPermission(application)
        )
    )

    val uiState: StateFlow<MediaLibraryUiState> =
        _uiState.asStateFlow()

    private var scanJob: Job? = null

    init {
        if (_uiState.value.hasPermission) {
            refreshSongs()
        }
    }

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
        if (scopeJob?.isActive == true) return
        scanJob?.cancel()

        val granted = MediaStoreScanner.hasPermission(
            getApplication<Application>()
        )

        if (!granted) {
            clearLibrary()
            return
        }

        _uiState.value = _uiState.value.copy(
            hasPermission = true,
            isScanning = true,
            scanCompleted = false,
            hasError = false
        )

        scanJob = viewModelScope.launch {
            try {
                val folder = settings.getSetting("scan_folder_uri")
                _uiState.value = _uiState.value.copy(folderUri = folder, songs = emptyList(), sortedSongs = emptyList(), artistGroups = emptyMap(), albumGroups = emptyMap(), searchResults = LibrarySearchResults())
                scanner.refreshSongs(folderUri = folder?.let(Uri::parse)).collect { songs ->
                    val stillGranted = MediaStoreScanner.hasPermission(
                        getApplication<Application>()
                    )

                    val visibleSongs =
                        if (stillGranted) songs else emptyList()

                    _uiState.value = _uiState.value.copy(
                        songs = visibleSongs,
                        hasPermission = stillGranted,
                        isScanning = stillGranted,
                        sortedSongs = sortSongs(
                            visibleSongs,
                            _uiState.value.sortOrder
                        ),
                        artistGroups = SongGrouping.groupByArtist(
                            visibleSongs
                        ),
                        albumGroups = SongGrouping.groupByAlbum(
                            visibleSongs
                        ),
                        searchResults = searchSongs(
                            visibleSongs,
                            _uiState.value.searchQuery
                        )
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
                    isScanning = false,
                    scanCompleted = stillGranted
                )

            } catch (exception: CancellationException) {
                throw exception

            } catch (_: Exception) {
                val stillGranted = MediaStoreScanner.hasPermission(
                    getApplication<Application>()
                )

                _uiState.value = _uiState.value.copy(
                    hasPermission = stillGranted,
                    isScanning = false,
                    hasError = stillGranted
                )
            }
        }
    }

    fun changeScanFolder(uri: Uri?) {
        if (scopeJob?.isActive == true) return
        scanJob?.cancel()
        scopeJob = viewModelScope.launch {
            val resolver = getApplication<Application>().contentResolver
            try {
                val old = settings.getSetting("scan_folder_uri")
                if (uri != null) {
                    require(uri.authority == "com.android.externalstorage.documents")
                    resolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    settings.saveSetting(SettingEntity("scan_folder_uri", uri.toString()))
                } else {
                    settings.deleteSetting("scan_folder_uri")
                }
                if (old != null && old != uri?.toString()) {
                    runCatching { resolver.releasePersistableUriPermission(Uri.parse(old), Intent.FLAG_GRANT_READ_URI_PERMISSION) }
                }
                _uiState.value = _uiState.value.copy(folderUri = uri?.toString(), settingsError = false)
            } catch (e: CancellationException) {
                throw e
            } catch (_: Exception) {
                _uiState.value = _uiState.value.copy(settingsError = true, isScanning = false)
            } finally {
                scopeJob = null
                refreshSongs()
            }
        }
    }

    fun dismissSettingsError() {
        _uiState.value = _uiState.value.copy(settingsError = false)
    }

    suspend fun resumeLastPlayed(playback: PlaybackController) {
        if (resumeAttempted || !_uiState.value.scanCompleted) return
        val connected = withTimeoutOrNull(10000) { playback.uiState.first { it.isConnected } } ?: return
        if (resumeAttempted) return
        resumeAttempted = true
        if (connected.currentMediaItem != null || connected.queue.isNotEmpty()) return
        try {
            val last = database.recentlyPlayedDao().getLastPlayed() ?: return
            val songs = _uiState.value.sortedSongs
            val index = songs.indexOfFirst { it.audioId == last.audioId }
            if (index < 0 || playback.uiState.value.currentMediaItem != null || playback.uiState.value.queue.isNotEmpty()) return
            playback.playSongs(songs, index)
            // Step 7 records the position at playback start, not a saved stopping position.
        } catch (e: CancellationException) {
            throw e
        } catch (_: Exception) {
            // An unavailable history record should never prevent opening the library.
        }
    }

    fun retryScan() {
        refreshSongs()
    }

    fun setSortOrder(sortOrder: SongSortOrder) {
        _uiState.value = _uiState.value.copy(
            sortOrder = sortOrder,
            sortedSongs = sortSongs(
                _uiState.value.songs,
                sortOrder
            )
        )
    }

    fun setSearchQuery(query: String) {
        _uiState.value = _uiState.value.copy(
            searchQuery = query,
            searchResults = searchSongs(
                _uiState.value.songs,
                query
            )
        )
    }

    private fun sortSongs(
        songs: List<Song>,
        sortOrder: SongSortOrder
    ): List<Song> {
        return when (sortOrder) {
            SongSortOrder.TITLE -> SongGrouping.sortByTitle(songs)
            SongSortOrder.NEWEST -> SongGrouping.sortByNewest(songs)
        }
    }

    private fun searchSongs(
        songs: List<Song>,
        query: String
    ): LibrarySearchResults {
        val trimmedQuery = query.trim()
        if (trimmedQuery.isEmpty()) {
            return LibrarySearchResults()
        }
        val normalizedQuery = trimmedQuery.lowercase()
        val matchingSongs = songs.filter { song ->
            song.title.lowercase().contains(normalizedQuery) ||
                song.artist.lowercase().contains(normalizedQuery) ||
                song.album.lowercase().contains(normalizedQuery)
        }
        return LibrarySearchResults(
            songs = matchingSongs,
            artists = matchingSongs
                .map { it.artist }
                .distinct()
                .sortedWith(String.CASE_INSENSITIVE_ORDER),
            albums = matchingSongs
                .map { it.album }
                .distinct()
                .sortedWith(String.CASE_INSENSITIVE_ORDER)
        )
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
