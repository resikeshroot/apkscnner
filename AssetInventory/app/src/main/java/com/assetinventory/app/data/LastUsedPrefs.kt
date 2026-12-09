package com.assetinventory.app.data

import android.content.Context

data class LastUsedDefaults(
    val category: String = "Monitor",
    val brand: String = "Samsung",
    val desk: String = "",
    val section: String = ""
)

class LastUsedPrefs(context: Context) {

    private val prefs = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    fun load(): LastUsedDefaults {
        return LastUsedDefaults(
            category = prefs.getString(KEY_CATEGORY, "Monitor") ?: "Monitor",
            brand = prefs.getString(KEY_BRAND, "Samsung") ?: "Samsung",
            desk = prefs.getString(KEY_DESK, "") ?: "",
            section = prefs.getString(KEY_SECTION, "") ?: ""
        )
    }

    fun save(category: String, brand: String, desk: String, section: String) {
        prefs.edit()
            .putString(KEY_CATEGORY, category)
            .putString(KEY_BRAND, brand)
            .putString(KEY_DESK, desk)
            .putString(KEY_SECTION, section)
            .apply()
    }

    private companion object {
        const val PREFS_NAME = "asset_inventory_prefs"
        const val KEY_CATEGORY = "last_category"
        const val KEY_BRAND = "last_brand"
        const val KEY_DESK = "last_desk"
        const val KEY_SECTION = "last_section"
    }
}
