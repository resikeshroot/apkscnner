package com.assetinventory.app.data

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface AssetDao {

    @Query("SELECT * FROM assets ORDER BY updatedAt DESC")
    fun observeAll(): Flow<List<AssetEntity>>

    @Query(
        """
        SELECT * FROM assets
        WHERE barcode LIKE '%' || :query || '%'
           OR desk LIKE '%' || :query || '%'
           OR section LIKE '%' || :query || '%'
           OR brand LIKE '%' || :query || '%'
           OR category LIKE '%' || :query || '%'
        ORDER BY updatedAt DESC
        """
    )
    fun search(query: String): Flow<List<AssetEntity>>

    @Query("SELECT * FROM assets WHERE barcode = :barcode LIMIT 1")
    suspend fun findByBarcode(barcode: String): AssetEntity?

    @Query("SELECT * FROM assets ORDER BY updatedAt DESC")
    suspend fun getAllOnce(): List<AssetEntity>

    @Insert
    suspend fun insert(asset: AssetEntity): Long

    @Update
    suspend fun update(asset: AssetEntity)

    @Delete
    suspend fun delete(asset: AssetEntity)

    @Transaction
    suspend fun upsertByBarcode(
        barcode: String,
        category: String,
        brand: String,
        desk: String,
        section: String,
        now: Long
    ): Boolean {
        val existing = findByBarcode(barcode)
        return if (existing != null) {
            update(
                existing.copy(
                    category = category,
                    brand = brand,
                    desk = desk,
                    section = section,
                    updatedAt = now
                )
            )
            true
        } else {
            insert(
                AssetEntity(
                    barcode = barcode,
                    category = category,
                    brand = brand,
                    desk = desk,
                    section = section,
                    createdAt = now,
                    updatedAt = now
                )
            )
            false
        }
    }
}
