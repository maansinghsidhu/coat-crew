package com.northfield.coatcrew.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        PaintBidEntity::class,
        PaintSurfaceEntity::class,
        PaintSkuPresetEntity::class,
    ],
    version = 1,
    exportSchema = true,
)
abstract class CoatCrewDatabase : RoomDatabase() {
    abstract fun paintBidDao(): PaintBidDao

    companion object {
        @Volatile
        private var instance: CoatCrewDatabase? = null

        fun getInstance(context: Context): CoatCrewDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    CoatCrewDatabase::class.java,
                    "coatcrew_studio.db",
                ).build().also { instance = it }
            }
        }
    }
}
