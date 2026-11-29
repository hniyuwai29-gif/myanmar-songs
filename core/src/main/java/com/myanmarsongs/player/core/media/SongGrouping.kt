package com.myanmarsongs.player.core.media

import com.myanmarsongs.player.core.model.Song

object SongGrouping {

    fun groupByArtist(
        songs: List<Song>
    ): Map<String, List<Song>> {

        return songs
            .groupBy { song ->
                song.artist.ifBlank {
                    Song.UNKNOWN_ARTIST
                }
            }
            .toSortedMap(
                String.CASE_INSENSITIVE_ORDER
            )
            .mapValues { (_, artistSongs) ->
                sortByTitle(artistSongs)
            }
    }

    fun groupByAlbum(
        songs: List<Song>
    ): Map<String, List<Song>> {

        return songs
            .groupBy { song ->
                song.album.ifBlank {
                    Song.UNKNOWN_ALBUM
                }
            }
            .toSortedMap(
                String.CASE_INSENSITIVE_ORDER
            )
            .mapValues { (_, albumSongs) ->
                sortByTitle(albumSongs)
            }
    }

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
