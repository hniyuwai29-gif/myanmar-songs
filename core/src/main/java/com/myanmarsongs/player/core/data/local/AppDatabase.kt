package com.myanmarsongs.player.core.data.local

import android.content.Context
import com.myanmarsongs.player.core.data.local.dao.LyricsDao
import com.myanmarsongs.player.core.data.local.entity.LyricsEntity
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import com.myanmarsongs.player.core.data.local.dao.FavoriteDao
import com.myanmarsongs.player.core.data.local.dao.PlaylistDao
import com.myanmarsongs.player.core.data.local.dao.PlaylistSongDao
import com.myanmarsongs.player.core.data.local.dao.RecentlyPlayedDao
import com.myanmarsongs.player.core.data.local.dao.SettingsDao
import com.myanmarsongs.player.core.data.local.entity.FavoriteEntity
import com.myanmarsongs.player.core.data.local.entity.PlaylistEntity
import com.myanmarsongs.player.core.data.local.entity.PlaylistSongEntity
import com.myanmarsongs.player.core.data.local.entity.RecentlyPlayedEntity
import com.myanmarsongs.player.core.data.local.entity.SettingEntity

@Database(
    entities = [
        PlaylistEntity::class,
        PlaylistSongEntity::class,
        FavoriteEntity::class,
        RecentlyPlayedEntity::class,
        SettingEntity::class,
        LyricsEntity::class
    ],
    version = 2,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    abstract fun playlistDao(): PlaylistDao

    abstract fun playlistSongDao(): PlaylistSongDao

    abstract fun favoriteDao(): FavoriteDao

    abstract fun recentlyPlayedDao(): RecentlyPlayedDao

    abstract fun lyricsDao(): LyricsDao

    abstract fun settingsDao(): SettingsDao

    companion object {

        private const val DATABASE_NAME = "myanmar_songs.db"

        @Volatile
        private var INSTANCE: AppDatabase? = null

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    DATABASE_NAME
                ).fallbackToDestructiveMigration(dropAllTables = true).build()

                INSTANCE = instance

                instance
            }
        }
    }
}
