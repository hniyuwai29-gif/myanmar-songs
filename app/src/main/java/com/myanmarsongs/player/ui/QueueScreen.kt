package com.myanmarsongs.player.ui

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.myanmarsongs.player.R
import com.myanmarsongs.player.core.model.Song
import com.myanmarsongs.player.player.PlaybackController

val LocalQueueAction = staticCompositionLocalOf<((Song) -> Unit)?> { null }

@Composable
fun QueueScreen(playback: PlaybackController, library: List<Song>, onBack: () -> Unit, libraryState: MediaLibraryUiState? = null) {
    val state by playback.uiState.collectAsStateWithLifecycle()
    val byId = remember(library) { library.associateBy { it.audioId } }
    val visible = remember(state.queue, byId) {
        state.queue.mapIndexedNotNull { index, item ->
            item.mediaId.toLongOrNull()?.let { byId[it] }?.let { index to it }
        }
    }
    val keys = remember(state.queue) {
        val occurrences = mutableMapOf<String, Int>()
        state.queue.map { item ->
            val count = occurrences.getOrDefault(item.mediaId, 0)
            occurrences[item.mediaId] = count + 1
            "${item.mediaId}:$count"
        }
    }
    var confirmClear by remember { mutableStateOf(false) }
    Column(Modifier.fillMaxSize().padding(16.dp)) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = onBack) { Text(stringResource(R.string.back)) }
            TextButton(onClick = { confirmClear = true }, enabled = state.queue.isNotEmpty()) { Text(stringResource(R.string.queue_clear)) }
        }
        Text(stringResource(R.string.queue_title), style = MaterialTheme.typography.headlineSmall)
        if (state.errorMessage != null) Text(stringResource(R.string.player_error), color = MaterialTheme.colorScheme.error)
        else if (!state.isConnected) Text(stringResource(R.string.player_connecting))
        if (libraryState != null && (libraryState.isScanning || libraryState.hasError || libraryState.songs.isEmpty())) LibraryStatus(libraryState)
        else if (visible.isEmpty() && state.isConnected && state.errorMessage == null) Text(stringResource(R.string.queue_empty))
        LazyColumn(Modifier.weight(1f)) {
            itemsIndexed(visible, key = { _, entry -> keys[entry.first] }) { visibleIndex, entry ->
                val (queueIndex, song) = entry
                if (queueIndex == state.currentIndex) {
                    Text(stringResource(R.string.now_playing), color = MaterialTheme.colorScheme.primary)
                }
                SongRow(song, onClick = { playback.playQueueItem(queueIndex) })
                Row {
                    TextButton(onClick = { playback.moveQueueItem(queueIndex, visible[visibleIndex - 1].first) }, enabled = visibleIndex > 0) {
                        Text(stringResource(R.string.queue_up))
                    }
                    TextButton(onClick = { playback.moveQueueItem(queueIndex, visible[visibleIndex + 1].first) }, enabled = visibleIndex < visible.lastIndex) {
                        Text(stringResource(R.string.queue_down))
                    }
                    TextButton(onClick = { playback.removeFromQueue(queueIndex) }) { Text(stringResource(R.string.queue_remove)) }
                }
                HorizontalDivider()
            }
        }
    }
    if (confirmClear) {
        AlertDialog(
            onDismissRequest = { confirmClear = false },
            title = { Text(stringResource(R.string.queue_clear)) },
            text = { Text(stringResource(R.string.queue_clear_confirm)) },
            confirmButton = { TextButton(onClick = { playback.clearQueue(); confirmClear = false }) { Text(stringResource(R.string.queue_clear)) } },
            dismissButton = { TextButton(onClick = { confirmClear = false }) { Text(stringResource(R.string.playlist_cancel)) } }
        )
    }
}
