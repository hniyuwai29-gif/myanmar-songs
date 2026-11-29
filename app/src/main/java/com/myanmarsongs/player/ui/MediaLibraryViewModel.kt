package com.myanmarsongs.player.ui

import android.app.Application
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
            hasError = false
        )

        scanJob = viewModelScope.launch {
            try {
                scanner.refreshSongs().collect { songs ->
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
                    isScanning = false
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
