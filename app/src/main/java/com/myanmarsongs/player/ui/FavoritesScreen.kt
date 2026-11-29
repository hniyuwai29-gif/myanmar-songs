package com.myanmarsongs.player.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myanmarsongs.player.R
import com.myanmarsongs.player.player.PlaybackController

val LocalFavoriteIds = staticCompositionLocalOf<Set<Long>> { emptySet() }
val LocalFavoriteAction = staticCompositionLocalOf<((Long) -> Unit)?> { null }

@Composable
fun FavoritesScreen(
    library: MediaLibraryUiState,
    model: FavoritesViewModel,
    playback: PlaybackController
) {
    val favorites by model.favorites.collectAsStateWithLifecycle()
    val recent by model.recent.collectAsStateWithLifecycle()
    val byId = remember(library.songs) { library.songs.associateBy { it.audioId } }
    val favoriteSongs = remember(favorites, byId) { favorites.mapNotNull { byId[it.audioId] } }
    val recentSongs = remember(recent, byId) { recent.mapNotNull { byId[it.audioId] } }

    val loading by model.loading.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        if (library.isScanning || library.hasError || library.songs.isEmpty()) LibraryStatus(library)
        if (loading) Text(stringResource(R.string.loading_saved_lists))
        if (error) Text(stringResource(R.string.favorites_error), color = MaterialTheme.colorScheme.error)
        LazyColumn(Modifier.weight(1f)) {
            item(key = "header:1") {
                Text(stringResource(R.string.nav_favorites), style = MaterialTheme.typography.titleLarge)
                if (favoriteSongs.isEmpty() && !loading && !library.isScanning && !library.hasError && library.songs.isNotEmpty()) Text(stringResource(R.string.favorites_empty))
            }
            itemsIndexed(favoriteSongs, key = { _, song -> "favorite:" + song.audioId }) { index, song ->
                SongRow(song, onClick = { playback.playSongs(favoriteSongs, index) })
                HorizontalDivider()
            }
            item(key = "header:2") {
                Text(stringResource(R.string.recently_played), style = MaterialTheme.typography.titleLarge, modifier = Modifier.padding(top = 20.dp))
                if (recentSongs.isEmpty() && !loading && !library.isScanning && !library.hasError && library.songs.isNotEmpty()) Text(stringResource(R.string.recent_empty))
            }
            itemsIndexed(recentSongs, key = { _, song -> "recent:" + song.audioId }) { index, song ->
                SongRow(song, onClick = { playback.playSongs(recentSongs, index) })
                HorizontalDivider()
            }
        }
    }
}
