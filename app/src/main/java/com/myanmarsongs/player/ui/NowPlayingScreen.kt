package com.myanmarsongs.player.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myanmarsongs.player.R
import com.myanmarsongs.player.player.PlaybackController
import com.myanmarsongs.player.player.RepeatMode
import kotlinx.coroutines.delay

@Composable
internal fun NowPlayingScreen(playback: PlaybackController, lyricsModel: LyricsViewModel, onBack: () -> Unit, onQueue: () -> Unit, libraryState: MediaLibraryUiState? = null) {
    val state by playback.uiState.collectAsStateWithLifecycle()
    val lyrics by lyricsModel.state.collectAsStateWithLifecycle()
    val metadata = state.currentMediaItem?.mediaMetadata
    val audioId = state.currentAudioId
    val favorite = audioId != null && audioId in LocalFavoriteIds.current
    val toggleFavorite = LocalFavoriteAction.current
    var dragging by remember(audioId) { mutableStateOf(false) }
    var dragPosition by remember(audioId) { mutableFloatStateOf(0f) }
    val duration = state.durationMs.coerceAtLeast(0L)
    val position = if (dragging) dragPosition.toLong() else state.positionMs
    LaunchedEffect(playback) {
        while (true) {
            playback.refreshPlaybackPosition()
            delay(500)
        }
    }
    Column(
        Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            TextButton(onClick = onQueue) { Text(stringResource(R.string.queue_title)) }
        }
        Text(stringResource(R.string.now_playing), style = MaterialTheme.typography.titleLarge)
        if (state.errorMessage != null) Text(stringResource(R.string.player_error), color = MaterialTheme.colorScheme.error)
        else if (!state.isConnected) Text(stringResource(R.string.player_connecting))
        else if (state.isBuffering) Text(stringResource(R.string.player_buffering))
        if (metadata == null) {
            if (libraryState != null && (libraryState.isScanning || libraryState.hasError || libraryState.songs.isEmpty())) LibraryStatus(libraryState)
            else if (state.isConnected && state.errorMessage == null) Text(stringResource(R.string.queue_empty))
        } else {
            AlbumArt(metadata.artworkUri, Modifier.size(260.dp))
            Text(metadata.title?.toString() ?: stringResource(R.string.unknown_title), style = MaterialTheme.typography.headlineSmall)
            Text(metadata.artist?.toString() ?: stringResource(R.string.unknown_artist))
            Text(metadata.albumTitle?.toString() ?: stringResource(R.string.unknown_album))
            LyricsPanel(lyrics, audioId, state.positionMs)
            if (audioId != null && toggleFavorite != null) {
                IconButton(onClick = { toggleFavorite(audioId) }) {
                    Icon(
                        if (favorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                        contentDescription = stringResource(if (favorite) R.string.favorite_remove else R.string.favorite_add)
                    )
                }
            }
            Slider(
                value = position.toFloat().coerceIn(0f, duration.toFloat().coerceAtLeast(1f)),
                onValueChange = { dragging = true; dragPosition = it },
                onValueChangeFinished = {
                    if (dragging) playback.seekTo(dragPosition.toLong())
                    dragging = false
                },
                valueRange = 0f..duration.toFloat().coerceAtLeast(1f),
                enabled = duration > 0 && state.isConnected
            )
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                Text(formatDurationMillis(position))
                Text(formatDurationMillis(duration))
            }
            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = playback::previous, enabled = state.isConnected) { Text(stringResource(R.string.previous_song)) }
                Button(onClick = playback::togglePlayPause, enabled = state.isConnected) {
                    Text(stringResource(if (state.isPlaying) R.string.pause else R.string.play))
                }
                TextButton(onClick = playback::next, enabled = state.hasNext) { Text(stringResource(R.string.next_song)) }
            }
            FilterChip(
                selected = state.shuffleEnabled,
                onClick = playback::toggleShuffle,
                label = { Text(stringResource(if (state.shuffleEnabled) R.string.shuffle_on else R.string.shuffle_off)) }
            )
            FilterChip(
                selected = state.repeatMode != RepeatMode.OFF,
                onClick = playback::cycleRepeatMode,
                label = { Text(stringResource(when (state.repeatMode) {
                    RepeatMode.OFF -> R.string.repeat_off
                    RepeatMode.ALL -> R.string.repeat_all
                    RepeatMode.ONE -> R.string.repeat_one
                })) }
            )
        }
    }
}
