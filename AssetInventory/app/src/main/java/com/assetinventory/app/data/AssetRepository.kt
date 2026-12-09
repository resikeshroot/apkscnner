package com.assetinventory.app.data

import kotlinx.coroutines.flow.Flow

class AssetRepository(
    private val dao: AssetDao,
    private val lastUsedPrefs: LastUsedPrefs
) {

    fun observeAll(): Flow<List<AssetEntity>> = dao.observeAll()

    fun observeAssets(query: String): Flow<List<AssetEntity>> {
        val trimmed = query.trim()
        return if (trimmed.isEmpty()) {
            dao.observeAll()
        } else {
            dao.search(trimmed)
        }
    }

    suspend fun findByBarcode(barcode: String): AssetEntity? {
        return dao.findByBarcode(barcode.trim())
    }

    suspend fun saveAsset(
        barcode: String,
        category: String,
        brand: String,
        desk: String,
        section: String
    ): Boolean {
        val cleanBarcode = barcode.trim()
        val cleanCategory = category.trim()
        val cleanBrand = brand.trim()
        val cleanDesk = desk.trim().uppercase()
        val cleanSection = section.trim().uppercase()
        val now = System.currentTimeMillis()

        val updated = dao.upsertByBarcode(
            barcode = cleanBarcode,
            category = cleanCategory,
            brand = cleanBrand,
            desk = cleanDesk,
            section = cleanSection,
            now = now
        )
        lastUsedPrefs.save(cleanCategory, cleanBrand, cleanDesk, cleanSection)
        return updated
    }

    suspend fun deleteAsset(asset: AssetEntity) {
        dao.delete(asset)
    }

    suspend fun getAllForExport(): List<AssetEntity> {
        return dao.getAllOnce()
    }

    fun getLastUsed(): LastUsedDefaults = lastUsedPrefs.load()
}
