package com.myanmarsongs.player.core.player

import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import com.myanmarsongs.player.core.model.Song

object SongMediaItemMapper {

    fun toMediaItem(
        song: Song
    ): MediaItem {

        val metadataBuilder = MediaMetadata.Builder()
            .setTitle(song.title)
            .setArtist(song.artist)
            .setAlbumTitle(song.album)
            .setDurationMs(
                song.durationMs.coerceAtLeast(0L)
            )
            .setIsPlayable(true)
            .setIsBrowsable(false)

        song.albumArtUri?.let { artworkUri ->

            metadataBuilder.setArtworkUri(
                artworkUri
            )
        }

        return MediaItem.Builder()
            .setMediaId(song.audioId.toString())
            .setUri(song.fileUri)
            .setMediaMetadata(
                metadataBuilder.build()
            )
            .build()
    }

    fun toMediaItems(
        songs: List<Song>
    ): List<MediaItem> {

        return songs.map { song ->
            toMediaItem(song)
        }
    }

    fun getAudioId(
        mediaItem: MediaItem
    ): Long? {

        return mediaItem.mediaId.toLongOrNull()
    }
}
