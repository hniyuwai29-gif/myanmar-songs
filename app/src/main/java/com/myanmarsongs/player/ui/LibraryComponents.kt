package com.myanmarsongs.player.ui

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.compose.foundation.Image
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.FavoriteBorder
import androidx.compose.material3.IconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.TextButton
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.remember
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.res.stringResource
import com.myanmarsongs.player.R
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.myanmarsongs.player.core.model.Song
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Composable
fun SongRow(
    song: Song,
    onClick: () -> Unit
) {
    val addToPlaylist = LocalPlaylistAction.current
    val addToQueue = LocalQueueAction.current
    val favoriteAction = LocalFavoriteAction.current
    val isFavorite = song.audioId in LocalFavoriteIds.current
    var expanded by remember(song.audioId) { mutableStateOf(false) }
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Surface(
            modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(8.dp)),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                modifier = Modifier.padding(12.dp)
            )
        }

        Spacer(modifier = Modifier.width(12.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = song.title,
                style = MaterialTheme.typography.titleMedium,
                maxLines = 1
            )
            Text(
                text = song.artist,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
        }

        Text(
            text = formatDurationMillis(song.durationMs),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
        if (favoriteAction != null) {
            IconButton(onClick = { favoriteAction(song.audioId) }) {
                Icon(
                    imageVector = if (isFavorite) Icons.Filled.Favorite else Icons.Filled.FavoriteBorder,
                    contentDescription = stringResource(if (isFavorite) R.string.favorite_remove else R.string.favorite_add),
                    tint = if (isFavorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
        if (addToPlaylist != null || addToQueue != null) {
            Box {
                TextButton(onClick = { expanded = true }) { Text("⋮") }
                DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
                    if (addToPlaylist != null) DropdownMenuItem(text = { Text(stringResource(R.string.playlist_add_song)) }, onClick = { expanded = false; addToPlaylist(song) })
                    if (addToQueue != null) DropdownMenuItem(text = { Text(stringResource(R.string.queue_add)) }, onClick = { expanded = false; addToQueue(song) })
                }
            }
        }
    }
}

@Composable
fun AlbumArt(
    albumArtUri: Uri?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    val bitmap by produceState<Bitmap?>(
        initialValue = null,
        albumArtUri
    ) {
        value = withContext(Dispatchers.IO) {
            albumArtUri?.let { uri ->
                try {
                    context.contentResolver
                        .openInputStream(uri)
                        ?.use { input ->
                            BitmapFactory.decodeStream(input)
                        }
                } catch (_: Exception) {
                    null
                }
            }
        }
    }

    val currentBitmap = bitmap

    if (currentBitmap != null) {
        Image(
            bitmap = currentBitmap.asImageBitmap(),
            contentDescription = null,
            modifier = modifier.clip(RoundedCornerShape(8.dp)),
            contentScale = ContentScale.Crop
        )
    } else {
        Surface(
            modifier = modifier.clip(RoundedCornerShape(8.dp)),
            color = MaterialTheme.colorScheme.surfaceVariant
        ) {
            Icon(
                imageVector = Icons.Filled.MusicNote,
                contentDescription = null,
                modifier = Modifier.padding(12.dp)
            )
        }
    }
}

fun formatDurationMillis(durationMillis: Long): String {
    if (durationMillis <= 0L) return "0:00"
    val totalSeconds = durationMillis / 1000
    val minutes = totalSeconds / 60
    val seconds = totalSeconds % 60
    return "%d:%02d".format(minutes, seconds)
}

@Composable
fun LibraryStatus(state: MediaLibraryUiState, emptyMessage: Int = R.string.no_songs_found) {
    when {
        state.hasError -> Text(stringResource(R.string.scan_error), color = MaterialTheme.colorScheme.error)
        state.isScanning -> {
            Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
                androidx.compose.material3.LinearProgressIndicator(Modifier.fillMaxWidth())
                Text(stringResource(R.string.scanning_songs))
            }
        }
        state.songs.isEmpty() -> Text(stringResource(R.string.no_songs_found))
        else -> Text(stringResource(emptyMessage))
    }
}
