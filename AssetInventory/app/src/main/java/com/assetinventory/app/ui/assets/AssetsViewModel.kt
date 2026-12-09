package com.assetinventory.app.ui.assets

import android.content.Context
import android.content.Intent
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.assetinventory.app.data.AssetEntity
import com.assetinventory.app.data.AssetRepository
import com.assetinventory.app.export.CsvExporter
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalCoroutinesApi::class)
class AssetsViewModel(
    private val repository: AssetRepository
) : ViewModel() {

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    private val _assetPendingDelete = MutableStateFlow<AssetEntity?>(null)
    val assetPendingDelete: StateFlow<AssetEntity?> = _assetPendingDelete.asStateFlow()

    private val _isExporting = MutableStateFlow(false)
    val isExporting: StateFlow<Boolean> = _isExporting.asStateFlow()

    val assets: StateFlow<List<AssetEntity>> = _searchQuery
        .flatMapLatest { query -> repository.observeAssets(query) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    val totalCount: StateFlow<Int> = repository.observeAll()
        .map { it.size }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = 0
        )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onRequestDelete(asset: AssetEntity) {
        _assetPendingDelete.value = asset
    }

    fun onDismissDelete() {
        _assetPendingDelete.value = null
    }

    fun onConfirmDelete() {
        val asset = _assetPendingDelete.value ?: return
        _assetPendingDelete.value = null
        viewModelScope.launch {
            repository.deleteAsset(asset)
        }
    }

    fun exportToExcel(
        context: Context,
        onShareIntentReady: (Intent) -> Unit,
        onMessage: (String) -> Unit
    ) {
        if (_isExporting.value) return
        val appContext = context.applicationContext

        viewModelScope.launch {
            _isExporting.value = true
            try {
                val allAssets = repository.getAllForExport()
                if (allAssets.isEmpty()) {
                    onMessage("No assets to export yet")
                    return@launch
                }
                val uri = withContext(Dispatchers.IO) {
                    CsvExporter.exportToCsv(appContext, allAssets)
                }
                onShareIntentReady(CsvExporter.buildShareIntent(uri))
            } catch (e: Exception) {
                onMessage("Export failed: ${e.localizedMessage ?: "Unknown error"}")
            } finally {
                _isExporting.value = false
            }
        }
    }

    companion object {
        fun factory(repository: AssetRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return AssetsViewModel(repository) as T
                }
            }
    }
}
