package com.assetinventory.app

import android.app.Application
import com.assetinventory.app.data.AssetDatabase
import com.assetinventory.app.data.AssetRepository
import com.assetinventory.app.data.LastUsedPrefs

class AssetInventoryApp : Application() {

    val database: AssetDatabase by lazy {
        AssetDatabase.getInstance(this)
    }

    val repository: AssetRepository by lazy {
        AssetRepository(
            dao = database.assetDao(),
            lastUsedPrefs = LastUsedPrefs(this)
        )
    }
}
