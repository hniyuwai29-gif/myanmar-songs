package com.myanmarsongs.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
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
fun ArtistsScreen(
    viewModel: MediaLibraryViewModel,
    playbackController: PlaybackController
) {
    val uiState by viewModel.uiState.collectAsState()
    var selectedArtist by remember { mutableStateOf<String?>(null) }

    if (selectedArtist != null) {
        ArtistSongsScreen(
            artist = selectedArtist!!,
            songs = uiState.artistGroups[selectedArtist] ?: emptyList(),
            library = uiState,
            playbackController = playbackController,
            onBackClick = { selectedArtist = null }
        )
        return
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.artists_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )

        if (uiState.artistGroups.isNotEmpty() && (uiState.isScanning || uiState.hasError)) LibraryStatus(uiState)
        if (uiState.artistGroups.isEmpty()) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                LibraryStatus(uiState, R.string.no_artists)
            }
        } else {
            LazyColumn(
                modifier = Modifier.fillMaxSize()
            ) {
                items(uiState.artistGroups.keys.toList(), key = { it }) { artist ->
                    val songs = uiState.artistGroups[artist] ?: emptyList()
                    ArtistRow(
                        artist = artist,
                        songCount = songs.size,
                        onClick = { selectedArtist = artist }
                    )
                }
            }
        }
    }
}

@Composable
private fun ArtistRow(
    artist: String,
    songCount: Int,
    onClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 12.dp)
    ) {
        Text(
            text = artist,
            style = MaterialTheme.typography.titleMedium
        )
        Text(
            text = stringResource(R.string.song_count, songCount),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ArtistSongsScreen(
    artist: String,
    songs: List<Song>,
    library: MediaLibraryUiState,
    playbackController: PlaybackController,
    onBackClick: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        TopAppBar(
            title = { Text(text = artist) },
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
