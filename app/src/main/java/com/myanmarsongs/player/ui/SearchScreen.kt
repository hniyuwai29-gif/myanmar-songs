package com.myanmarsongs.player.ui

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import com.myanmarsongs.player.R
import com.myanmarsongs.player.player.PlaybackController

@Composable
fun SearchScreen(
    viewModel: MediaLibraryViewModel,
    playbackController: PlaybackController
) {
    val uiState by viewModel.uiState.collectAsState()
    val focusManager = LocalFocusManager.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Text(
            text = stringResource(R.string.search_title),
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(top = 16.dp, bottom = 8.dp)
        )

        OutlinedTextField(
            value = uiState.searchQuery,
            onValueChange = { viewModel.setSearchQuery(it) },
            label = { Text(text = stringResource(R.string.search_hint)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.hasError || uiState.isScanning || uiState.songs.isEmpty()) {
            LibraryStatus(uiState)
        }
        if (uiState.songs.isEmpty()) {
            return@Column
        }
        if (uiState.searchQuery.isBlank()) {
            Text(
                text = stringResource(R.string.search_empty_hint),
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        } else {
            val results = uiState.searchResults

            if (results.songs.isEmpty() && results.artists.isEmpty() && results.albums.isEmpty()) {
                if (!uiState.isScanning && !uiState.hasError) Text(
                    text = stringResource(R.string.search_no_results),
                    style = MaterialTheme.typography.bodyMedium
                )
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    if (results.songs.isNotEmpty()) {
                        item(key = "header:1") {
                            Text(
                                text = stringResource(R.string.search_songs),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        itemsIndexed(results.songs, key = { _, song -> "song:" + song.audioId }) { index, song ->
                            SongRow(
                                song = song,
                                onClick = {
                                    focusManager.clearFocus()
                                    playbackController.playSongs(results.songs, index)
                                }
                            )
                        }
                    }

                    if (results.artists.isNotEmpty()) {
                        item(key = "header:2") {
                            Text(
                                text = stringResource(R.string.search_artists),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        items(results.artists, key = { "artist:" + it }) { artist ->
                            Text(
                                text = artist,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }

                    if (results.albums.isNotEmpty()) {
                        item(key = "header:3") {
                            Text(
                                text = stringResource(R.string.search_albums),
                                style = MaterialTheme.typography.titleMedium,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                        items(results.albums, key = { "album:" + it }) { album ->
                            Text(
                                text = album,
                                style = MaterialTheme.typography.bodyLarge,
                                modifier = Modifier.padding(vertical = 8.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}
