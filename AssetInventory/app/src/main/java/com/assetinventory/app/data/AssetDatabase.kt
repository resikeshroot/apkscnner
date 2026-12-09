package com.assetinventory.app.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [AssetEntity::class],
    version = 1,
    exportSchema = false
)
abstract class AssetDatabase : RoomDatabase() {

    abstract fun assetDao(): AssetDao

    companion object {
        @Volatile
        private var instance: AssetDatabase? = null

        fun getInstance(context: Context): AssetDatabase {
            return instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    AssetDatabase::class.java,
                    "asset_inventory.db"
                ).build().also { instance = it }
            }
        }
    }
}
