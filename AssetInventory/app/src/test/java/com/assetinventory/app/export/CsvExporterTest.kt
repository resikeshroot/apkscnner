package com.assetinventory.app.export

import com.assetinventory.app.data.AssetEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class CsvExporterTest {

    @Test
    fun buildCsvString_usesCrlfAndExcelBarcodeFormula() {
        val asset = AssetEntity(
            id = 1L,
            barcode = "00123456",
            category = "Monitor",
            brand = "Samsung",
            desk = "D001",
            section = "A1",
            createdAt = 1700000000000L,
            updatedAt = 1700000000000L
        )

        val csv = CsvExporter.buildCsvString(listOf(asset))
        val lines = csv.split("\r\n")

        assertEquals("Barcode,Category,Brand,Desk,Section,Saved At", lines[0])
        assertTrue(lines[1].startsWith("=\"00123456\",Monitor,Samsung,D001,A1,"))
        assertEquals("", lines[2])
    }
}
