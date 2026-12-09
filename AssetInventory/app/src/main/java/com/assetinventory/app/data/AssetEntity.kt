package com.assetinventory.app.data

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "assets",
    indices = [Index(value = ["barcode"], unique = true)]
)
data class AssetEntity(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val barcode: String,
    val category: String,
    val brand: String,
    val desk: String,
    val section: String,
    val createdAt: Long,
    val updatedAt: Long
)
