package com.myanmarsongs.player.core.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index

@Entity(
    tableName = "playlist_songs",
    primaryKeys = ["playlistId", "audioId"],
    foreignKeys = [
        ForeignKey(
            entity = PlaylistEntity::class,
            parentColumns = ["playlistId"],
            childColumns = ["playlistId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [
        Index(value = ["audioId"]),
        Index(value = ["playlistId", "position"])
    ]
)
data class PlaylistSongEntity(

    val playlistId: Long,

    val audioId: Long,

    val position: Int

)
