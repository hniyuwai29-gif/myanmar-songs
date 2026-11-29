package com.myanmarsongs.player.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.key
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.myanmarsongs.player.R

@Composable
internal fun LyricsPanel(state: LyricsState, audioId: Long?, positionMs: Long) {
    Column(Modifier.fillMaxWidth(), verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(stringResource(R.string.lyrics_heading), style = MaterialTheme.typography.titleMedium)
        when {
            state.audioId != audioId || state.loading -> Text(stringResource(R.string.lyrics_loading))
            state.lines.isNotEmpty() -> key(audioId) {
                val list = rememberLazyListState()
                val lines = state.lines
                val index = lines.binarySearchBy(positionMs) { it.timeMs }
                val current = if (index >= 0) index else -index - 2
                LaunchedEffect(current) {
                    if (current >= 0 && lines[current].text.isNotEmpty()) list.scrollToItem(current)
                }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 160.dp), state = list) {
                    itemsIndexed(lines, key = { i, _ -> i }) { _, line ->
                        val active = line.text.isNotEmpty() && line.timeMs == lines.getOrNull(current)?.timeMs
                        Text(line.text,
                            color = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurface,
                            fontWeight = if (active) FontWeight.Bold else FontWeight.Normal)
                    }
                }
            }
            state.plain != null -> key(audioId) {
                val lines = androidx.compose.runtime.remember(state.plain) { state.plain.lines() }
                LazyColumn(Modifier.fillMaxWidth().heightIn(max = 160.dp)) {
                    itemsIndexed(lines, key = { i, _ -> i }) { _, line -> Text(line) }
                }
            }
            else -> Text(stringResource(R.string.lyrics_missing))
        }
    }
}
