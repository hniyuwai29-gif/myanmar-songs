package com.myanmarsongs.player.ui

import android.app.Application
import android.content.ContentUris
import android.provider.MediaStore
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.myanmarsongs.player.core.lyrics.LyricsRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

internal data class LyricLine(val timeMs: Long, val text: String)
internal data class LyricsState(
    val audioId: Long? = null,
    val loading: Boolean = false,
    val plain: String? = null,
    val lines: List<LyricLine> = emptyList()
)

private val stamp = Regex("""\[(\d{1,4}):([0-5]\d)(?:[.:](\d{1,3}))?\]""")
private val offsetTag = Regex("""(?im)^\s*\[offset:([+-]?\d{1,9})\]\s*$""")

internal fun parseLrc(value: String?): List<LyricLine> {
    if (value == null) return emptyList()
    val offset = offsetTag.find(value)?.groupValues?.get(1)?.toLongOrNull() ?: 0L
    val lines = mutableListOf<LyricLine>()
    for (raw in value.lineSequence()) {
        val row = raw.trim().trimStart('\uFEFF')
        var match = stamp.find(row) ?: continue
        if (match.range.first != 0) continue
        val times = mutableListOf<Long>()
        var end: Int
        while (true) {
            val (_, minutes, seconds, fraction) = match.groupValues
            times += (minutes.toLong() * 60 + seconds.toLong()) * 1000 +
                fraction.padEnd(3, '0').toLong() - offset
            end = match.range.last + 1
            val next = stamp.find(row, end)
            if (next == null || next.range.first != end) break
            match = next
        }
        val text = row.substring(end).trim()
        times.forEach { lines += LyricLine(it, text) }
    }
    return if (lines.any { it.text.isNotBlank() }) lines.sortedBy { it.timeMs } else emptyList()
}

internal class LyricsViewModel(application: Application) : AndroidViewModel(application) {
    private val repository = LyricsRepository(application)
    private val mutableState = MutableStateFlow(LyricsState())
    val state = mutableState.asStateFlow()

    init {
        val playback = PlaybackHistory.getController(application)
        viewModelScope.launch {
            var lookup: Job? = null
            playback.uiState.map { it.currentMediaItem }.distinctUntilChanged().collect { item ->
                lookup?.cancel()
                val id = item?.mediaId?.toLongOrNull()
                mutableState.value = LyricsState(id, loading = id != null)
                if (item != null && id != null) {
                    lookup = viewModelScope.launch {
                        val metadata = item.mediaMetadata
                        val uri = ContentUris.withAppendedId(MediaStore.Audio.Media.EXTERNAL_CONTENT_URI, id)
                        val lyrics = repository.lookup(
                            id, metadata.artist?.toString().orEmpty(), metadata.title?.toString().orEmpty(),
                            metadata.albumTitle?.toString().orEmpty(), metadata.durationMs ?: playback.uiState.value.durationMs, uri
                        )
                        val lines = withContext(Dispatchers.Default) { parseLrc(lyrics?.syncedLyrics) }
                        mutableState.value = LyricsState(id, plain = lyrics?.plainLyrics, lines = lines)
                    }
                }
            }
        }
    }
}
