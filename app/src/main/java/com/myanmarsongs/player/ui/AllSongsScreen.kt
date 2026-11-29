package com.myanmarsongs.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.myanmarsongs.player.R
import com.myanmarsongs.player.player.PlaybackController

@Composable
fun AllSongsScreen(
    viewModel: MediaLibraryViewModel,
    playbackController: PlaybackController,
    onSettings: () -> Unit = {}
) {
    val uiState by viewModel.uiState.collectAsState()

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp)
    ) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text(
                text = stringResource(R.string.all_songs_title),
                style = MaterialTheme.typography.titleLarge,
                modifier = Modifier.weight(1f).padding(top = 16.dp, bottom = 8.dp)
            )
            IconButton(onClick = onSettings) {
                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings_title))
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = uiState.sortOrder == SongSortOrder.TITLE,
                onClick = { viewModel.setSortOrder(SongSortOrder.TITLE) },
                label = { Text(text = stringResource(R.string.sort_title)) }
            )
            FilterChip(
                selected = uiState.sortOrder == SongSortOrder.NEWEST,
                onClick = { viewModel.setSortOrder(SongSortOrder.NEWEST) },
                label = { Text(text = stringResource(R.string.sort_newest)) }
            )
        }

        Spacer(modifier = Modifier.height(8.dp))

        if (uiState.songs.isNotEmpty() && (uiState.isScanning || uiState.hasError)) LibraryStatus(uiState)
        when {
            uiState.isScanning && uiState.songs.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(text = stringResource(R.string.scanning))
                    }
                }
            }
            uiState.hasError && uiState.songs.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = stringResource(R.string.scan_error),
                            color = MaterialTheme.colorScheme.error,
                            textAlign = TextAlign.Center
                        )
                        Spacer(modifier = Modifier.height(16.dp))
                        Button(onClick = { viewModel.retryScan() }) {
                            Text(text = stringResource(R.string.retry))
                        }
                    }
                }
            }
            uiState.sortedSongs.isEmpty() -> {
                Box(
                    modifier = Modifier.fillMaxSize(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = stringResource(R.string.no_songs_found),
                        textAlign = TextAlign.Center
                    )
                }
            }
            else -> {
                LazyColumn(
                    modifier = Modifier.fillMaxSize()
                ) {
                    itemsIndexed(uiState.sortedSongs, key = { _, song -> song.audioId }) { index, song ->
                        SongRow(
                            song = song,
                            onClick = {
                                playbackController.playSongs(uiState.sortedSongs, index)
                            }
                        )
                    }
                }
            }
        }
    }
}
