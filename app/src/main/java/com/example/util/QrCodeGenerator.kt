package com.example.util

import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.DashPathEffect
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.RectF
import android.graphics.Shader
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Build
import android.os.Bundle
import android.os.CancellationSignal
import android.os.Environment
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.provider.MediaStore
import androidx.core.content.res.ResourcesCompat
import com.example.R
import com.example.data.local.StudentEntity
import com.google.zxing.BarcodeFormat
import com.google.zxing.EncodeHintType
import com.google.zxing.qrcode.QRCodeWriter
import com.google.zxing.qrcode.decoder.ErrorCorrectionLevel
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

object QrCodeGenerator {

    /**
     * Generates a crisp black-on-white QR Bitmap for ultra-fast scanning.
     * Compact payloads like "AI-STU:001" produce low-density matrices that scan in milliseconds.
     */
    fun generateQrBitmap(payload: String, sizePx: Int = 512): Bitmap {
        val hints = mapOf(
            EncodeHintType.ERROR_CORRECTION to ErrorCorrectionLevel.M,
            EncodeHintType.MARGIN to 1,
            EncodeHintType.CHARACTER_SET to "UTF-8"
        )
        val matrix = QRCodeWriter().encode(payload, BarcodeFormat.QR_CODE, sizePx, sizePx, hints)
        val pixels = IntArray(sizePx * sizePx)
        for (y in 0 until sizePx) {
            val rowOffset = y * sizePx
            for (x in 0 until sizePx) {
                pixels[rowOffset + x] = if (matrix.get(x, y)) Color.BLACK else Color.WHITE
            }
        }
        return Bitmap.createBitmap(sizePx, sizePx, Bitmap.Config.ARGB_8888).apply {
            setPixels(pixels, 0, sizePx, 0, 0, sizePx, sizePx)
        }
    }

    /**
     * Renders a print-ready purple-themed Student ID Card bitmap with high-contrast QR code.
     */
    fun renderStudentCardBitmap(
        context: Context,
        student: StudentEntity,
        widthPx: Int = 640,
        heightPx: Int = 920
    ): Bitmap {
        val bitmap = Bitmap.createBitmap(widthPx, heightPx, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        val typeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT

        drawStudentCardOnCanvas(
            canvas = canvas,
            bounds = RectF(0f, 0f, widthPx.toFloat(), heightPx.toFloat()),
            student = student,
            typeface = typeface,
            qrSizePx = (widthPx * 0.68f).toInt()
        )
        return bitmap
    }

    private fun drawStudentCardOnCanvas(
        canvas: Canvas,
        bounds: RectF,
        student: StudentEntity,
        typeface: Typeface,
        qrSizePx: Int
    ) {
        val w = bounds.width()
        val h = bounds.height()
        val radius = w * 0.05f

        // Card base (crisp white for low ink usage + maximum QR contrast)
        val bgPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(bounds, radius, radius, bgPaint)

        // Outer purple border
        val borderPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#7E22CE")
            style = Paint.Style.STROKE
            strokeWidth = (w * 0.009f).coerceAtLeast(1.2f)
        }
        canvas.drawRoundRect(bounds, radius, radius, borderPaint)

        // Top purple gradient header
        val headerHeight = h * 0.22f
        val headerRect = RectF(bounds.left, bounds.top, bounds.right, bounds.top + headerHeight)
        val headerPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            shader = LinearGradient(
                headerRect.left, headerRect.top, headerRect.right, headerRect.bottom,
                Color.parseColor("#4C1D95"),
                Color.parseColor("#9333EA"),
                Shader.TileMode.CLAMP
            )
        }
        canvas.save()
        val clipPath = android.graphics.Path().apply {
            addRoundRect(bounds, radius, radius, android.graphics.Path.Direction.CW)
        }
        canvas.clipPath(clipPath)
        canvas.drawRect(headerRect, headerPaint)
        canvas.restore()

        // Academy Title
        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.WHITE
            textAlign = Paint.Align.CENTER
            textSize = w * 0.072f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        canvas.drawText(
            "کارت حضورغیاب کلاس AI",
            bounds.centerX(),
            bounds.top + headerHeight * 0.48f,
            titlePaint
        )

        val subPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#E9D5FF")
            textAlign = Paint.Align.CENTER
            textSize = w * 0.048f
            this.typeface = typeface
        }
        canvas.drawText(
            "حضورنگار هوشمند • آفلاین",
            bounds.centerX(),
            bounds.top + headerHeight * 0.80f,
            subPaint
        )

        // QR Code container
        val qrDrawSize = w * 0.64f
        val qrLeft = bounds.centerX() - qrDrawSize / 2f
        val qrTop = bounds.top + headerHeight + h * 0.055f
        val qrRect = RectF(qrLeft, qrTop, qrLeft + qrDrawSize, qrTop + qrDrawSize)

        val qrFramePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3E8FF")
            style = Paint.Style.FILL
        }
        val framePad = w * 0.03f
        canvas.drawRoundRect(
            RectF(qrRect.left - framePad, qrRect.top - framePad, qrRect.right + framePad, qrRect.bottom + framePad),
            w * 0.035f,
            w * 0.035f,
            qrFramePaint
        )

        val qrBitmap = generateQrBitmap(student.qrPayload, qrSizePx.coerceIn(180, 512))
        canvas.drawBitmap(qrBitmap, null, qrRect, Paint(Paint.FILTER_BITMAP_FLAG))
        qrBitmap.recycle()

        // Student Name
        val namePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#1A102E")
            textAlign = Paint.Align.CENTER
            textSize = w * 0.076f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val nameY = qrRect.bottom + framePad + h * 0.085f
        canvas.drawText(student.fullName.take(26), bounds.centerX(), nameY, namePaint)

        // Code & Group Pill
        val pillWidth = w * 0.78f
        val pillHeight = h * 0.09f
        val pillTop = nameY + h * 0.035f
        val pillRect = RectF(
            bounds.centerX() - pillWidth / 2f,
            pillTop,
            bounds.centerX() + pillWidth / 2f,
            pillTop + pillHeight
        )
        val pillPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#F3E8FF")
            style = Paint.Style.FILL
        }
        canvas.drawRoundRect(pillRect, pillHeight / 2f, pillHeight / 2f, pillPaint)

        val pillTextPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#581C87")
            textAlign = Paint.Align.CENTER
            textSize = w * 0.056f
            this.typeface = Typeface.create(typeface, Typeface.BOLD)
        }
        val pillText = "${student.studentCode}  |  ${student.groupName}"
        val textBounds = Rect()
        pillTextPaint.getTextBounds(pillText, 0, pillText.length, textBounds)
        canvas.drawText(
            pillText,
            pillRect.centerX(),
            pillRect.centerY() + textBounds.height() / 2f - 2f,
            pillTextPaint
        )
    }

    /**
     * Generates a multi-page A4 PDF with 8 student cards per page (2x4 grid) + dotted cut guides.
     * Supports all 120 students cleanly across 15 print-ready pages.
     */
    fun generateMultiCardPdfFile(
        context: Context,
        students: List<StudentEntity>,
        fileName: String = "AI_Student_QR_Cards.pdf",
        onProgress: (Int, Int) -> Unit = { _, _ -> }
    ): File {
        val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
        val outFile = File(exportDir, fileName)
        val typeface = ResourcesCompat.getFont(context, R.font.vazirmatn) ?: Typeface.DEFAULT

        // Standard A4 in PostScript points (72 dpi): 595 x 842
        val pageWidth = 595
        val pageHeight = 842
        val marginX = 24f
        val marginY = 24f
        val cols = 2
        val rows = 4
        val cardsPerPage = cols * rows
        val gapX = 16f
        val gapY = 14f

        val cardW = (pageWidth - (marginX * 2) - gapX * (cols - 1)) / cols
        val cardH = (pageHeight - (marginY * 2) - gapY * (rows - 1)) / rows

        val cutLinePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.parseColor("#C4B5FD")
            style = Paint.Style.STROKE
            strokeWidth = 0.7f
            pathEffect = DashPathEffect(floatArrayOf(4f, 4f), 0f)
        }

        val pdf = PdfDocument()
        val total = students.size.coerceAtLeast(1)
        val pageCount = (students.size + cardsPerPage - 1) / cardsPerPage

        try {
            for (pageIndex in 0 until pageCount) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageIndex + 1).create()
                val page = pdf.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)

                val startIdx = pageIndex * cardsPerPage
                val endIdx = (startIdx + cardsPerPage).coerceAtMost(students.size)

                for (i in startIdx until endIdx) {
                    val slot = i - startIdx
                    val col = slot % cols
                    val row = slot / cols
                    val left = marginX + col * (cardW + gapX)
                    val top = marginY + row * (cardH + gapY)
                    val cardBounds = RectF(left, top, left + cardW, top + cardH)

                    drawStudentCardOnCanvas(
                        canvas = canvas,
                        bounds = cardBounds,
                        student = students[i],
                        typeface = typeface,
                        qrSizePx = 240
                    )
                    onProgress(i + 1, total)
                }

                // Draw subtle cut guide lines between cards
                val midX = pageWidth / 2f
                canvas.drawLine(midX, marginY / 2f, midX, pageHeight - marginY / 2f, cutLinePaint)
                for (r in 1 until rows) {
                    val cutY = marginY + r * cardH + (r - 0.5f) * gapY
                    canvas.drawLine(marginX / 2f, cutY, pageWidth - marginX / 2f, cutY, cutLinePaint)
                }

                pdf.finishPage(page)
            }

            FileOutputStream(outFile).use { fos ->
                pdf.writeTo(fos)
            }
        } finally {
            pdf.close()
        }

        return outFile
    }

    fun savePdfToDownloads(
        context: Context,
        sourceFile: File,
        displayName: String
    ): Result<String> = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HozoorNegarAI")
                put(MediaStore.Downloads.IS_PENDING, 1)
            }
            val resolver = context.contentResolver
            val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: error("خطا در ایجاد فایل PDF در پوشه دانلودها")
            resolver.openOutputStream(uri)?.use { out ->
                FileInputStream(sourceFile).use { input -> input.copyTo(out) }
            } ?: error("دسترسی به جریان نوشتن ممکن نشد")
            values.clear()
            values.put(MediaStore.Downloads.IS_PENDING, 0)
            resolver.update(uri, values, null, null)
            "Downloads/HozoorNegarAI/$displayName"
        } else {
            @Suppress("DEPRECATION")
            val dir = File(
                Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS),
                "HozoorNegarAI"
            ).apply { mkdirs() }
            val dest = File(dir, displayName)
            sourceFile.copyTo(dest, overwrite = true)
            dest.absolutePath
        }
    }

    fun saveCardPngToDownloads(
        context: Context,
        student: StudentEntity
    ): Result<String> = runCatching {
        val bitmap = renderStudentCardBitmap(context, student)
        val displayName = "QR_${student.studentCode}.png"
        try {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val values = ContentValues().apply {
                    put(MediaStore.Downloads.DISPLAY_NAME, displayName)
                    put(MediaStore.Downloads.MIME_TYPE, "image/png")
                    put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS + "/HozoorNegarAI")
                    put(MediaStore.Downloads.IS_PENDING, 1)
                }
                val resolver = context.contentResolver
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                    ?: error("خطا در ایجاد فایل تصویر در دانلودها")
                resolver.openOutputStream(uri)?.use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                } ?: error("دسترسی به خروجی تصویر ممکن نشد")
                values.clear()
                values.put(MediaStore.Downloads.IS_PENDING, 0)
                resolver.update(uri, values, null, null)
                "Downloads/HozoorNegarAI/$displayName"
            } else {
                val exportDir = File(context.cacheDir, "exports").apply { mkdirs() }
                val dest = File(exportDir, displayName)
                FileOutputStream(dest).use { out ->
                    bitmap.compress(Bitmap.CompressFormat.PNG, 100, out)
                }
                dest.absolutePath
            }
        } finally {
            bitmap.recycle()
        }
    }

    fun printPdfDirectly(context: Context, pdfFile: File, jobName: String) {
        val printManager = context.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return
        val adapter = object : PrintDocumentAdapter() {
            override fun onLayout(
                oldAttributes: PrintAttributes?,
                newAttributes: PrintAttributes,
                cancellationSignal: CancellationSignal?,
                callback: LayoutResultCallback,
                extras: Bundle?
            ) {
                if (cancellationSignal?.isCanceled == true) {
                    callback.onLayoutCancelled()
                    return
                }
                val info = PrintDocumentInfo.Builder(pdfFile.name)
                    .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                    .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                    .build()
                callback.onLayoutFinished(info, true)
            }

            override fun onWrite(
                pages: Array<out PageRange>,
                destination: ParcelFileDescriptor,
                cancellationSignal: CancellationSignal?,
                callback: WriteResultCallback
            ) {
                try {
                    FileInputStream(pdfFile).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            input.copyTo(output)
                        }
                    }
                    callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                } catch (e: Exception) {
                    callback.onWriteFailed(e.localizedMessage)
                }
            }
        }
        val attrs = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setColorMode(PrintAttributes.COLOR_MODE_COLOR)
            .build()
        printManager.print(jobName, adapter, attrs)
    }
}
