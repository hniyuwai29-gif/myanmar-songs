package com.myanmarsongs.player.ui

import android.net.Uri
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.myanmarsongs.player.R
import com.myanmarsongs.player.core.model.Song
import com.myanmarsongs.player.player.PlaybackController

@Composable
fun AlbumsScreen(
    viewModel: MediaLibraryViewModel,
    playbackController: PlaybackController
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedAlbum by remember { mutableStateOf<String?>(null) }

    if (selectedAlbum != null) {
        AlbumSongsScreen(
            album = selectedAlbum!!,
            songs = uiState.albumGroups[selectedAlbum] ?: emptyList(),
            library = uiState,
            playbackController = playbackController,
            onBackClick = { selectedAlbum = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.albums_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )

        if (uiState.albumGroups.isNotEmpty() && (uiState.isScanning || uiState.hasError)) LibraryStatus(uiState)
        if (uiState.albumGroups.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LibraryStatus(uiState, R.string.no_albums)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.albumGroups.keys.toList(), key = { it }) { album ->
                    val songs = uiState.albumGroups[album] ?: emptyList()
                    AlbumRow(
                        album = album,
                        artist = songs.firstOrNull()?.artist.orEmpty(),
                        songCount = songs.size,
                        albumArtUri = songs.firstOrNull()?.albumArtUri,
                        onClick = { selectedAlbum = album }
                    )
                }
            }
        }
    }
}

@Composable
private fun AlbumRow(
    album: String,
    artist: String,
    songCount: Int,
    albumArtUri: Uri?,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        AlbumArt(
            albumArtUri = albumArtUri,
            modifier = Modifier.size(56.dp)
        )

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = album,
                style = MaterialTheme.typography.titleMedium
            )
            Text(
                text = stringResource(R.string.album_by, artist),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = stringResource(R.string.song_count, songCount),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun AlbumSongsScreen(
    album: String,
    songs: List<Song>,
    library: MediaLibraryUiState,
    playbackController: PlaybackController,
    onBackClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(text = album) },
            navigationIcon = {
                IconButton(onClick = onBackClick) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                        contentDescription = stringResource(R.string.back)
                    )
                }
            }
        )

        Button(
            onClick = { playbackController.playSongs(songs, 0) },
            modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp),
            enabled = songs.isNotEmpty()
        ) {
            Text(text = stringResource(R.string.play_all))
        }

        if (songs.isEmpty() || library.isScanning || library.hasError) LibraryStatus(library)
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 16.dp)
        ) {
            itemsIndexed(songs, key = { _, song -> song.audioId }) { index, song ->
                SongRow(
                    song = song,
                    onClick = { playbackController.playSongs(songs, index) }
                )
            }
        }
    }
}
