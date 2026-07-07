package com.example.minuvault

import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.util.Log
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.Text
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.TextRecognizer
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import java.io.File
import java.io.IOException
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.math.abs
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext

/**
 * Fully offline OCR pipeline for scanned bank statements: renders each PDF
 * page to a bitmap with [PdfRenderer], recognizes the text with ML Kit's
 * bundled Latin model (ships inside the APK — no network, no Play Services),
 * and reassembles the detected fragments into visual rows so a statement's
 * date/description/amount columns land on one line for [StatementParser].
 */
object OcrTextExtractor {
    private const val TAG = "OcrTextExtractor"

    /** Roughly 250 dpi for a letter-size page; enough for print-quality OCR. */
    private const val TARGET_WIDTH_PX = 2048

    /** Bounds memory and time on pathological documents. */
    private const val MAX_PAGES = 20

    /** Fragments whose vertical centers differ less than this × line height share a row. */
    private const val ROW_TOLERANCE_RATIO = 0.6f

    suspend fun extractText(pdfFile: File): String = withContext(Dispatchers.IO) {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        try {
            renderAndRecognize(pdfFile, recognizer)
        } finally {
            recognizer.close()
        }
    }

    private suspend fun renderAndRecognize(pdfFile: File, recognizer: TextRecognizer): String =
        ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { descriptor ->
            openRenderer(descriptor).use { renderer ->
                val pageCount = minOf(renderer.pageCount, MAX_PAGES)
                if (renderer.pageCount > MAX_PAGES) {
                    Log.w(TAG, "Statement has ${renderer.pageCount} pages; OCR limited to $MAX_PAGES")
                }
                buildString {
                    for (index in 0 until pageCount) {
                        val bitmap = renderPage(renderer, index)
                        try {
                            appendLine(reconstructRows(recognize(recognizer, bitmap)))
                        } finally {
                            bitmap.recycle()
                        }
                    }
                }
            }
        }

    private fun openRenderer(descriptor: ParcelFileDescriptor): PdfRenderer =
        try {
            PdfRenderer(descriptor)
        } catch (e: SecurityException) {
            throw IOException("Password-protected PDFs can't be read", e)
        }

    private fun renderPage(renderer: PdfRenderer, index: Int): Bitmap {
        val page = renderer.openPage(index)
        try {
            val scale = TARGET_WIDTH_PX.toFloat() / page.width
            val height = (page.height * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(TARGET_WIDTH_PX, height, Bitmap.Config.ARGB_8888)
            // PdfRenderer leaves unpainted areas transparent; OCR needs white paper.
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            return bitmap
        } finally {
            page.close()
        }
    }

    private suspend fun recognize(recognizer: TextRecognizer, bitmap: Bitmap): Text =
        suspendCancellableCoroutine { continuation ->
            recognizer.process(InputImage.fromBitmap(bitmap, 0))
                .addOnSuccessListener { continuation.resume(it) }
                .addOnFailureListener { continuation.resumeWithException(it) }
        }

    private data class Fragment(val text: String, val centerY: Int, val left: Int, val height: Int)

    /**
     * ML Kit reports text in detection order, which often walks a table
     * column by column. Group detected lines by vertical position and sort
     * each group left-to-right so every statement row becomes one text line.
     */
    private fun reconstructRows(text: Text): String {
        val fragments = text.textBlocks
            .flatMap { it.lines }
            .mapNotNull { line ->
                line.boundingBox?.let { box ->
                    Fragment(line.text, box.centerY(), box.left, box.height())
                }
            }
        if (fragments.isEmpty()) return text.text

        val rows = mutableListOf<MutableList<Fragment>>()
        fragments.sortedBy { it.centerY }.forEach { fragment ->
            val currentRow = rows.lastOrNull()
            val anchor = currentRow?.first()
            if (anchor != null &&
                abs(fragment.centerY - anchor.centerY) <= fragment.height * ROW_TOLERANCE_RATIO
            ) {
                currentRow.add(fragment)
            } else {
                rows.add(mutableListOf(fragment))
            }
        }
        return rows.joinToString("\n") { row ->
            row.sortedBy { it.left }.joinToString(" ") { it.text }
        }
    }
}
