package com.myanmarsongs.player.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "playlists")
data class PlaylistEntity(

    @PrimaryKey(autoGenerate = true)
    val playlistId: Long = 0L,

    val name: String,

    val createdAt: Long = System.currentTimeMillis(),

    val isAutoArtist: Boolean = false

) {
    init {
        require(name.isNotBlank()) {
            "Playlist name must not be blank."
        }

        require(!isAutoArtist) {
            "Automatic artist playlists must not be stored in Room."
        }
    }
}
