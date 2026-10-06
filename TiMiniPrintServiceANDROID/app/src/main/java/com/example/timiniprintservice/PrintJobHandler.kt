package com.example.timiniprintservice

import android.annotation.SuppressLint
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.Handler
import android.os.Looper
import android.os.ParcelFileDescriptor
import android.printservice.PrintJob
import android.printservice.PrintService
import android.util.Log
import android.widget.Toast
import com.example.timiniprintservice.catalog.PrinterCatalog
import com.example.timiniprintservice.data.AppDataRepository
import com.example.timiniprintservice.data.PrintHistoryRepository
import com.example.timiniprintservice.rendering.DitherMode
import com.example.timiniprintservice.rendering.DocumentRenderer
import com.example.timiniprintservice.transport.PrintExecutionManager
import java.io.File
import java.io.FileOutputStream
import java.io.IOException
import java.util.concurrent.CompletableFuture
import java.util.concurrent.TimeUnit
import kotlin.math.max

class PrintJobHandler(
    private val printService: PrintService,
    private val printJob: PrintJob,
    private val onFinished: (() -> Unit)? = null
) : Thread("rudietaPRINTJob-Worker") {

    private val TAG = "rudietaPRINTJob"
    private val mainHandler = Handler(Looper.getMainLooper())

    @Volatile
    private var isManuallyCancelled = false

    fun cancelJob() {
        isManuallyCancelled = true
        mainHandler.post {
            try {
                printJob.cancel()
            } catch (t: Throwable) {
                Log.w(TAG, "Error cancelling printJob: ${t.message}")
            }
        }
    }

    private fun isJobCancelled(): Boolean {
        if (isManuallyCancelled) return true
        val cancelledOnMain = runOnMainSync(timeoutMs = 500) {
            try {
                printJob.isCancelled
            } catch (t: Throwable) {
                false
            }
        }
        return cancelledOnMain ?: false
    }

    private fun <T> runOnMainSync(timeoutMs: Long = 2000, block: () -> T): T? {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            return block()
        }
        val future = CompletableFuture<T>()
        mainHandler.post {
            try {
                future.complete(block())
            } catch (t: Throwable) {
                future.completeExceptionally(t)
            }
        }
        return try {
            future.get(timeoutMs, TimeUnit.MILLISECONDS)
        } catch (t: Throwable) {
            null
        }
    }

    private fun completePrintJob() {
        mainHandler.post {
            try {
                if (printJob.isStarted) {
                    printJob.complete()
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to complete printJob on main thread", t)
            }
        }
    }

    private fun failPrintJob(reason: String) {
        mainHandler.post {
            try {
                if (!printJob.isCompleted && !printJob.isCancelled) {
                    printJob.fail(reason)
                }
            } catch (t: Throwable) {
                Log.e(TAG, "Failed to fail printJob on main thread", t)
            }
        }
    }

    private fun getSpoolerFileDescriptor(): ParcelFileDescriptor? {
        return runOnMainSync(timeoutMs = 1000) {
            try {
                printJob.document.data
            } catch (t: Throwable) {
                null
            }
        }
    }

    @SuppressLint("MissingPermission")
    override fun run() {
        var tempFile: File? = null
        try {
            // Extract required properties on the Main Thread safely
            val jobMetadata = runOnMainSync(timeoutMs = 2000) {
                val idStr = try { printJob.id.toString() } catch (t: Throwable) { "unknown" }
                val queued = try { printJob.isQueued } catch (t: Throwable) { false }
                if (queued) {
                    try { printJob.start() } catch (t: Throwable) { Log.w(TAG, "start() failed: ${t.message}") }
                }
                val printerId = try { printJob.info.printerId } catch (t: Throwable) { null }
                val mac = printerId?.localId
                val docName = try { printJob.document.info.name } catch (t: Throwable) { null }
                Triple(idStr, mac, docName)
            }

            val jobIdStr = jobMetadata?.first ?: "unknown"
            var macAddress = jobMetadata?.second
            val documentTitle = jobMetadata?.third?.takeIf { it.isNotBlank() } ?: "Android Document"

            Log.i(TAG, "Processing printJob: $jobIdStr (doc='$documentTitle', targetMac=$macAddress)")

            val prefs = AppDataRepository.getInstance(printService).preferences.value
            if (macAddress.isNullOrEmpty() || macAddress == "null") {
                macAddress = prefs.selectedPrinterAddress
            }

            if (macAddress.isNullOrEmpty()) {
                val errMsg = "No printer MAC address found in print job"
                Log.e(TAG, errMsg)
                failPrintJob(errMsg)
                showToast("rudietaPRINT error: $errMsg")
                return
            }

            // Wait for print job document data to become available from the Spooler
            var pfd: ParcelFileDescriptor? = null
            var waitCount = 0
            while (waitCount < 40) {
                if (isJobCancelled()) {
                    Log.w(TAG, "PrintJob was cancelled by user")
                    return
                }
                pfd = getSpoolerFileDescriptor()
                if (pfd != null) break
                try { sleep(100) } catch (ignored: Exception) {}
                waitCount++
            }

            if (pfd == null) {
                val errMsg = "No document data received from Android Print Spooler"
                Log.e(TAG, errMsg)
                failPrintJob(errMsg)
                showToast("rudietaPRINT error: $errMsg")
                return
            }

            val bluetoothManager = printService.getSystemService(Context.BLUETOOTH_SERVICE) as? android.bluetooth.BluetoothManager
            val device = try { bluetoothManager?.adapter?.getRemoteDevice(macAddress) } catch (e: Exception) { null }
            val deviceName = try { device?.name } catch (e: Exception) { null }

            val effectiveName = if (prefs.selectedPrinterAddress.equals(macAddress, ignoreCase = true)) {
                prefs.selectedPrinterName ?: deviceName
            } else {
                deviceName ?: prefs.selectedPrinterName
            }

            val catalog = PrinterCatalog.getInstance(printService)
            val effectiveProfile = when {
                !prefs.selectedProfileKey.isNullOrEmpty() && (prefs.selectedPrinterAddress.equals(macAddress, ignoreCase = true) || macAddress.isEmpty()) -> {
                    catalog.getProfile(prefs.selectedProfileKey)
                }
                else -> {
                    catalog.detect(effectiveName, macAddress).profile
                }
            }
            val targetWidth = effectiveProfile.printheadWidthPx
            val displayPrinterName = effectiveName ?: "Thermal Printer"

            showToast("rudietaPRINT: Preparing to print on $displayPrinterName...")

            // Copy PDF data from spooler descriptor to a temporary seekable file
            tempFile = File(printService.cacheDir, "sys_spool_${System.currentTimeMillis()}.pdf")
            try {
                android.system.Os.lseek(pfd.fileDescriptor, 0, android.system.OsConstants.SEEK_SET)
            } catch (e: Throwable) {
                Log.d(TAG, "lseek not supported or pipe: ${e.message}")
            }

            var bytesCopied = 0L
            ParcelFileDescriptor.AutoCloseInputStream(pfd).use { fis ->
                FileOutputStream(tempFile).use { fos ->
                    bytesCopied = fis.copyTo(fos)
                }
            }
            Log.i(TAG, "Copied spool PDF: $bytesCopied bytes (length=${tempFile.length()})")

            if (tempFile.length() == 0L) {
                throw IOException("Document file is empty (0 bytes received from Print Spooler)")
            }

            val pages = mutableListOf<Bitmap>()
            ParcelFileDescriptor.open(tempFile, ParcelFileDescriptor.MODE_READ_ONLY).use { seekablePfd ->
                PdfRenderer(seekablePfd).use { pdfRenderer ->
                    val pageCount = pdfRenderer.pageCount
                    Log.i(TAG, "Rendering $pageCount PDF page(s) at targetWidth=$targetWidth")
                    for (i in 0 until pageCount) {
                        if (isJobCancelled()) {
                            Log.w(TAG, "PrintJob was cancelled by user")
                            return
                        }
                        val page = pdfRenderer.openPage(i)
                        val renderedPage = DocumentRenderer.renderPdfPage(
                            page = page,
                            targetWidth = targetWidth,
                            safeSideMarginPx = 0,
                            trimSideMargins = prefs.trimSideMargins,
                            trimVerticalMargins = prefs.trimVerticalMargins,
                            renderDpi = effectiveProfile.devDpi
                        )
                        page.close()
                        pages.add(renderedPage)
                    }
                }
            }

            if (pages.isEmpty()) {
                throw IOException("Document contained 0 printable pages")
            }

            val ditherMode = try {
                DitherMode.valueOf(prefs.ditherMode)
            } catch (ignored: Exception) {
                DitherMode.ATKINSON
            }

            Log.i(TAG, "Sending ${pages.size} page(s) to $displayPrinterName (${effectiveProfile.protocolFamily})")
            showToast("rudietaPRINT: Printing on $displayPrinterName...")

            PrintExecutionManager.printBitmaps(
                context = printService,
                deviceAddress = macAddress,
                bitmaps = pages,
                profileOverride = effectiveProfile,
                ditherMode = ditherMode,
                darkness = prefs.darkness,
                feedLines = prefs.postPrintFeedLines,
                contrast = prefs.contrast,
                invert = prefs.invertColors
            )

            completePrintJob()
            Log.i(TAG, "PrintJob completed successfully!")
            showToast("rudietaPRINT: Print complete on $displayPrinterName!")

            try {
                val historyRepo = PrintHistoryRepository.getInstance(printService.applicationContext)
                historyRepo.saveJob(
                    title = documentTitle,
                    printerName = displayPrinterName,
                    pages = pages,
                    status = "SUCCESS"
                )
            } catch (e: Exception) {
                Log.w(TAG, "Failed to save job to history", e)
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Print job failed", e)
            failPrintJob("Print failed: ${e.localizedMessage ?: e.message}")
            showToast("rudietaPRINT error: ${e.localizedMessage ?: e.message}")
        } finally {
            try {
                tempFile?.delete()
            } catch (ignored: Exception) {}
            onFinished?.invoke()
        }
    }

    private fun showToast(message: String) {
        mainHandler.post {
            try {
                Toast.makeText(printService.applicationContext, message, Toast.LENGTH_SHORT).show()
            } catch (ignored: Exception) {}
        }
    }
}

