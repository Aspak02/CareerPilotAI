package com.example.careerpilotai.data.local.db

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        CachedProfileEntity::class,
        CachedJobEntity::class,
        SavedJobEntity::class,
        ApplicationEntity::class
    ],
    version = 1,
    exportSchema = true
)
abstract class CareerPilotDatabase : RoomDatabase() {

    abstract fun careerPilotDao(): CareerPilotDao

    companion object {
        @Volatile
        private var instance: CareerPilotDatabase? = null

        fun getInstance(context: Context): CareerPilotDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CareerPilotDatabase::class.java,
                    "careerpilot_cache.db"
                ).build().also { instance = it }
            }
        }
    }
}

