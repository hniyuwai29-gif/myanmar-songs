package com.myanmarsongs.player.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myanmarsongs.player.R
import com.myanmarsongs.player.core.model.Song
import com.myanmarsongs.player.player.PlaybackController

val LocalPlaylistAction = staticCompositionLocalOf<((Song) -> Unit)?> { null }

@Composable
fun PlaylistsScreen(
    library: MediaLibraryUiState,
    model: PlaylistsViewModel,
    playback: PlaybackController
) {
    val custom by model.custom.collectAsStateWithLifecycle()
    val loading by model.loading.collectAsStateWithLifecycle()
    val error by model.error.collectAsStateWithLifecycle()
    var selectedId by rememberSaveable { mutableStateOf<Long?>(null) }
    var artist by rememberSaveable { mutableStateOf<String?>(null) }
    var create by rememberSaveable { mutableStateOf(false) }
    var renameId by rememberSaveable { mutableStateOf<Long?>(null) }
    var deleteId by rememberSaveable { mutableStateOf<Long?>(null) }
    val selected = custom.firstOrNull { it.playlistId == selectedId }
    val selectedArtist = artist
    BackHandler(selectedId != null || artist != null) {
        selectedId = null
        artist = null
    }
    Column(Modifier.fillMaxSize().padding(12.dp)) {
        if (library.isScanning || library.hasError || library.songs.isEmpty()) LibraryStatus(library)
        if (loading) Text(stringResource(R.string.loading_saved_lists))
        if (error) Text(stringResource(R.string.playlist_error), color = MaterialTheme.colorScheme.error)
        if (selected != null) {
            val flow = remember(selected.playlistId) { model.songs(selected.playlistId) }
            val entries by flow.collectAsStateWithLifecycle(initialValue = null as List<com.myanmarsongs.player.core.data.local.entity.PlaylistSongEntity>?)
            val byId = remember(library.songs) { library.songs.associateBy { it.audioId } }
            val songs = entries.orEmpty().mapNotNull { byId[it.audioId] }
            if (entries == null) Text(stringResource(R.string.loading_saved_lists))
            PlaylistDetail(selected.name, songs, playback, { selectedId = null }, showEmpty = entries != null && !library.isScanning && !library.hasError && library.songs.isNotEmpty()) {
                model.remove(selected.playlistId, it.audioId)
            }
        } else if (selectedArtist != null) {
            PlaylistDetail(selectedArtist, library.artistGroups[selectedArtist].orEmpty(), playback, { artist = null }, showEmpty = !library.isScanning && !library.hasError && library.songs.isNotEmpty())
        } else {
            Text(stringResource(R.string.nav_playlists), style = MaterialTheme.typography.titleLarge)
            Button(onClick = { create = true }) { Text(stringResource(R.string.playlist_create)) }
            LazyColumn(Modifier.weight(1f)) {
                item(key = "custom_header") { Text(stringResource(R.string.playlist_custom), style = MaterialTheme.typography.titleMedium) }
                if (custom.isEmpty() && !loading) item(key = "custom_empty") { Text(stringResource(R.string.playlist_empty)) }
                items(custom, key = { it.playlistId }) { playlist ->
                    Column(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
                        Text(playlist.name, Modifier.fillMaxWidth().clickable { selectedId = playlist.playlistId }.padding(8.dp))
                        Row {
                            TextButton(onClick = { selectedId = playlist.playlistId }) { Text(stringResource(R.string.playlist_open)) }
                            TextButton(onClick = { renameId = playlist.playlistId }) { Text(stringResource(R.string.playlist_rename)) }
                            TextButton(onClick = { deleteId = playlist.playlistId }) { Text(stringResource(R.string.playlist_delete)) }
                        }
                    }
                    HorizontalDivider()
                }
                item(key = "artist_header") { Text(stringResource(R.string.playlist_auto), style = MaterialTheme.typography.titleMedium) }
                items(library.artistGroups.entries.toList(), key = { "artist:" + it.key }) { entry ->
                    Column(Modifier.fillMaxWidth().clickable { artist = entry.key }.padding(12.dp)) {
                        Text(entry.key)
                        Text(stringResource(R.string.playlist_auto))
                        Text(stringResource(R.string.song_count, entry.value.size))
                    }
                    HorizontalDivider()
                }
            }
        }
    }
    if (create) NameDialog("", { create = false }) { model.create(it); create = false }
    custom.firstOrNull { it.playlistId == renameId }?.let { item ->
        NameDialog(item.name, { renameId = null }) { model.rename(item.playlistId, it); renameId = null }
    }
    custom.firstOrNull { it.playlistId == deleteId }?.let { item ->
        AlertDialog(onDismissRequest = { deleteId = null },
            title = { Text(stringResource(R.string.playlist_delete)) },
            text = { Text(stringResource(R.string.playlist_delete_confirm, item.name)) },
            confirmButton = { TextButton(onClick = { model.delete(item.playlistId); deleteId = null }) { Text(stringResource(R.string.playlist_delete)) } },
            dismissButton = { TextButton(onClick = { deleteId = null }) { Text(stringResource(R.string.playlist_cancel)) } })
    }
}

@Composable
private fun PlaylistDetail(name: String, songs: List<Song>, playback: PlaybackController, back: () -> Unit, showEmpty: Boolean = true, remove: ((Song) -> Unit)? = null) {
    Column(Modifier.fillMaxSize()) {
        TextButton(onClick = back) { Text(stringResource(R.string.back)) }
        Text(name, style = MaterialTheme.typography.titleLarge)
        Text(stringResource(R.string.song_count, songs.size))
        Button(onClick = { playback.playSongs(songs, 0) }, enabled = songs.isNotEmpty()) { Text(stringResource(R.string.play_all)) }
        if (songs.isEmpty() && showEmpty) Text(stringResource(R.string.playlist_no_songs))
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(songs, key = { _, song -> song.audioId }) { index, song ->
                SongRow(song, onClick = { playback.playSongs(songs, index) })
                if (remove != null) TextButton(onClick = { remove(song) }) { Text(stringResource(R.string.playlist_remove)) }
                HorizontalDivider()
            }
        }
    }
}

@Composable
private fun NameDialog(initial: String, dismiss: () -> Unit, save: (String) -> Unit) {
    var name by rememberSaveable(initial) { mutableStateOf(initial) }
    AlertDialog(onDismissRequest = dismiss,
        title = { Text(stringResource(R.string.playlist_name)) },
        text = { OutlinedTextField(name, { name = it }, singleLine = true, label = { Text(stringResource(R.string.playlist_name)) }) },
        confirmButton = { TextButton(onClick = { save(name.trim()) }, enabled = name.isNotBlank()) { Text(stringResource(R.string.playlist_save)) } },
        dismissButton = { TextButton(onClick = dismiss) { Text(stringResource(R.string.playlist_cancel)) } })
}

@Composable
fun PlaylistPicker(model: PlaylistsViewModel, song: Song, onDismiss: () -> Unit) {
    val custom by model.custom.collectAsStateWithLifecycle()
    val loading by model.loading.collectAsStateWithLifecycle()
    AlertDialog(onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.playlist_add_song)) },
        text = {
            if (loading) Text(stringResource(R.string.loading_saved_lists))
            else if (custom.isEmpty()) Text(stringResource(R.string.playlist_empty))
            else LazyColumn(Modifier.heightIn(max = 320.dp)) {
                items(custom, key = { it.playlistId }) { item ->
                    Text(item.name, Modifier.fillMaxWidth().clickable { model.add(item.playlistId, song.audioId); onDismiss() }.padding(16.dp))
                }
            }
        },
        confirmButton = { TextButton(onClick = onDismiss) { Text(stringResource(R.string.playlist_cancel)) } })
}
