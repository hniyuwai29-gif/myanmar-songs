package com.myanmarsongs.player.core.model

import android.net.Uri

data class Song(
    val audioId: Long,
    val title: String,
    val artist: String,
    val album: String,
    val durationMs: Long,
    val dateAdded: Long,
    val fileUri: Uri,
    val albumArtUri: Uri? = null,
    val albumId: Long? = null
) {
    companion object {
        const val UNKNOWN_ARTIST = "အမည်မသိ အဆိုတော်"
        const val UNKNOWN_TITLE = "အမည်မသိ သီချင်း"
        const val UNKNOWN_ALBUM = "အမည်မသိ အယ်လ်ဘမ်"
    }
}
