package com.example.minuvault

import android.content.Context
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import com.tom_roush.pdfbox.pdmodel.PDDocument
import com.tom_roush.pdfbox.text.PDFTextStripper
import java.io.File
import java.io.IOException
import java.util.UUID
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

sealed class ImportResult {
    data class Success(val parsed: Int, val inserted: Int, val duplicates: Int) : ImportResult()
    data class Failure(val message: String) : ImportResult()
}

/**
 * Imports a bank statement (PDF or CSV) picked via the Storage Access
 * Framework. The document is copied into app-private cache, parsed fully
 * offline, and the copy is securely shredded afterwards — parsed transactions
 * are the only thing that survives the import.
 */
object StatementImporter {
    private const val TAG = "StatementImporter"
    private val PDF_MAGIC = byteArrayOf(0x25, 0x50, 0x44, 0x46) // "%PDF"

    suspend fun import(context: Context, uri: Uri): ImportResult = withContext(Dispatchers.IO) {
        val tempFile = File(context.cacheDir, "import_${UUID.randomUUID()}.tmp")
        try {
            val copied = copyToTemp(context, uri, tempFile)
            if (!copied) return@withContext ImportResult.Failure("Could not open the selected file")

            val transactions = if (isPdf(context, uri, tempFile)) {
                parsePdf(context, tempFile)
            } else {
                StatementParser.parseCsv(tempFile.readText())
            }
            if (transactions.isEmpty()) {
                return@withContext ImportResult.Failure(
                    "No transactions found, even after on-device OCR. " +
                        "If this is a scanned statement, try a sharper copy."
                )
            }
            val inserted = TransactionRepository.insertTransactions(transactions)
            ImportResult.Success(
                parsed = transactions.size,
                inserted = inserted,
                duplicates = transactions.size - inserted,
            )
        } catch (e: IOException) {
            Log.e(TAG, "Import failed", e)
            ImportResult.Failure("Import failed: ${e.message}")
        } finally {
            // Privacy guarantee: the raw statement never lingers on disk.
            SecureShredder.shred(tempFile)
        }
    }

    private fun copyToTemp(context: Context, uri: Uri, tempFile: File): Boolean {
        val input = context.contentResolver.openInputStream(uri) ?: return false
        input.use { stream ->
            tempFile.outputStream().use { output -> stream.copyTo(output) }
        }
        return true
    }

    private fun isPdf(context: Context, uri: Uri, tempFile: File): Boolean {
        if (context.contentResolver.getType(uri) == "application/pdf") return true
        if (displayName(context, uri)?.endsWith(".pdf", ignoreCase = true) == true) return true
        // Fall back to sniffing the magic header ("%PDF").
        return tempFile.inputStream().use { stream ->
            val header = ByteArray(PDF_MAGIC.size)
            stream.read(header) == header.size && header.contentEquals(PDF_MAGIC)
        }
    }

    private fun displayName(context: Context, uri: Uri): String? =
        context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
            ?.use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0) else null
            }

    /**
     * Digital statements are parsed from their embedded text layer; scanned
     * or image-only statements (where that yields nothing) fall back to the
     * fully offline OCR pipeline in [OcrTextExtractor].
     */
    private suspend fun parsePdf(context: Context, file: File): List<Transaction> {
        val embeddedText = runCatching { extractEmbeddedText(context, file) }
            .onFailure { Log.w(TAG, "Embedded text extraction failed; falling back to OCR", it) }
            .getOrDefault("")
        val transactions = StatementParser.parsePdfText(embeddedText)
        if (transactions.isNotEmpty()) return transactions

        Log.i(TAG, "No transactions in embedded text; running on-device OCR")
        return StatementParser.parsePdfText(OcrTextExtractor.extractText(file))
    }

    private fun extractEmbeddedText(context: Context, file: File): String {
        PdfBoxInitializer.ensureInitialized(context)
        return PDDocument.load(file).use { document ->
            // Position sorting keeps table rows intact so a transaction's
            // date, description, and amount stay on one text line.
            PDFTextStripper().apply { sortByPosition = true }.getText(document)
        }
    }
}

/** PDFBox needs its resource loader initialized once before first use. */
object PdfBoxInitializer {
    @Volatile
    private var initialized = false

    fun ensureInitialized(context: Context) {
        if (!initialized) {
            synchronized(this) {
                if (!initialized) {
                    com.tom_roush.pdfbox.android.PDFBoxResourceLoader.init(context.applicationContext)
                    initialized = true
                }
            }
        }
    }
}
