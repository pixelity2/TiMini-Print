package com.example.timiniprintservice

import android.printservice.PrintJob
import android.printservice.PrintService
import android.printservice.PrinterDiscoverySession
import android.util.Log
import java.util.concurrent.ConcurrentHashMap

class TiMiniPrintService : PrintService() {

    private val TAG = "rudietaPrintService"
    private val activeHandlers = ConcurrentHashMap<String, PrintJobHandler>()

    override fun onCreatePrinterDiscoverySession(): PrinterDiscoverySession {
        return TiMiniPrinterDiscoverySession(this)
    }

    override fun onRequestCancelPrintJob(printJob: PrintJob) {
        val jobId = try { printJob.id?.toString() } catch (e: Throwable) { null }
        Log.i(TAG, "onRequestCancelPrintJob: $jobId")
        if (jobId != null) {
            activeHandlers[jobId]?.cancelJob()
        }
        try {
            printJob.cancel()
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to cancel printJob", e)
        }
    }

    override fun onPrintJobQueued(printJob: PrintJob) {
        val jobId = try { printJob.id?.toString() } catch (e: Throwable) { null }
        Log.i(TAG, "onPrintJobQueued: id=$jobId")

        // Start printJob immediately on the main thread as required by Android
        try {
            if (printJob.isQueued) {
                printJob.start()
            }
        } catch (e: Throwable) {
            Log.e(TAG, "Failed to start printJob on main thread", e)
        }

        val handler = PrintJobHandler(this, printJob) {
            if (jobId != null) {
                activeHandlers.remove(jobId)
            }
        }
        if (jobId != null) {
            activeHandlers[jobId] = handler
        }
        handler.start()
    }
}

