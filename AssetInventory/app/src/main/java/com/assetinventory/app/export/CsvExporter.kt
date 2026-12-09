package com.assetinventory.app.export

import android.content.ClipData
import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.assetinventory.app.data.AssetEntity
import java.io.File
import java.io.FileOutputStream
import java.nio.charset.StandardCharsets
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CsvExporter {

    private const val EXPORTS_DIR = "exports"
    private const val FILE_NAME = "AssetInventory.csv"
    private val UTF8_BOM = byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte())

    fun exportToCsv(context: Context, assets: List<AssetEntity>): Uri {
        val exportDir = File(context.cacheDir, EXPORTS_DIR).apply {
            if (!exists()) mkdirs()
        }
        val csvFile = File(exportDir, FILE_NAME)
        val csvContent = buildCsvString(assets)

        FileOutputStream(csvFile).use { output ->
            output.write(UTF8_BOM)
            output.write(csvContent.toByteArray(StandardCharsets.UTF_8))
            output.flush()
        }

        return FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            csvFile
        )
    }

    fun buildShareIntent(uri: Uri): Intent {
        val sendIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/csv"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, "Asset Inventory")
            clipData = ClipData.newRawUri(FILE_NAME, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(sendIntent, "Export to Excel")
    }

    internal fun buildCsvString(assets: List<AssetEntity>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
        val sb = StringBuilder()
        sb.append("Barcode,Category,Brand,Desk,Section,Saved At\r\n")

        for (asset in assets) {
            val savedAt = dateFormat.format(Date(asset.updatedAt))
            sb.append(formatExcelBarcode(asset.barcode)).append(',')
            sb.append(escapeCsv(asset.category)).append(',')
            sb.append(escapeCsv(asset.brand)).append(',')
            sb.append(escapeCsv(asset.desk)).append(',')
            sb.append(escapeCsv(asset.section)).append(',')
            sb.append(escapeCsv(savedAt)).append("\r\n")
        }
        return sb.toString()
    }

    internal fun formatExcelBarcode(barcode: String): String {
        val needsCsvQuoting = barcode.any { it == ',' || it == '"' || it == '\r' || it == '\n' }
        return if (!needsCsvQuoting) {
            "=\"$barcode\""
        } else {
            val formulaValue = barcode.replace("\"", "\"\"")
            val formula = "=\"$formulaValue\""
            "\"${formula.replace("\"", "\"\"")}\""
        }
    }

    internal fun escapeCsv(value: String): String {
        val needsQuoting = value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }
        return if (!needsQuoting) {
            value
        } else {
            "\"${value.replace("\"", "\"\"")}\""
        }
    }
}
