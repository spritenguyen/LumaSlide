package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AlbumEntity::class, SlideEntity::class],
    version = 1,
    exportSchema = false
)
abstract class LumaDatabase : RoomDatabase() {
    abstract fun lumaDao(): LumaDao

    companion object {
        @Volatile
        private var instance: LumaDatabase? = null

        fun getInstance(context: Context): LumaDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    LumaDatabase::class.java,
                    "luma_slide.db"
                ).build().also { instance = it }
            }
        }
    }
}
