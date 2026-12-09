package com.assetinventory.app.ui.scan

import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.assetinventory.app.data.AssetRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class ScanUiState(
    val scannedBarcode: String? = null,
    val isExistingRecord: Boolean = false,
    val category: String = "Monitor",
    val brand: String = "Samsung",
    val desk: String = "",
    val section: String = "",
    val isTorchOn: Boolean = false,
    val hasFlash: Boolean = false,
    val showManualEntryDialog: Boolean = false,
    val manualBarcodeInput: String = "",
    val isSaving: Boolean = false
)

class ScanViewModel(
    private val repository: AssetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow(createInitialState())
    val uiState: StateFlow<ScanUiState> = _uiState.asStateFlow()

    private fun createInitialState(): ScanUiState {
        val defaults = repository.getLastUsed()
        return ScanUiState(
            category = defaults.category,
            brand = defaults.brand,
            desk = defaults.desk,
            section = defaults.section
        )
    }

    fun onBarcodeDetected(rawBarcode: String) {
        val barcode = rawBarcode.trim()
        if (barcode.isEmpty() || _uiState.value.scannedBarcode != null) return

        viewModelScope.launch {
            val existing = repository.findByBarcode(barcode)
            val defaults = repository.getLastUsed()
            _uiState.update { state ->
                if (existing != null) {
                    state.copy(
                        scannedBarcode = barcode,
                        isExistingRecord = true,
                        category = existing.category,
                        brand = existing.brand,
                        desk = existing.desk,
                        section = existing.section,
                        showManualEntryDialog = false,
                        manualBarcodeInput = ""
                    )
                } else {
                    state.copy(
                        scannedBarcode = barcode,
                        isExistingRecord = false,
                        category = defaults.category,
                        brand = defaults.brand,
                        desk = defaults.desk,
                        section = defaults.section,
                        showManualEntryDialog = false,
                        manualBarcodeInput = ""
                    )
                }
            }
        }
    }

    fun onCategorySelected(category: String) {
        _uiState.update { it.copy(category = category) }
    }

    fun onBrandChanged(brand: String) {
        _uiState.update { it.copy(brand = brand) }
    }

    fun onDeskChanged(desk: String) {
        _uiState.update { it.copy(desk = desk.uppercase()) }
    }

    fun onSectionChanged(section: String) {
        _uiState.update { it.copy(section = section.uppercase()) }
    }

    fun onTorchToggled() {
        _uiState.update { it.copy(isTorchOn = !it.isTorchOn) }
    }

    fun onFlashAvailabilityChanged(hasFlash: Boolean) {
        _uiState.update { state ->
            state.copy(
                hasFlash = hasFlash,
                isTorchOn = if (hasFlash) state.isTorchOn else false
            )
        }
    }

    fun onOpenManualEntry() {
        _uiState.update {
            it.copy(
                showManualEntryDialog = true,
                manualBarcodeInput = ""
            )
        }
    }

    fun onDismissManualEntry() {
        _uiState.update {
            it.copy(
                showManualEntryDialog = false,
                manualBarcodeInput = ""
            )
        }
    }

    fun onManualBarcodeInputChanged(value: String) {
        _uiState.update { it.copy(manualBarcodeInput = value) }
    }

    fun onSubmitManualBarcode() {
        val code = _uiState.value.manualBarcodeInput.trim()
        if (code.isNotEmpty()) {
            onBarcodeDetected(code)
        }
    }

    fun onCancelForm() {
        _uiState.update {
            it.copy(
                scannedBarcode = null,
                isExistingRecord = false,
                isSaving = false
            )
        }
    }

    fun onSaveAndScanNext(onSaved: (String) -> Unit) {
        val state = _uiState.value
        val barcode = state.scannedBarcode ?: return
        val desk = state.desk.trim().uppercase()
        if (desk.isEmpty() || state.isSaving) return
        val section = state.section.trim().uppercase()

        viewModelScope.launch {
            _uiState.update { it.copy(isSaving = true) }
            try {
                repository.saveAsset(
                    barcode = barcode,
                    category = state.category,
                    brand = state.brand,
                    desk = desk,
                    section = section
                )
                val message = if (section.isNotEmpty()) {
                    "Saved -> $desk / $section"
                } else {
                    "Saved -> $desk"
                }
                _uiState.update {
                    it.copy(
                        scannedBarcode = null,
                        isExistingRecord = false,
                        desk = desk,
                        section = section,
                        isSaving = false
                    )
                }
                onSaved(message)
            } catch (_: Exception) {
                _uiState.update { it.copy(isSaving = false) }
            }
        }
    }

    companion object {
        val ASSET_TYPES = listOf("Monitor", "Keyboard", "Mouse", "Laptop", "Other")
        val PRESET_BRANDS = listOf("Samsung", "Dell", "HP", "Lenovo")

        fun factory(repository: AssetRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return ScanViewModel(repository) as T
                }
            }
    }
}
