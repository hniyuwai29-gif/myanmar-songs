package com.myanmarsongs.player.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "lyrics")
data class LyricsEntity(
    @PrimaryKey val audioId: Long,
    val plainLyrics: String?,
    val syncedLyrics: String?,
    val fetchedAt: Long
)
