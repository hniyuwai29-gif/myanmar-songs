package com.myanmarsongs.player.core.data.local.dao

import androidx.room.Dao
import androidx.room.Query
import androidx.room.Upsert
import com.myanmarsongs.player.core.data.local.entity.LyricsEntity

@Dao
interface LyricsDao {
    @Query("SELECT * FROM lyrics WHERE audioId = :audioId")
    suspend fun find(audioId: Long): LyricsEntity?

    @Upsert
    suspend fun save(lyrics: LyricsEntity)
}
