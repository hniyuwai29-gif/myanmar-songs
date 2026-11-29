package com.myanmarsongs.player.core.media

import com.myanmarsongs.player.core.model.Song

object SongGrouping {

    fun groupByArtist(songs: List<Song>): Map<String, List<Song>> =
        groups(songs) { it.artist.ifBlank { Song.UNKNOWN_ARTIST } }

    fun groupByAlbum(songs: List<Song>): Map<String, List<Song>> =
        groups(songs) { it.album.ifBlank { Song.UNKNOWN_ALBUM } }

    private fun groups(songs: List<Song>, name: (Song) -> String): Map<String, List<Song>> =
        sortByTitle(songs).groupByTo(sortedMapOf(String.CASE_INSENSITIVE_ORDER), name)

    fun sortByTitle(
        songs: List<Song>
    ): List<Song> {

        return songs.sortedWith(
            compareBy<Song, String>(
                String.CASE_INSENSITIVE_ORDER
            ) { song ->
                song.title
            }.thenBy { song ->
                song.audioId
            }
        )
    }

    fun sortByNewest(
        songs: List<Song>
    ): List<Song> {

        return songs.sortedWith(
            compareByDescending<Song> { song ->
                song.dateAdded
            }.thenByDescending { song ->
                song.audioId
            }
        )
    }
}
