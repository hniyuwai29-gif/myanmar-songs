package com.myanmarsongs.player.core.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "favorites")
data class FavoriteEntity(

    @PrimaryKey
    val audioId: Long,

    val addedAt: Long = System.currentTimeMillis()

)
