package com.example.timiniprintservice.rendering

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream
import java.io.InputStream
import kotlin.math.max

object DocumentRenderer {

    /**
     * Renders a single page from a PdfRenderer with high-DPI supersampling (at 203 DPI, matching Desktop),
     * safe margin padding to prevent hardware edge cut-off, and optional whitespace trimming.
     */
    fun renderPdfPage(
        page: PdfRenderer.Page,
        targetWidth: Int = 384,
        safeSideMarginPx: Int = 0,
        trimSideMargins: Boolean = true,
        trimVerticalMargins: Boolean = true,
        renderDpi: Int = 203
    ): Bitmap {
        // 1. High-DPI Supersampling: render vector curves at native thermal DPI (~2.82x standard 72 pt)
        val supersampleScale = max(2.5f, renderDpi.toFloat() / 72.0f)
        val highResWidth = max(targetWidth, (page.width * supersampleScale).toInt())
        val highResHeight = max(20, (page.height * supersampleScale).toInt())

        val highResBitmap = Bitmap.createBitmap(highResWidth, highResHeight, Bitmap.Config.ARGB_8888)
        highResBitmap.eraseColor(Color.WHITE)
        page.render(highResBitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_PRINT)

        // 2. Determine content bounds if trimming is requested (matching Desktop bounding box crop)
        var left = 0
        var right = highResWidth
        var top = 0
        var bottom = highResHeight

        if (trimSideMargins || trimVerticalMargins) {
            val pixels = IntArray(highResWidth * highResHeight)
            highResBitmap.getPixels(pixels, 0, highResWidth, 0, 0, highResWidth, highResHeight)

            var minX = highResWidth
            var maxX = -1
            var minY = highResHeight
            var maxY = -1

            for (y in 0 until highResHeight) {
                val rowOffset = y * highResWidth
                for (x in 0 until highResWidth) {
                    val color = pixels[rowOffset + x]
                    val r = (color shr 16) and 0xFF
                    val g = (color shr 8) and 0xFF
                    val b = color and 0xFF
                    if (r < 240 || g < 240 || b < 240) {
                        if (x < minX) minX = x
                        if (x > maxX) maxX = x
                        if (y < minY) minY = y
                        if (y > maxY) maxY = y
                    }
                }
            }

            if (maxX != -1 && minX < maxX) {
                if (trimSideMargins) {
                    // Match Desktop: tight crop to content with minimal padding (2px printhead equivalent)
                    val sidePadding = (2 * supersampleScale).toInt()
                    left = max(0, minX - sidePadding)
                    right = kotlin.math.min(highResWidth, maxX + sidePadding)
                }
                if (trimVerticalMargins) {
                    val vertPadding = (4 * supersampleScale).toInt()
                    top = max(0, minY - vertPadding)
                    bottom = kotlin.math.min(highResHeight, maxY + vertPadding)
                }
            }
        }

        val croppedHighRes = if (left > 0 || right < highResWidth || top > 0 || bottom < highResHeight) {
            val cropW = right - left
            val cropH = bottom - top
            if (cropW > 20 && cropH > 20) {
                val cropped = Bitmap.createBitmap(highResBitmap, left, top, cropW, cropH)
                highResBitmap.recycle()
                cropped
            } else {
                highResBitmap
            }
        } else {
            highResBitmap
        }

        // 3. Scale to target printable width (fills full paper width like Desktop)
        val effectiveSafeMargin = max(0, safeSideMarginPx)
        val printableWidth = max(20, targetWidth - (effectiveSafeMargin * 2))
        val scale = printableWidth.toFloat() / croppedHighRes.width.toFloat()
        val scaledHeight = max(1, (croppedHighRes.height * scale).toInt())

        val scaledContent = Bitmap.createScaledBitmap(croppedHighRes, printableWidth, scaledHeight, true)
        if (scaledContent != croppedHighRes) {
            croppedHighRes.recycle()
        }

        val finalBitmap = if (printableWidth < targetWidth) {
            val finalCanvasBitmap = Bitmap.createBitmap(targetWidth, scaledHeight, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(finalCanvasBitmap)
            canvas.drawColor(Color.WHITE)
            val offsetX = (targetWidth - printableWidth) / 2f
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            canvas.drawBitmap(scaledContent, offsetX, 0f, paint)
            scaledContent.recycle()
            finalCanvasBitmap
        } else {
            scaledContent
        }

        // 4. Crop trailing blank space
        return cropTrailingWhitespace(finalBitmap, minBottomPaddingPx = 16)
    }

    /**
     * Render all pages of a PDF into a list of Bitmaps scaled to targetWidth with supersampling.
     */
    fun renderPdf(
        context: Context,
        uri: Uri,
        targetWidth: Int = 384,
        safeSideMarginPx: Int = 0,
        trimSideMargins: Boolean = true,
        trimVerticalMargins: Boolean = true,
        renderDpi: Int = 203
    ): List<Bitmap> {
        val inputStream = context.contentResolver.openInputStream(uri) ?: return emptyList()
        val tempFile = File(context.cacheDir, "temp_render_doc_${System.currentTimeMillis()}.pdf")
        tempFile.outputStream().use { out ->
            inputStream.copyTo(out)
        }

        val pages = mutableListOf<Bitmap>()
        var pfd: ParcelFileDescriptor? = null
        var renderer: PdfRenderer? = null
        try {
            pfd = ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY)
            renderer = PdfRenderer(pfd)
            val pageCount = renderer.pageCount

            for (i in 0 until pageCount) {
                val page = renderer.openPage(i)
                val renderedPage = renderPdfPage(
                    page = page,
                    targetWidth = targetWidth,
                    safeSideMarginPx = safeSideMarginPx,
                    trimSideMargins = trimSideMargins,
                    trimVerticalMargins = trimVerticalMargins,
                    renderDpi = renderDpi
                )
                page.close()
                pages.add(renderedPage)
            }
        } finally {
            renderer?.close()
            pfd?.close()
            tempFile.delete()
        }
        return pages
    }

    /**
     * Trims unnecessary trailing blank white lines from a document page,
     * preventing continuous paper feeding when printing from 3rd party apps.
     */
    fun cropTrailingWhitespace(bitmap: Bitmap, minBottomPaddingPx: Int = 24): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var lastContentRow = -1
        for (y in height - 1 downTo 0) {
            val rowStart = y * width
            for (x in 0 until width) {
                val color = pixels[rowStart + x]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                if (r < 240 || g < 240 || b < 240) {
                    lastContentRow = y
                    break
                }
            }
            if (lastContentRow != -1) break
        }

        if (lastContentRow == -1) {
            return bitmap
        }

        val croppedHeight = kotlin.math.min(height, lastContentRow + minBottomPaddingPx)
        if (croppedHeight >= height) return bitmap
        return Bitmap.createBitmap(bitmap, 0, 0, width, croppedHeight)
    }

    /**
     * Rotates bitmap by specified degrees.
     */
    fun rotate(bitmap: Bitmap, degrees: Float): Bitmap {
        if (degrees == 0f) return bitmap
        val matrix = Matrix().apply { postRotate(degrees) }
        return Bitmap.createBitmap(bitmap, 0, 0, bitmap.width, bitmap.height, matrix, true)
    }

    /**
     * Automatically rotates landscape photos (width > height) by 90 degrees
     * so they maximize the printable width along continuous thermal roll paper.
     */
    fun autoRotateForSize(bitmap: Bitmap): Bitmap {
        return if (bitmap.width > bitmap.height) {
            rotate(bitmap, 90f)
        } else {
            bitmap
        }
    }

    /**
     * Automatically crops blank white left and right margins.
     */
    fun trimSideMargins(bitmap: Bitmap, minPaddingPx: Int = 4): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var minX = width
        var maxX = -1

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val color = pixels[rowOffset + x]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                if (r < 240 || g < 240 || b < 240) {
                    if (x < minX) minX = x
                    if (x > maxX) maxX = x
                }
            }
        }

        if (maxX == -1 || minX >= maxX) {
            return bitmap
        }

        val startX = kotlin.math.max(0, minX - minPaddingPx)
        val endX = kotlin.math.min(width, maxX + minPaddingPx)
        val croppedWidth = endX - startX

        if (croppedWidth >= width || croppedWidth <= 10) return bitmap
        return Bitmap.createBitmap(bitmap, startX, 0, croppedWidth, height)
    }

    /**
     * Automatically crops blank white top and bottom margins.
     */
    fun trimVerticalMargins(bitmap: Bitmap, minPaddingPx: Int = 12): Bitmap {
        val width = bitmap.width
        val height = bitmap.height
        val pixels = IntArray(width * height)
        bitmap.getPixels(pixels, 0, width, 0, 0, width, height)

        var minY = height
        var maxY = -1

        for (y in 0 until height) {
            val rowOffset = y * width
            for (x in 0 until width) {
                val color = pixels[rowOffset + x]
                val r = (color shr 16) and 0xFF
                val g = (color shr 8) and 0xFF
                val b = color and 0xFF
                if (r < 240 || g < 240 || b < 240) {
                    if (y < minY) minY = y
                    if (y > maxY) maxY = y
                }
            }
        }

        if (maxY == -1 || minY >= maxY) {
            return bitmap
        }

        val startY = kotlin.math.max(0, minY - minPaddingPx)
        val endY = kotlin.math.min(height, maxY + minPaddingPx)
        val croppedHeight = endY - startY

        if (croppedHeight >= height || croppedHeight <= 10) return bitmap
        return Bitmap.createBitmap(bitmap, 0, startY, width, croppedHeight)
    }

    /**
     * Stamped "*** KOPJE / COPY / KOPIJA ***" banner across both the top and bottom of a reprint ticket.
     */
    fun applyCopyWatermark(
        bitmap: Bitmap,
        isAlbanian: Boolean = true,
        copyNumber: Int = 1
    ): Bitmap {
        val width = bitmap.width
        val label = if (copyNumber > 1) {
            "*** KOPJE / COPY / KOPIJA #$copyNumber ***"
        } else {
            "*** KOPJE / COPY / KOPIJA ***"
        }

        val bannerHeight = 58
        val newHeight = bitmap.height + (bannerHeight * 2)
        val result = Bitmap.createBitmap(width, newHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(result)
        canvas.drawColor(Color.WHITE)

        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = kotlin.math.min(20f, (width - 20) / 20f)
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            textAlign = Paint.Align.CENTER
        }

        val linePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2.5f
        }

        // Top Banner
        canvas.drawLine(10f, 10f, (width - 10).toFloat(), 10f, linePaint)
        canvas.drawText(label, width / 2f, 38f, paint)
        canvas.drawLine(10f, 48f, (width - 10).toFloat(), 48f, linePaint)

        // Middle Content
        canvas.drawBitmap(bitmap, 0f, bannerHeight.toFloat(), null)

        // Bottom Banner
        val bottomBaseY = bitmap.height + bannerHeight
        canvas.drawLine(10f, bottomBaseY + 10f, (width - 10).toFloat(), bottomBaseY + 10f, linePaint)
        canvas.drawText(label, width / 2f, bottomBaseY + 38f, paint)
        canvas.drawLine(10f, bottomBaseY + 48f, (width - 10).toFloat(), bottomBaseY + 48f, linePaint)

        return result
    }

    /**
     * Renders a plain text string into a Bitmap formatted for thermal roll printing.
     */
    fun renderText(
        text: String,
        targetWidth: Int = 384,
        textSizeSp: Float = 22f,
        isBold: Boolean = false,
        paddingPx: Int = 16
    ): Bitmap {
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = textSizeSp
            typeface = if (isBold) Typeface.DEFAULT_BOLD else Typeface.DEFAULT
        }

        val printableWidth = max(10, targetWidth - (paddingPx * 2))
        val staticLayout = StaticLayout.Builder
            .obtain(text, 0, text.length, paint, printableWidth)
            .setAlignment(Layout.Alignment.ALIGN_NORMAL)
            .setLineSpacing(4f, 1f)
            .setIncludePad(true)
            .build()

        val targetHeight = max(20, staticLayout.height + (paddingPx * 2))
        val bitmap = Bitmap.createBitmap(targetWidth, targetHeight, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        canvas.save()
        canvas.translate(paddingPx.toFloat(), paddingPx.toFloat())
        staticLayout.draw(canvas)
        canvas.restore()

        return bitmap
    }

    /**
     * Generates a diagnostic test ticket to verify printer connectivity, head health, and alignment.
     */
    fun generateTestTicket(
        printerName: String,
        macAddress: String,
        protocolFamily: String,
        dpi: Int,
        targetWidth: Int = 384
    ): Bitmap {
        val height = 480
        val bitmap = Bitmap.createBitmap(targetWidth, height, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(bitmap)
        canvas.drawColor(Color.WHITE)

        val titlePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 28f
            typeface = Typeface.DEFAULT_BOLD
            textAlign = Paint.Align.CENTER
        }

        val textPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
            color = Color.BLACK
            textSize = 20f
            typeface = Typeface.MONOSPACE
            textAlign = Paint.Align.LEFT
        }

        val linePaint = Paint().apply {
            color = Color.BLACK
            strokeWidth = 2f
            style = Paint.Style.STROKE
        }

        val fillPaint = Paint().apply {
            color = Color.BLACK
            style = Paint.Style.FILL
        }

        var y = 40f
        // Header
        canvas.drawText("=== rudietaPRINT ===", targetWidth / 2f, y, titlePaint)
        y += 28f
        titlePaint.textSize = 22f
        canvas.drawText("TEST PRINT TICKET", targetWidth / 2f, y, titlePaint)
        y += 24f

        // Divider
        canvas.drawLine(10f, y, (targetWidth - 10).toFloat(), y, linePaint)
        y += 30f

        // Info lines
        canvas.drawText("DEVICE: $printerName", 20f, y, textPaint)
        y += 28f
        canvas.drawText("ADDR  : $macAddress", 20f, y, textPaint)
        y += 28f
        canvas.drawText("PROTO : ${protocolFamily.uppercase()}", 20f, y, textPaint)
        y += 28f
        canvas.drawText("DPI   : $dpi DPI", 20f, y, textPaint)
        y += 28f
        canvas.drawText("WIDTH : $targetWidth DOTS", 20f, y, textPaint)
        y += 35f

        // Printhead alignment & dot health test bar
        canvas.drawText("HEAD TEST PATTERN:", 20f, y, textPaint)
        y += 15f
        canvas.drawRect(20f, y, (targetWidth - 20).toFloat(), y + 16f, fillPaint)
        y += 24f

        // Alternating dot check
        for (x in 20 until (targetWidth - 20) step 4) {
            canvas.drawRect(x.toFloat(), y, (x + 2).toFloat(), y + 12f, fillPaint)
        }
        y += 24f

        // Grayscale ramp check
        val rampPaint = Paint()
        val numSteps = 8
        val stepWidth = (targetWidth - 40) / numSteps
        for (s in 0 until numSteps) {
            val shade = (s * 255) / (numSteps - 1)
            rampPaint.color = Color.rgb(shade, shade, shade)
            val left = 20f + s * stepWidth
            canvas.drawRect(left, y, left + stepWidth, y + 14f, rampPaint)
        }
        y += 26f

        // Footer
        canvas.drawLine(10f, y, (targetWidth - 10).toFloat(), y, linePaint)
        y += 28f
        titlePaint.textSize = 18f
        canvas.drawText("rudietaPRINT", targetWidth / 2f, y, titlePaint)

        return bitmap
    }
}
