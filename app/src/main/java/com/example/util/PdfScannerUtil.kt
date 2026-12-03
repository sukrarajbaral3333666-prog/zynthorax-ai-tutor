package com.example.util

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.provider.OpenableColumns
import android.util.Base64
import android.util.Log
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream

data class PdfImportResult(
    val fileName: String,
    val pageCount: Int,
    val extractedText: String,
    val previewBitmap: Bitmap?,
    val imageBase64: String?,
    val cacheFileUri: Uri?
)

object PdfScannerUtil {
    private const val TAG = "PdfScannerUtil"

    fun getFileName(context: Context, uri: Uri): String {
        var result: String? = null
        if (uri.scheme == "content") {
            try {
                context.contentResolver.query(uri, null, null, null, null)?.use { cursor ->
                    if (cursor.moveToFirst()) {
                        val index = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                        if (index >= 0) {
                            result = cursor.getString(index)
                        }
                    }
                }
            } catch (e: Exception) {
                Log.w(TAG, "Error getting filename from content uri", e)
            }
        }
        if (result == null) {
            result = uri.path?.substringAfterLast('/') ?: "document.pdf"
        }
        return result ?: "Scanned_Document.pdf"
    }

    fun processPdfUri(context: Context, uri: Uri): PdfImportResult {
        val fileName = getFileName(context, uri)
        var pageCount = 1
        var previewBitmap: Bitmap? = null
        var imageBase64: String? = null
        var cacheUri: Uri? = null

        // 1. Render First Page with PdfRenderer
        try {
            val pfd: ParcelFileDescriptor? = context.contentResolver.openFileDescriptor(uri, "r")
            if (pfd != null) {
                val renderer = PdfRenderer(pfd)
                pageCount = renderer.pageCount
                if (pageCount > 0) {
                    val page = renderer.openPage(0)
                    // Scale to reasonable dimensions for display & OCR
                    val targetWidth = 1080.coerceAtMost(page.width * 2)
                    val targetHeight = (targetWidth * page.height) / page.width

                    val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
                    // Pre-fill white background in case PDF has transparent page
                    val canvas = android.graphics.Canvas(bitmap)
                    canvas.drawColor(Color.WHITE)

                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    page.close()
                    previewBitmap = bitmap

                    // Compress to JPEG and encode to Base64
                    val baos = ByteArrayOutputStream()
                    bitmap.compress(Bitmap.CompressFormat.JPEG, 88, baos)
                    val bytes = baos.toByteArray()
                    imageBase64 = Base64.encodeToString(bytes, Base64.NO_WRAP)

                    // Save to cache file
                    val cacheFile = File(context.cacheDir, "pdf_preview_${System.currentTimeMillis()}.jpg")
                    FileOutputStream(cacheFile).use { fos ->
                        fos.write(bytes)
                    }
                    cacheUri = Uri.fromFile(cacheFile)
                }
                renderer.close()
                pfd.close()
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error rendering PDF page", e)
        }

        // 2. Extract Text Streams from PDF bytes
        val extractedTextBuilder = StringBuilder()
        try {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                val bytes = inputStream.readBytes()
                val rawString = String(bytes, Charsets.ISO_8859_1)

                // Simple regex to extract text within parentheses inside BT...ET blocks
                val regex = Regex("\\((.*?)\\)")
                val matches = regex.findAll(rawString)
                for (match in matches) {
                    val candidate = match.groupValues[1]
                    if (candidate.length > 2 && candidate.any { it.isLetter() }) {
                        extractedTextBuilder.append(candidate).append(" ")
                    }
                }
            }
        } catch (e: Exception) {
            Log.e(TAG, "Error reading raw PDF text", e)
        }

        var text = extractedTextBuilder.toString().trim()
        if (text.length < 50) {
            // If raw text stream is sparse (e.g. CamScanner image-based scanned PDF),
            // provide clear descriptive metadata so Gemini OCR handles the page image!
            text = "Scanned PDF Document: $fileName ($pageCount pages).\nThis document contains textbook pages, lecture slides, or scanned notes. Please analyze the attached high-resolution page image, transcribe key formulas, and generate structured notes."
        }

        return PdfImportResult(
            fileName = fileName,
            pageCount = pageCount,
            extractedText = text,
            previewBitmap = previewBitmap,
            imageBase64 = imageBase64,
            cacheFileUri = cacheUri
        )
    }

    fun saveBitmapToCache(context: Context, bitmap: Bitmap, prefix: String = "camera"): Uri {
        val cacheFile = File(context.cacheDir, "${prefix}_${System.currentTimeMillis()}.jpg")
        FileOutputStream(cacheFile).use { out ->
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, out)
        }
        return Uri.fromFile(cacheFile)
    }

    fun generateSampleScannedPdf(context: Context): Uri {
        val pdfDocument = android.graphics.pdf.PdfDocument()
        val pageInfo = android.graphics.pdf.PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4
        val page = pdfDocument.startPage(pageInfo)
        val canvas = page.canvas

        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        paint.color = Color.rgb(37, 99, 235)
        paint.textSize = 22f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("CAMSCANNER • ZYNTHORAX LECTURE SUMMARY", 40f, 60f, paint)

        paint.color = Color.rgb(100, 116, 139)
        paint.textSize = 12f
        paint.typeface = Typeface.create(Typeface.SANS_SERIF, Typeface.NORMAL)
        canvas.drawText("Scanned with Mobile CamScanner • Physics & Applied Mathematics", 40f, 82f, paint)

        paint.color = Color.rgb(203, 213, 225)
        paint.strokeWidth = 1.5f
        canvas.drawLine(40f, 95f, 555f, 95f, paint)

        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 16f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.BOLD)
        canvas.drawText("Chapter 5: Wave Motion, Optics & Snell's Law", 40f, 130f, paint)

        paint.textSize = 13f
        paint.typeface = Typeface.create(Typeface.SERIF, Typeface.NORMAL)
        val lines = listOf(
            "1. Wave velocity equation: v = f * λ (frequency in Hz, wavelength in meters).",
            "2. Snell's Law of Refraction: n1 * sin(θ1) = n2 * sin(θ2).",
            "3. Total Internal Reflection occurs when incident angle exceeds critical angle θc = arcsin(n2 / n1).",
            "4. Lens Maker's Formula: 1/f = (n - 1) * [ (1/R1) - (1/R2) ].",
            "5. Magnification for thin convex and concave optical lenses: M = -di / do = hi / ho.",
            "6. Constructive interference condition: Path difference Δx = m * λ (where m = 0, 1, 2...).",
            "7. Destructive interference condition: Path difference Δx = (m + 0.5) * λ."
        )

        var y = 170f
        for (line in lines) {
            canvas.drawText(line, 40f, y, paint)
            y += 32f
        }

        // Draw illustrative optical ray diagram
        paint.color = Color.rgb(241, 245, 249)
        val box = RectF(40f, y + 20f, 555f, y + 220f)
        canvas.drawRoundRect(box, 10f, 10f, paint)

        paint.color = Color.rgb(59, 130, 246)
        paint.strokeWidth = 2.5f
        canvas.drawLine(80f, y + 120f, 515f, y + 120f, paint) // Principal axis
        canvas.drawLine(297f, y + 40f, 297f, y + 200f, paint) // Lens plane

        paint.color = Color.rgb(239, 68, 68)
        canvas.drawLine(150f, y + 120f, 150f, y + 60f, paint) // Object arrow
        paint.textSize = 11f
        canvas.drawText("Object (ho)", 125f, y + 50f, paint)

        paint.color = Color.rgb(16, 185, 129)
        canvas.drawLine(150f, y + 60f, 297f, y + 60f, paint)
        canvas.drawLine(297f, y + 60f, 440f, y + 160f, paint) // Refracted ray through focus
        canvas.drawText("Focal Point F", 370f, y + 135f, paint)

        pdfDocument.finishPage(page)

        val file = File(context.cacheDir, "camscanner_scanned_study_${System.currentTimeMillis()}.pdf")
        FileOutputStream(file).use { out ->
            pdfDocument.writeTo(out)
        }
        pdfDocument.close()
        return Uri.fromFile(file)
    }
}
