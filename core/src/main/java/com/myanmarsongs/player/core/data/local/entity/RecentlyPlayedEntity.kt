package com.myanmarsongs.player.core.data.local.entity

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "recently_played",
    indices = [
        Index(value = ["playedAt"])
    ]
)
data class RecentlyPlayedEntity(

    @PrimaryKey
    val audioId: Long,

    val playedAt: Long = System.currentTimeMillis(),

    val progressMs: Long = 0L

)
