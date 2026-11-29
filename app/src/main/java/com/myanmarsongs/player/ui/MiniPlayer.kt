package com.myanmarsongs.player.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.myanmarsongs.player.R
import com.myanmarsongs.player.player.PlaybackController

@Composable
fun MiniPlayer(
    playbackController: PlaybackController,
    onPlayPauseClick: () -> Unit,
    onOpenNowPlaying: () -> Unit = {}
) {
    val playbackState by playbackController.uiState.collectAsState()
    val currentItem = playbackState.currentMediaItem

    if (currentItem == null) return

    val title = currentItem.mediaMetadata.title
        ?.toString()
        .orEmpty()
        .ifEmpty { stringResource(R.string.unknown_title) }

    val artist = currentItem.mediaMetadata.artist
        ?.toString()
        .orEmpty()
        .ifEmpty { stringResource(R.string.unknown_artist) }

    val progress = if (playbackState.durationMs > 0L) {
        (playbackState.positionMs.toFloat() /
            playbackState.durationMs.toFloat())
            .coerceIn(0f, 1f)
    } else {
        0f
    }

    Surface(
        modifier = Modifier.fillMaxWidth().clickable(onClick = onOpenNowPlaying),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 4.dp
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = artist,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onPlayPauseClick) {
                    Icon(
                        imageVector = if (playbackState.isPlaying) {
                            Icons.Filled.Pause
                        } else {
                            Icons.Filled.PlayArrow
                        },
                        contentDescription = stringResource(
                            if (playbackState.isPlaying) {
                                R.string.pause
                            } else {
                                R.string.play
                            }
                        )
                    )
                }
            }
            LinearProgressIndicator(
                progress = { progress },
                modifier = Modifier.fillMaxWidth()
            )
        }
    }
}
